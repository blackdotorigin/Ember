package com.ember.streaks.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.ember.streaks.ui.theme.EmberTheme
import kotlin.math.max

/**
 * OLED-friendly breathing radial aura backdrop rendered purely in the Draw phase
 * so it stays silky at 120Hz with zero recompositions and minimal GPU cost.
 */
@Composable
fun AmbientBackdrop(
    primaryAccent: Color = EmberTheme.colors.accentPrimary,
    modifier: Modifier = Modifier
) {
    val colors = EmberTheme.colors
    val isDark = colors.isDark
    val background = colors.background
    val baseAccentGlow = colors.accentGlow

    val animatedAccent by animateColorAsState(
        targetValue = primaryAccent,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "ambientPrimaryAccent"
    )

    val transition = rememberInfiniteTransition(label = "ambientBackdropBreathing")
    val driftA = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbDriftA"
    )
    val driftB = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbDriftB"
    )
    val pulse = transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9_400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbPulse"
    )

    val secondaryOrbColor = if (isDark) Color(0xFF4F7CFF) else Color(0xFF7CA7FF)
    val tertiaryOrbColor = if (isDark) Color(0xFF39C6A8) else Color(0xFF6DD4BF)

    Spacer(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(color = background)

                val w = size.width
                val h = size.height
                val ref = max(w, h)
                val a = driftA.value
                val b = driftB.value
                val scale = pulse.value

                // Top-right primary ember aura
                val centerOne = Offset(
                    x = w * (0.78f + 0.08f * (a - 0.5f)),
                    y = h * (0.14f + 0.05f * b)
                )
                val radiusOne = ref * 0.58f * scale
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animatedAccent.copy(alpha = if (isDark) 0.16f else 0.11f),
                            baseAccentGlow.copy(alpha = if (isDark) 0.06f else 0.04f),
                            Color.Transparent
                        ),
                        center = centerOne,
                        radius = radiusOne
                    ),
                    radius = radiusOne,
                    center = centerOne
                )

                // Mid-left cool atmospheric counterbalance
                val centerTwo = Offset(
                    x = w * (0.14f + 0.09f * b),
                    y = h * (0.46f - 0.06f * a)
                )
                val radiusTwo = ref * 0.52f * (2f - scale)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            secondaryOrbColor.copy(alpha = if (isDark) 0.10f else 0.07f),
                            Color.Transparent
                        ),
                        center = centerTwo,
                        radius = radiusTwo
                    ),
                    radius = radiusTwo,
                    center = centerTwo
                )

                // Bottom-right soft mint/teal depth glow
                val centerThree = Offset(
                    x = w * (0.74f - 0.12f * a),
                    y = h * (0.86f - 0.06f * b)
                )
                val radiusThree = ref * 0.48f * scale
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tertiaryOrbColor.copy(alpha = if (isDark) 0.08f else 0.05f),
                            Color.Transparent
                        ),
                        center = centerThree,
                        radius = radiusThree
                    ),
                    radius = radiusThree,
                    center = centerThree
                )

                // Subtle top specular vignette for architectural depth
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isDark) 0.03f else 0.28f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = h * 0.28f
                    )
                )
            }
    )
}
