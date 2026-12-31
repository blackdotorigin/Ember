package com.ember.streaks.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.ember.streaks.domain.model.HabitAccent
import kotlinx.coroutines.flow.first
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private const val MAX_PARTICLES = 56
private const val GRAVITY_PX_PER_SEC2 = 980f
private const val MAX_DT = 0.032f

/**
 * Zero-GC, 120Hz-native particle burst engine driven by `withFrameNanos`.
 * Touches pass straight through and the frame loop stops cleanly at idle (0% CPU).
 */
@Composable
fun ParticleBurstOverlay(
    triggerId: Long,
    accent: HabitAccent,
    modifier: Modifier = Modifier
) {
    val pool = remember { ParticlePool(MAX_PARTICLES) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var lastHandledTrigger by rememberSaveable { mutableLongStateOf(triggerId) }

    val palette = remember(accent) {
        arrayOf(
            Color(accent.startHex),
            Color(accent.endHex),
            Color(accent.glowHex),
            Color(0xFFFFFDF8),
            Color(0xFFFDE68A)
        )
    }

    LaunchedEffect(triggerId) {
        if (triggerId <= 0L || triggerId == lastHandledTrigger) return@LaunchedEffect
        val size = if (viewportSize.width > 0 && viewportSize.height > 0) {
            viewportSize
        } else {
            snapshotFlow { viewportSize }.first { it.width > 0 && it.height > 0 }
        }

        lastHandledTrigger = triggerId
        pool.spawnBurst(
            originX = size.width * 0.5f,
            originY = size.height * 0.42f,
            scaleFactor = (size.width / 1080f).coerceIn(0.75f, 1.35f),
            seed = triggerId * 31L + 7L
        )
        frameTick = frameTick + 1L

        var previousNanos = 0L
        while (pool.hasAlive) {
            withFrameNanos { nowNanos ->
                val dt = if (previousNanos == 0L) {
                    1f / 120f
                } else {
                    ((nowNanos - previousNanos) / 1_000_000_000f).coerceIn(0.001f, MAX_DT)
                }
                previousNanos = nowNanos
                pool.step(dt)
                frameTick = nowNanos
            }
        }
    }

    val diamondPath = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { viewportSize = it }
    ) {
        // Read frameTick purely in the Draw phase for zero-recomposition 120fps rendering
        if (frameTick == 0L && !pool.hasAlive) return@Canvas
        pool.draw(scope = this, palette = palette, diamondPath = diamondPath)
    }
}

private class ParticlePool(private val capacity: Int) {
    private val px = FloatArray(capacity)
    private val py = FloatArray(capacity)
    private val vx = FloatArray(capacity)
    private val vy = FloatArray(capacity)
    private val size = FloatArray(capacity)
    private val life = FloatArray(capacity)
    private val maxLife = FloatArray(capacity)
    private val rotation = FloatArray(capacity)
    private val vRot = FloatArray(capacity)
    private val drag = FloatArray(capacity)
    private val kind = IntArray(capacity)
    private val colorIdx = IntArray(capacity)

    @Volatile
    var hasAlive: Boolean = false
        private set

    fun spawnBurst(
        originX: Float,
        originY: Float,
        scaleFactor: Float,
        seed: Long
    ) {
        val rng = Random(seed)
        for (i in 0 until capacity) {
            val spreadAngle = if (i < capacity * 0.72f) {
                // Upward celebratory fountain fan
                (-PI * 0.92 + rng.nextDouble() * PI * 0.84).toFloat()
            } else {
                // Subtle full-circle ember scatter
                (rng.nextDouble() * PI * 2.0).toFloat()
            }
            val speedBase = if (i < capacity * 0.72f) {
                340f + rng.nextFloat() * 760f
            } else {
                180f + rng.nextFloat() * 440f
            }
            val speed = speedBase * scaleFactor

            px[i] = originX + (rng.nextFloat() - 0.5f) * 36f * scaleFactor
            py[i] = originY + (rng.nextFloat() - 0.5f) * 28f * scaleFactor
            vx[i] = cos(spreadAngle) * speed
            vy[i] = sin(spreadAngle) * speed - 120f * scaleFactor

            val particleKind = when {
                i % 5 == 0 -> 2 // diamond ember
                i % 2 == 0 -> 1 // ribbon confetti
                else -> 0       // glowing spark orb
            }
            kind[i] = particleKind
            size[i] = when (particleKind) {
                1 -> (10f + rng.nextFloat() * 11f) * scaleFactor
                2 -> (7f + rng.nextFloat() * 8f) * scaleFactor
                else -> (4.5f + rng.nextFloat() * 7f) * scaleFactor
            }
            val duration = 0.78f + rng.nextFloat() * 0.82f
            maxLife[i] = duration
            life[i] = duration
            rotation[i] = rng.nextFloat() * 360f
            vRot[i] = (rng.nextFloat() - 0.5f) * 620f
            drag[i] = if (particleKind == 1) 0.962f else 0.976f
            colorIdx[i] = rng.nextInt(5)
        }
        hasAlive = true
    }

    fun step(dt: Float) {
        var aliveCount = 0
        // Frame-rate independent damping factor normalized to 60Hz reference
        val frameScale = dt * 60f

        for (i in 0 until capacity) {
            val remaining = life[i]
            if (remaining <= 0f) continue

            val nextLife = remaining - dt
            if (nextLife <= 0f) {
                life[i] = 0f
                continue
            }
            life[i] = nextLife
            aliveCount++

            val damping = drag[i].pow(frameScale)
            vx[i] *= damping
            vy[i] = vy[i] * damping + GRAVITY_PX_PER_SEC2 * dt

            // Gentle flutter sway on ribbons
            val sway = if (kind[i] == 1) {
                sin((maxLife[i] - nextLife) * 11f + i) * 34f * dt
            } else {
                0f
            }

            px[i] += vx[i] * dt + sway
            py[i] += vy[i] * dt
            rotation[i] += vRot[i] * dt
        }
        hasAlive = aliveCount > 0
    }

    fun draw(
        scope: androidx.compose.ui.graphics.drawscope.DrawScope,
        palette: Array<Color>,
        diamondPath: Path
    ) {
        for (i in 0 until capacity) {
            val remaining = life[i]
            if (remaining <= 0f) continue

            val t = (remaining / maxLife[i]).coerceIn(0f, 1f)
            // Smooth cubic fade-out keeps sparks luminous early then wispy at end
            val alpha = t * t * (3f - 2f * t)
            val s = size[i] * (0.55f + 0.45f * t)
            val baseColor = palette[colorIdx[i]]
            val cx = px[i]
            val cy = py[i]

            when (kind[i]) {
                0 -> {
                    // Glowing spark orb with soft outer halo
                    scope.drawCircle(
                        color = baseColor.copy(alpha = alpha * 0.28f),
                        radius = s * 1.9f,
                        center = Offset(cx, cy)
                    )
                    scope.drawCircle(
                        color = baseColor.copy(alpha = alpha),
                        radius = s,
                        center = Offset(cx, cy)
                    )
                }

                1 -> {
                    // Spinning confetti ribbon
                    val ribbonW = s * 1.35f
                    val ribbonH = s * 0.48f
                    scope.rotate(degrees = rotation[i], pivot = Offset(cx, cy)) {
                        scope.drawRoundRect(
                            color = baseColor.copy(alpha = alpha),
                            topLeft = Offset(cx - ribbonW * 0.5f, cy - ribbonH * 0.5f),
                            size = Size(ribbonW, ribbonH),
                            cornerRadius = CornerRadius(ribbonH * 0.5f, ribbonH * 0.5f)
                        )
                    }
                }

                else -> {
                    // Crisp faceted diamond ember
                    diamondPath.rewind()
                    diamondPath.moveTo(cx, cy - s * 1.1f)
                    diamondPath.lineTo(cx + s * 0.72f, cy)
                    diamondPath.lineTo(cx, cy + s * 1.1f)
                    diamondPath.lineTo(cx - s * 0.72f, cy)
                    diamondPath.close()
                    scope.rotate(degrees = rotation[i], pivot = Offset(cx, cy)) {
                        scope.drawPath(
                            path = diamondPath,
                            color = baseColor.copy(alpha = alpha)
                        )
                    }
                }
            }
        }
    }
}
