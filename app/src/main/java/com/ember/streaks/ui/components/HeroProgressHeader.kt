package com.ember.streaks.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ember.streaks.domain.model.RewardTier
import com.ember.streaks.ui.theme.EmberMotion
import com.ember.streaks.ui.theme.EmberTheme
import com.ember.streaks.ui.theme.TabularStyle
import kotlin.math.roundToInt

@Composable
fun HeroProgressHeader(
    todayLabel: String,
    completedCount: Int,
    totalCount: Int,
    combinedActiveStreak: Int,
    highestTier: RewardTier,
    onOpenTrophies: () -> Unit,
    onAddHabit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = EmberTheme.colors
    val haptics = rememberEmberHaptics()
    val allCompleted = totalCount > 0 && completedCount >= totalCount
    val targetFraction = if (totalCount > 0) {
        (completedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val tierPrimary by animateColorAsState(
        targetValue = Color(highestTier.primaryHex),
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "heroTierPrimary",
    )
    val tierSecondary by animateColorAsState(
        targetValue = Color(highestTier.secondaryHex),
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "heroTierSecondary",
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Minimalist top masthead
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = todayLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = "Ember",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 36.sp,
                        lineHeight = 40.sp,
                        letterSpacing = (-1.1).sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                )

                Spacer(modifier = Modifier.height(1.dp))

                StatusLine(
                    completedCount = completedCount,
                    totalCount = totalCount,
                    allCompleted = allCompleted,
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Row(
                modifier = Modifier.padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassCircleAction(
                    contentDescription = "Open trophies",
                    onClick = {
                        haptics.press()
                        onOpenTrophies()
                    },
                    accentBorder = tierPrimary.copy(alpha = if (highestTier == RewardTier.SEED) 0f else 0.34f),
                    showStatusDot = highestTier != RewardTier.SEED,
                    statusDotColor = tierPrimary,
                ) {
                    TrophyGlyph(
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp),
                        strokeWidthDp = 1.85f,
                    )
                }

                GlassCircleAction(
                    contentDescription = "Add habit",
                    onClick = {
                        haptics.press()
                        onAddHabit()
                    },
                    accentFill = colors.accentPrimary.copy(alpha = if (colors.isDark) 0.22f else 0.14f),
                    accentBorder = colors.accentPrimary.copy(alpha = if (colors.isDark) 0.45f else 0.36f),
                ) {
                    PlusGlyph(
                        tint = colors.accentPrimary,
                        modifier = Modifier.size(20.dp),
                        strokeWidthDp = 2.1f,
                    )
                }
            }
        }

        // Wide obsidian glass hero progress capsule
        HeroProgressCapsule(
            progress = targetFraction,
            completedCount = completedCount,
            totalCount = totalCount,
            allCompleted = allCompleted,
            combinedActiveStreak = combinedActiveStreak,
            highestTier = highestTier,
            tierPrimary = tierPrimary,
            tierSecondary = tierSecondary,
            onOpenTrophies = {
                haptics.press()
                onOpenTrophies()
            },
        )
    }
}

@Composable
private fun StatusLine(
    completedCount: Int,
    totalCount: Int,
    allCompleted: Boolean,
) {
    val colors = EmberTheme.colors

    if (allCompleted) {
        val pulseTransition = rememberInfiniteTransition(label = "allDonePulse")
        val dotAlpha by pulseTransition.animateFloat(
            initialValue = 0.52f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_150, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "doneDotAlpha",
        )
        val dotScale by pulseTransition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.18f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_150, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "doneDotScale",
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .graphicsLayer {
                        scaleX = dotScale
                        scaleY = dotScale
                        alpha = dotAlpha
                    }
                    .clip(CircleShape)
                    .background(colors.success),
            )
            Text(
                text = "All rituals complete",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                ),
                color = colors.success,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    } else {
        val label = if (totalCount == 0) {
            "Add a daily ritual to begin"
        } else {
            "$completedCount of $totalCount done today"
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.merge(TabularStyle),
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HeroProgressCapsule(
    progress: Float,
    completedCount: Int,
    totalCount: Int,
    allCompleted: Boolean,
    combinedActiveStreak: Int,
    highestTier: RewardTier,
    tierPrimary: Color,
    tierSecondary: Color,
    onOpenTrophies: () -> Unit,
) {
    val colors = EmberTheme.colors
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = EmberMotion.GentleSpring,
        label = "heroHaloProgress",
    )
    val ringStartColor by animateColorAsState(
        targetValue = if (allCompleted) colors.success else colors.accentGlow,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "heroRingStart",
    )
    val ringEndColor by animateColorAsState(
        targetValue = if (allCompleted) Color(0xFF10B981) else colors.accentPrimary,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "heroRingEnd",
    )

    val capsuleShape = RoundedCornerShape(28.dp)
    val glassGradient = Brush.verticalGradient(
        colors = if (colors.isDark) {
            listOf(
                Color(0xD8151925),
                Color(0xC20E111A),
            )
        } else {
            listOf(
                Color(0xF5FFFFFF),
                Color(0xE8F7F8FC),
            )
        },
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (colors.isDark) 0.16f else 0.90f),
            colors.glassBorder,
            ringEndColor.copy(alpha = if (allCompleted) 0.30f else 0.14f),
        ),
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(capsuleShape)
            .background(glassGradient)
            .border(width = 1.dp, brush = borderBrush, shape = capsuleShape)
            .drawBehind {
                // Soft interior luminance behind the halo ring
                val haloCenter = Offset(x = 58.dp.toPx(), y = size.height * 0.5f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ringEndColor.copy(alpha = if (colors.isDark) 0.18f else 0.11f),
                            Color.Transparent,
                        ),
                        center = haloCenter,
                        radius = size.height * 0.92f,
                    ),
                    radius = size.height * 0.92f,
                    center = haloCenter,
                )
            }
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Animated circular progress halo ring
        ProgressHaloRing(
            progress = animatedProgress,
            completedCount = completedCount,
            totalCount = totalCount,
            startColor = ringStartColor,
            endColor = ringEndColor,
            trackColor = if (colors.isDark) {
                Color.White.copy(alpha = 0.08f)
            } else {
                Color(0xFF0E1320).copy(alpha = 0.08f)
            },
        )

        // Subtle vertical hairline divider
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(54.dp)
                .background(colors.glassBorder),
        )

        // Metrics column: Active Days + Current Tier metallic pill
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "ACTIVE DAYS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textTertiary,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FlameGlyph(
                        tint = if (combinedActiveStreak > 0) colors.accentPrimary else colors.textTertiary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "$combinedActiveStreak",
                        style = MaterialTheme.typography.headlineMedium.merge(TabularStyle).copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.6).sp,
                        ),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = if (combinedActiveStreak == 1) "day" else "days",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }

            // Current Tier metallic pill
            val pillInteraction = remember { MutableInteractionSource() }
            val pillPressed by pillInteraction.collectIsPressedAsState()
            val pillScale by animateFloatAsState(
                targetValue = if (pillPressed) 0.96f else 1f,
                animationSpec = EmberMotion.TactileSpring,
                label = "tierPillScale",
            )

            Row(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = pillScale
                        scaleY = pillScale
                    }
                    .clip(CircleShape)
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                tierPrimary.copy(alpha = if (colors.isDark) 0.16f else 0.20f),
                                tierSecondary.copy(alpha = if (colors.isDark) 0.12f else 0.14f),
                            ),
                        ),
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                tierPrimary.copy(alpha = 0.50f),
                                tierSecondary.copy(alpha = 0.28f),
                            ),
                        ),
                        shape = CircleShape,
                    )
                    .clickable(
                        interactionSource = pillInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = onOpenTrophies,
                    )
                    .padding(horizontal = 11.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(tierPrimary, tierSecondary),
                            ),
                        ),
                )
                Text(
                    text = highestTier.title,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.2.sp,
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                )
                if (highestTier.minDays > 0) {
                    Text(
                        text = "${highestTier.minDays}d",
                        style = MaterialTheme.typography.labelSmall.merge(TabularStyle),
                        color = colors.textSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgressHaloRing(
    progress: Float,
    completedCount: Int,
    totalCount: Int,
    startColor: Color,
    endColor: Color,
    trackColor: Color,
) {
    val colors = EmberTheme.colors
    val percent = (progress.coerceIn(0f, 1f) * 100f).roundToInt()

    Box(
        modifier = Modifier
            .size(78.dp)
            .drawBehind {
                val strokeWidth = 7.dp.toPx()
                val glowWidth = 14.dp.toPx()
                val inset = strokeWidth * 0.5f + 3.dp.toPx()
                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                val topLeft = Offset(inset, inset)
                val sweep = (progress.coerceIn(0f, 1f)) * 360f

                // Track ring
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )

                if (sweep > 0.5f) {
                    // Ambient outer glow arc
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                startColor.copy(alpha = 0.28f),
                                endColor.copy(alpha = 0.28f),
                                startColor.copy(alpha = 0.28f),
                            ),
                        ),
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = glowWidth, cap = StrokeCap.Round),
                    )

                    // Crisp primary arc
                    drawArc(
                        brush = Brush.linearGradient(
                            colors = listOf(startColor, endColor),
                            start = Offset(0f, 0f),
                            end = Offset(size.width, size.height),
                        ),
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (totalCount == 0) "0%" else "$percent%",
                style = MaterialTheme.typography.titleMedium.merge(TabularStyle).copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                ),
                color = colors.textPrimary,
                maxLines = 1,
            )
            Text(
                text = if (totalCount == 0) "0/0" else "$completedCount/$totalCount",
                style = MaterialTheme.typography.labelSmall.merge(TabularStyle).copy(
                    fontSize = 10.sp,
                ),
                color = colors.textTertiary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun GlassCircleAction(
    contentDescription: String,
    onClick: () -> Unit,
    accentFill: Color = Color.Transparent,
    accentBorder: Color = Color.Transparent,
    showStatusDot: Boolean = false,
    statusDotColor: Color = Color.Transparent,
    content: @Composable () -> Unit,
) {
    val colors = EmberTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = EmberMotion.TactileSpring,
        label = "headerActionScale",
    )

    val fill = if (accentFill != Color.Transparent) accentFill else colors.surfaceGlass
    val border = if (accentBorder != Color.Transparent) accentBorder else colors.glassBorder

    Box(
        modifier = Modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .semantics { this.contentDescription = contentDescription }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(fill)
                .border(width = 1.dp, color = border, shape = CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }

        if (showStatusDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 10.dp, end = 10.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(statusDotColor)
                    .border(
                        width = 1.dp,
                        color = colors.background,
                        shape = CircleShape,
                    ),
            )
        }
    }
}
