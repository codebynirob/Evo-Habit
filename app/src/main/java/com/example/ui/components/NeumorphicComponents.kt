package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.example.model.HabitLogState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EvoThemePalette
import com.example.ui.theme.LocalEvoPalette

val SpringSnappyEasing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1.0f)
val EaseOutSnappyEasing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)

fun Modifier.neuExtruded(
    palette: EvoThemePalette,
    cornerRadius: Dp = palette.cardCornerRadius,
    elevation: Dp = 6.dp,
    isCircle: Boolean = false
): Modifier = this

fun Modifier.neuRecessed(
    palette: EvoThemePalette,
    cornerRadius: Dp = 16.dp,
    depth: Dp = 2.5.dp,
    isCircle: Boolean = false
): Modifier = this.drawBehind {
    val rPx = if (isCircle) size.minDimension / 2f else cornerRadius.toPx()
    drawRoundRect(
        color = palette.bgSubtle,
        size = size,
        cornerRadius = CornerRadius(rPx, rPx)
    )
}

@Composable
fun NeuCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp? = null,
    elevation: Dp = 4.dp,
    borderColorOverride: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalEvoPalette.current
    val radius = cornerRadius ?: palette.cardCornerRadius
    val shape = RoundedCornerShape(radius)
    val borderCol = borderColorOverride ?: palette.cardBorder

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation.coerceAtMost(8.dp),
                shape = shape,
                ambientColor = palette.shadowDark,
                spotColor = palette.shadowDark
            )
            .clip(shape)
            .background(color = palette.bgElevated, shape = shape)
            .border(BorderStroke(palette.borderWidth, borderCol), shape)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun NeuInsetBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    isCircle: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalEvoPalette.current
    val shape = if (isCircle) CircleShape else RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .clip(shape)
            .neuRecessed(palette = palette, cornerRadius = cornerRadius, isCircle = isCircle)
            .border(BorderStroke(palette.borderWidth, palette.cardBorder), shape)
            .padding(contentPadding),
        contentAlignment = contentAlignment,
        content = content
    )
}

@Composable
fun NeuCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    isPressedState: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalEvoPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val active = isPressed || isPressedState
    val scale by animateFloatAsState(
        targetValue = if (active) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "circleBtnScale"
    )

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .then(
                    if (active) {
                        Modifier
                            .clip(CircleShape)
                            .background(palette.bgSubtle, CircleShape)
                            .border(BorderStroke(1.2.dp, palette.accentPrimary.copy(alpha = 0.45f)), CircleShape)
                    } else {
                        Modifier
                            .shadow(
                                elevation = 2.dp,
                                shape = CircleShape,
                                ambientColor = palette.shadowDark,
                                spotColor = palette.shadowDark
                            )
                            .clip(CircleShape)
                            .background(palette.surfaceControl, CircleShape)
                            .border(BorderStroke(1.dp, palette.controlBorder), CircleShape)
                    }
                ),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

@Composable
fun NeuPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    cornerRadius: Dp? = null,
    backgroundBrush: Brush? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalEvoPalette.current
    val radius = cornerRadius ?: palette.smallCornerRadius
    val shape = RoundedCornerShape(radius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val active = isPressed || isActive

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else if (isActive) 0.98f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "pillBtnScale"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (backgroundBrush != null) {
                    Modifier
                        .shadow(
                            elevation = 3.dp,
                            shape = shape,
                            ambientColor = palette.shadowDark,
                            spotColor = palette.shadowDark
                        )
                        .clip(shape)
                        .background(brush = backgroundBrush, shape = shape)
                } else if (active) {
                    Modifier
                        .clip(shape)
                        .background(palette.accentPrimary.copy(alpha = 0.09f), shape)
                        .border(
                            BorderStroke(
                                1.3.dp,
                                if (isActive) palette.accentPrimary.copy(alpha = 0.65f) else palette.controlBorder
                            ),
                            shape
                        )
                } else {
                    Modifier
                        .clip(shape)
                        .background(palette.surfaceControl, shape)
                        .border(BorderStroke(1.dp, palette.controlBorder), shape)
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun NeuCheckButton(
    logState: com.example.model.HabitLogState,
    justToggled: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalEvoPalette.current
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val shape = RoundedCornerShape(15.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val isActiveState = logState != com.example.model.HabitLogState.NONE
    val popScale = remember { Animatable(1f) }
    val popRotation = remember { Animatable(0f) }
    val strokeProgress = remember { Animatable(if (isActiveState) 1f else 0.99f) }

    val fullPath = remember { Path() }
    val drawPath = remember { Path() }
    val pathMeasure = remember { PathMeasure() }

    LaunchedEffect(logState, justToggled) {
        if (justToggled) {
            popScale.animateTo(
                targetValue = 1f,
                animationSpec = keyframes {
                    durationMillis = 500
                    0.82f at 0
                    1.20f at 220
                    0.96f at 380
                    1.00f at 500
                }
            )
        }
    }

    LaunchedEffect(logState, justToggled) {
        if (justToggled) {
            popRotation.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 500
                    0f at 0
                    -6f at 220
                    3f at 380
                    0f at 500
                }
            )
        }
    }

    LaunchedEffect(logState, justToggled) {
        if (isActiveState && justToggled) {
            strokeProgress.snapTo(0f)
            strokeProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 400, easing = EaseOutSnappyEasing)
            )
        } else {
            strokeProgress.snapTo(1f)
        }
    }

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "checkPress"
    )

    val glyphScale by animateFloatAsState(
        targetValue = if (isActiveState) 1.08f else 0.86f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "checkInnerScale"
    )

    val partialTint = palette.accentAmber
    val skipTint = Color(0xFF475569)

    Box(
        modifier = modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = popScale.value * pressScale
                scaleY = popScale.value * pressScale
                rotationZ = popRotation.value
            }
            .then(
                when (logState) {
                    com.example.model.HabitLogState.DONE -> {
                        Modifier
                            .shadow(
                                elevation = 4.dp,
                                shape = shape,
                                ambientColor = accentColor.copy(alpha = 0.45f),
                                spotColor = accentColor.copy(alpha = 0.45f)
                            )
                            .clip(shape)
                            .background(
                                brush = Brush.linearGradient(
                                    listOf(accentColor, accentColor.copy(alpha = 0.86f))
                                ),
                                shape = shape
                            )
                            .border(BorderStroke(1.2.dp, accentColor), shape)
                    }
                    com.example.model.HabitLogState.PARTIAL -> {
                        Modifier
                            .clip(shape)
                            .background(Color(0xFFFEF3C7), shape)
                            .border(BorderStroke(1.8.dp, partialTint), shape)
                    }
                    com.example.model.HabitLogState.SKIP -> {
                        Modifier
                            .clip(shape)
                            .background(Color(0xFFE2E8F0), shape)
                            .border(BorderStroke(1.6.dp, skipTint.copy(alpha = 0.7f)), shape)
                    }
                    com.example.model.HabitLogState.NONE -> {
                        Modifier
                            .shadow(
                                elevation = 2.dp,
                                shape = shape,
                                ambientColor = palette.shadowDark,
                                spotColor = palette.shadowDark
                            )
                            .clip(shape)
                            .background(palette.surfaceControl, shape)
                            .border(BorderStroke(1.8.dp, accentColor.copy(alpha = 0.52f)), shape)
                    }
                }
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Checkbox,
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (onLongClick != null) onLongClick() else onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer {
                    scaleX = glyphScale
                    scaleY = glyphScale
                }
        ) {
            when (logState) {
                com.example.model.HabitLogState.DONE -> {
                    fullPath.reset()
                    fullPath.moveTo(size.width * 0.16f, size.height * 0.53f)
                    fullPath.lineTo(size.width * 0.42f, size.height * 0.78f)
                    fullPath.lineTo(size.width * 0.84f, size.height * 0.22f)

                    pathMeasure.setPath(fullPath, false)
                    drawPath.reset()
                    pathMeasure.getSegment(0f, pathMeasure.length * strokeProgress.value, drawPath, true)

                    drawPath(
                        path = drawPath,
                        color = Color.White,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                com.example.model.HabitLogState.PARTIAL -> {
                    val strokeW = 2.6.dp.toPx()
                    val inset = strokeW
                    val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                    drawArc(
                        color = partialTint.copy(alpha = 0.30f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                    val sweep = 180f * strokeProgress.value
                    drawArc(
                        color = partialTint,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = partialTint,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = true,
                        topLeft = Offset(size.width * 0.28f, size.height * 0.28f),
                        size = Size(size.width * 0.44f, size.height * 0.44f)
                    )
                }

                com.example.model.HabitLogState.SKIP -> {
                    val yMid = size.height * 0.5f
                    val startX = size.width * 0.18f
                    val endX = startX + (size.width * 0.64f) * strokeProgress.value
                    drawLine(
                        color = skipTint,
                        start = Offset(startX, yMid),
                        end = Offset(endX, yMid),
                        strokeWidth = 2.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = skipTint.copy(alpha = 0.45f),
                        radius = size.minDimension * 0.44f,
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }

                com.example.model.HabitLogState.NONE -> {
                    fullPath.reset()
                    fullPath.moveTo(size.width * 0.18f, size.height * 0.53f)
                    fullPath.lineTo(size.width * 0.43f, size.height * 0.76f)
                    fullPath.lineTo(size.width * 0.82f, size.height * 0.25f)
                    drawPath(
                        path = fullPath,
                        color = accentColor.copy(alpha = 0.62f),
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }
    }
}

fun getHabitIconVector(iconName: String): ImageVector {
    return when (iconName) {
        "fa-code" -> Icons.Default.Code
        "fa-graduation-cap" -> Icons.Default.School
        "fa-chess-knight" -> Icons.Default.Extension
        "fa-glass-water" -> Icons.Default.LocalDrink
        "fa-book-open" -> Icons.AutoMirrored.Filled.MenuBook
        "fa-dumbbell" -> Icons.Default.FitnessCenter
        "fa-spa" -> Icons.Default.Spa
        "fa-person-running" -> Icons.Default.DirectionsRun
        "fa-apple-whole" -> Icons.Default.Restaurant
        "fa-moon" -> Icons.Default.DarkMode
        "fa-pen-nib" -> Icons.Default.Edit
        "fa-language", "fa-Language" -> Icons.Default.Translate
        "fa-sun" -> Icons.Default.LightMode
        "fa-sliders" -> Icons.Default.Tune
        "fa-wand-magic-sparkles", "fa-sparkles" -> Icons.Default.Bolt
        "fa-cloud" -> Icons.Default.Cloud
        "fa-bolt" -> Icons.Default.Bolt
        "fa-minus" -> Icons.Default.Remove
        "fa-fire-flame-simple", "fa-fire", "fa-fire-flame-curved" -> Icons.Default.LocalFireDepartment
        "fa-table-cells-large" -> Icons.Default.GridView
        "fa-vr-cardboard" -> Icons.Default.ViewInAr
        "fa-trophy" -> Icons.Default.EmojiEvents
        "fa-circle-check", "fa-check" -> Icons.Default.CheckCircle
        "fa-check-double" -> Icons.Default.DoneAll
        "fa-trash-can" -> Icons.Default.Delete
        "fa-triangle-exclamation" -> Icons.Default.Warning
        "fa-volume-high" -> Icons.Default.VolumeUp
        "fa-volume-xmark" -> Icons.Default.VolumeOff
        "fa-star" -> Icons.Default.Star
        "fa-gear" -> Icons.Default.Settings
        "fa-calendar-day" -> Icons.Default.Today
        "fa-palette" -> Icons.Default.Palette
        "fa-database" -> Icons.Default.Storage
        "fa-circle-question" -> Icons.Default.HelpOutline
        "fa-bell" -> Icons.Default.Notifications
        "fa-seedling" -> Icons.Default.SelfImprovement
        else -> Icons.Default.Check
    }
}

@Composable
fun HabitIcon(
    iconName: String,
    tint: Color,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    Icon(
        imageVector = getHabitIconVector(iconName),
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier
    )
}
