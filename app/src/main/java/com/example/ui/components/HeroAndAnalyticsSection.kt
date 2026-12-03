package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core. animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.DateUtils
import com.example.model.Habit
import com.example.model.StreakCalculator
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEvoPalette
import java.util.Calendar
import java.util.Date

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EvoHeaderBar(
    isSyncingNow: Boolean,
    horizontalPadding: Dp = 18.dp,
    onSyncClick: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEvoPalette.current

    val syncSpinAngle = if (isSyncingNow) {
        val infiniteTransition = rememberInfiniteTransition(label = "headerSyncSpin")
        val angle by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "syncAngle"
        )
        angle
    } else {
        0f
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.accentPrimary, RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "EVO HABIT",
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.9.sp
                    )
                }

                Text(
                    text = DateUtils.formatHeaderDate(),
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .padding(horizontal = 2.dp)
                )

                NeuPillButton(
                    onClick = onSyncClick,
                    isActive = isSyncingNow,
                    cornerRadius = 999.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .testTag("header_offline_sync_button")
                ) {
                    val statusTint = if (isSyncingNow) palette.accentPrimary else palette.accentSecondary
                    val statusLabel = if (isSyncingNow) "Syncing" else "Offline Sync"
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (isSyncingNow) Icons.Default.Sync else Icons.Default.CloudDone,
                            contentDescription = "Offline Sync",
                            tint = statusTint,
                            modifier = Modifier
                                .size(12.dp)
                                .graphicsLayer {
                                    rotationZ = if (isSyncingNow) syncSpinAngle else 0f
                                }
                        )
                        Text(
                            text = statusLabel,
                            color = statusTint,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            Text(
                text = DateUtils.getGreetingTitle(),
                color = palette.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        NeuCircleButton(
            onClick = onOpenSettings,
            size = 42.dp,
            modifier = Modifier.testTag("header_settings_button")
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Open Settings",
                tint = palette.accentPrimary,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
fun HeroSummaryCard(
    habits: List<Habit>,
    selectedDateKey: String,
    overallStreak: Int,
    celebrateTrigger: Long,
    onSelectToday: () -> Unit,
    onCardPositioned: (Offset, Size) -> Unit,
    ringSize: Dp = 104.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalEvoPalette.current
    val totalHabits = habits.size
    val completedCount = habits.count { it.isCompletedOn(selectedDateKey) }
    val partialCount = habits.count { it.isPartialOn(selectedDateKey) }
    val skippedCount = habits.count { it.isSkippedOn(selectedDateKey) }
    val targetPct = StreakCalculator.calculateDayCompletionPercent(habits, selectedDateKey)

    val animatedPct by animateIntAsState(
        targetValue = targetPct,
        animationSpec = tween(durationMillis = 450, easing = EaseOutSnappyEasing),
        label = "dailyPctTicker"
    )
    val animatedStreak by animateIntAsState(
        targetValue = overallStreak,
        animationSpec = tween(durationMillis = 450, easing = EaseOutSnappyEasing),
        label = "overallStreakTicker"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = targetPct / 100f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow),
        label = "ringProgress"
    )

    // Ring Celebrate Pulse Animation (680ms)
    val celebrateScale = remember { Animatable(1f) }
    val celebrateRot = remember { Animatable(0f) }

    LaunchedEffect(celebrateTrigger) {
        if (celebrateTrigger > 0L) {
            celebrateScale.animateTo(
                targetValue = 1f,
                animationSpec = keyframes {
                    durationMillis = 680
                    1.0f at 0
                    1.12f at 272
                    0.97f at 510
                    1.0f at 680
                }
            )
        }
    }
    LaunchedEffect(celebrateTrigger) {
        if (celebrateTrigger > 0L) {
            celebrateRot.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 680
                    0f at 0
                    3f at 272
                    -2f at 510
                    0f at 680
                }
            )
        }
    }

    // Infinite animations: Liquid Wave Spin (7s), Flame Pulse (1.8s), Shimmer Sweep (2.8s)
    val infiniteTransition = rememberInfiniteTransition(label = "heroInfinite")
    val waveRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "liquidSpin"
    )
    val flamePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flamePulse"
    )
    val shimmerProgress by infiniteTransition.animateFloat(
        initialValue = -1.2f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "barShimmer"
    )

    val todayKey = DateUtils.getTodayKey()
    val isToday = selectedDateKey == todayKey
    val dayBannerText = if (isToday) {
        "Today's Goals"
    } else {
        DateUtils.formatHeaderDate(DateUtils.parseDateKey(selectedDateKey))
    }

    val motivationalText = when {
        totalHabits == 0 -> "Ready to start"
        targetPct == 100 -> "100% Complete!"
        targetPct >= 50 -> "Strong momentum"
        targetPct > 0 -> "In progress"
        else -> "Tap a habit below"
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isTightHero = maxWidth < 310.dp
        val responsiveRingSize = if (isTightHero) ringSize.coerceAtMost(78.dp) else ringSize
        val cardPad = if (isTightHero) 14.dp else 18.dp

        NeuCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hero_summary_card")
                .onGloballyPositioned { coords ->
                    onCardPositioned(
                        coords.positionInRoot(),
                        Size(coords.size.width.toFloat(), coords.size.height.toFloat())
                    )
                },
            contentPadding = PaddingValues(cardPad)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isTightHero) 12.dp else 16.dp)
            ) {
                // Left: Minimalist Circular Progress Gauge with Liquid Fill Wave
                val innerOrbSize = (responsiveRingSize - 24.dp).coerceAtLeast(54.dp)
                Box(
                    modifier = Modifier
                        .size(responsiveRingSize)
                        .graphicsLayer {
                            scaleX = celebrateScale.value
                            scaleY = celebrateScale.value
                            rotationZ = celebrateRot.value
                        },
                    contentAlignment = Alignment.Center
                ) {
                    NeuInsetBox(
                        modifier = Modifier.size(responsiveRingSize),
                        isCircle = true,
                        contentPadding = PaddingValues(8.dp)
                    ) {
                    // Inner Extruded Orb with Liquid Fill
                    Box(
                        modifier = Modifier
                            .size(innerOrbSize)
                            .neuExtruded(palette = palette, elevation = 3.dp, isCircle = true)
                            .clip(CircleShape)
                            .background(palette.bgElevated, CircleShape)
                            .border(BorderStroke(palette.borderWidth, palette.cardBorder), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        // Spinning Liquid Fill Wave
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val fillTop = size.height * (1f - animatedProgress)
                            rotate(degrees = waveRotation, pivot = Offset(size.width / 2f, fillTop + size.height * 0.65f)) {
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        listOf(
                                            palette.accentPrimary.copy(alpha = 0.18f),
                                            palette.accentSecondary.copy(alpha = 0.26f)
                                        )
                                    ),
                                    topLeft = Offset(-size.width * 0.5f, fillTop),
                                    size = Size(size.width * 2f, size.height * 2f),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                                        size.width * 0.78f,
                                        size.width * 0.78f
                                    )
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$animatedPct%",
                                fontFamily = JetBrainsMonoFontFamily,
                                color = palette.accentPrimary,
                                fontSize = if (responsiveRingSize < 90.dp) 14.sp else 17.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "DONE",
                                color = palette.textMuted,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        }
                    }
                }

                // SVG Progress Ring Circle Overlay
                Canvas(modifier = Modifier.size(responsiveRingSize)) {
                    val strokeW = 7.dp.toPx()
                    val diameter = size.minDimension - strokeW * 1.4f
                    val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                    val sweep = (360f * animatedProgress).coerceIn(0f, 360f)

                    if (sweep > 0.5f) {
                        drawArc(
                            brush = Brush.linearGradient(
                                colors = listOf(palette.accentPrimary, palette.accentSecondary),
                                start = Offset(0f, 0f),
                                end = Offset(size.width, size.height)
                            ),
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = Size(diameter, diameter),
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                }
            }

            // Right: Streak Stats & Selected Day Summary
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dayBannerText.uppercase(),
                        color = palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    // Overall Streak Badge
                    NeuInsetBox(
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = "Streak Flame",
                                tint = palette.accentFlame,
                                modifier = Modifier
                                    .size(14.dp)
                                    .graphicsLayer {
                                        val s = 1f + 0.18f * flamePhase
                                        scaleX = s
                                        scaleY = s
                                        rotationZ = -5f * flamePhase
                                    }
                            )
                            Text(
                                text = "${animatedStreak}d",
                                fontFamily = JetBrainsMonoFontFamily,
                                color = palette.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "STREAK",
                                color = palette.textMuted,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                val summaryHeadline = when {
                    partialCount > 0 && skippedCount > 0 ->
                        "$completedCount Done • $partialCount Partial • $skippedCount Rest"
                    partialCount > 0 ->
                        "$completedCount Done • $partialCount Partial"
                    skippedCount > 0 ->
                        "$completedCount of $totalHabits Done • $skippedCount Rest"
                    else ->
                        "$completedCount of $totalHabits Completed"
                }

                Text(
                    text = summaryHeadline,
                    color = palette.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Inset Linear Progress Bar with Luminous Shimmer
                NeuInsetBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp),
                    cornerRadius = 999.dp,
                    contentPadding = PaddingValues(2.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                            .clip(CircleShape)
                            .background(
                                brush = Brush.horizontalGradient(
                                    listOf(palette.accentPrimary, palette.accentSecondary)
                                ),
                                shape = CircleShape
                            )
                    ) {
                        if (animatedProgress > 0.05f) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val shimmerX = size.width * shimmerProgress
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.42f),
                                            Color.Transparent
                                        ),
                                        start = Offset(shimmerX - 40f, 0f),
                                        end = Offset(shimmerX + 40f, size.height)
                                    )
                                )
                            }
                        }
                    }
                }

                // Minimalist Micro-Status + Celebration SVG Badge + Jump Today Button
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
                        if (targetPct == 100 && totalHabits > 0) {
                            Image(
                                painter = painterResource(id = R.drawable.ill_celebrate_star),
                                contentDescription = "All Done",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = motivationalText,
                            color = if (targetPct == 100 && totalHabits > 0) palette.accentSecondary else palette.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (targetPct == 100 && totalHabits > 0) FontWeight.ExtraBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!isToday) {
                        Spacer(modifier = Modifier.width(6.dp))
                        NeuPillButton(
                            onClick = onSelectToday,
                            cornerRadius = 999.dp,
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "Today",
                                    color = palette.accentPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.RotateLeft,
                                    contentDescription = "Jump to Today",
                                    tint = palette.accentPrimary,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
fun WeekLogSelectorStrip(
    weekDays: List<Date>,
    habits: List<Habit>,
    selectedDateKey: String,
    onSelectDateKey: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEvoPalette.current
    val dayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val todayKey = DateUtils.getTodayKey()
    val totalHabits = habits.size

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "WEEK LOG SELECTOR",
                color = palette.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp
            )
            Text(
                text = DateUtils.formatWeekRange(weekDays),
                fontFamily = JetBrainsMonoFontFamily,
                color = palette.textMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            weekDays.forEachIndexed { idx, dateObj ->
                val key = DateUtils.formatDateKey(dateObj)
                val isSelected = key == selectedDateKey
                val isToday = key == todayKey
                val completedOnDay = habits.count { it.isCompletedOn(key) }
                val partialOnDay = habits.count { it.isPartialOn(key) }
                val pct = StreakCalculator.calculateDayCompletionPercent(habits, key)

                val bounceScale = remember(key) { Animatable(1f) }
                LaunchedEffect(isSelected) {
                    if (isSelected) {
                        bounceScale.animateTo(
                            targetValue = 0.98f,
                            animationSpec = keyframes {
                                durationMillis = 480
                                0.88f at 0
                                1.06f at 264
                                0.98f at 480
                            }
                        )
                    } else {
                        bounceScale.snapTo(1f)
                    }
                }

                val cal = Calendar.getInstance().apply { time = dateObj }
                val dayNum = cal.get(Calendar.DAY_OF_MONTH)

                val dotColor = when {
                    pct == 100 && totalHabits > 0 -> palette.accentSecondary
                    completedOnDay == 0 && partialOnDay > 0 -> palette.accentAmber
                    pct > 0 -> palette.accentPrimary
                    else -> palette.textMuted
                }

                val pillShape = RoundedCornerShape(16.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = bounceScale.value
                            scaleY = bounceScale.value
                        }
                        .testTag("day_pill_${dayNames.getOrElse(idx) { "day" }}")
                        .then(
                            if (isSelected) {
                                Modifier
                                    .shadow(
                                        elevation = 4.dp,
                                        shape = pillShape,
                                        ambientColor = palette.accentPrimary.copy(alpha = 0.25f),
                                        spotColor = palette.accentPrimary.copy(alpha = 0.25f)
                                    )
                                    .clip(pillShape)
                                    .background(palette.accentPrimary, pillShape)
                            } else {
                                Modifier
                                    .shadow(
                                        elevation = 2.dp,
                                        shape = pillShape,
                                        ambientColor = palette.shadowDark,
                                        spotColor = palette.shadowDark
                                    )
                                    .clip(pillShape)
                                    .background(palette.bgElevated, pillShape)
                                    .border(BorderStroke(palette.borderWidth, palette.cardBorder), pillShape)
                            }
                        )
                        .clickable { onSelectDateKey(key) }
                        .padding(vertical = 10.dp, horizontal = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = dayNames.getOrElse(idx) { "" }.uppercase(),
                            color = if (isSelected) Color.White.copy(alpha = 0.78f) else palette.textSecondary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Text(
                            text = dayNum.toString(),
                            fontFamily = JetBrainsMonoFontFamily,
                            color = if (isSelected) Color.White else palette.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        val resolvedDot = if (isSelected && pct == 0) Color.White else dotColor
                        Box(
                            modifier = Modifier
                                .size(if (isToday) 7.dp else 5.dp)
                                .clip(CircleShape)
                                .background(
                                    resolvedDot.copy(alpha = if (pct > 0 || isToday || isSelected) 1f else 0.35f)
                                )
                        )
                    }
                }
            }
        }
    }
}
