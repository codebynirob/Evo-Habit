package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalEvoPalette
import kotlinx.coroutines.launch

@Composable
fun BottomDockBar(
    isTodaySelected: Boolean,
    allCompletedForDay: Boolean,
    manageMode: Boolean,
    onSelectToday: (Offset) -> Unit,
    onCheckAll: (Offset) -> Unit,
    onOpenNewHabit: (Offset) -> Unit,
    onToggleManage: (Offset) -> Unit,
    onOpenSettings: (Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEvoPalette.current
    val scope = rememberCoroutineScope()

    val infiniteTransition = rememberInfiniteTransition(label = "dockInfinite")
    val fabLevitateY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fabFloat"
    )
    val auraScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fabAura"
    )
    val dockSheenProgress by infiniteTransition.animateFloat(
        initialValue = -1.3f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dockSheen"
    )

    val fabSpin = remember { Animatable(0f) }
    var fabCenterOffset by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        val isCompactWidth = maxWidth < 340.dp
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp),
            contentAlignment = Alignment.Center
        ) {
            // Base Dock Card
            NeuCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26.dp,
                elevation = 8.dp,
                contentPadding = PaddingValues(horizontal = if (isCompactWidth) 4.dp else 8.dp, vertical = 7.dp)
            ) {
                // Contained Ambient Sheen Wave Layer
                Canvas(modifier = Modifier.matchParentSize()) {
                    if (dockSheenProgress < 1.5f) {
                        val x = size.width * dockSheenProgress
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = if (palette.isDark) 0.07f else 0.28f),
                                    Color.Transparent
                                ),
                                start = Offset(x - 80f, 0f),
                                end = Offset(x + 80f, size.height)
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // 1. Today
                    DockNavItem(
                        icon = Icons.Default.Today,
                        label = "Today",
                        hasDot = isTodaySelected,
                        isActive = false,
                        activeColor = palette.accentPrimary,
                        dotColor = palette.accentPrimary,
                        onClick = onSelectToday,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dock_today_button")
                    )

                    // 2. Check All
                    DockNavItem(
                        icon = Icons.Default.DoneAll,
                        label = "Check All",
                        hasDot = allCompletedForDay,
                        isActive = allCompletedForDay,
                        activeColor = palette.accentSecondary,
                        dotColor = palette.accentSecondary,
                        onClick = onCheckAll,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dock_check_all_button")
                    )

                    // 3. Spacer for the unclipped protruding center + button
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.height(26.dp))
                        Text(
                            text = "NEW",
                            color = palette.accentPrimary.copy(alpha = 0.8f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp
                        )
                    }

                    // 4. Manage Mode
                    DockNavItem(
                        icon = Icons.Default.Tune,
                        label = "Manage",
                        hasDot = manageMode,
                        isActive = manageMode,
                        activeColor = palette.accentFlame,
                        dotColor = palette.accentFlame,
                        onClick = onToggleManage,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dock_manage_button")
                    )

                    // 5. Settings
                    DockNavItem(
                        icon = Icons.Default.Settings,
                        label = "Settings",
                        hasDot = false,
                        isActive = false,
                        activeColor = palette.accentPrimary,
                        dotColor = palette.accentPrimary,
                        isGearSpin = true,
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dock_settings_button")
                    )
                }
            }

            // Protruding Unclipped Center Neumorphic + FAB Crown
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-20).dp)
                    .graphicsLayer {
                        translationY = fabLevitateY
                    }
                    .onGloballyPositioned { coords ->
                        val pos = coords.positionInRoot()
                        fabCenterOffset = Offset(
                            pos.x + coords.size.width / 2f,
                            pos.y + coords.size.height / 2f
                        )
                    }
            ) {
                // Pulsing Halo Ring behind the + FAB (GPU graphicsLayer scale)
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .graphicsLayer {
                            scaleX = auraScale
                            scaleY = auraScale
                        }
                        .clip(CircleShape)
                        .background(
                            brush = Brush.linearGradient(
                                listOf(
                                    palette.accentPrimary.copy(alpha = 0.25f),
                                    palette.accentSecondary.copy(alpha = 0.25f)
                                )
                            ),
                            shape = CircleShape
                        )
                )

                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val crownScale by animateFloatAsState(
                    targetValue = if (isPressed) 0.88f else 1f,
                    animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
                    label = "fabCrownPress"
                )

                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .graphicsLayer {
                            scaleX = crownScale
                            scaleY = crownScale
                        }
                        .testTag("dock_add_habit_button")
                        .shadow(
                            elevation = 6.dp,
                            shape = CircleShape,
                            ambientColor = palette.shadowDark,
                            spotColor = palette.shadowDark
                        )
                        .clip(CircleShape)
                        .background(palette.bgElevated, CircleShape)
                        .border(BorderStroke(1.2.dp, palette.controlBorder), CircleShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = {
                                scope.launch {
                                    fabSpin.snapTo(0f)
                                    fabSpin.animateTo(
                                        targetValue = 180f,
                                        animationSpec = keyframes {
                                            durationMillis = 560
                                            0f at 0
                                            195f at 280
                                            180f at 560
                                        }
                                    )
                                }
                                onOpenNewHabit(fabCenterOffset)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                brush = Brush.linearGradient(
                                    listOf(palette.accentPrimary, palette.accentSecondary)
                                ),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add New Habit",
                            tint = Color.White,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    rotationZ = fabSpin.value
                                }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DockNavItem(
    icon: ImageVector,
    label: String,
    hasDot: Boolean,
    isActive: Boolean,
    activeColor: Color,
    dotColor: Color,
    isGearSpin: Boolean = false,
    onClick: (Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEvoPalette.current
    val scope = rememberCoroutineScope()
    val bounceAnim = remember { Animatable(0f) }
    val spinAnim = remember { Animatable(0f) }
    var itemCenter by remember { mutableStateOf(Offset.Zero) }

    val shape = RoundedCornerShape(16.dp)
    val tint = if (hasDot || isActive) activeColor else palette.textSecondary

    Box(
        modifier = modifier
            .clip(shape)
            .then(
                if (isActive) {
                    Modifier.neuRecessed(palette = palette, cornerRadius = 16.dp)
                } else {
                    Modifier
                }
            )
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                itemCenter = Offset(pos.x + coords.size.width / 2f, pos.y + 10f)
            }
            .clickable {
                scope.launch {
                    if (isGearSpin) {
                        spinAnim.snapTo(0f)
                        spinAnim.animateTo(
                            targetValue = 180f,
                            animationSpec = keyframes {
                                durationMillis = 560
                                0f at 0
                                195f at 336
                                180f at 560
                            }
                        )
                    } else {
                        bounceAnim.snapTo(0f)
                        bounceAnim.animateTo(
                            targetValue = 0f,
                            animationSpec = keyframes {
                                durationMillis = 520
                                0f at 0
                                -10f at 208
                                2f at 390
                                0f at 520
                            }
                        )
                    }
                }
                onClick(itemCenter)
            }
            .padding(vertical = 6.dp, horizontal = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer {
                        translationY = bounceAnim.value
                        rotationZ = spinAnim.value
                    }
            )
            Text(
                text = label,
                color = tint,
                fontSize = 10.sp,
                fontWeight = if (hasDot || isActive) FontWeight.ExtraBold else FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .scale(if (hasDot) 1f else 0f)
                    .clip(CircleShape)
                    .background(dotColor, CircleShape)
            )
        }
    }
}
