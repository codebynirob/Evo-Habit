package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AnalyticsViewMode
import com.example.model.DailyMood
import com.example.model.DateUtils
import com.example.model.Habit
import com.example.model.HabitLogState
import com.example.model.MoodCorrelationReport
import com.example.model.StreakCalculator
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEvoPalette
import com.example.ui.theme.parseHexColor
import java.util.Date
import java.util.Locale

/**
 * Compact 5-Vector-Face Daily Mood / Energy Selector Pill placed at the top of the dashboard.
 */
@Composable
fun DailyMoodEnergyPill(
    selectedDateKey: String,
    selectedMoodScore: Int?,
    moodReport: MoodCorrelationReport,
    onSelectMood: (Int) -> Unit,
    onOpenInsights: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEvoPalette.current
    val selectedMood = DailyMood.fromScore(selectedMoodScore)
    val isToday = selectedDateKey == DateUtils.getTodayKey()
    val dateLabel = if (isToday) "MOOD" else DateUtils.formatHeaderDate(DateUtils.parseDateKey(selectedDateKey)).uppercase(Locale.US)
    val topBooster = moodReport.topBooster

    NeuCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_mood_energy_pill"),
        cornerRadius = 22.dp,
        elevation = 4.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isNarrow = maxWidth < 310.dp
            val faceButtonSize = if (isNarrow) 32.dp else 38.dp
            val faceIconSize = if (isNarrow) 19.dp else 22.dp
            val faceGap = if (isNarrow) 4.dp else 6.dp

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = dateLabel,
                            color = palette.textMuted,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = selectedMood?.label ?: "Mood",
                            color = selectedMood?.let { parseHexColor(it.colorHex, palette.accentPrimary) }
                                ?: palette.textPrimary,
                            fontSize = if (isNarrow) 12.sp else 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Compact 5 Playful Minimalist Vector Faces
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(faceGap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DailyMood.entries.forEach { mood ->
                            val isSelected = mood.score == selectedMoodScore
                            val moodColor = remember(mood.colorHex) { parseHexColor(mood.colorHex, palette.accentPrimary) }
                            val scale by animateFloatAsState(
                                targetValue = if (isSelected) 1.12f else 0.96f,
                                animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
                                label = "moodScale_${mood.score}"
                            )
                            Box(
                                modifier = Modifier
                                    .size(faceButtonSize)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    }
                                    .testTag("mood_emoji_${mood.score}")
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) moodColor.copy(alpha = 0.16f) else palette.surfaceControl,
                                        CircleShape
                                    )
                                    .border(
                                        BorderStroke(
                                            width = if (isSelected) 1.6.dp else 1.dp,
                                            color = if (isSelected) moodColor else palette.controlBorder
                                        ),
                                        CircleShape
                                    )
                                    .clickable { onSelectMood(mood.score) },
                                contentAlignment = Alignment.Center
                            ) {
                                MinimalMoodVectorFace(
                                    score = mood.score,
                                    tint = if (isSelected) moodColor else palette.textSecondary,
                                    isSelected = isSelected,
                                    modifier = Modifier.size(faceIconSize)
                                )
                            }
                        }
                    }
                }

                // Automatic Top Mood-Boosting Habit Insight Strip (tappable -> Settings/Insights)
                if (topBooster != null) {
                    val boosterColor = remember(topBooster.habit.color) {
                        parseHexColor(topBooster.habit.color, palette.accentSecondary)
                    }
                    val liftStr = if (topBooster.hasComparisonBaseline && topBooster.moodLift >= 0.05f) {
                        String.format(Locale.US, "+%.1f boost", topBooster.moodLift)
                    } else {
                        String.format(Locale.US, "%.1f/5", topBooster.avgMoodWithHabit)
                    }
                    NeuInsetBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenInsights)
                            .testTag("mood_booster_quick_insight"),
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = boosterColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = topBooster.habit.title,
                                    color = palette.textPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = liftStr,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = palette.accentSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Playful minimalist SVG-style vector face drawn cleanly on Canvas for OLED & Light Minimalism.
 */
@Composable
fun MinimalMoodVectorFace(
    score: Int,
    tint: Color,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = (if (isSelected) 2.1.dp else 1.7.dp).toPx()
        val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Outer head circle
        drawCircle(
            color = tint,
            radius = w * 0.44f,
            center = Offset(w * 0.5f, h * 0.5f),
            style = stroke
        )

        val eyeY = h * 0.42f
        val leftEyeX = w * 0.36f
        val rightEyeX = w * 0.64f
        val eyeR = w * 0.055f

        when (score.coerceIn(1, 5)) {
            1 -> {
                // Drained: sleepy flat eyes + downward frown
                drawLine(tint, Offset(leftEyeX - eyeR * 1.1f, eyeY), Offset(leftEyeX + eyeR * 1.1f, eyeY), strokeW, StrokeCap.Round)
                drawLine(tint, Offset(rightEyeX - eyeR * 1.1f, eyeY), Offset(rightEyeX + eyeR * 1.1f, eyeY), strokeW, StrokeCap.Round)
                val mouth = Path().apply {
                    moveTo(w * 0.35f, h * 0.70f)
                    quadraticTo(w * 0.50f, h * 0.58f, w * 0.65f, h * 0.70f)
                }
                drawPath(mouth, tint, style = stroke)
            }
            2 -> {
                // Low: dots + gentle flat/tilted mouth
                drawCircle(tint, eyeR, Offset(leftEyeX, eyeY))
                drawCircle(tint, eyeR, Offset(rightEyeX, eyeY))
                drawLine(tint, Offset(w * 0.37f, h * 0.65f), Offset(w * 0.63f, h * 0.62f), strokeW, StrokeCap.Round)
            }
            3 -> {
                // Steady: dots + soft smile
                drawCircle(tint, eyeR, Offset(leftEyeX, eyeY))
                drawCircle(tint, eyeR, Offset(rightEyeX, eyeY))
                val mouth = Path().apply {
                    moveTo(w * 0.36f, h * 0.62f)
                    quadraticTo(w * 0.50f, h * 0.70f, w * 0.64f, h * 0.62f)
                }
                drawPath(mouth, tint, style = stroke)
            }
            4 -> {
                // Good: cheerful dots + big curved smile
                drawCircle(tint, eyeR * 1.05f, Offset(leftEyeX, eyeY))
                drawCircle(tint, eyeR * 1.05f, Offset(rightEyeX, eyeY))
                val mouth = Path().apply {
                    moveTo(w * 0.33f, h * 0.59f)
                    quadraticTo(w * 0.50f, h * 0.76f, w * 0.67f, h * 0.59f)
                }
                drawPath(mouth, tint, style = stroke)
            }
            else -> {
                // Radiant: happy arched eyes + wide radiant grin
                val leftArc = Path().apply {
                    moveTo(leftEyeX - eyeR * 1.2f, eyeY + eyeR * 0.3f)
                    quadraticTo(leftEyeX, eyeY - eyeR * 1.3f, leftEyeX + eyeR * 1.2f, eyeY + eyeR * 0.3f)
                }
                val rightArc = Path().apply {
                    moveTo(rightEyeX - eyeR * 1.2f, eyeY + eyeR * 0.3f)
                    quadraticTo(rightEyeX, eyeY - eyeR * 1.3f, rightEyeX + eyeR * 1.2f, eyeY + eyeR * 0.3f)
                }
                drawPath(leftArc, tint, style = stroke)
                drawPath(rightArc, tint, style = stroke)
                val grin = Path().apply {
                    moveTo(w * 0.31f, h * 0.58f)
                    quadraticTo(w * 0.50f, h * 0.79f, w * 0.69f, h * 0.58f)
                }
                drawPath(grin, tint, style = stroke)
            }
        }
    }
}

/**
 * Multi-View Analytics Visual Switcher Card:
 * 1. Weekly Bars
 * 2. Habit Wheel (7-Day Radial Polar Mandala)
 * 3. Year-in-Pixels (52-Week Scrollable Heatmap with Habits / Mood mode)
 * Includes one-tap Share Visual PNG export.
 */
@Composable
fun AnalyticsVisualSwitcherCard(
    viewMode: AnalyticsViewMode,
    weekDays: List<Date>,
    habits: List<Habit>,
    dailyMoods: Map<String, Int>,
    selectedDateKey: String,
    moodReport: MoodCorrelationReport,
    onSelectViewMode: (AnalyticsViewMode) -> Unit,
    onSelectDateKey: (String) -> Unit,
    onShareVisual: () -> Unit,
    onOpenMoodInsights: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEvoPalette.current
    val weekAvgPct = remember(habits, weekDays) {
        if (habits.isEmpty()) 0 else {
            weekDays.map { d ->
                StreakCalculator.calculateDayCompletionPercent(habits, DateUtils.formatDateKey(d))
            }.average().toInt()
        }
    }
    val animatedWeekAvg by animateIntAsState(
        targetValue = weekAvgPct,
        animationSpec = tween(durationMillis = 450, easing = EaseOutSnappyEasing),
        label = "analyticsWeekAvg"
    )

    val headerIcon = when (viewMode) {
        AnalyticsViewMode.WEEKLY_BARS -> Icons.Default.BarChart
        AnalyticsViewMode.HABIT_WHEEL -> Icons.Default.DonutLarge
        AnalyticsViewMode.YEAR_PIXELS -> Icons.Default.GridOn
    }
    val headerTitle = when (viewMode) {
        AnalyticsViewMode.WEEKLY_BARS -> "Weekly Bars"
        AnalyticsViewMode.HABIT_WHEEL -> "Habit Wheel"
        AnalyticsViewMode.YEAR_PIXELS -> "Year in Pixels"
    }

    NeuCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("analytics_visual_switcher_card"),
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Header Row + Share Visual Button + Week Avg Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = headerIcon,
                        contentDescription = null,
                        tint = palette.accentPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = headerTitle,
                        color = palette.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NeuInsetBox(
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$animatedWeekAvg%",
                                fontFamily = JetBrainsMonoFontFamily,
                                color = palette.accentSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "7D AVG",
                                color = palette.textMuted,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    NeuCircleButton(
                        onClick = onShareVisual,
                        size = 38.dp,
                        modifier = Modifier.testTag("share_progress_visual_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share Progress Visual",
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Animated 3-Way Segmented View Switcher (Weekly Bars / Habit Wheel / Year-in-Pixels)
            val modes = remember { AnalyticsViewMode.entries }
            val activeIdx = modes.indexOf(viewMode).coerceAtLeast(0)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .neuRecessed(palette = palette, cornerRadius = 16.dp)
                    .padding(4.dp)
            ) {
                val tabW = maxWidth / modes.size
                val thumbOffset by animateDpAsState(
                    targetValue = tabW * activeIdx,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
                    label = "analyticsSwitcherThumb"
                )
                Box(
                    modifier = Modifier
                        .offset(x = thumbOffset)
                        .width(tabW)
                        .height(30.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.bgElevated, RoundedCornerShape(12.dp))
                        .border(BorderStroke(palette.borderWidth, palette.cardBorder), RoundedCornerShape(12.dp))
                )
                Row(modifier = Modifier.fillMaxSize()) {
                    modes.forEach { mode ->
                        val isSel = mode == viewMode
                        val tabIcon = when (mode) {
                            AnalyticsViewMode.WEEKLY_BARS -> Icons.Default.BarChart
                            AnalyticsViewMode.HABIT_WHEEL -> Icons.Default.DonutLarge
                            AnalyticsViewMode.YEAR_PIXELS -> Icons.Default.GridOn
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp)
                                .testTag("analytics_view_${mode.key}")
                                .clickable { onSelectViewMode(mode) },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = tabIcon,
                                    contentDescription = null,
                                    tint = if (isSel) palette.accentPrimary else palette.textSecondary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = mode.label.uppercase(Locale.US),
                                    color = if (isSel) palette.accentPrimary else palette.textSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            // Smooth Animated View Transition
            AnimatedContent(
                targetState = viewMode,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                label = "analyticsVisualMode"
            ) { mode ->
                when (mode) {
                    AnalyticsViewMode.WEEKLY_BARS -> {
                        WeeklyBarsVisualContent(
                            weekDays = weekDays,
                            habits = habits,
                            selectedDateKey = selectedDateKey,
                            onSelectDateKey = onSelectDateKey
                        )
                    }
                    AnalyticsViewMode.HABIT_WHEEL -> {
                        HabitWheelVisualContent(
                            weekDays = weekDays,
                            habits = habits,
                            weekAvgPct = animatedWeekAvg
                        )
                    }
                    AnalyticsViewMode.YEAR_PIXELS -> {
                        YearInPixelsVisualContent(
                            habits = habits,
                            dailyMoods = dailyMoods,
                            selectedDateKey = selectedDateKey,
                            onSelectDateKey = onSelectDateKey
                        )
                    }
                }
            }

            // Compact Analytics Footer: Mood Correlation Link
            if (moodReport.loggedDays > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenMoodInsights)
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val avgScore = moodReport.averageMood.toInt().coerceIn(1, 5)
                    val avgColor = DailyMood.fromScore(avgScore)?.let { parseHexColor(it.colorHex, palette.accentSecondary) } ?: palette.accentSecondary
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MinimalMoodVectorFace(
                            score = avgScore,
                            tint = avgColor,
                            isSelected = true,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${String.format(Locale.US, "%.1f", moodReport.averageMood)}/5 Avg",
                            fontFamily = JetBrainsMonoFontFamily,
                            color = palette.textSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Insights →",
                        color = palette.accentPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyBarsVisualContent(
    weekDays: List<Date>,
    habits: List<Habit>,
    selectedDateKey: String,
    onSelectDateKey: (String) -> Unit
) {
    val palette = LocalEvoPalette.current
    val dayNames = remember { listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun") }
    val totalHabits = habits.size

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        weekDays.forEachIndexed { idx, dateObj ->
            val key = DateUtils.formatDateKey(dateObj)
            val isSelected = key == selectedDateKey
            val pct = StreakCalculator.calculateDayCompletionPercent(habits, key)
            val doneCount = habits.count { it.isCompletedOn(key) }
            val partialCount = habits.count { it.isPartialOn(key) }
            val hasPartialOnly = doneCount == 0 && partialCount > 0
            val targetBarFraction = if (totalHabits > 0) (pct / 100f).coerceIn(0.08f, 1f) else 0.08f

            val animatedHeightFraction by animateFloatAsState(
                targetValue = targetBarFraction,
                animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow),
                label = "barHeight_$idx"
            )

            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val trackScale by animateFloatAsState(
                targetValue = if (isPressed) 0.92f else 1f,
                animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
                label = "barPress_$idx"
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { onSelectDateKey(key) }
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (partialCount > 0) "$pct%" else "$doneCount/$totalHabits",
                    fontFamily = JetBrainsMonoFontFamily,
                    color = when {
                        pct >= 100 && totalHabits > 0 -> palette.accentSecondary
                        hasPartialOnly -> palette.accentAmber
                        else -> palette.textSecondary.copy(alpha = if (isSelected) 1f else 0.75f)
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )

                NeuInsetBox(
                    modifier = Modifier
                        .width(24.dp)
                        .height(112.dp)
                        .graphicsLayer {
                            scaleX = trackScale
                            scaleY = trackScale
                        }
                        .then(
                            if (isSelected) {
                                Modifier.border(
                                    BorderStroke(1.5.dp, palette.accentPrimary.copy(alpha = 0.45f)),
                                    CircleShape
                                )
                            } else {
                                Modifier
                            }
                        ),
                    cornerRadius = 999.dp,
                    contentPadding = PaddingValues(4.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    val barBrush = when {
                        pct >= 100 && totalHabits > 0 -> Brush.verticalGradient(
                            listOf(palette.accentSecondary, Color(0xFF00CEC9))
                        )
                        hasPartialOnly -> Brush.verticalGradient(
                            listOf(palette.accentAmber, palette.accentFlame)
                        )
                        else -> Brush.verticalGradient(
                            listOf(palette.accentPrimary, palette.accentSecondary.copy(alpha = 0.8f))
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(animatedHeightFraction)
                            .clip(CircleShape)
                            .background(
                                brush = barBrush,
                                alpha = if (pct > 0) 1f else 0.2f
                            )
                    )
                }

                if (isSelected) {
                    NeuInsetBox(
                        cornerRadius = 6.dp,
                        contentPadding = PaddingValues(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = dayNames.getOrElse(idx) { "" }.uppercase(Locale.US),
                            color = palette.accentPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                } else {
                    Text(
                        text = dayNames.getOrElse(idx) { "" }.uppercase(Locale.US),
                        color = palette.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HabitWheelVisualContent(
    weekDays: List<Date>,
    habits: List<Habit>,
    weekAvgPct: Int
) {
    val palette = LocalEvoPalette.current
    var focusedHabitId by remember { mutableStateOf<String?>(null) }
    val focusedHabit = remember(habits, focusedHabitId) {
        habits.find { it.id == focusedHabitId }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (habits.isEmpty()) {
            NeuInsetBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp),
                cornerRadius = 20.dp
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ill_empty_habits),
                        contentDescription = null,
                        modifier = Modifier.size(74.dp)
                    )
                    Text(
                        text = "Add a habit",
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
            return
        }

        // Radial Polar Habit Wheel Canvas
        Box(
            modifier = Modifier
                .size(214.dp)
                .testTag("habit_wheel_canvas"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val maxR = size.minDimension * 0.47f
                val innerR = maxR * 0.34f
                val ringStep = (maxR - innerR) / 7f

                val sweepPerHabit = 360f / habits.size.toFloat()
                val gapDeg = if (habits.size > 1) 4.5f else 0f

                habits.forEachIndexed { hIdx, habit ->
                    val hColor = parseHexColor(habit.color, palette.accentPrimary)
                    val isDimmed = focusedHabitId != null && focusedHabitId != habit.id
                    val alphaMult = if (isDimmed) 0.28f else 1f
                    val startAngle = -90f + hIdx * sweepPerHabit + gapDeg / 2f
                    val sweep = (sweepPerHabit - gapDeg).coerceAtLeast(3f)

                    weekDays.forEachIndexed { dayIdx, date ->
                        val radius = innerR + (dayIdx + 0.5f) * ringStep
                        val topLeft = Offset(cx - radius, cy - radius)
                        val arcSize = Size(radius * 2f, radius * 2f)
                        val strokeW = ringStep * 0.72f
                        val state = habit.statusOn(DateUtils.formatDateKey(date))

                        val segColor = when (state) {
                            HabitLogState.DONE -> hColor.copy(alpha = 0.94f * alphaMult)
                            HabitLogState.PARTIAL -> palette.accentAmber.copy(alpha = 0.85f * alphaMult)
                            HabitLogState.SKIP -> palette.textSecondary.copy(alpha = 0.38f * alphaMult)
                            HabitLogState.NONE -> palette.textMuted.copy(alpha = 0.14f * alphaMult)
                        }

                        drawArc(
                            color = segColor,
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                        )
                    }
                }
            }

            // Center Tactile Readout Orb
            NeuInsetBox(
                modifier = Modifier.size(72.dp),
                isCircle = true,
                contentPadding = PaddingValues(4.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val centerPct = if (focusedHabit != null) {
                        val score = weekDays.sumOf { d ->
                            focusedHabit.completionScoreOn(DateUtils.formatDateKey(d)).toDouble()
                        }
                        ((score / 7.0) * 100.0).toInt().coerceIn(0, 100)
                    } else {
                        weekAvgPct
                    }
                    Text(
                        text = "$centerPct%",
                        fontFamily = JetBrainsMonoFontFamily,
                        color = focusedHabit?.let { parseHexColor(it.color, palette.accentPrimary) }
                            ?: palette.accentPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = focusedHabit?.title?.take(7)?.uppercase(Locale.US) ?: "7D WHEEL",
                        color = palette.textMuted,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        // Interactive Legend Chips (Tap any habit to spotlight its wheel sector)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            habits.forEach { habit ->
                val hColor = remember(habit.color) { parseHexColor(habit.color, palette.accentPrimary) }
                val isSpotlit = focusedHabitId == habit.id
                val weekScore = weekDays.sumOf { d ->
                    habit.completionScoreOn(DateUtils.formatDateKey(d)).toDouble()
                }
                val scoreLabel = if (weekScore % 1.0 == 0.0) "${weekScore.toInt()}/7" else String.format(Locale.US, "%.1f/7", weekScore)

                NeuPillButton(
                    onClick = { focusedHabitId = if (isSpotlit) null else habit.id },
                    isActive = isSpotlit,
                    cornerRadius = 999.dp,
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(hColor, CircleShape)
                        )
                        Text(
                            text = habit.title,
                            color = palette.textPrimary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = scoreLabel,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = hColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun YearInPixelsVisualContent(
    habits: List<Habit>,
    dailyMoods: Map<String, Int>,
    selectedDateKey: String,
    onSelectDateKey: (String) -> Unit
) {
    val palette = LocalEvoPalette.current
    var showMoodPixels by remember { mutableStateOf(false) }
    val weeks = remember { DateUtils.getYearInPixelsWeeks(52) }
    val todayKey = remember { DateUtils.getTodayKey() }
    val scrollState = rememberScrollState()

    // Auto-scroll to the latest month on open
    LaunchedEffect(Unit) {
        scrollState.scrollTo(scrollState.maxValue)
    }

    val selectedPct = remember(habits, selectedDateKey) {
        StreakCalculator.calculateDayCompletionPercent(habits, selectedDateKey)
    }
    val selectedMood = DailyMood.fromScore(dailyMoods[selectedDateKey])

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Selected Day Readout + Pixel Mode Switch (Habits vs Mood)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NeuInsetBox(
                cornerRadius = 10.dp,
                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
            ) {
                val dayLabel = DateUtils.formatHeaderDate(DateUtils.parseDateKey(selectedDateKey))
                val moodText = selectedMood?.let { " • ${it.emoji} ${it.label}" } ?: ""
                Text(
                    text = "$dayLabel • $selectedPct%$moodText",
                    fontFamily = JetBrainsMonoFontFamily,
                    color = palette.textPrimary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                NeuPillButton(
                    onClick = { showMoodPixels = false },
                    isActive = !showMoodPixels,
                    cornerRadius = 999.dp,
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("pixels_mode_habits")
                ) {
                    Text(
                        text = "Habits",
                        color = if (!showMoodPixels) palette.accentPrimary else palette.textSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                NeuPillButton(
                    onClick = { showMoodPixels = true },
                    isActive = showMoodPixels,
                    cornerRadius = 999.dp,
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("pixels_mode_mood")
                ) {
                    Text(
                        text = "Mood",
                        color = if (showMoodPixels) palette.accentSecondary else palette.textSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // Scrollable 52-Week Year-in-Pixels Grid
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("year_in_pixels_grid"),
            verticalAlignment = Alignment.Bottom
        ) {
            // Left Weekday Axis Labels
            Column(
                modifier = Modifier.padding(end = 6.dp, bottom = 2.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Spacer(modifier = Modifier.height(14.dp))
                listOf("M", "", "W", "", "F", "", "S").forEach { lbl ->
                    Box(
                        modifier = Modifier.height(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = lbl,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = palette.textMuted,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Horizontal Scrollable 52-Week Columns
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(scrollState),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                var lastMonthShown = ""
                weeks.forEachIndexed { wIdx, week ->
                    val monthName = DateUtils.formatShortMonth(week.first())
                    val showMonthLabel = wIdx == 0 || monthName != lastMonthShown
                    lastMonthShown = monthName

                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .height(14.dp)
                                .width(12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (showMonthLabel) {
                                Text(
                                    text = monthName.take(3),
                                    color = palette.textMuted,
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        week.forEach { dateObj ->
                            val key = DateUtils.formatDateKey(dateObj)
                            val isFuture = key > todayKey
                            val isSel = key == selectedDateKey
                            val pixelColor = if (isFuture) {
                                palette.textMuted.copy(alpha = 0.08f)
                            } else if (showMoodPixels) {
                                val m = DailyMood.fromScore(dailyMoods[key])
                                if (m != null) {
                                    parseHexColor(m.colorHex, palette.accentPrimary)
                                } else {
                                    palette.textMuted.copy(alpha = 0.16f)
                                }
                            } else {
                                val pct = StreakCalculator.calculateDayCompletionPercent(habits, key)
                                when {
                                    pct >= 100 && habits.isNotEmpty() -> palette.accentSecondary
                                    pct >= 70 -> palette.accentPrimary
                                    pct >= 40 -> palette.accentPrimary.copy(alpha = 0.62f)
                                    pct > 0 -> palette.accentPrimary.copy(alpha = 0.34f)
                                    else -> palette.textMuted.copy(alpha = 0.16f)
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(pixelColor, RoundedCornerShape(3.dp))
                                    .then(
                                        if (isSel) {
                                            Modifier.border(
                                                BorderStroke(1.5.dp, palette.textPrimary),
                                                RoundedCornerShape(3.dp)
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable(enabled = !isFuture) { onSelectDateKey(key) }
                            )
                        }
                    }
                }
            }
        }

        // Legend Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showMoodPixels) {
                Text(
                    text = "Mood: ",
                    color = palette.textMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    DailyMood.entries.forEach { m ->
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(parseHexColor(m.colorHex), RoundedCornerShape(3.dp))
                        )
                    }
                }
            } else {
                Text(
                    text = "Less",
                    color = palette.textMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(4.dp))
                listOf(
                    palette.textMuted.copy(alpha = 0.18f),
                    palette.accentPrimary.copy(alpha = 0.34f),
                    palette.accentPrimary.copy(alpha = 0.62f),
                    palette.accentPrimary,
                    palette.accentSecondary
                ).forEach { col ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .size(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(col, RoundedCornerShape(3.dp))
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "More",
                    color = palette.textMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
