package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.DateUtils
import com.example.model.Habit
import com.example.model.HabitLogState
import com.example.model.MoodCorrelationCalculator
import com.example.model.StreakCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private fun dateKeyDaysAgo(daysAgo: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return DateUtils.formatDateKey(cal.time)
    }

    @Test
    fun `verify app name and 3-state tap cycle transitions`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Evo Habit", appName)

        // Tap cycle: NONE -> DONE -> PARTIAL -> SKIP -> NONE
        assertEquals(HabitLogState.DONE, HabitLogState.NONE.nextTapState())
        assertEquals(HabitLogState.PARTIAL, HabitLogState.DONE.nextTapState())
        assertEquals(HabitLogState.SKIP, HabitLogState.PARTIAL.nextTapState())
        assertEquals(HabitLogState.NONE, HabitLogState.SKIP.nextTapState())

        // Long-press shortcut: NONE -> PARTIAL, DONE/PARTIAL -> SKIP, SKIP -> NONE
        assertEquals(HabitLogState.PARTIAL, HabitLogState.NONE.nextLongPressState())
        assertEquals(HabitLogState.SKIP, HabitLogState.DONE.nextLongPressState())
        assertEquals(HabitLogState.SKIP, HabitLogState.PARTIAL.nextLongPressState())
        assertEquals(HabitLogState.NONE, HabitLogState.SKIP.nextLongPressState())
    }

    @Test
    fun `verify streak counts Done and Partial while Skip bridges safely`() {
        val today = dateKeyDaysAgo(0)
        val yesterday = dateKeyDaysAgo(1)
        val twoDaysAgo = dateKeyDaysAgo(2)

        val habit = Habit(
            id = "goal_1",
            userId = "local_user",
            title = "Deep Work",
            subtitle = "45 mins focus",
            icon = "fa-code",
            color = "#6C5CE7",
            completedDates = listOf(today),
            partialDates = listOf(twoDaysAgo),
            skippedDates = listOf(yesterday)
        )

        // Today (DONE = +1), Yesterday (SKIP = bridge), 2 days ago (PARTIAL = +1) => Streak 2
        assertEquals(2, StreakCalculator.calculateHabitStreak(habit))
        assertTrue(habit.isCompletedOn(today))
        assertTrue(habit.isSkippedOn(yesterday))
        assertTrue(habit.isPartialOn(twoDaysAgo))

        // Weighted completion percent for 1 DONE + 1 PARTIAL across 2 habits = 75%
        val habit2 = Habit(
            id = "goal_2",
            userId = "local_user",
            title = "Morning Run",
            partialDates = listOf(today)
        )
        assertEquals(75, StreakCalculator.calculateDayCompletionPercent(listOf(habit, habit2), today))
    }

    @Test
    fun `verify mood correlation ranks top mood-boosting habit`() {
        val d0 = dateKeyDaysAgo(0)
        val d1 = dateKeyDaysAgo(1)
        val d2 = dateKeyDaysAgo(2)
        val d3 = dateKeyDaysAgo(3)

        val exercise = Habit(
            id = "h_run",
            title = "Morning Run",
            completedDates = listOf(d0, d1)
        )
        val scrolling = Habit(
            id = "h_read",
            title = "Evening Read",
            completedDates = listOf(d2, d3)
        )

        // High mood (5, 5) on days with Morning Run; lower mood (2, 3) on days without it
        val moods = mapOf(
            d0 to 5,
            d1 to 5,
            d2 to 2,
            d3 to 3
        )

        val report = MoodCorrelationCalculator.analyze(listOf(exercise, scrolling), moods)
        assertEquals(4, report.loggedDays)
        assertNotNull(report.topBooster)
        assertEquals("h_run", report.topBooster?.habit?.id)
        assertEquals(5.0f, report.topBooster?.avgMoodWithHabit ?: 0f, 0.01f)
        assertEquals(2.5f, report.topBooster?.moodLift ?: 0f, 0.01f)
    }

    @Test
    fun `verify Light Minimalism is the sole theme and dark mode is removed`() {
        assertEquals(setOf("minimalism"), com.example.ui.theme.ALL_EVO_PALETTES.keys)
        assertEquals(false, com.example.ui.theme.MinimalismLightPalette.isDark)
        assertEquals("minimalism", com.example.ui.theme.normalizeMinimalThemeKey("dark"))
        assertEquals("minimalism", com.example.ui.theme.normalizeMinimalThemeKey("minimalism_dark"))
        assertEquals("minimalism", com.example.ui.theme.normalizeMinimalThemeKey("light"))
        assertEquals("minimalism", com.example.ui.theme.normalizeMinimalThemeKey("bento"))
    }

    @Test
    fun `verify responsive layout specs across all screen ratios`() {
        // Ultra-narrow foldable cover (21:9 cover)
        val narrow = com.example.ui.performance.computeAdaptiveDeviceSpec(
            androidx.compose.ui.unit.Dp(320f),
            androidx.compose.ui.unit.Dp(720f)
        )
        assertEquals(com.example.ui.performance.DeviceWindowSizeClass.COMPACT_SMALL, narrow.sizeClass)
        assertEquals(false, narrow.isTwoPaneLayout)
        assertEquals(1, narrow.habitColumns)

        // Standard portrait phone (19.5:9)
        val portrait = com.example.ui.performance.computeAdaptiveDeviceSpec(
            androidx.compose.ui.unit.Dp(390f),
            androidx.compose.ui.unit.Dp(844f)
        )
        assertEquals(com.example.ui.performance.DeviceWindowSizeClass.COMPACT, portrait.sizeClass)
        assertEquals(false, portrait.isTwoPaneLayout)

        // Short landscape smartphone (19.5:9 rotated)
        val landscape = com.example.ui.performance.computeAdaptiveDeviceSpec(
            androidx.compose.ui.unit.Dp(780f),
            androidx.compose.ui.unit.Dp(360f)
        )
        assertTrue(landscape.isLandscape)
        assertTrue(landscape.isCompactHeight)
        assertTrue(landscape.isTwoPaneLayout)

        // Square unfolded foldable (1:1)
        val foldable = com.example.ui.performance.computeAdaptiveDeviceSpec(
            androidx.compose.ui.unit.Dp(680f),
            androidx.compose.ui.unit.Dp(720f)
        )
        assertEquals(com.example.ui.performance.DeviceWindowSizeClass.MEDIUM, foldable.sizeClass)
        assertTrue(foldable.isTwoPaneLayout)

        // Wide tablet (4:3 / 16:10)
        val tablet = com.example.ui.performance.computeAdaptiveDeviceSpec(
            androidx.compose.ui.unit.Dp(1024f),
            androidx.compose.ui.unit.Dp(768f)
        )
        assertEquals(com.example.ui.performance.DeviceWindowSizeClass.EXPANDED, tablet.sizeClass)
        assertTrue(tablet.isTwoPaneLayout)
        assertEquals(2, tablet.habitColumns)
    }
}
