package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.HabitRepository
import com.example.data.HabitSyncSnapshot
import com.example.model.AVAILABLE_COLORS
import com.example.model.AVAILABLE_ICONS
import com.example.model.AnalyticsViewMode
import com.example.model.DailyMood
import com.example.model.DateUtils
import com.example.model.GoalTimerState
import com.example.model.Habit
import com.example.model.HabitFilter
import com.example.model.HabitLogState
import com.example.model.StreakCalculator
import com.example.model.THEME_MODE_ORDER
import com.example.model.UserSettings
import com.example.ui.components.ToastData
import com.example.ui.sound.SoundType
import com.example.ui.sound.TactileSoundPlayer
import com.example.ui.theme.getEvoPalette
import com.example.ui.theme.parseHexColor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class CompletedTimerEvent(
    val id: Long,
    val habitId: String,
    val habitTitle: String,
    val timerMinutes: Int
)

data class HabitDashboardUiState(
    val selectedDateKey: String = DateUtils.getTodayKey(),
    val filter: HabitFilter = HabitFilter.ALL,
    val analyticsViewMode: AnalyticsViewMode = AnalyticsViewMode.WEEKLY_BARS,
    val manageMode: Boolean = false,
    val isSyncingNow: Boolean = false,
    val showOfflineSyncModal: Boolean = false,
    val showCreateHabitModal: Boolean = false,
    val showSettingsModal: Boolean = false,
    val settingsInitialTab: Int = 0,
    val showImportJsonModal: Boolean = false,
    val confirmClearAllOpen: Boolean = false,
    val habitPendingDelete: Habit? = null,
    val habitIdForTimerModal: String? = null,
    val activeTimers: Map<String, GoalTimerState> = emptyMap(),
    val lastCompletedTimerEvent: CompletedTimerEvent? = null,
    val newHabitIcon: String = AVAILABLE_ICONS.first(),
    val newHabitColor: String = AVAILABLE_COLORS.first().hex,
    val lastToggledHabitId: String? = null,
    val lastToggledState: HabitLogState = HabitLogState.NONE,
    val lastToggledCompleted: Boolean = false,
    val celebrateRingTrigger: Long = 0L,
    val staggerKey: String = "initial",
    val activeToast: ToastData? = null
)

class HabitViewModel(
    private val repository: HabitRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(HabitDashboardUiState())
    val uiState: StateFlow<HabitDashboardUiState> = _uiState.asStateFlow()

    private var toastJob: Job? = null
    private var timerTickerJob: Job? = null

    val habitsState: StateFlow<UiState<HabitSyncSnapshot>> = repository.observeHabits(currentUserId)
        .map<HabitSyncSnapshot, UiState<HabitSyncSnapshot>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing habits", error)
            emit(UiState.Error(error.message ?: "Failed to observe habits"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val settingsState: StateFlow<UiState<UserSettings>> = repository.observeUserSettings(currentUserId)
        .map<UserSettings?, UiState<UserSettings>> { settings ->
            UiState.Success(settings ?: UserSettings(userId = currentUserId))
        }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing user settings", error)
            emit(UiState.Error(error.message ?: "Failed to observe settings"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            repository.ensureUserInitializedAndSeeded(currentUserId)
        }
    }

    private fun currentSettings(): UserSettings {
        return (settingsState.value as? UiState.Success)?.data ?: UserSettings(userId = currentUserId)
    }

    private fun currentHabits(): List<Habit> {
        return (habitsState.value as? UiState.Success)?.data?.habits ?: emptyList()
    }

    private fun playSound(type: SoundType) {
        TactileSoundPlayer.play(type, currentSettings().soundEnabled)
    }

    fun showToast(message: String, iconName: String = "fa-circle-check", colorHex: String? = null) {
        val s = currentSettings()
        val palette = getEvoPalette(s.theme)
        val col = if (colorHex != null) parseHexColor(colorHex, palette.accentSecondary) else palette.accentSecondary
        toastJob?.cancel()
        toastJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    activeToast = ToastData(
                        id = System.nanoTime(),
                        message = message,
                        iconName = iconName,
                        color = col
                    )
                )
            }
            delay(1850L)
            _uiState.update { it.copy(activeToast = null) }
        }
    }

    private fun ensureTimerTickerRunning() {
        if (timerTickerJob?.isActive == true) return
        timerTickerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val currentMap = _uiState.value.activeTimers
                if (currentMap.values.none { it.isRunning }) {
                    break
                }
                val finishedHabits = mutableListOf<GoalTimerState>()
                val nextMap = currentMap.mapValues { (_, timer) ->
                    if (!timer.isRunning) {
                        timer
                    } else if (timer.remainingSeconds <= 1) {
                        finishedHabits.add(timer)
                        timer.copy(
                            remainingSeconds = timer.totalSeconds,
                            isRunning = false
                        )
                    } else {
                        timer.copy(remainingSeconds = timer.remainingSeconds - 1)
                    }
                }
                _uiState.update { it.copy(activeTimers = nextMap) }

                finishedHabits.forEach { finished ->
                    onGoalCountdownFinished(finished)
                }
            }
        }
    }

    private fun onGoalCountdownFinished(finished: GoalTimerState) {
        playSound(SoundType.TOGGLE_ON)
        val habit = currentHabits().find { it.id == finished.habitId }
        val mins = habit?.timerMinutes ?: (finished.totalSeconds / 60).coerceAtLeast(1)
        val title = habit?.title ?: finished.habitTitle

        _uiState.update {
            it.copy(
                celebrateRingTrigger = System.nanoTime(),
                lastCompletedTimerEvent = CompletedTimerEvent(
                    id = System.nanoTime(),
                    habitId = finished.habitId,
                    habitTitle = title,
                    timerMinutes = mins
                )
            )
        }

        showToast(
            message = "Timer finished for \"$title\"! Goal completed!",
            iconName = "fa-trophy",
            colorHex = habit?.color ?: "#00b894"
        )

        if (habit != null) {
            val todayKey = DateUtils.getTodayKey()
            if (!habit.isCompletedOn(todayKey)) {
                viewModelScope.launch {
                    repository.toggleHabitDate(currentUserId, habit, todayKey)
                }
            }
        }
    }

    fun toggleGoalTimer(
        habit: Habit,
        onStartedOrPaused: (isRunningNow: Boolean, formattedRemaining: String) -> Unit = { _, _ -> }
    ) {
        val existing = _uiState.value.activeTimers[habit.id]
        val totalSecs = (habit.timerMinutes.coerceAtLeast(1)) * 60
        val nextState = if (existing == null) {
            GoalTimerState(
                habitId = habit.id,
                habitTitle = habit.title,
                totalSeconds = totalSecs,
                remainingSeconds = totalSecs,
                isRunning = true
            )
        } else {
            val rem = if (existing.remainingSeconds <= 0) totalSecs else existing.remainingSeconds
            existing.copy(
                habitTitle = habit.title,
                totalSeconds = totalSecs,
                remainingSeconds = rem,
                isRunning = !existing.isRunning
            )
        }

        playSound(if (nextState.isRunning) SoundType.TOGGLE_ON else SoundType.TAP)
        _uiState.update { state ->
            state.copy(activeTimers = state.activeTimers + (habit.id to nextState))
        }

        if (nextState.isRunning) {
            ensureTimerTickerRunning()
            showToast(
                message = "Timer started for \"${habit.title}\" (${nextState.formattedRemaining()})",
                iconName = "fa-bell",
                colorHex = habit.color
            )
        } else {
            showToast(
                message = "Timer paused (${nextState.formattedRemaining()} left)",
                iconName = "fa-sliders",
                colorHex = habit.color
            )
        }
        onStartedOrPaused(nextState.isRunning, nextState.formattedRemaining())
    }

    fun resetGoalTimer(habit: Habit, onReset: () -> Unit = {}) {
        playSound(SoundType.TAP)
        val totalSecs = (habit.timerMinutes.coerceAtLeast(1)) * 60
        val resetState = GoalTimerState(
            habitId = habit.id,
            habitTitle = habit.title,
            totalSeconds = totalSecs,
            remainingSeconds = totalSecs,
            isRunning = false
        )
        _uiState.update { state ->
            state.copy(activeTimers = state.activeTimers + (habit.id to resetState))
        }
        showToast("Timer reset to ${habit.timerMinutes}m", "fa-sliders", habit.color)
        onReset()
    }

    fun openGoalTimerModal(habit: Habit) {
        playSound(SoundType.TAP)
        _uiState.update { it.copy(habitIdForTimerModal = habit.id) }
    }

    fun closeGoalTimerModal() {
        playSound(SoundType.TAP)
        _uiState.update { it.copy(habitIdForTimerModal = null) }
    }

    fun updateGoalTimerAndReminder(
        habit: Habit,
        timerMinutes: Int,
        reminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int
    ) {
        playSound(SoundType.TOGGLE_ON)
        val safeMins = timerMinutes.coerceIn(1, 240)
        val totalSecs = safeMins * 60
        _uiState.update { state ->
            val currentTimer = state.activeTimers[habit.id]
            val updatedTimers = if (currentTimer != null && !currentTimer.isRunning) {
                state.activeTimers + (habit.id to currentTimer.copy(
                    totalSeconds = totalSecs,
                    remainingSeconds = totalSecs
                ))
            } else {
                state.activeTimers
            }
            state.copy(activeTimers = updatedTimers)
        }

        viewModelScope.launch {
            val res = repository.updateHabitTimerAndReminder(
                habitId = habit.id,
                timerMinutes = safeMins,
                reminderEnabled = reminderEnabled,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute
            )
            val updated = res.getOrNull()
            if (updated != null) {
                val timeStr = updated.formattedReminderTime()
                showToast(
                    message = if (reminderEnabled) {
                        "${updated.title}: ${safeMins}m timer & daily alert at $timeStr"
                    } else {
                        "${updated.title}: ${safeMins}m timer saved (Daily alert OFF)"
                    },
                    iconName = "fa-bell",
                    colorHex = habit.color
                )
            }
        }
    }

    fun selectDateKey(dateKey: String) {
        playSound(SoundType.TAP)
        _uiState.update {
            it.copy(
                selectedDateKey = dateKey,
                lastToggledHabitId = null,
                staggerKey = "day_$dateKey"
            )
        }
    }

    fun selectToday() {
        val today = DateUtils.getTodayKey()
        selectDateKey(today)
    }

    fun setFilter(filter: HabitFilter) {
        playSound(SoundType.TAP)
        _uiState.update {
            it.copy(
                filter = filter,
                lastToggledHabitId = null,
                staggerKey = "filter_${filter.key}"
            )
        }
    }

    fun toggleManageMode() {
        playSound(SoundType.TAP)
        val next = !_uiState.value.manageMode
        _uiState.update { it.copy(manageMode = next) }
        if (next) {
            showToast("Manage mode: Tap trash icon to remove a habit", "fa-sliders", "#ff7675")
        }
    }

    fun setAnalyticsViewMode(mode: AnalyticsViewMode) {
        playSound(SoundType.TAP)
        _uiState.update { it.copy(analyticsViewMode = mode) }
    }

    fun setDailyMood(moodScore: Int) {
        val dateKey = _uiState.value.selectedDateKey
        val currentMoods = (habitsState.value as? UiState.Success)?.data?.dailyMoods ?: emptyMap()
        val existingScore = currentMoods[dateKey]
        val nextScore = if (existingScore == moodScore) null else moodScore

        playSound(if (nextScore != null) SoundType.TOGGLE_ON else SoundType.TAP)
        val moodObj = DailyMood.fromScore(nextScore)
        if (moodObj != null) {
            showToast(
                message = "Mood logged: ${moodObj.label} ${moodObj.emoji}",
                iconName = "fa-sparkles",
                colorHex = moodObj.colorHex
            )
        } else {
            showToast("Cleared mood for selected day", "fa-minus", "#6c5ce7")
        }

        viewModelScope.launch {
            repository.setDailyMood(dateKey, nextScore)
        }
    }

    fun cycleHabitState(
        habit: Habit,
        isLongPress: Boolean = false,
        onStateChanged: (newState: HabitLogState, newStreak: Int, allDoneNow: Boolean) -> Unit
    ) {
        val dateKey = _uiState.value.selectedDateKey
        val currentState = habit.statusOn(dateKey)
        val nextState = if (isLongPress) currentState.nextLongPressState() else currentState.nextTapState()

        playSound(
            when (nextState) {
                HabitLogState.DONE, HabitLogState.PARTIAL -> SoundType.TOGGLE_ON
                HabitLogState.SKIP -> SoundType.TAP
                HabitLogState.NONE -> SoundType.TOGGLE_OFF
            }
        )

        _uiState.update {
            it.copy(
                lastToggledHabitId = habit.id,
                lastToggledState = nextState,
                lastToggledCompleted = nextState == HabitLogState.DONE || nextState == HabitLogState.PARTIAL
            )
        }

        val cleanedDone = habit.completedDates.filterNot { it == dateKey }
        val cleanedPartial = habit.partialDates.filterNot { it == dateKey }
        val cleanedSkip = habit.skippedDates.filterNot { it == dateKey }
        val previewHabit = when (nextState) {
            HabitLogState.DONE -> habit.copy(
                completedDates = (cleanedDone + dateKey).distinct(),
                partialDates = cleanedPartial,
                skippedDates = cleanedSkip
            )
            HabitLogState.PARTIAL -> habit.copy(
                completedDates = cleanedDone,
                partialDates = (cleanedPartial + dateKey).distinct(),
                skippedDates = cleanedSkip
            )
            HabitLogState.SKIP -> habit.copy(
                completedDates = cleanedDone,
                partialDates = cleanedPartial,
                skippedDates = (cleanedSkip + dateKey).distinct()
            )
            HabitLogState.NONE -> habit.copy(
                completedDates = cleanedDone,
                partialDates = cleanedPartial,
                skippedDates = cleanedSkip
            )
        }

        val newStreak = StreakCalculator.calculateHabitStreak(previewHabit)
        val allHabits = currentHabits()
        val allDoneNow = nextState == HabitLogState.DONE && allHabits.isNotEmpty() && allHabits.all { h ->
            val st = if (h.id == habit.id) nextState else h.statusOn(dateKey)
            st == HabitLogState.DONE || st == HabitLogState.SKIP
        }
        if (allDoneNow) {
            _uiState.update { it.copy(celebrateRingTrigger = System.nanoTime()) }
        }

        when (nextState) {
            HabitLogState.DONE -> showToast("Completed \"${habit.title}\"", "fa-circle-check", habit.color)
            HabitLogState.PARTIAL -> showToast("Partial progress on \"${habit.title}\" (50%)", "fa-sparkles", "#F59E0B")
            HabitLogState.SKIP -> showToast("Rest / Skipped \"${habit.title}\" (streak safe)", "fa-moon", "#636E72")
            HabitLogState.NONE -> showToast("Reset \"${habit.title}\" to Todo", "fa-minus", "#636E72")
        }

        onStateChanged(nextState, newStreak, allDoneNow)

        viewModelScope.launch {
            val res = repository.setHabitDateState(currentUserId, habit, dateKey, nextState)
            if (res.isFailure) {
                showToast("Could not update habit", "fa-triangle-exclamation", "#ff7675")
            }
        }
    }

    fun checkOrUncheckAllForSelectedDay(onAllMarkedComplete: () -> Unit) {
        val habits = currentHabits()
        if (habits.isEmpty()) {
            openCreateHabitModal()
            return
        }
        val dateKey = _uiState.value.selectedDateKey
        val allDone = habits.all { it.isCompletedOn(dateKey) }
        val markComplete = !allDone

        playSound(if (markComplete) SoundType.TOGGLE_ON else SoundType.TOGGLE_OFF)
        if (markComplete) {
            _uiState.update { it.copy(celebrateRingTrigger = System.nanoTime()) }
            onAllMarkedComplete()
        }

        showToast(
            message = if (allDone) "Cleared logs for selected day" else "All daily goals marked complete!",
            iconName = if (allDone) "fa-minus" else "fa-trophy",
            colorHex = "#00b894"
        )

        viewModelScope.launch {
            repository.setAllHabitsForDate(currentUserId, habits, dateKey, markComplete)
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            repository.updateUserSettings(currentUserId, mapOf("theme" to "minimalism"))
        }
    }

    fun toggleSoundEnabled() {
        val next = !currentSettings().soundEnabled
        if (next) TactileSoundPlayer.play(SoundType.TOGGLE_ON, true)
        showToast(
            message = if (next) "Tactile sound enabled" else "Sound muted",
            iconName = if (next) "fa-volume-high" else "fa-volume-xmark",
            colorHex = "#6c5ce7"
        )
        viewModelScope.launch {
            repository.updateUserSettings(currentUserId, mapOf("soundEnabled" to next))
        }
    }

    fun setNotificationsEnabled(enabled: Boolean, onScheduleUpdated: (Boolean, Int, Int) -> Unit) {
        playSound(SoundType.TAP)
        val settings = currentSettings()
        onScheduleUpdated(enabled, settings.reminderHour.toInt(), settings.reminderMinute.toInt())
        showToast(
            message = if (enabled) "Daily push reminders enabled" else "Daily reminders paused",
            iconName = "fa-bell",
            colorHex = "#00b894"
        )
        viewModelScope.launch {
            repository.updateUserSettings(currentUserId, mapOf("notificationsEnabled" to enabled))
        }
    }

    fun setReminderHour(hour: Int, onScheduleUpdated: (Boolean, Int, Int) -> Unit) {
        setReminderTime(hour, 0, onScheduleUpdated)
    }

    fun setReminderTime(hour: Int, minute: Int, onScheduleUpdated: (Boolean, Int, Int) -> Unit) {
        playSound(SoundType.TAP)
        val safeHr = hour.coerceIn(0, 23)
        val safeMin = minute.coerceIn(0, 59)
        onScheduleUpdated(true, safeHr, safeMin)
        val amPm = if (safeHr >= 12) "PM" else "AM"
        val h12 = when {
            safeHr == 0 -> 12
            safeHr > 12 -> safeHr - 12
            else -> safeHr
        }
        val minStr = safeMin.toString().padStart(2, '0')
        showToast("Reminder time set to $h12:$minStr $amPm", "fa-bell", "#6c5ce7")
        viewModelScope.launch {
            repository.updateUserSettings(
                currentUserId,
                mapOf(
                    "notificationsEnabled" to true,
                    "reminderHour" to safeHr.toLong(),
                    "reminderMinute" to safeMin.toLong()
                )
            )
        }
    }

    fun setAppRating(stars: Int) {
        val safeStars = stars.coerceIn(1, 5)
        playSound(SoundType.TOGGLE_ON)
        viewModelScope.launch {
            repository.updateUserSettings(currentUserId, mapOf("userRating" to safeStars.toLong()))
        }
    }

    fun submitPlayStoreReview() {
        playSound(SoundType.TOGGLE_ON)
        val stars = currentSettings().userRating
        showToast("Thank you for your $stars-star rating!", "fa-star", "#fdcb6e")
    }

    fun openCreateHabitModal() {
        playSound(SoundType.TAP)
        _uiState.update { it.copy(showCreateHabitModal = true) }
    }

    fun closeCreateHabitModal() {
        playSound(SoundType.TAP)
        _uiState.update { it.copy(showCreateHabitModal = false) }
    }

    fun selectNewHabitIcon(icon: String) {
        playSound(SoundType.TAP)
        _uiState.update { it.copy(newHabitIcon = icon) }
    }

    fun selectNewHabitColor(colorHex: String) {
        playSound(SoundType.TAP)
        _uiState.update { it.copy(newHabitColor = colorHex) }
    }

    fun createNewHabit(
        title: String,
        subtitle: String,
        timerMinutes: Int = 25,
        reminderEnabled: Boolean = true,
        reminderHour: Int = 20,
        reminderMinute: Int = 0
    ) {
        val state = _uiState.value
        val nextSortOrder = currentHabits().size.toLong()
        playSound(SoundType.TOGGLE_ON)
        _uiState.update { it.copy(showCreateHabitModal = false) }
        showToast("Added \"$title\" (${timerMinutes}m timer)", "fa-sparkles", state.newHabitColor)

        viewModelScope.launch {
            repository.createHabit(
                userId = currentUserId,
                title = title,
                subtitle = subtitle.ifBlank { "Daily consistency goal" },
                icon = state.newHabitIcon,
                color = state.newHabitColor,
                sortOrder = nextSortOrder,
                timerMinutes = timerMinutes,
                reminderEnabled = reminderEnabled,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute
            )
        }
    }

    fun openSettingsModal(initialTab: Int = 0) {
        playSound(SoundType.TAP)
        _uiState.update {
            it.copy(
                showSettingsModal = true,
                settingsInitialTab = initialTab.coerceIn(0, 3)
            )
        }
    }

    fun closeSettingsModal() {
        playSound(SoundType.TAP)
        _uiState.update { it.copy(showSettingsModal = false) }
    }

    fun promptDeleteHabit(habit: Habit) {
        playSound(SoundType.TAP)
        _uiState.update { it.copy(habitPendingDelete = habit) }
    }

    fun confirmDeletePendingHabit() {
        val habit = _uiState.value.habitPendingDelete ?: return
        playSound(SoundType.TOGGLE_OFF)
        _uiState.update { state ->
            state.copy(
                habitPendingDelete = null,
                activeTimers = state.activeTimers - habit.id
            )
        }
        showToast("Habit deleted", "fa-trash-can", "#ff7675")
        viewModelScope.launch {
            repository.deleteHabit(currentUserId, habit.id)
        }
    }

    fun dismissDeleteHabitPrompt() {
        playSound(SoundType.TAP)
        _uiState.update { it.copy(habitPendingDelete = null) }
    }

    fun promptClearAllData() {
        playSound(SoundType.TAP)
        _uiState.update { it.copy(confirmClearAllOpen = true) }
    }

    fun confirmClearAllData() {
        val habits = currentHabits()
        playSound(SoundType.TOGGLE_OFF)
        _uiState.update {
            it.copy(
                confirmClearAllOpen = false,
                activeTimers = emptyMap()
            )
        }
        showToast("All app data cleared", "fa-trash-can", "#ff7675")
        viewModelScope.launch {
            repository.clearAllHabits(currentUserId, habits)
        }
    }

    fun dismissClearAllPrompt() {
        playSound(SoundType.TAP)
        _uiState.update { it.copy(confirmClearAllOpen = false) }
    }

    fun openImportJsonModal() {
        playSound(SoundType.TAP)
        _uiState.update { it.copy(showImportJsonModal = true) }
    }

    fun closeImportJsonModal() {
        playSound(SoundType.TAP)
        _uiState.update { it.copy(showImportJsonModal = false) }
    }

    fun exportBackupJson(): String {
        playSound(SoundType.TAP)
        showToast("Backup JSON prepared!", "fa-circle-check", "#6c5ce7")
        return repository.exportToJsonString(currentSettings(), currentHabits())
    }

    fun openOfflineSyncModal() {
        playSound(SoundType.TAP)
        _uiState.update { it.copy(showOfflineSyncModal = true) }
        syncNow()
    }

    fun closeOfflineSyncModal() {
        playSound(SoundType.TAP)
        _uiState.update { it.copy(showOfflineSyncModal = false) }
    }

    fun syncNow() {
        if (_uiState.value.isSyncingNow) return
        playSound(SoundType.TOGGLE_ON)
        _uiState.update {
            it.copy(isSyncingNow = true)
        }
        viewModelScope.launch {
            delay(480L)
            val res = repository.syncNow(currentUserId)
            _uiState.update { it.copy(isSyncingNow = false) }
            if (res.isSuccess) {
                val count = res.getOrDefault(currentHabits().size)
                showToast(
                    message = "Offline sync complete ($count habits saved on device)!",
                    iconName = "fa-circle-check",
                    colorHex = "#00b894"
                )
            } else {
                showToast(
                    message = "Saved to local offline cache!",
                    iconName = "fa-cloud",
                    colorHex = "#00b894"
                )
            }
        }
    }

    fun importBackupJson(jsonString: String) {
        playSound(SoundType.TAP)
        _uiState.update { it.copy(showImportJsonModal = false) }
        viewModelScope.launch {
            val res = repository.importFromJsonString(currentUserId, currentHabits(), jsonString)
            if (res.isSuccess) {
                showToast("Backup imported (${res.getOrDefault(0)} habits)!", "fa-circle-check", "#00b894")
            } else {
                showToast("Invalid backup JSON format", "fa-triangle-exclamation", "#ff7675")
            }
        }
    }

    private companion object {
        const val TAG = "HabitViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
