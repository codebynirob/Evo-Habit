package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.example.model.AnalyticsViewMode
import com.example.model.DailyMood
import com.example.model.DateUtils
import com.example.model.Habit
import com.example.model.HabitLogState
import com.example.model.MoodCorrelationCalculator
import com.example.model.StreakCalculator
import com.example.ui.theme.EvoThemePalette
import com.example.ui.theme.parseHexColor
import java.io.File
import java.io.FileOutputStream
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

object ProgressVisualShareHelper {

    fun shareAnalyticsVisual(
        context: Context,
        viewMode: AnalyticsViewMode,
        palette: EvoThemePalette,
        habits: List<Habit>,
        dailyMoods: Map<String, Int>,
        weekDays: List<Date>,
        overallStreak: Int
    ): Boolean {
        return try {
            val bitmap = renderProgressBitmap(
                viewMode = viewMode,
                palette = palette,
                habits = habits,
                dailyMoods = dailyMoods,
                weekDays = weekDays,
                overallStreak = overallStreak
            )
            val cacheFolder = File(context.cacheDir, "shared_visuals").apply { mkdirs() }
            val outFile = File(cacheFolder, "evohabit_${viewMode.key}_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 96, fos)
            }
            bitmap.recycle()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    "My Evo Habit progress (${viewMode.label}) • ${overallStreak}d active streak!"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share Evo Habit Visual"))
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun renderProgressBitmap(
        viewMode: AnalyticsViewMode,
        palette: EvoThemePalette,
        habits: List<Habit>,
        dailyMoods: Map<String, Int>,
        weekDays: List<Date>,
        overallStreak: Int
    ): Bitmap {
        val width = 1080
        val height = 1180
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.bgMain.toArgb() }
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.bgElevated.toArgb() }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.cardBorder.toArgb()
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val primaryText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textPrimary.toArgb()
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val secondaryText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textSecondary.toArgb()
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentPrimary.toArgb() }
        val secondaryAccentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentSecondary.toArgb() }

        // Background
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Outer Card
        val cardRect = RectF(54f, 54f, width - 54f, height - 54f)
        canvas.drawRoundRect(cardRect, 56f, 56f, cardPaint)
        canvas.drawRoundRect(cardRect, 56f, 56f, borderPaint)

        // Header Brand + Date + Streak
        accentPaint.textSize = 30f
        accentPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("EVO HABIT  •  ${palette.label.uppercase(Locale.US)}", 104f, 138f, accentPaint)

        primaryText.textSize = 54f
        val viewTitle = when (viewMode) {
            AnalyticsViewMode.WEEKLY_BARS -> "Weekly Streak Bars"
            AnalyticsViewMode.HABIT_WHEEL -> "7-Day Habit Wheel"
            AnalyticsViewMode.YEAR_PIXELS -> "Year in Pixels"
        }
        canvas.drawText(viewTitle, 104f, 206f, primaryText)

        secondaryText.textSize = 28f
        canvas.drawText(
            "${DateUtils.formatWeekRange(weekDays)}  •  ${overallStreak}d Streak  •  ${habits.size} Goals",
            104f,
            254f,
            secondaryText
        )

        // Visual Area
        val visualRect = RectF(104f, 300f, width - 104f, 920f)
        when (viewMode) {
            AnalyticsViewMode.WEEKLY_BARS -> drawWeeklyBarsOnBitmap(
                canvas, visualRect, palette, habits, weekDays
            )
            AnalyticsViewMode.HABIT_WHEEL -> drawHabitWheelOnBitmap(
                canvas, visualRect, palette, habits, weekDays
            )
            AnalyticsViewMode.YEAR_PIXELS -> drawYearPixelsOnBitmap(
                canvas, visualRect, palette, habits, dailyMoods
            )
        }

        // Mood Correlation Insight Line
        val moodReport = MoodCorrelationCalculator.analyze(habits, dailyMoods)
        val topBooster = moodReport.topBooster
        val insightText = if (topBooster != null) {
            val liftLabel = String.format(Locale.US, "%.1f/5", topBooster.avgMoodWithHabit)
            "Top Mood Booster: ${topBooster.habit.title} ($liftLabel avg mood)"
        } else {
            val totalCheckins = habits.sumOf { it.completedDates.size + it.partialDates.size }
            "Total Check-ins Logged: $totalCheckins"
        }

        secondaryAccentPaint.textSize = 30f
        secondaryAccentPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(insightText, 104f, 1010f, secondaryAccentPaint)

        // Growtotype Footer Credit
        secondaryText.textSize = 24f
        canvas.drawText("Evo Habit  •  Developed by Growtotype", 104f, 1072f, secondaryText)

        return bmp
    }

    private fun drawWeeklyBarsOnBitmap(
        canvas: Canvas,
        bounds: RectF,
        palette: EvoThemePalette,
        habits: List<Habit>,
        weekDays: List<Date>
    ) {
        val dayNames = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.bgMain.toArgb() }
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textSecondary.toArgb()
            textSize = 26f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val slotW = bounds.width() / 7f
        val barW = slotW * 0.44f
        val barTop = bounds.top + 60f
        val barBottom = bounds.bottom - 70f
        val barH = barBottom - barTop

        weekDays.forEachIndexed { idx, date ->
            val key = DateUtils.formatDateKey(date)
            val pct = StreakCalculator.calculateDayCompletionPercent(habits, key)
            val cx = bounds.left + slotW * idx + slotW / 2f

            // Track
            val trackRect = RectF(cx - barW / 2f, barTop, cx + barW / 2f, barBottom)
            canvas.drawRoundRect(trackRect, barW / 2f, barW / 2f, trackPaint)

            // Fill
            val fillFrac = (pct / 100f).coerceIn(0.08f, 1f)
            val fillH = barH * fillFrac
            barPaint.color = if (pct >= 100 && habits.isNotEmpty()) {
                palette.accentSecondary.toArgb()
            } else {
                palette.accentPrimary.toArgb()
            }
            barPaint.alpha = if (pct > 0) 255 else 60
            val fillRect = RectF(cx - barW / 2f, barBottom - fillH, cx + barW / 2f, barBottom)
            canvas.drawRoundRect(fillRect, barW / 2f, barW / 2f, barPaint)

            // Pct top + day bottom
            canvas.drawText("$pct%", cx, barTop - 18f, labelPaint)
            canvas.drawText(dayNames.getOrElse(idx) { "" }, cx, barBottom + 44f, labelPaint)
        }
    }

    private fun drawHabitWheelOnBitmap(
        canvas: Canvas,
        bounds: RectF,
        palette: EvoThemePalette,
        habits: List<Habit>,
        weekDays: List<Date>
    ) {
        val cx = bounds.centerX()
        val cy = bounds.centerY()
        val maxR = min(bounds.width(), bounds.height()) * 0.46f
        val innerR = maxR * 0.30f
        val ringThickness = (maxR - innerR) / 7.5f

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.BUTT
        }
        val safeHabits = habits.ifEmpty {
            listOf(Habit(id = "empty", title = "Add a Habit", color = "#6C5CE7"))
        }
        val sweepPerHabit = 360f / safeHabits.size.toFloat()
        val gapDeg = if (safeHabits.size > 1) 4f else 0f

        safeHabits.forEachIndexed { hIdx, habit ->
            val hColor = parseHexColor(habit.color, palette.accentPrimary).toArgb()
            val startAngle = -90f + hIdx * sweepPerHabit + gapDeg / 2f
            val sweep = (sweepPerHabit - gapDeg).coerceAtLeast(4f)

            weekDays.forEachIndexed { dayIdx, date ->
                val radius = innerR + (dayIdx + 0.5f) * ringThickness
                val oval = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
                strokePaint.strokeWidth = ringThickness * 0.72f
                val state = habit.statusOn(DateUtils.formatDateKey(date))
                when (state) {
                    HabitLogState.DONE -> {
                        strokePaint.color = hColor
                        strokePaint.alpha = 245
                    }
                    HabitLogState.PARTIAL -> {
                        strokePaint.color = palette.accentAmber.toArgb()
                        strokePaint.alpha = 210
                    }
                    HabitLogState.SKIP -> {
                        strokePaint.color = palette.textSecondary.toArgb()
                        strokePaint.alpha = 110
                    }
                    HabitLogState.NONE -> {
                        strokePaint.color = palette.bgMain.toArgb()
                        strokePaint.alpha = 210
                    }
                }
                canvas.drawArc(oval, startAngle, sweep, false, strokePaint)
            }
        }

        // Center Score Orb
        val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.bgMain.toArgb() }
        canvas.drawCircle(cx, cy, innerR * 0.88f, orbPaint)

        val weekAvg = if (habits.isEmpty()) 0 else {
            weekDays.map { StreakCalculator.calculateDayCompletionPercent(habits, DateUtils.formatDateKey(it)) }
                .average()
                .toInt()
        }
        val centerTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accentPrimary.toArgb()
            textSize = 48f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("$weekAvg%", cx, cy + 16f, centerTxt)
    }

    private fun drawYearPixelsOnBitmap(
        canvas: Canvas,
        bounds: RectF,
        palette: EvoThemePalette,
        habits: List<Habit>,
        dailyMoods: Map<String, Int>
    ) {
        val weeks = DateUtils.getYearInPixelsWeeks(26) // Last 26 crisp weeks fit cleanly in share card
        val cols = weeks.size
        val rows = 7
        val gap = 7f
        val cellW = (bounds.width() - gap * (cols - 1)) / cols
        val cellH = min(cellW, (bounds.height() - 80f - gap * (rows - 1)) / rows)
        val gridH = rows * cellH + (rows - 1) * gap
        val startY = bounds.centerY() - gridH / 2f

        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val todayKey = DateUtils.getTodayKey()

        weeks.forEachIndexed { wIdx, days ->
            days.forEachIndexed { dIdx, date ->
                val key = DateUtils.formatDateKey(date)
                val x = bounds.left + wIdx * (cellW + gap)
                val y = startY + dIdx * (cellH + gap)
                val rect = RectF(x, y, x + cellW, y + cellH)

                if (key > todayKey) {
                    cellPaint.color = palette.bgMain.toArgb()
                    cellPaint.alpha = 90
                } else {
                    val pct = StreakCalculator.calculateDayCompletionPercent(habits, key)
                    val moodScore = dailyMoods[key]
                    if (pct > 0) {
                        cellPaint.color = if (pct >= 100) {
                            palette.accentSecondary.toArgb()
                        } else {
                            palette.accentPrimary.toArgb()
                        }
                        cellPaint.alpha = (65 + (pct * 1.9f).toInt()).coerceIn(65, 255)
                    } else if (moodScore != null) {
                        val mood = DailyMood.fromScore(moodScore)
                        cellPaint.color = parseHexColor(mood?.colorHex ?: "#6C5CE7").toArgb()
                        cellPaint.alpha = 180
                    } else {
                        cellPaint.color = palette.bgMain.toArgb()
                        cellPaint.alpha = 220
                    }
                }
                canvas.drawRoundRect(rect, 7f, 7f, cellPaint)
            }
        }
    }
}
