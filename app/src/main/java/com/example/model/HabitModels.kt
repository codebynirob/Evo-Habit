package com.example.model

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class HabitLogState(val key: String, val label: String, val credit: Float) {
    NONE("none", "Todo", 0f),
    DONE("done", "Done", 1f),
    PARTIAL("partial", "Partial", 0.5f),
    SKIP("skip", "Skip", 0f);

    fun nextTapState(): HabitLogState = when (this) {
        NONE -> DONE
        DONE -> PARTIAL
        PARTIAL -> SKIP
        SKIP -> NONE
    }

    fun nextLongPressState(): HabitLogState = when (this) {
        NONE -> PARTIAL
        DONE -> SKIP
        PARTIAL -> SKIP
        SKIP -> NONE
    }
}

enum class DailyMood(
    val score: Int,
    val emoji: String,
    val label: String,
    val colorHex: String
) {
    DRAINED(1, "😫", "Drained", "#FF7675"),
    LOW(2, "😕", "Low", "#E17055"),
    NEUTRAL(3, "😐", "Okay", "#FDCB6E"),
    GOOD(4, "😊", "Good", "#00B894"),
    ENERGIZED(5, "🤩", "Energized", "#6C5CE7");

    companion object {
        fun fromScore(score: Int?): DailyMood? = entries.find { it.score == score }
    }
}

enum class AnalyticsViewMode(val key: String, val label: String) {
    WEEKLY_BARS("bars", "Bars"),
    HABIT_WHEEL("wheel", "Wheel"),
    YEAR_PIXELS("pixels", "Pixels")
}

@Immutable
data class HabitMoodInsight(
    val habit: Habit,
    val avgMoodWithHabit: Float,
    val avgMoodWithoutHabit: Float,
    val moodLift: Float,
    val completedMoodDays: Int,
    val hasComparisonBaseline: Boolean
)

@Immutable
data class MoodCorrelationReport(
    val loggedDays: Int,
    val averageMood: Float,
    val insights: List<HabitMoodInsight>
) {
    val topBooster: HabitMoodInsight?
        get() = insights.firstOrNull { it.completedMoodDays > 0 }
}

@Immutable
@Keep
data class UserSettings(
    val id: String = "",
    val userId: String = "",
    val theme: String = "minimalism",
    val soundEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val reminderHour: Long = 20L,
    val reminderMinute: Long = 0L,
    val userRating: Long = 5L,
    val seededInitialHabits: Boolean = false
)

@Immutable
@Keep
data class Habit(
    val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val icon: String = "fa-code",
    val color: String = "#6c5ce7",
    val completedDates: List<String> = emptyList(),
    val partialDates: List<String> = emptyList(),
    val skippedDates: List<String> = emptyList(),
    val sortOrder: Long = 0L,
    val timerMinutes: Int = 25,
    val reminderEnabled: Boolean = true,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0
) {
    fun statusOn(dateKey: String): HabitLogState = when {
        completedDates.contains(dateKey) -> HabitLogState.DONE
        partialDates.contains(dateKey) -> HabitLogState.PARTIAL
        skippedDates.contains(dateKey) -> HabitLogState.SKIP
        else -> HabitLogState.NONE
    }

    fun isCompletedOn(dateKey: String): Boolean = completedDates.contains(dateKey)
    fun isPartialOn(dateKey: String): Boolean = partialDates.contains(dateKey)
    fun isSkippedOn(dateKey: String): Boolean = skippedDates.contains(dateKey)

    fun completionScoreOn(dateKey: String): Float = statusOn(dateKey).credit

    fun formattedReminderTime(): String {
        val h24 = reminderHour.coerceIn(0, 23)
        val m = reminderMinute.coerceIn(0, 59)
        val amPm = if (h24 < 12) "AM" else "PM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
    }
}

@Immutable
data class GoalTimerState(
    val habitId: String,
    val habitTitle: String,
    val totalSeconds: Int,
    val remainingSeconds: Int,
    val isRunning: Boolean
) {
    fun formattedRemaining(): String {
        val mins = (remainingSeconds / 60).coerceAtLeast(0)
        val secs = (remainingSeconds % 60).coerceAtLeast(0)
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    val progressFraction: Float
        get() = if (totalSeconds > 0) {
            ((totalSeconds - remainingSeconds).toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

enum class HabitFilter(val key: String, val label: String) {
    ALL("all", "All"),
    PENDING("pending", "Todo"),
    DONE("done", "Done")
}

@Immutable
data class HabitColorOption(val name: String, val hex: String)

val GOAL_TIMER_PRESETS_MINUTES = listOf(1, 5, 15, 25, 45, 60)

val AVAILABLE_ICONS = listOf(
    "fa-code",
    "fa-graduation-cap",
    "fa-chess-knight",
    "fa-glass-water",
    "fa-book-open",
    "fa-dumbbell",
    "fa-spa",
    "fa-person-running",
    "fa-apple-whole",
    "fa-moon",
    "fa-pen-nib",
    "fa-language"
)

val AVAILABLE_COLORS = listOf(
    HabitColorOption("Indigo", "#6c5ce7"),
    HabitColorOption("Mint", "#00b894"),
    HabitColorOption("Coral", "#ff7675"),
    HabitColorOption("Ocean", "#0984e3"),
    HabitColorOption("Amber", "#e17055"),
    HabitColorOption("Pink", "#fd79a8")
)

val THEME_MODE_ORDER = listOf(
    "minimalism"
)

object DateUtils {
    private val headerFormat = ThreadLocal.withInitial {
        SimpleDateFormat("EEE, MMM d", Locale.US)
    }
    private val rangeFormat = ThreadLocal.withInitial {
        SimpleDateFormat("MMM d", Locale.US)
    }
    private val shortMonthFormat = ThreadLocal.withInitial {
        SimpleDateFormat("MMM", Locale.US)
    }

    fun formatDateKey(date: Date): String {
        val cal = Calendar.getInstance().apply { time = date }
        val y = cal.get(Calendar.YEAR)
        val m = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
        val d = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        return "$y-$m-$d"
    }

    fun parseDateKey(key: String): Date {
        return try {
            val parts = key.split("-")
            val cal = Calendar.getInstance()
            cal.set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt(), 12, 0, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal.time
        } catch (_: Exception) {
            Date()
        }
    }

    fun getTodayKey(): String = formatDateKey(Date())

    fun getDateKeyDaysAgo(daysAgo: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return formatDateKey(cal.time)
    }

    fun getCurrentWeekDays(): List<Date> {
        val cal = Calendar.getInstance()
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Sun = 1 .. Sat = 7
        val diffToMonday = if (dayOfWeek == Calendar.SUNDAY) -6 else Calendar.MONDAY - dayOfWeek
        cal.add(Calendar.DAY_OF_YEAR, diffToMonday)
        return (0 until 7).map { i ->
            val dCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, i) }
            dCal.time
        }
    }

    /**
     * Generates [weekCount] aligned Monday-to-Sunday weeks ending with the current week
     * for the Year-in-Pixels heatmap grid (52 weeks = 364 days).
     */
    fun getYearInPixelsWeeks(weekCount: Int = 52): List<List<Date>> {
        val currentWeek = getCurrentWeekDays()
        val startMonday = Calendar.getInstance().apply {
            time = currentWeek.first()
            add(Calendar.WEEK_OF_YEAR, -(weekCount - 1))
        }
        return (0 until weekCount).map { w ->
            val weekStart = (startMonday.clone() as Calendar).apply {
                add(Calendar.WEEK_OF_YEAR, w)
            }
            (0 until 7).map { d ->
                val dayCal = (weekStart.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, d)
                }
                dayCal.time
            }
        }
    }

    fun formatHeaderDate(date: Date = Date()): String {
        return headerFormat.get()?.format(date) ?: ""
    }

    fun formatShortMonth(date: Date): String {
        return shortMonthFormat.get()?.format(date) ?: ""
    }

    fun formatWeekRange(days: List<Date>): String {
        if (days.size < 7) return ""
        val fmt = rangeFormat.get() ?: SimpleDateFormat("MMM d", Locale.US)
        return "${fmt.format(days.first())} – ${fmt.format(days.last())}"
    }

    fun getGreetingTitle(): String {
        val hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hr < 12 -> "Good Morning"
            hr < 17 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }
}

object StreakCalculator {
    /**
     * Calculates a habit's active streak:
     * - DONE and PARTIAL count as active days (+1).
     * - SKIP (Rest) protects the streak without incrementing or breaking it.
     */
    fun calculateHabitStreak(habit: Habit): Int {
        if (habit.completedDates.isEmpty() && habit.partialDates.isEmpty()) return 0
        val activeSet = HashSet<String>(habit.completedDates.size + habit.partialDates.size).apply {
            addAll(habit.completedDates)
            addAll(habit.partialDates)
        }
        val skipSet = habit.skippedDates.toHashSet()

        var streak = 0
        val cal = Calendar.getInstance()
        val todayKey = DateUtils.formatDateKey(cal.time)
        if (!activeSet.contains(todayKey) && !skipSet.contains(todayKey)) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        var steps = 0
        while (steps < 366) {
            steps++
            val key = DateUtils.formatDateKey(cal.time)
            when {
                activeSet.contains(key) -> {
                    streak++
                    cal.add(Calendar.DAY_OF_YEAR, -1)
                }
                skipSet.contains(key) -> {
                    // Rest day bridges the streak safely
                    cal.add(Calendar.DAY_OF_YEAR, -1)
                }
                else -> break
            }
        }
        return streak
    }

    fun calculateOverallStreak(habits: List<Habit>): Int {
        if (habits.isEmpty()) return 0
        var streak = 0
        val cal = Calendar.getInstance()

        fun isActiveDay(key: String): Boolean =
            habits.any { it.isCompletedOn(key) || it.isPartialOn(key) }

        fun isRestBridgeDay(key: String): Boolean =
            habits.all { it.isSkippedOn(key) }

        val todayKey = DateUtils.formatDateKey(cal.time)
        if (!isActiveDay(todayKey) && !isRestBridgeDay(todayKey)) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        var steps = 0
        while (steps < 366) {
            steps++
            val key = DateUtils.formatDateKey(cal.time)
            when {
                isActiveDay(key) -> {
                    streak++
                    cal.add(Calendar.DAY_OF_YEAR, -1)
                }
                isRestBridgeDay(key) -> {
                    cal.add(Calendar.DAY_OF_YEAR, -1)
                }
                else -> break
            }
        }
        return streak
    }

    fun calculateBestHabitStreak(habits: List<Habit>): Int {
        var best = calculateOverallStreak(habits)
        habits.forEach { h ->
            val s = calculateHabitStreak(h)
            if (s > best) best = s
        }
        return best
    }

    /**
     * Weighted completion percentage for a given day (0..100):
     * - DONE = 1.0 credit, PARTIAL = 0.5 credit, SKIP = excused from denominator.
     */
    fun calculateDayCompletionPercent(habits: List<Habit>, dateKey: String): Int {
        if (habits.isEmpty()) return 0
        var weightedScore = 0f
        var skippedCount = 0
        habits.forEach { h ->
            when (h.statusOn(dateKey)) {
                HabitLogState.DONE -> weightedScore += 1f
                HabitLogState.PARTIAL -> weightedScore += 0.5f
                HabitLogState.SKIP -> skippedCount++
                HabitLogState.NONE -> Unit
            }
        }
        val effectiveTotal = habits.size - skippedCount
        if (effectiveTotal <= 0) {
            return if (skippedCount > 0) 100 else 0
        }
        return ((weightedScore * 100f) / effectiveTotal.toFloat()).roundToInt().coerceIn(0, 100)
    }
}

object MoodCorrelationCalculator {
    fun analyze(habits: List<Habit>, dailyMoods: Map<String, Int>): MoodCorrelationReport {
        val validMoods = dailyMoods.filterValues { it in 1..5 }
        if (validMoods.isEmpty()) {
            return MoodCorrelationReport(loggedDays = 0, averageMood = 0f, insights = emptyList())
        }
        val overallAvg = validMoods.values.average().toFloat()

        val insights = habits.mapNotNull { habit ->
            val withScores = mutableListOf<Int>()
            val withoutScores = mutableListOf<Int>()
            validMoods.forEach { (dateKey, moodScore) ->
                val state = habit.statusOn(dateKey)
                if (state == HabitLogState.DONE || state == HabitLogState.PARTIAL) {
                    withScores.add(moodScore)
                } else if (state == HabitLogState.NONE) {
                    withoutScores.add(moodScore)
                }
            }
            if (withScores.isEmpty()) return@mapNotNull null
            val avgWith = withScores.average().toFloat()
            val hasBaseline = withoutScores.isNotEmpty()
            val avgWithout = if (hasBaseline) withoutScores.average().toFloat() else 3.0f
            val lift = avgWith - avgWithout

            HabitMoodInsight(
                habit = habit,
                avgMoodWithHabit = avgWith,
                avgMoodWithoutHabit = avgWithout,
                moodLift = lift,
                completedMoodDays = withScores.size,
                hasComparisonBaseline = hasBaseline
            )
        }.sortedWith(
            compareByDescending<HabitMoodInsight> { it.moodLift }
                .thenByDescending { it.avgMoodWithHabit }
                .thenByDescending { it.completedMoodDays }
        )

        return MoodCorrelationReport(
            loggedDays = validMoods.size,
            averageMood = overallAvg,
            insights = insights
        )
    }
}
