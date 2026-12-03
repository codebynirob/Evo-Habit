package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.DateUtils
import com.example.model.Habit
import com.example.model.HabitLogState
import com.example.model.UserSettings
import com.example.notification.HabitNotificationHelper
import com.example.ui.theme.normalizeMinimalThemeKey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import org.json.JSONArray
import org.json.JSONObject

const val LOCAL_OFFLINE_USER_ID = "local_offline_user"

data class HabitSyncSnapshot(
    val habits: List<Habit>,
    val dailyMoods: Map<String, Int> = emptyMap(),
    val lastSyncedLabel: String = "Just now"
)

class HabitRepository(
    context: Context? = null
) {
    private val appContext: Context? = context?.applicationContext
    private val prefs: SharedPreferences? = appContext
        ?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _localHabitsFlow = MutableStateFlow<List<Habit>>(emptyList())
    private val _localMoodsFlow = MutableStateFlow<Map<String, Int>>(emptyMap())
    private val _localSettingsFlow = MutableStateFlow(UserSettings(userId = LOCAL_OFFLINE_USER_ID))
    private val _lastSyncedLabel = MutableStateFlow(formatCurrentTimeLabel())
    val lastSyncedLabelFlow: StateFlow<String> = _lastSyncedLabel.asStateFlow()

    init {
        loadLocalOfflineStore()
    }

    private fun formatCurrentTimeLabel(): String {
        return SimpleDateFormat("hh:mm:ss a", Locale.US).format(Date())
    }

    private val legacyStarterIds = setOf(
        "habit_coding",
        "habit_study",
        "habit_chess",
        "habit_water"
    )

    private fun parseDateArray(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val dates = mutableListOf<String>()
        for (j in 0 until arr.length()) {
            val d = arr.optString(j, "")
            if (d.length == 10) dates.add(d)
        }
        return dates.distinct().sortedDescending().take(366)
    }

    private fun loadLocalOfflineStore() {
        val sharedPrefs = prefs
        if (sharedPrefs == null) {
            _localHabitsFlow.value = emptyList()
            _localMoodsFlow.value = emptyMap()
            return
        }

        val savedSettingsJson = sharedPrefs.getString(KEY_SETTINGS_JSON, null)
        if (!savedSettingsJson.isNullOrBlank()) {
            try {
                val obj = JSONObject(savedSettingsJson)
                val rawTheme = obj.optString("theme", "minimalism")
                val safeTheme = normalizeMinimalThemeKey(rawTheme)
                _localSettingsFlow.value = UserSettings(
                    userId = obj.optString("userId", LOCAL_OFFLINE_USER_ID),
                    theme = safeTheme,
                    soundEnabled = obj.optBoolean("soundEnabled", true),
                    notificationsEnabled = obj.optBoolean("notificationsEnabled", true),
                    reminderHour = obj.optLong("reminderHour", 20L),
                    reminderMinute = obj.optLong("reminderMinute", 0L),
                    userRating = obj.optLong("userRating", 5L),
                    seededInitialHabits = true
                )
            } catch (_: Exception) {
                // Keep default settings
            }
        }

        val savedLastSync = sharedPrefs.getString(KEY_LAST_SYNC_LABEL, null)
        if (!savedLastSync.isNullOrBlank()) {
            _lastSyncedLabel.value = savedLastSync
        }

        val savedMoodsJson = sharedPrefs.getString(KEY_MOODS_JSON, null)
        if (!savedMoodsJson.isNullOrBlank()) {
            try {
                val obj = JSONObject(savedMoodsJson)
                val parsedMoods = mutableMapOf<String, Int>()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val dateKey = keys.next()
                    val score = obj.optInt(dateKey, 0)
                    if (dateKey.length == 10 && score in 1..5) {
                        parsedMoods[dateKey] = score
                    }
                }
                _localMoodsFlow.value = parsedMoods
            } catch (_: Exception) {
                _localMoodsFlow.value = emptyMap()
            }
        }

        val savedHabitsJson = sharedPrefs.getString(KEY_HABITS_JSON, null)
        if (!savedHabitsJson.isNullOrBlank()) {
            try {
                val arr = JSONArray(savedHabitsJson)
                val parsed = mutableListOf<Habit>()
                var removedLegacyStarter = false
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val id = item.optString("id", "habit_$i")
                    if (id in legacyStarterIds) {
                        removedLegacyStarter = true
                        continue
                    }
                    parsed.add(
                        Habit(
                            id = id,
                            userId = item.optString("userId", LOCAL_OFFLINE_USER_ID),
                            title = item.optString("title", "Habit"),
                            subtitle = item.optString("subtitle", "Daily goal"),
                            icon = item.optString("icon", "fa-code"),
                            color = item.optString("color", "#6c5ce7"),
                            completedDates = parseDateArray(item.optJSONArray("completedDates")),
                            partialDates = parseDateArray(item.optJSONArray("partialDates")),
                            skippedDates = parseDateArray(item.optJSONArray("skippedDates")),
                            sortOrder = item.optLong("sortOrder", i.toLong()),
                            timerMinutes = item.optInt("timerMinutes", 25).coerceIn(1, 240),
                            reminderEnabled = item.optBoolean("reminderEnabled", true),
                            reminderHour = item.optInt("reminderHour", 20).coerceIn(0, 23),
                            reminderMinute = item.optInt("reminderMinute", 0).coerceIn(0, 59)
                        )
                    )
                }
                val sorted = parsed.sortedBy { it.sortOrder }
                _localHabitsFlow.value = sorted
                if (removedLegacyStarter) {
                    persistLocalHabitsToDisk(sorted)
                }
            } catch (_: Exception) {
                _localHabitsFlow.value = emptyList()
            }
        } else {
            _localHabitsFlow.value = emptyList()
        }
    }

    private fun persistLocalHabitsToDisk(habits: List<Habit>, commitSynchronously: Boolean = false) {
        val sorted = habits.sortedBy { it.sortOrder }
        _localHabitsFlow.value = sorted
        val arr = JSONArray()
        sorted.forEach { h ->
            val obj = JSONObject()
            obj.put("id", h.id)
            obj.put("userId", h.userId)
            obj.put("title", h.title)
            obj.put("subtitle", h.subtitle)
            obj.put("icon", h.icon)
            obj.put("color", h.color)

            val datesArr = JSONArray()
            h.completedDates.forEach { datesArr.put(it) }
            obj.put("completedDates", datesArr)

            val partialArr = JSONArray()
            h.partialDates.forEach { partialArr.put(it) }
            obj.put("partialDates", partialArr)

            val skipArr = JSONArray()
            h.skippedDates.forEach { skipArr.put(it) }
            obj.put("skippedDates", skipArr)

            obj.put("sortOrder", h.sortOrder)
            obj.put("timerMinutes", h.timerMinutes)
            obj.put("reminderEnabled", h.reminderEnabled)
            obj.put("reminderHour", h.reminderHour)
            obj.put("reminderMinute", h.reminderMinute)
            arr.put(obj)
        }
        val nowLabel = formatCurrentTimeLabel()
        _lastSyncedLabel.value = nowLabel
        prefs?.edit()?.apply {
            putString(KEY_HABITS_JSON, arr.toString())
            putBoolean(KEY_INITIAL_SEEDED, true)
            putString(KEY_LAST_SYNC_LABEL, nowLabel)
            if (commitSynchronously) commit() else apply()
        }
    }

    private fun persistLocalMoodsToDisk(moods: Map<String, Int>, commitSynchronously: Boolean = false) {
        val trimmed = moods.entries
            .filter { it.key.length == 10 && it.value in 1..5 }
            .sortedByDescending { it.key }
            .take(400)
            .associate { it.key to it.value }
        _localMoodsFlow.value = trimmed
        val obj = JSONObject()
        trimmed.forEach { (dateKey, score) ->
            obj.put(dateKey, score)
        }
        val nowLabel = formatCurrentTimeLabel()
        _lastSyncedLabel.value = nowLabel
        prefs?.edit()?.apply {
            putString(KEY_MOODS_JSON, obj.toString())
            putString(KEY_LAST_SYNC_LABEL, nowLabel)
            if (commitSynchronously) commit() else apply()
        }
    }

    private fun persistLocalSettingsToDisk(settings: UserSettings, commitSynchronously: Boolean = false) {
        _localSettingsFlow.value = settings
        val obj = JSONObject().apply {
            put("userId", settings.userId)
            put("theme", normalizeMinimalThemeKey(settings.theme))
            put("soundEnabled", settings.soundEnabled)
            put("notificationsEnabled", settings.notificationsEnabled)
            put("reminderHour", settings.reminderHour)
            put("reminderMinute", settings.reminderMinute)
            put("userRating", settings.userRating)
            put("seededInitialHabits", settings.seededInitialHabits)
        }
        val nowLabel = formatCurrentTimeLabel()
        _lastSyncedLabel.value = nowLabel
        prefs?.edit()?.apply {
            putString(KEY_SETTINGS_JSON, obj.toString())
            putString(KEY_LAST_SYNC_LABEL, nowLabel)
            if (commitSynchronously) commit() else apply()
        }
    }

    fun observeHabits(userId: String = LOCAL_OFFLINE_USER_ID): Flow<HabitSyncSnapshot> {
        return combine(_localHabitsFlow, _localMoodsFlow, _lastSyncedLabel) { habits, moods, lastSync ->
            HabitSyncSnapshot(
                habits = habits,
                dailyMoods = moods,
                lastSyncedLabel = lastSync
            )
        }
    }

    fun observeUserSettings(userId: String = LOCAL_OFFLINE_USER_ID): Flow<UserSettings?> {
        return _localSettingsFlow
    }

    suspend fun syncNow(userId: String = LOCAL_OFFLINE_USER_ID): Result<Int> {
        return try {
            val currentLocalHabits = _localHabitsFlow.value
            persistLocalHabitsToDisk(currentLocalHabits, commitSynchronously = true)
            persistLocalMoodsToDisk(_localMoodsFlow.value, commitSynchronously = true)
            persistLocalSettingsToDisk(_localSettingsFlow.value, commitSynchronously = true)
            appContext?.let { ctx ->
                HabitNotificationHelper.syncAllGoalReminders(ctx, currentLocalHabits)
            }
            Result.success(currentLocalHabits.size)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            val syncedTime = formatCurrentTimeLabel()
            _lastSyncedLabel.value = syncedTime
            Result.success(_localHabitsFlow.value.size)
        }
    }

    suspend fun ensureUserInitializedAndSeeded(userId: String = LOCAL_OFFLINE_USER_ID): Result<Unit> {
        appContext?.let { ctx ->
            HabitNotificationHelper.syncAllGoalReminders(ctx, _localHabitsFlow.value)
        }
        return Result.success(Unit)
    }

    suspend fun createHabit(
        userId: String,
        title: String,
        subtitle: String,
        icon: String,
        color: String,
        sortOrder: Long,
        timerMinutes: Int = 25,
        reminderEnabled: Boolean = true,
        reminderHour: Int = 20,
        reminderMinute: Int = 0
    ): Result<Habit> {
        val safeTitle = title.trim().take(60).ifBlank { "New Habit" }
        val safeSub = subtitle.trim().take(80).ifBlank { "Daily consistency goal" }
        val safeIcon = icon.trim().take(40).ifBlank { "fa-code" }
        val safeColor = color.trim().take(16).ifBlank { "#6c5ce7" }
        val safeOrder = sortOrder.coerceIn(0L, 10000L)
        val safeTimerMins = timerMinutes.coerceIn(1, 240)
        val safeHour = reminderHour.coerceIn(0, 23)
        val safeMin = reminderMinute.coerceIn(0, 59)
        val newId = "habit_${System.currentTimeMillis()}_${(100..999).random()}"

        val newHabit = Habit(
            id = newId,
            userId = userId,
            title = safeTitle,
            subtitle = safeSub,
            icon = safeIcon,
            color = safeColor,
            completedDates = emptyList(),
            partialDates = emptyList(),
            skippedDates = emptyList(),
            sortOrder = safeOrder,
            timerMinutes = safeTimerMins,
            reminderEnabled = reminderEnabled,
            reminderHour = safeHour,
            reminderMinute = safeMin
        )

        persistLocalHabitsToDisk(_localHabitsFlow.value + newHabit)
        appContext?.let { ctx ->
            HabitNotificationHelper.scheduleGoalReminder(ctx, newHabit)
        }
        return Result.success(newHabit)
    }

    suspend fun updateHabitTimerAndReminder(
        habitId: String,
        timerMinutes: Int,
        reminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int
    ): Result<Habit?> {
        val safeTimerMins = timerMinutes.coerceIn(1, 240)
        val safeHour = reminderHour.coerceIn(0, 23)
        val safeMin = reminderMinute.coerceIn(0, 59)
        var updatedHabit: Habit? = null

        val updatedList = _localHabitsFlow.value.map { existing ->
            if (existing.id == habitId) {
                val mod = existing.copy(
                    timerMinutes = safeTimerMins,
                    reminderEnabled = reminderEnabled,
                    reminderHour = safeHour,
                    reminderMinute = safeMin
                )
                updatedHabit = mod
                mod
            } else {
                existing
            }
        }
        persistLocalHabitsToDisk(updatedList)
        updatedHabit?.let { h ->
            appContext?.let { ctx ->
                HabitNotificationHelper.scheduleGoalReminder(ctx, h)
            }
        }
        return Result.success(updatedHabit)
    }

    suspend fun setHabitDateState(
        userId: String,
        habit: Habit,
        dateKey: String,
        newState: HabitLogState
    ): Result<HabitLogState> {
        require(habit.id.isNotBlank()) { "Habit ID must not be blank" }
        require(dateKey.length == 10) { "Date key must be YYYY-MM-DD" }

        val updatedList = _localHabitsFlow.value.map { existing ->
            if (existing.id == habit.id) {
                val cleanedDone = existing.completedDates.filterNot { it == dateKey }
                val cleanedPartial = existing.partialDates.filterNot { it == dateKey }
                val cleanedSkipped = existing.skippedDates.filterNot { it == dateKey }

                when (newState) {
                    HabitLogState.DONE -> existing.copy(
                        completedDates = (cleanedDone + dateKey).distinct().sortedDescending().take(366),
                        partialDates = cleanedPartial,
                        skippedDates = cleanedSkipped
                    )
                    HabitLogState.PARTIAL -> existing.copy(
                        completedDates = cleanedDone,
                        partialDates = (cleanedPartial + dateKey).distinct().sortedDescending().take(366),
                        skippedDates = cleanedSkipped
                    )
                    HabitLogState.SKIP -> existing.copy(
                        completedDates = cleanedDone,
                        partialDates = cleanedPartial,
                        skippedDates = (cleanedSkipped + dateKey).distinct().sortedDescending().take(366)
                    )
                    HabitLogState.NONE -> existing.copy(
                        completedDates = cleanedDone,
                        partialDates = cleanedPartial,
                        skippedDates = cleanedSkipped
                    )
                }
            } else {
                existing
            }
        }
        persistLocalHabitsToDisk(updatedList)
        return Result.success(newState)
    }

    suspend fun toggleHabitDate(
        userId: String,
        habit: Habit,
        dateKey: String
    ): Result<Boolean> {
        val next = if (habit.isCompletedOn(dateKey)) HabitLogState.NONE else HabitLogState.DONE
        setHabitDateState(userId, habit, dateKey, next)
        return Result.success(next == HabitLogState.DONE)
    }

    suspend fun setDailyMood(dateKey: String, moodScore: Int?): Result<Unit> {
        require(dateKey.length == 10) { "Date key must be YYYY-MM-DD" }
        val updated = _localMoodsFlow.value.toMutableMap()
        if (moodScore == null || moodScore !in 1..5) {
            updated.remove(dateKey)
        } else {
            updated[dateKey] = moodScore
        }
        persistLocalMoodsToDisk(updated)
        return Result.success(Unit)
    }

    suspend fun setAllHabitsForDate(
        userId: String,
        habits: List<Habit>,
        dateKey: String,
        markCompleted: Boolean
    ): Result<Boolean> {
        require(dateKey.length == 10) { "Date key must be YYYY-MM-DD" }

        val updatedList = habits.map { h ->
            val cleanedPartial = h.partialDates.filterNot { it == dateKey }
            val cleanedSkipped = h.skippedDates.filterNot { it == dateKey }
            val updatedDates = if (markCompleted) {
                (h.completedDates + dateKey).distinct().sortedDescending().take(366)
            } else {
                h.completedDates.filterNot { it == dateKey }
            }
            h.copy(
                completedDates = updatedDates,
                partialDates = cleanedPartial,
                skippedDates = cleanedSkipped
            )
        }
        persistLocalHabitsToDisk(updatedList)
        return Result.success(markCompleted)
    }

    suspend fun deleteHabit(userId: String, habitId: String): Result<Unit> {
        require(habitId.isNotBlank()) { "Habit ID must not be blank" }
        persistLocalHabitsToDisk(_localHabitsFlow.value.filterNot { it.id == habitId })
        appContext?.let { ctx ->
            HabitNotificationHelper.cancelGoalReminder(ctx, habitId)
            HabitNotificationHelper.cancelGoalTimerNotification(ctx, habitId)
        }
        return Result.success(Unit)
    }

    suspend fun clearAllHabits(userId: String, habits: List<Habit>): Result<Unit> {
        habits.forEach { h ->
            appContext?.let { ctx ->
                HabitNotificationHelper.cancelGoalReminder(ctx, h.id)
                HabitNotificationHelper.cancelGoalTimerNotification(ctx, h.id)
            }
        }
        persistLocalHabitsToDisk(emptyList())
        persistLocalMoodsToDisk(emptyMap())
        return Result.success(Unit)
    }

    suspend fun updateUserSettings(userId: String, updates: Map<String, Any>): Result<Unit> {
        val current = _localSettingsFlow.value
        val updatedSettings = current.copy(
            theme = (updates["theme"] as? String)?.let { normalizeMinimalThemeKey(it) } ?: current.theme,
            soundEnabled = (updates["soundEnabled"] as? Boolean) ?: current.soundEnabled,
            notificationsEnabled = (updates["notificationsEnabled"] as? Boolean) ?: current.notificationsEnabled,
            reminderHour = (updates["reminderHour"] as? Long) ?: current.reminderHour,
            reminderMinute = (updates["reminderMinute"] as? Long) ?: current.reminderMinute,
            userRating = (updates["userRating"] as? Long) ?: current.userRating
        )
        persistLocalSettingsToDisk(updatedSettings)
        return Result.success(Unit)
    }

    fun exportToJsonString(settings: UserSettings, habits: List<Habit>): String {
        val root = JSONObject()
        root.put("app", "EvoHabit")
        root.put("developer", "Growtotype")
        root.put("version", "1.1.0")
        root.put("exportedAt", DateUtils.getTodayKey())
        root.put("theme", normalizeMinimalThemeKey(settings.theme))
        root.put("soundEnabled", settings.soundEnabled)

        val moodsObj = JSONObject()
        _localMoodsFlow.value.forEach { (dateKey, score) ->
            moodsObj.put(dateKey, score)
        }
        root.put("dailyMoods", moodsObj)

        val habitsArray = JSONArray()
        habits.forEach { h ->
            val obj = JSONObject()
            obj.put("id", h.id)
            obj.put("title", h.title)
            obj.put("subtitle", h.subtitle)
            obj.put("icon", h.icon)
            obj.put("color", h.color)
            obj.put("timerMinutes", h.timerMinutes)
            obj.put("reminderEnabled", h.reminderEnabled)
            obj.put("reminderHour", h.reminderHour)
            obj.put("reminderMinute", h.reminderMinute)

            val logsObj = JSONObject()
            h.completedDates.forEach { dateKey -> logsObj.put(dateKey, true) }
            obj.put("logs", logsObj)

            val partialArr = JSONArray()
            h.partialDates.forEach { partialArr.put(it) }
            obj.put("partialDates", partialArr)

            val skipArr = JSONArray()
            h.skippedDates.forEach { skipArr.put(it) }
            obj.put("skippedDates", skipArr)

            habitsArray.put(obj)
        }
        root.put("habits", habitsArray)
        return root.toString(2)
    }

    suspend fun importFromJsonString(
        userId: String,
        existingHabits: List<Habit>,
        jsonString: String
    ): Result<Int> {
        return try {
            val parsed = JSONObject(jsonString)
            val habitsArray = parsed.optJSONArray("habits")
                ?: return Result.failure(IllegalArgumentException("Invalid backup JSON: missing habits array"))

            val newLocalHabits = mutableListOf<Habit>()
            for (i in 0 until habitsArray.length()) {
                val item = habitsArray.optJSONObject(i) ?: continue
                val title = item.optString("title", "").trim().take(60).ifBlank { continue }
                val subtitle = item.optString("subtitle", "Daily consistency goal").trim().take(80).ifBlank { "Daily consistency goal" }
                val icon = item.optString("icon", "fa-code").trim().take(40).ifBlank { "fa-code" }
                val color = item.optString("color", "#6c5ce7").trim().take(16).ifBlank { "#6c5ce7" }
                val timerMinutes = item.optInt("timerMinutes", 25).coerceIn(1, 240)
                val reminderEnabled = item.optBoolean("reminderEnabled", true)
                val reminderHour = item.optInt("reminderHour", 20).coerceIn(0, 23)
                val reminderMinute = item.optInt("reminderMinute", 0).coerceIn(0, 59)

                val dates = mutableListOf<String>()
                val logsObj = item.optJSONObject("logs")
                if (logsObj != null) {
                    val keys = logsObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        if (k.length == 10 && logsObj.optBoolean(k, false)) {
                            dates.add(k)
                        }
                    }
                }
                val datesArr = item.optJSONArray("completedDates")
                if (datesArr != null) {
                    for (j in 0 until datesArr.length()) {
                        val k = datesArr.optString(j, "")
                        if (k.length == 10) dates.add(k)
                    }
                }
                val partials = parseDateArray(item.optJSONArray("partialDates"))
                val skips = parseDateArray(item.optJSONArray("skippedDates"))

                val docId = "habit_${System.currentTimeMillis()}_$i"
                newLocalHabits.add(
                    Habit(
                        id = docId,
                        userId = userId,
                        title = title,
                        subtitle = subtitle,
                        icon = icon,
                        color = color,
                        completedDates = dates.distinct().sortedDescending().take(366),
                        partialDates = partials,
                        skippedDates = skips,
                        sortOrder = i.toLong().coerceIn(0L, 10000L),
                        timerMinutes = timerMinutes,
                        reminderEnabled = reminderEnabled,
                        reminderHour = reminderHour,
                        reminderMinute = reminderMinute
                    )
                )
            }

            persistLocalHabitsToDisk(newLocalHabits, commitSynchronously = true)
            appContext?.let { ctx ->
                HabitNotificationHelper.syncAllGoalReminders(ctx, newLocalHabits)
            }

            val importedMoodsObj = parsed.optJSONObject("dailyMoods")
            if (importedMoodsObj != null) {
                val restoredMoods = mutableMapOf<String, Int>()
                val keys = importedMoodsObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = importedMoodsObj.optInt(k, 0)
                    if (k.length == 10 && v in 1..5) {
                        restoredMoods[k] = v
                    }
                }
                persistLocalMoodsToDisk(restoredMoods, commitSynchronously = true)
            }

            val rawTheme = parsed.optString("theme", "").trim()
            if (rawTheme.isNotEmpty() && rawTheme.length <= 30) {
                val safeTheme = normalizeMinimalThemeKey(rawTheme)
                val cur = _localSettingsFlow.value
                persistLocalSettingsToDisk(
                    cur.copy(theme = safeTheme),
                    commitSynchronously = true
                )
            }

            Result.success(newLocalHabits.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private companion object {
        const val PREFS_NAME = "evo_habit_offline_store"
        const val KEY_HABITS_JSON = "offline_habits_json"
        const val KEY_MOODS_JSON = "offline_daily_moods_json"
        const val KEY_SETTINGS_JSON = "offline_settings_json"
        const val KEY_INITIAL_SEEDED = "offline_initial_seeded"
        const val KEY_LAST_SYNC_LABEL = "offline_last_sync_label"
    }
}
