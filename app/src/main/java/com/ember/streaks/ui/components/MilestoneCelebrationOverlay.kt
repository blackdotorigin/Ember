package com.ember.streaks.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ember.streaks.domain.model.MilestoneUnlock
import com.ember.streaks.ui.theme.EmberMotion
import com.ember.streaks.ui.theme.EmberTheme
import com.ember.streaks.ui.theme.TabularStyle

@Composable
fun MilestoneCelebrationOverlay(
    unlock: MilestoneUnlock?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Keep the last unlock content visible while the exit animation runs.
    var displayedUnlock by remember { mutableStateOf(unlock) }
    if (unlock != null) {
        displayedUnlock = unlock
    }

    BackHandler(enabled = unlock != null) {
        onDismiss()
    }

    AnimatedVisibility(
        visible = unlock != null,
        enter = fadeIn(animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)),
        exit = fadeOut(animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)),
        modifier = modifier.fillMaxSize(),
    ) {
        val active = displayedUnlock ?: return@AnimatedVisibility
        val colors = EmberTheme.colors
        val haptics = rememberEmberHaptics()
        val density = LocalDensity.current.density
        val primary = Color(active.tier.primaryHex)
        val secondary = Color(active.tier.secondaryHex)
        val cardShape = RoundedCornerShape(32.dp)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xB804050A))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        haptics.press()
                        onDismiss()
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .animateEnterExit(
                        enter = scaleIn(
                            initialScale = 0.86f,
                            animationSpec = EmberMotion.EntranceSpring,
                        ),
                        exit = scaleOut(
                            targetScale = 0.92f,
                            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                        ),
                    )
                    .padding(horizontal = 28.dp)
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = if (colors.isDark) {
                                listOf(
                                    Color(0xF2171C2B),
                                    Color(0xF70D1019),
                                )
                            } else {
                                listOf(
                                    Color(0xFAFFFFFF),
                                    Color(0xF5F3F5FA),
                                )
                            },
                        ),
                    )
                    .border(
                        width = 1.2.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                primary.copy(alpha = 0.65f),
                                Color.White.copy(alpha = if (colors.isDark) 0.16f else 0.72f),
                                secondary.copy(alpha = 0.50f),
                            ),
                        ),
                        shape = cardShape,
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    primary.copy(alpha = if (colors.isDark) 0.24f else 0.16f),
                                    secondary.copy(alpha = if (colors.isDark) 0.08f else 0.05f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.5f, 112.dp.toPx()),
                                radius = size.width * 0.68f,
                            ),
                            radius = size.width * 0.68f,
                            center = Offset(size.width * 0.5f, 112.dp.toPx()),
                        )
                    }
                    .padding(horizontal = 28.dp, vertical = 32.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "MILESTONE UNLOCKED",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.8.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = primary,
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // Rotating 3D metallic crest coin
                    MetallicAwardCoin(
                        streakCount = active.streakCount,
                        primary = primary,
                        secondary = secondary,
                        density = density,
                    )

                    Spacer(modifier = Modifier.height(26.dp))

                    Text(
                        text = "${active.tier.title} Unlocked",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp,
                        ),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = active.habitTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Medium,
                        ),
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = active.tier.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    val buttonInteraction = remember { MutableInteractionSource() }
                    val buttonPressed by buttonInteraction.collectIsPressedAsState()
                    val buttonScale by animateFloatAsState(
                        targetValue = if (buttonPressed) 0.96f else 1f,
                        animationSpec = EmberMotion.TactileSpring,
                        label = "celebrationButtonScale",
                    )

                    val midpointLuminance = lerp(primary, secondary, 0.5f).luminance()
                    val useDarkButtonText = midpointLuminance > 0.35f
                    val buttonTextColor = if (useDarkButtonText) Color(0xFF0A0808) else Color.White
                    val buttonTextShadow = if (useDarkButtonText) {
                        null
                    } else {
                        Shadow(
                            color = Color(0x55000000),
                            offset = Offset(0f, 1f),
                            blurRadius = 4f,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .graphicsLayer {
                                scaleX = buttonScale
                                scaleY = buttonScale
                            }
                            .clip(CircleShape)
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(primary, secondary),
                                ),
                            )
                            .clickable(
                                interactionSource = buttonInteraction,
                                indication = null,
                                role = Role.Button,
                                onClick = {
                                    haptics.press()
                                    onDismiss()
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Keep Going",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.2.sp,
                                shadow = buttonTextShadow,
                            ),
                            color = buttonTextColor,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetallicAwardCoin(
    streakCount: Int,
    primary: Color,
    secondary: Color,
    density: Float,
) {
    val transition = rememberInfiniteTransition(label = "awardCoin3D")
    val swayY = transition.animateFloat(
        initialValue = -15f,
        targetValue = 15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "coinSwayY",
    )
    val swayX = transition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3_600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "coinSwayX",
    )
    val sweepAngle = transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5_200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "coinSweepAngle",
    )

    Box(
        modifier = Modifier
            .size(144.dp)
            .graphicsLayer {
                rotationY = swayY.value
                rotationX = swayX.value
                cameraDistance = 14f * density
            }
            .drawBehind {
                val radius = size.minDimension * 0.5f

                // Outer diffused metallic halo
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primary.copy(alpha = 0.42f),
                            secondary.copy(alpha = 0.14f),
                            Color.Transparent,
                        ),
                        radius = radius * 1.18f,
                    ),
                    radius = radius * 1.18f,
                )

                // Specular orbital sweep ring
                rotate(degrees = sweepAngle.value) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.85f),
                                primary,
                                Color.Transparent,
                            ),
                        ),
                        startAngle = 0f,
                        sweepAngle = 210f,
                        useCenter = false,
                        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
                    )
                }

                // Coin metallic rim
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(primary, secondary, primary.copy(alpha = 0.85f)),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height),
                    ),
                    radius = radius * 0.84f,
                )

                // Recessed obsidian coin face
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF232838),
                            Color(0xFF0E111B),
                        ),
                        center = Offset(size.width * 0.36f, size.height * 0.30f),
                        radius = radius * 0.92f,
                    ),
                    radius = radius * 0.76f,
                )

                // Subtle inner engraved ring
                drawCircle(
                    color = primary.copy(alpha = 0.38f),
                    radius = radius * 0.68f,
                    style = Stroke(width = 1.dp.toPx()),
                )

                // Diagonal glass sheen highlight
                drawArc(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.28f),
                            Color.Transparent,
                        ),
                        start = Offset(size.width * 0.2f, size.height * 0.12f),
                        end = Offset(size.width * 0.75f, size.height * 0.65f),
                    ),
                    startAngle = -140f,
                    sweepAngle = 120f,
                    useCenter = false,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            FlameGlyph(
                tint = primary,
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = "$streakCount",
                style = MaterialTheme.typography.displaySmall.merge(TabularStyle).copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1.0).sp,
                    fontSize = 34.sp,
                ),
                color = Color(0xFFF8FAFC),
            )
            Text(
                text = if (streakCount == 1) "DAY" else "DAYS",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = primary.copy(alpha = 0.90f),
            )
        }
    }
}
