package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalEvoPalette
import com.example.ui.theme.parseHexColor
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class ParticleShape { STAR, CIRCLE, RIBBON }

class FxParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val size: Float,
    val shape: ParticleShape,
    var rotation: Float,
    val vRot: Float,
    val color: Color,
    var ageMs: Float = 0f,
    val durationMs: Float
)

@Immutable
data class FxRing(
    val x: Float,
    val y: Float,
    val color: Color,
    val ageMs: Float = 0f,
    val durationMs: Float = 560f,
    val maxRadius: Float = 135f
)

@Immutable
data class FloatingBadgeData(
    val id: Long,
    val xPx: Float,
    val yPx: Float,
    val text: String,
    val color: Color
)

@Immutable
data class ToastData(
    val id: Long,
    val message: String,
    val iconName: String,
    val color: Color
)

@Stable
class FxEngineState {
    val particles = mutableStateListOf<FxParticle>()
    val rings = mutableStateListOf<FxRing>()
    val floatingBadges = mutableStateListOf<FloatingBadgeData>()

    fun spawnBurst(xPx: Float, yPx: Float, colorHex: String, count: Int = 20) {
        if (particles.size > 140) {
            particles.removeRange(0, (particles.size - 100).coerceAtLeast(1))
        }
        val baseColor = parseHexColor(colorHex)
        rings.add(
            FxRing(
                x = xPx,
                y = yPx,
                color = baseColor
            )
        )
        val shapes = ParticleShape.entries
        for (i in 0 until count) {
            val angle = (2.0 * PI * i / count + (Random.nextDouble() - 0.5) * 0.35).toFloat()
            val speed = (180f + Random.nextFloat() * 260f)
            val pColor = when {
                i % 4 == 0 -> Color.White
                i % 3 == 0 -> Color(0xFFFDCB6E)
                else -> baseColor
            }
            particles.add(
                FxParticle(
                    x = xPx,
                    y = yPx,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed - 85f,
                    size = 9f + Random.nextFloat() * 8f,
                    shape = shapes[i % shapes.size],
                    rotation = Random.nextFloat() * 360f,
                    vRot = (Random.nextFloat() - 0.5f) * 380f,
                    color = pColor,
                    durationMs = 620f + Random.nextInt(280).toFloat()
                )
            )
        }
    }

    fun spawnFloatingBadge(xPx: Float, yPx: Float, text: String, colorHex: String) {
        floatingBadges.add(
            FloatingBadgeData(
                id = System.nanoTime(),
                xPx = xPx,
                yPx = yPx,
                text = text,
                color = parseHexColor(colorHex)
            )
        )
    }
}

@Composable
fun FxParticleOverlay(
    fxState: FxEngineState,
    toast: ToastData?,
    modifier: Modifier = Modifier
) {
    var frameTickNanos by remember { mutableLongStateOf(0L) }
    val reusableStarPath = remember { Path() }

    // Hardware VSYNC nanosecond-accurate loop (supports 60Hz, 90Hz, 120Hz, 144Hz, 165Hz displays)
    LaunchedEffect(fxState.particles.isNotEmpty(), fxState.rings.isNotEmpty()) {
        var lastFrameNanos = 0L
        while (fxState.particles.isNotEmpty() || fxState.rings.isNotEmpty()) {
            withFrameNanos { frameNanos ->
                val dtSeconds = if (lastFrameNanos == 0L) {
                    1f / 120f
                } else {
                    ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.002f, 0.033f)
                }
                val dtMs = dtSeconds * 1000f
                lastFrameNanos = frameNanos

                val ringIter = fxState.rings.listIterator()
                while (ringIter.hasNext()) {
                    val r = ringIter.next()
                    val nextAge = r.ageMs + dtMs
                    if (nextAge >= r.durationMs) {
                        ringIter.remove()
                    } else {
                        ringIter.set(r.copy(ageMs = nextAge))
                    }
                }

                val dragFactor = 0.95f.pow(dtSeconds * 60f)
                val pIter = fxState.particles.listIterator()
                while (pIter.hasNext()) {
                    val p = pIter.next()
                    p.ageMs += dtMs
                    if (p.ageMs >= p.durationMs) {
                        pIter.remove()
                    } else {
                        p.x += p.vx * dtSeconds
                        p.y += p.vy * dtSeconds
                        p.vx *= dragFactor
                        p.vy *= dragFactor
                        p.vy += 420f * dtSeconds
                        p.rotation += p.vRot * dtSeconds
                    }
                }
                frameTickNanos = frameNanos
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (fxState.particles.isNotEmpty() || fxState.rings.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Read frameTickNanos inside draw scope so only Canvas redraws at 120Hz+
                val tick = frameTickNanos
                if (tick >= 0L) {
                    fxState.rings.forEach { r ->
                        val t = (r.ageMs / r.durationMs).coerceIn(0f, 1f)
                        val ease = 1f - (1f - t).pow(3)
                        val radius = 24f + ease * (r.maxRadius - 24f)
                        drawCircle(
                            color = r.color.copy(alpha = ((1f - t) * 0.6f).coerceIn(0f, 1f)),
                            radius = radius,
                            center = Offset(r.x, r.y),
                            style = Stroke(width = (8f * (1f - t)).coerceAtLeast(1f))
                        )
                    }

                    fxState.particles.forEach { p ->
                        val t = (p.ageMs / p.durationMs).coerceIn(0f, 1f)
                        val scale = (1f - t.pow(2) * 0.7f).coerceAtLeast(0.1f)
                        val alpha = (1f - t.pow(1.6f)).coerceIn(0f, 1f)
                        val col = p.color.copy(alpha = alpha)

                        when (p.shape) {
                            ParticleShape.CIRCLE -> {
                                drawCircle(
                                    color = col,
                                    radius = p.size * scale,
                                    center = Offset(p.x, p.y)
                                )
                            }
                            ParticleShape.RIBBON -> {
                                rotate(degrees = p.rotation, pivot = Offset(p.x, p.y)) {
                                    val w = p.size * 2.1f * scale
                                    val h = p.size * 0.95f * scale
                                    drawRect(
                                        color = col,
                                        topLeft = Offset(p.x - w / 2f, p.y - h / 2f),
                                        size = Size(w, h)
                                    )
                                }
                            }
                            ParticleShape.STAR -> {
                                rotate(degrees = p.rotation, pivot = Offset(p.x, p.y)) {
                                    val starRadius = p.size * 1.45f * scale
                                    val innerRadius = starRadius * 0.42f
                                    reusableStarPath.reset()
                                    for (i in 0 until 4) {
                                        val outerAngle = (i * PI / 2.0).toFloat()
                                        val innerAngle = ((i + 0.5) * PI / 2.0).toFloat()
                                        val ox = p.x + cos(outerAngle) * starRadius
                                        val oy = p.y + sin(outerAngle) * starRadius
                                        val ix = p.x + cos(innerAngle) * innerRadius
                                        val iy = p.y + sin(innerAngle) * innerRadius
                                        if (i == 0) {
                                            reusableStarPath.moveTo(ox, oy)
                                        } else {
                                            reusableStarPath.lineTo(ox, oy)
                                        }
                                        reusableStarPath.lineTo(ix, iy)
                                    }
                                    reusableStarPath.close()
                                    drawPath(path = reusableStarPath, color = col)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating Streak Badges (+1 (Xd))
        fxState.floatingBadges.forEach { badge ->
            FloatingStreakBadgeItem(
                badge = badge,
                onFinished = { fxState.floatingBadges.remove(badge) }
            )
        }

        // Top Tactile Toast Banner
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 14.dp, start = 16.dp, end = 16.dp)
        ) {
            AnimatedVisibility(
                visible = toast != null,
                enter = fadeIn(tween(220)) + slideInVertically(tween(220)) { -it / 2 },
                exit = fadeOut(tween(220)) + slideOutVertically(tween(220)) { -it / 2 }
            ) {
                toast?.let { t ->
                    val palette = LocalEvoPalette.current
                    NeuCard(
                        cornerRadius = 16.dp,
                        elevation = 5.dp,
                        contentPadding = PaddingValues(
                            horizontal = 16.dp,
                            vertical = 10.dp
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HabitIcon(
                                iconName = t.iconName,
                                tint = t.color,
                                modifier = Modifier.size(16.dp),
                                contentDescription = null
                            )
                            Text(
                                text = t.message,
                                color = palette.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingStreakBadgeItem(
    badge: FloatingBadgeData,
    onFinished: () -> Unit
) {
    val density = LocalDensity.current
    val progress = remember { Animatable(0f) }

    LaunchedEffect(badge.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 880, easing = EaseOutSnappyEasing)
        )
        delay(20)
        onFinished()
    }

    Box(
        modifier = Modifier
            .offset {
                val p = progress.value
                val startY = 6.dp.toPx()
                val endY = (-42).dp.toPx()
                val yOffsetPx = startY + (endY - startY) * p
                IntOffset(
                    x = (badge.xPx - 48.dp.toPx()).roundToInt(),
                    y = (badge.yPx + yOffsetPx - 20.dp.toPx()).roundToInt()
                )
            }
            .graphicsLayer {
                val p = progress.value
                alpha = when {
                    p < 0.25f -> (p / 0.25f).coerceIn(0f, 1f)
                    else -> (1f - (p - 0.25f) / 0.75f).coerceIn(0f, 1f)
                }
                val s = when {
                    p < 0.25f -> 0.7f + (0.4f * (p / 0.25f))
                    else -> 1.1f - (0.15f * ((p - 0.25f) / 0.75f))
                }
                scaleX = s
                scaleY = s
            }
    ) {
        NeuCard(
            cornerRadius = 999.dp,
            elevation = 3.dp,
            contentPadding = PaddingValues(
                horizontal = 10.dp,
                vertical = 4.dp
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LocalFireDepartment,
                    contentDescription = null,
                    tint = badge.color,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = badge.text,
                    color = badge.color,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
