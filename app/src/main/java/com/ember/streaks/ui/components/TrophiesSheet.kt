package com.ember.streaks.ui.components

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ember.streaks.domain.model.RewardTier
import com.ember.streaks.ui.theme.EmberMotion
import com.ember.streaks.ui.theme.EmberTheme
import com.ember.streaks.ui.theme.TabularStyle
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrophiesSheet(
    unlockedTiers: Set<RewardTier>,
    onDismiss: () -> Unit,
) {
    val colors = EmberTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val tiers = RewardTier.milestoneTiers
    val rows = remember(tiers) { tiers.chunked(2) }
    val scrollState = rememberScrollState()

    fun dismissWithAnimation() {
        scope.launch {
            sheetState.hide()
        }.invokeOnCompletion {
            if (!sheetState.isVisible) {
                onDismiss()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = ::dismissWithAnimation,
        sheetState = sheetState,
        containerColor = if (colors.isDark) Color(0xFF0E111A) else colors.surface,
        contentColor = colors.textPrimary,
        scrimColor = Color(0xA6030408),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.textTertiary.copy(alpha = 0.36f)),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Trophies",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp,
                        ),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "${unlockedTiers.size} of ${tiers.size} milestones unlocked",
                        style = MaterialTheme.typography.bodySmall.merge(TabularStyle),
                        color = colors.textSecondary,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .semantics { contentDescription = "Close trophies" }
                        .clickable(
                            role = Role.Button,
                            onClick = ::dismissWithAnimation,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceElevated)
                            .border(width = 1.dp, color = colors.glassBorder, shape = CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        CloseGlyph(
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp),
                            strokeWidthDp = 2f,
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        pair.forEach { tier ->
                            TrophyCoinTile(
                                tier = tier,
                                isUnlocked = tier in unlockedTiers,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrophyCoinTile(
    tier: RewardTier,
    isUnlocked: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = EmberTheme.colors
    val haptics = rememberEmberHaptics()
    val density = LocalDensity.current.density
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val tiltX by animateFloatAsState(
        targetValue = if (pressed && isUnlocked) 6f else 0f,
        animationSpec = EmberMotion.CardTiltSpring,
        label = "trophyTiltX",
    )
    val tiltY by animateFloatAsState(
        targetValue = if (pressed && isUnlocked) -5f else 0f,
        animationSpec = EmberMotion.CardTiltSpring,
        label = "trophyTiltY",
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = EmberMotion.TactileSpring,
        label = "trophyScale",
    )

    val primary = Color(tier.primaryHex)
    val secondary = Color(tier.secondaryHex)
    val shape = RoundedCornerShape(24.dp)

    val backgroundBrush = if (isUnlocked) {
        Brush.verticalGradient(
            colors = if (colors.isDark) {
                listOf(
                    Color(0xFF1A1F30),
                    Color(0xFF111521),
                )
            } else {
                listOf(
                    Color(0xFFFFFFFF),
                    Color(0xFFF3F5FB),
                )
            },
        )
    } else {
        Brush.verticalGradient(
            colors = if (colors.isDark) {
                listOf(
                    Color(0xFF10131D),
                    Color(0xFF0C0F17),
                )
            } else {
                listOf(
                    Color(0xFFF4F6FA),
                    Color(0xFFECEFF6),
                )
            },
        )
    }

    val borderBrush = if (isUnlocked) {
        Brush.linearGradient(
            colors = listOf(
                primary.copy(alpha = if (pressed) 0.78f else 0.48f),
                colors.glassBorder,
                secondary.copy(alpha = if (pressed) 0.62f else 0.34f),
            ),
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                colors.glassBorder.copy(alpha = 0.7f),
                colors.glassBorder.copy(alpha = 0.35f),
            ),
        )
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                rotationX = tiltX
                rotationY = tiltY
                scaleX = scale
                scaleY = scale
                cameraDistance = 14f * density
            }
            .clip(shape)
            .background(backgroundBrush)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { haptics.tick() },
            )
            .drawBehind {
                if (isUnlocked) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                primary.copy(alpha = if (colors.isDark) 0.22f else 0.14f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.5f, 44.dp.toPx()),
                            radius = size.width * 0.58f,
                        ),
                        radius = size.width * 0.58f,
                        center = Offset(size.width * 0.5f, 44.dp.toPx()),
                    )
                }
            }
            .padding(horizontal = 14.dp, vertical = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Coin emblem
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .drawBehind {
                        val r = size.minDimension * 0.5f
                        if (isUnlocked) {
                            drawCircle(
                                brush = Brush.linearGradient(
                                    colors = listOf(primary, secondary),
                                    start = Offset(0f, 0f),
                                    end = Offset(size.width, size.height),
                                ),
                                radius = r,
                            )
                            drawCircle(
                                color = if (colors.isDark) Color(0xFF131724) else Color(0xFF1B2030),
                                radius = r * 0.84f,
                            )
                            drawCircle(
                                color = primary.copy(alpha = 0.32f),
                                radius = r * 0.72f,
                                style = Stroke(width = 1.dp.toPx()),
                            )
                        } else {
                            drawCircle(
                                color = colors.textTertiary.copy(alpha = 0.22f),
                                radius = r * 0.94f,
                                style = Stroke(width = 1.2.dp.toPx()),
                            )
                            drawCircle(
                                color = colors.textTertiary.copy(alpha = 0.10f),
                                radius = r * 0.76f,
                                style = Stroke(width = 0.8.dp.toPx()),
                            )
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (isUnlocked) {
                    FlameGlyph(
                        tint = primary,
                        modifier = Modifier.size(22.dp),
                    )
                } else {
                    Text(
                        text = "${tier.minDays}d",
                        style = MaterialTheme.typography.labelLarge.merge(TabularStyle).copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.textTertiary.copy(alpha = 0.8f),
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = tier.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (isUnlocked) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (isUnlocked) colors.textPrimary else colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (isUnlocked) "${tier.minDays}d · ${tier.tagline}" else "${tier.minDays} day streak",
                    style = MaterialTheme.typography.labelSmall.merge(TabularStyle),
                    color = if (isUnlocked) colors.textSecondary else colors.textTertiary.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
