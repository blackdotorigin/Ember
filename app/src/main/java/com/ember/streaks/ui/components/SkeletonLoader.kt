package com.ember.streaks.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ember.streaks.ui.theme.EmberTheme

/**
 * High-craft filler skeleton matching Ember's exact home screen geometry,
 * with a silky diagonal specular sweep and subtle staggered vertical depth.
 */
@Composable
fun StreakSkeletonScreen(
    modifier: Modifier = Modifier
) {
    val colors = EmberTheme.colors
    val transition = rememberInfiniteTransition(label = "emberSkeletonShimmer")
    val sweepProgress = transition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_650, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "skeletonSweep"
    )
    val density = LocalDensity.current.density

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header skeleton (date, title, subtitle + halo ring)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ShimmerBlock(
                    progress = sweepProgress,
                    phaseOffset = 0.0f,
                    baseColor = colors.shimmerBase,
                    highlightColor = colors.shimmerHighlight,
                    modifier = Modifier
                        .width(104.dp)
                        .height(12.dp)
                        .clip(CircleShape)
                )
                ShimmerBlock(
                    progress = sweepProgress,
                    phaseOffset = 0.05f,
                    baseColor = colors.shimmerBase,
                    highlightColor = colors.shimmerHighlight,
                    modifier = Modifier
                        .width(164.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                ShimmerBlock(
                    progress = sweepProgress,
                    phaseOffset = 0.1f,
                    baseColor = colors.shimmerBase,
                    highlightColor = colors.shimmerHighlight,
                    modifier = Modifier
                        .width(132.dp)
                        .height(14.dp)
                        .clip(CircleShape)
                )
            }

            // Halo progress ring placeholder
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .clip(CircleShape)
                    .border(width = 5.dp, color = colors.shimmerBase, shape = CircleShape)
                    .shimmerOverlay(
                        progress = sweepProgress,
                        phaseOffset = 0.12f,
                        highlightColor = colors.shimmerHighlight
                    ),
                contentAlignment = Alignment.Center
            ) {
                ShimmerBlock(
                    progress = sweepProgress,
                    phaseOffset = 0.14f,
                    baseColor = colors.shimmerBase.copy(alpha = 0.65f),
                    highlightColor = colors.shimmerHighlight,
                    modifier = Modifier
                        .width(26.dp)
                        .height(14.dp)
                        .clip(CircleShape)
                )
            }
        }

        // Three elevated 3D-angled glass habit card skeletons
        repeat(3) { index ->
            val phaseOffset = (index + 1) * 0.11f
            val subtleTilt = 2.6f - index * 0.8f
            SkeletonHabitCard(
                progress = sweepProgress,
                phaseOffset = phaseOffset,
                tiltX = subtleTilt,
                density = density
            )
        }
    }
}

@Composable
private fun SkeletonHabitCard(
    progress: State<Float>,
    phaseOffset: Float,
    tiltX: Float,
    density: Float
) {
    val colors = EmberTheme.colors
    val cardShape = RoundedCornerShape(28.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                rotationX = tiltX
                cameraDistance = 16f * density
            }
            .clip(cardShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        colors.surfaceGlass,
                        colors.surface.copy(alpha = if (colors.isDark) 0.72f else 0.90f)
                    )
                )
            )
            .border(width = 1.dp, color = colors.glassBorder, shape = cardShape)
            .shimmerOverlay(
                progress = progress,
                phaseOffset = phaseOffset,
                highlightColor = colors.shimmerHighlight.copy(alpha = if (colors.isDark) 0.24f else 0.55f)
            )
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            // Top row: glowing icon orb + title/subtitle + tier pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShimmerBlock(
                    progress = progress,
                    phaseOffset = phaseOffset,
                    baseColor = colors.shimmerBase,
                    highlightColor = colors.shimmerHighlight,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShimmerBlock(
                        progress = progress,
                        phaseOffset = phaseOffset + 0.03f,
                        baseColor = colors.shimmerBase,
                        highlightColor = colors.shimmerHighlight,
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .height(17.dp)
                            .clip(CircleShape)
                    )
                    ShimmerBlock(
                        progress = progress,
                        phaseOffset = phaseOffset + 0.05f,
                        baseColor = colors.shimmerBase.copy(alpha = 0.78f),
                        highlightColor = colors.shimmerHighlight,
                        modifier = Modifier
                            .fillMaxWidth(0.46f)
                            .height(12.dp)
                            .clip(CircleShape)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                ShimmerBlock(
                    progress = progress,
                    phaseOffset = phaseOffset + 0.06f,
                    baseColor = colors.shimmerBase,
                    highlightColor = colors.shimmerHighlight,
                    modifier = Modifier
                        .width(64.dp)
                        .height(24.dp)
                        .clip(CircleShape)
                )
            }

            // Bottom row: giant streak counter + 7-day dots + circular check ring
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ShimmerBlock(
                            progress = progress,
                            phaseOffset = phaseOffset + 0.08f,
                            baseColor = colors.shimmerBase,
                            highlightColor = colors.shimmerHighlight,
                            modifier = Modifier
                                .width(56.dp)
                                .height(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        ShimmerBlock(
                            progress = progress,
                            phaseOffset = phaseOffset + 0.09f,
                            baseColor = colors.shimmerBase.copy(alpha = 0.75f),
                            highlightColor = colors.shimmerHighlight,
                            modifier = Modifier
                                .width(72.dp)
                                .height(13.dp)
                                .clip(CircleShape)
                        )
                    }

                    // 7-day dot strip placeholder
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        repeat(7) { dayIdx ->
                            val isToday = dayIdx == 6
                            val widthDp: Dp = if (isToday) 20.dp else 10.dp
                            ShimmerBlock(
                                progress = progress,
                                phaseOffset = phaseOffset + 0.10f + dayIdx * 0.01f,
                                baseColor = colors.shimmerBase,
                                highlightColor = colors.shimmerHighlight,
                                modifier = Modifier
                                    .width(widthDp)
                                    .height(8.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }
                }

                // Check button ring placeholder
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(colors.shimmerBase.copy(alpha = 0.36f))
                        .border(width = 2.dp, color = colors.shimmerBase, shape = CircleShape)
                        .shimmerOverlay(
                            progress = progress,
                            phaseOffset = phaseOffset + 0.12f,
                            highlightColor = colors.shimmerHighlight
                        )
                )
            }
        }
    }
}

@Composable
private fun ShimmerBlock(
    progress: State<Float>,
    phaseOffset: Float,
    baseColor: Color,
    highlightColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(baseColor)
            .shimmerOverlay(
                progress = progress,
                phaseOffset = phaseOffset,
                highlightColor = highlightColor
            )
    )
}

private fun Modifier.shimmerOverlay(
    progress: State<Float>,
    phaseOffset: Float,
    highlightColor: Color
): Modifier = drawWithContent {
    drawContent()
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return@drawWithContent

    // Staggered phase wrap keeps each card swept sequentially like a wave
    val raw = progress.value - phaseOffset
    val span = 2.2f
    val wrapped = (((raw + 0.6f) % span) + span) % span - 0.6f
    val centerX = wrapped * w
    val band = (w * 0.55f).coerceAtLeast(120f)

    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                highlightColor,
                Color.Transparent
            ),
            start = Offset(centerX - band * 0.6f, -h * 0.25f),
            end = Offset(centerX + band * 0.6f, h * 1.25f)
        )
    )
}
