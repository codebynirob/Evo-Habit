package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Timer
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.DateUtils
import com.example.model.GoalTimerState
import com.example.model.Habit
import com.example.model.HabitFilter
import com.example.model.HabitLogState
import com.example.model.StreakCalculator
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEvoPalette
import com.example.ui.theme.parseHexColor
import java.util.Date
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyGoalsFilterHeader(
    totalCount: Int,
    activeFilter: HabitFilter,
    onSelectFilter: (HabitFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEvoPalette.current

    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.align(Alignment.CenterVertically),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Daily Goals",
                color = palette.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold
            )
            NeuInsetBox(
                cornerRadius = 999.dp,
                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = totalCount.toString(),
                    fontFamily = JetBrainsMonoFontFamily,
                    color = palette.accentPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Row(
            modifier = Modifier.align(Alignment.CenterVertically),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HabitFilter.entries.forEach { filter ->
                val isSelected = filter == activeFilter
                val pillShape = RoundedCornerShape(999.dp)
                Box(
                    modifier = Modifier
                        .clip(pillShape)
                        .background(
                            if (isSelected) palette.accentPrimary else palette.bgElevated,
                            pillShape
                        )
                        .border(
                            BorderStroke(
                                1.dp,
                                if (isSelected) palette.accentPrimary else palette.controlBorder
                            ),
                            pillShape
                        )
                        .clickable { onSelectFilter(filter) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("filter_button_${filter.key}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = filter.label,
                        color = if (isSelected) Color.White else palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun HabitCardItem(
    habit: Habit,
    index: Int,
    selectedDateKey: String,
    weekDays: List<Date>,
    manageMode: Boolean,
    isJustToggled: Boolean,
    isJustCompleted: Boolean,
    staggerKey: String,
    goalTimerState: GoalTimerState? = null,
    onCycleHabitState: (habit: Habit, isLongPress: Boolean, burstPos: Offset) -> Unit,
    onToggleGoalTimer: (Habit) -> Unit = {},
    onOpenGoalTimerModal: (Habit) -> Unit = {},
    onDeleteHabit: (Habit) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEvoPalette.current
    val haptic = LocalHapticFeedback.current
    val logState = habit.statusOn(selectedDateKey)
    val isDone = logState == HabitLogState.DONE
    val isPartial = logState == HabitLogState.PARTIAL
    val isSkipped = logState == HabitLogState.SKIP
    val isLoggedActive = logState != HabitLogState.NONE

    val streakCount = remember(habit.completedDates, habit.partialDates, habit.skippedDates) {
        StreakCalculator.calculateHabitStreak(habit)
    }
    val habitColor = remember(habit.color) { parseHexColor(habit.color, palette.accentPrimary) }

    // 3D Staggered Entrance Animation (popIn3D: 480ms + 55ms stagger)
    val enterAlpha = remember(staggerKey, habit.id) { Animatable(0f) }
    val enterTransY = remember(staggerKey, habit.id) { Animatable(24f) }
    val enterRotX = remember(staggerKey, habit.id) { Animatable(-10f) }
    val enterScale = remember(staggerKey, habit.id) { Animatable(0.94f) }

    LaunchedEffect(staggerKey, habit.id) {
        delay((index * 55L).coerceAtMost(350L))
        enterAlpha.animateTo(1f, tween(340, easing = EaseOutSnappyEasing))
    }
    LaunchedEffect(staggerKey, habit.id) {
        delay((index * 55L).coerceAtMost(350L))
        enterTransY.animateTo(
            targetValue = 0f,
            animationSpec = keyframes {
                durationMillis = 480
                20f at 0
                -3f at 312
                0f at 480
            }
        )
    }
    LaunchedEffect(staggerKey, habit.id) {
        delay((index * 55L).coerceAtMost(350L))
        enterRotX.animateTo(
            targetValue = 0f,
            animationSpec = keyframes {
                durationMillis = 480
                -10f at 0
                2f at 312
                0f at 480
            }
        )
    }
    LaunchedEffect(staggerKey, habit.id) {
        delay((index * 55L).coerceAtMost(350L))
        enterScale.animateTo(
            targetValue = 1f,
            animationSpec = keyframes {
                durationMillis = 480
                0.94f at 0
                1.015f at 312
                1.0f at 480
            }
        )
    }

    // Completion Card Pulse + Diagonal Sheen Sweep + 3D Icon Flip + Streak Pop
    val cardPulseY = remember { Animatable(0f) }
    val cardPulseScale = remember { Animatable(1f) }
    val cardSheenX = remember { Animatable(-1.2f) }
    val iconFlipY = remember { Animatable(0f) }
    val iconFlipScale = remember { Animatable(1f) }
    val streakPopScale = remember { Animatable(1f) }

    LaunchedEffect(isJustCompleted, isJustToggled, logState) {
        if (isJustCompleted && isJustToggled) {
            cardPulseY.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 550
                    0f at 0
                    -8f at 220
                    2f at 412
                    0f at 550
                }
            )
        }
    }
    LaunchedEffect(isJustCompleted, isJustToggled, logState) {
        if (isJustCompleted && isJustToggled) {
            cardPulseScale.animateTo(
                targetValue = 1f,
                animationSpec = keyframes {
                    durationMillis = 550
                    1.0f at 0
                    1.022f at 220
                    0.995f at 412
                    1.0f at 550
                }
            )
        }
    }
    LaunchedEffect(isJustCompleted, isJustToggled, logState) {
        if (isJustCompleted && isJustToggled) {
            cardSheenX.snapTo(-1.2f)
            cardSheenX.animateTo(
                targetValue = 1.6f,
                animationSpec = tween(durationMillis = 680, easing = EaseOutSnappyEasing)
            )
        }
    }
    LaunchedEffect(isJustCompleted, isJustToggled, logState) {
        if (isJustCompleted && isJustToggled) {
            iconFlipY.snapTo(0f)
            iconFlipY.animateTo(
                targetValue = 360f,
                animationSpec = tween(durationMillis = 580, easing = EaseOutSnappyEasing)
            )
        }
    }
    LaunchedEffect(isJustCompleted, isJustToggled, logState) {
        if (isJustCompleted && isJustToggled) {
            iconFlipScale.animateTo(
                targetValue = 1f,
                animationSpec = keyframes {
                    durationMillis = 580
                    0.82f at 0
                    1.22f at 261
                    1.06f at 435
                    1.0f at 580
                }
            )
        }
    }
    LaunchedEffect(isJustCompleted, isJustToggled, logState) {
        if (isJustCompleted && isJustToggled) {
            streakPopScale.animateTo(
                targetValue = 1f,
                animationSpec = keyframes {
                    durationMillis = 500
                    0.85f at 0
                    1.18f at 250
                    1.0f at 500
                }
            )
        }
    }

    var checkCenterOffset by remember { mutableStateOf(Offset.Zero) }
    val isTimerRunning = goalTimerState?.isRunning == true

    Box(
        modifier = modifier
            .graphicsLayer {
                alpha = enterAlpha.value
                translationY = enterTransY.value + cardPulseY.value
                rotationX = enterRotX.value
                scaleX = enterScale.value * cardPulseScale.value
                scaleY = enterScale.value * cardPulseScale.value
                cameraDistance = 14f * density
            }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isTightCard = maxWidth < 310.dp
            NeuCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("habit_card_${habit.id}"),
                elevation = 4.dp,
                borderColorOverride = when {
                    isTimerRunning -> habitColor.copy(alpha = 0.75f)
                    isDone -> habitColor.copy(alpha = 0.45f)
                    isPartial -> palette.accentAmber.copy(alpha = 0.65f)
                    isJustCompleted && isJustToggled -> habitColor.copy(alpha = 0.55f)
                    else -> null
                },
                contentPadding = PaddingValues(if (isTightCard) 12.dp else 15.dp)
            ) {
                // Clean Minimalist Horizontal Habit Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isTightCard) 10.dp else 12.dp)
                ) {
                    HabitCategoryIconPad(
                        iconName = habit.icon,
                        habitColor = habitColor,
                        logState = logState,
                        flipY = iconFlipY.value,
                        flipScale = iconFlipScale.value,
                        padSize = if (isTightCard) 40.dp else 44.dp
                    )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .combinedClickable(
                            onClick = { onCycleHabitState(habit, false, checkCenterOffset) },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onCycleHabitState(habit, true, checkCenterOffset)
                            }
                        )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = habit.title,
                            color = palette.textPrimary.copy(
                                alpha = when {
                                    isDone -> 0.72f
                                    isSkipped -> 0.56f
                                    else -> 1f
                                }
                            ),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isPartial || isSkipped) {
                            HabitStateMicroChip(logState = logState)
                        }
                    }

                    val cleanNote = habit.subtitle.trim()
                    if (cleanNote.isNotEmpty() && !cleanNote.equals("Daily consistency goal", ignoreCase = true)) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = cleanNote,
                            color = palette.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    HabitStreakAndMiniDotsRow(
                        habit = habit,
                        streakCount = streakCount,
                        habitColor = habitColor,
                        weekDays = weekDays,
                        selectedDateKey = selectedDateKey,
                        streakScale = streakPopScale.value,
                        goalTimerState = goalTimerState,
                        onToggleGoalTimer = { onToggleGoalTimer(habit) },
                        onOpenGoalTimerModal = { onOpenGoalTimerModal(habit) }
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (manageMode) {
                        NeuCircleButton(
                            onClick = { onDeleteHabit(habit) },
                            size = 36.dp,
                            modifier = Modifier.testTag("delete_habit_${habit.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete ${habit.title}",
                                tint = palette.accentFlame,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier.onGloballyPositioned { coords ->
                            val pos = coords.positionInRoot()
                            checkCenterOffset = Offset(
                                pos.x + coords.size.width / 2f,
                                pos.y + coords.size.height / 2f
                            )
                        }
                    ) {
                        NeuCheckButton(
                            logState = logState,
                            justToggled = isJustToggled,
                            accentColor = habitColor,
                            onClick = { onCycleHabitState(habit, false, checkCenterOffset) },
                            onLongClick = { onCycleHabitState(habit, true, checkCenterOffset) },
                            modifier = Modifier.testTag("check_habit_${habit.id}")
                        )
                    }
                }
            }

                    // Card Completion Diagonal Sheen Sweep Overlay
                    if (isLoggedActive && cardSheenX.value > -1.1f && cardSheenX.value < 1.5f) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val xCenter = size.width * cardSheenX.value
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.48f),
                                        Color.Transparent
                                    ),
                                    start = Offset(xCenter - 90f, 0f),
                                    end = Offset(xCenter + 90f, size.height)
                                )
                            )
                        }
                    }
            }
        }
    }
}

@Composable
private fun HabitStateMicroChip(logState: HabitLogState) {
    val palette = LocalEvoPalette.current
    val (label, tint) = when (logState) {
        HabitLogState.PARTIAL -> "PARTIAL" to palette.accentAmber
        HabitLogState.SKIP -> "REST" to palette.textSecondary
        else -> return
    }
    NeuInsetBox(
        cornerRadius = 999.dp,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            color = tint,
            fontSize = 8.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
private fun HabitCategoryIconPad(
    iconName: String,
    habitColor: Color,
    logState: HabitLogState,
    flipY: Float,
    flipScale: Float,
    padSize: androidx.compose.ui.unit.Dp = 44.dp
) {
    val palette = LocalEvoPalette.current
    val shape = RoundedCornerShape(14.dp)
    val iconTint = when (logState) {
        HabitLogState.PARTIAL -> palette.accentAmber
        HabitLogState.SKIP -> palette.textSecondary
        else -> habitColor
    }
    val padBg = when (logState) {
        HabitLogState.DONE -> habitColor.copy(alpha = 0.15f)
        HabitLogState.PARTIAL -> Color(0xFFFEF3C7)
        HabitLogState.SKIP -> palette.bgSubtle
        HabitLogState.NONE -> habitColor.copy(alpha = 0.11f)
    }
    val padBorder = when (logState) {
        HabitLogState.DONE -> habitColor.copy(alpha = 0.35f)
        HabitLogState.PARTIAL -> palette.accentAmber.copy(alpha = 0.45f)
        HabitLogState.SKIP -> palette.controlBorder
        HabitLogState.NONE -> habitColor.copy(alpha = 0.28f)
    }

    Box(
        modifier = Modifier
            .size(padSize)
            .graphicsLayer {
                rotationY = flipY
                scaleX = flipScale
                scaleY = flipScale
                cameraDistance = 12f * density
            }
            .clip(shape)
            .background(padBg, shape)
            .border(BorderStroke(1.2.dp, padBorder), shape),
        contentAlignment = Alignment.Center
    ) {
        HabitIcon(
            iconName = iconName,
            tint = iconTint,
            modifier = Modifier.size(19.dp),
            contentDescription = null
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HabitStreakAndMiniDotsRow(
    habit: Habit,
    streakCount: Int,
    habitColor: Color,
    weekDays: List<Date>,
    selectedDateKey: String,
    streakScale: Float,
    goalTimerState: GoalTimerState?,
    onToggleGoalTimer: () -> Unit,
    onOpenGoalTimerModal: () -> Unit
) {
    val palette = LocalEvoPalette.current
    val isRunning = goalTimerState?.isRunning == true
    val timerDisplayText = if (goalTimerState != null &&
        (goalTimerState.isRunning || goalTimerState.remainingSeconds < goalTimerState.totalSeconds)
    ) {
        goalTimerState.formattedRemaining()
    } else {
        "${habit.timerMinutes}m"
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // 1. Streak Badge
        NeuInsetBox(
            modifier = Modifier
                .align(Alignment.CenterVertically)
                .graphicsLayer {
                    scaleX = streakScale
                    scaleY = streakScale
                },
            cornerRadius = 999.dp,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LocalFireDepartment,
                    contentDescription = null,
                    tint = if (streakCount > 0) palette.accentFlame else palette.textMuted,
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = "${streakCount}d",
                    fontFamily = JetBrainsMonoFontFamily,
                    color = if (streakCount > 0) palette.accentFlame else palette.textMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 2. Interactive Per-Goal Focus Timer Button (Start / Pause Live Countdown)
        NeuPillButton(
            onClick = onToggleGoalTimer,
            isActive = isRunning,
            cornerRadius = 999.dp,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            modifier = Modifier
                .align(Alignment.CenterVertically)
                .testTag("goal_timer_button_${habit.id}")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isRunning) "Pause Goal Timer" else "Start Goal Timer",
                    tint = if (isRunning) habitColor else palette.accentPrimary,
                    modifier = Modifier.size(11.dp)
                )
                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = null,
                    tint = if (isRunning) habitColor else palette.textSecondary,
                    modifier = Modifier.size(10.dp)
                )
                Text(
                    text = timerDisplayText,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = if (isRunning) habitColor else palette.textPrimary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // 3. Per-Goal Timer Notification Schedule Button
        NeuPillButton(
            onClick = onOpenGoalTimerModal,
            isActive = habit.reminderEnabled,
            cornerRadius = 999.dp,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            modifier = Modifier
                .align(Alignment.CenterVertically)
                .testTag("goal_alert_button_${habit.id}")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = if (habit.reminderEnabled) {
                        Icons.Default.NotificationsActive
                    } else {
                        Icons.Default.NotificationsOff
                    },
                    contentDescription = "Configure Goal Timer & Notification",
                    tint = if (habit.reminderEnabled) palette.accentSecondary else palette.textMuted,
                    modifier = Modifier.size(10.dp)
                )
                Text(
                    text = if (habit.reminderEnabled) habit.formattedReminderTime() else "Alert Off",
                    fontFamily = JetBrainsMonoFontFamily,
                    color = if (habit.reminderEnabled) palette.accentSecondary else palette.textMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 4. 7-Day Mini Dots (Done = Solid, Partial = Amber, Skip = Hollow Ring, None = Muted)
        Row(
            modifier = Modifier.align(Alignment.CenterVertically),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            weekDays.forEach { d ->
                val k = DateUtils.formatDateKey(d)
                val dayState = habit.statusOn(k)
                val isSel = k == selectedDateKey
                val dotColor = when (dayState) {
                    HabitLogState.DONE -> habitColor
                    HabitLogState.PARTIAL -> palette.accentAmber
                    HabitLogState.SKIP -> Color.Transparent
                    HabitLogState.NONE -> palette.textMuted.copy(alpha = 0.25f)
                }
                Box(
                    modifier = Modifier
                        .size(if (isSel) 8.dp else 6.dp)
                        .clip(CircleShape)
                        .background(color = dotColor, shape = CircleShape)
                        .then(
                            when {
                                isSel -> Modifier.border(BorderStroke(1.2.dp, palette.accentPrimary), CircleShape)
                                dayState == HabitLogState.SKIP -> Modifier.border(
                                    BorderStroke(1.1.dp, palette.textSecondary.copy(alpha = 0.7f)),
                                    CircleShape
                                )
                                else -> Modifier
                            }
                        )
                )
            }
        }
    }
}

@Composable
fun EmptyHabitsCard(
    isEmptyAll: Boolean,
    activeFilter: HabitFilter,
    onAddFirstHabit: () -> Unit,
    onResetFilter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEvoPalette.current

    NeuCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isEmptyAll) {
                Image(
                    painter = painterResource(id = R.drawable.ill_empty_habits),
                    contentDescription = "Start your first habit",
                    modifier = Modifier.size(108.dp)
                )
                Text(
                    text = "Plant your first habit",
                    color = palette.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                NeuPillButton(
                    onClick = onAddFirstHabit,
                    backgroundBrush = Brush.linearGradient(
                        listOf(palette.accentPrimary, palette.accentSecondary)
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "New Habit",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            } else {
                Image(
                    painter = painterResource(id = R.drawable.ill_empty_habits),
                    contentDescription = null,
                    modifier = Modifier.size(72.dp)
                )
                Text(
                    text = "No ${if (activeFilter == HabitFilter.DONE) "logged" else "pending"} goals",
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                NeuPillButton(
                    onClick = onResetFilter,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Show All",
                        color = palette.accentPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
