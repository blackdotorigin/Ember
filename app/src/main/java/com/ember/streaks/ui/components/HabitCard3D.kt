package com.ember.streaks.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ember.streaks.domain.model.DayDot
import com.ember.streaks.domain.model.Habit
import com.ember.streaks.domain.model.RewardTier
import com.ember.streaks.ui.theme.EmberMotion
import com.ember.streaks.ui.theme.EmberTheme
import com.ember.streaks.ui.theme.TabularStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Crown-jewel interactive 3D glass habit card with:
 * - Staggered 3D spring entrance
 * - Finger-tracked 3D tilt + silky moving specular reflection (scroll-safe)
 * - Full 180° Y-axis flip revealing stats, tier progress, and Undo / Edit / Delete
 * - Tactile independent completion check ring with spring burst & path draw animation
 */
@Composable
fun HabitCard3D(
    habit: Habit,
    isCompletedToday: Boolean,
    sevenDays: List<DayDot>,
    entranceDelayMs: Int,
    onComplete: () -> Unit,
    onUndo: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = EmberTheme.colors
    val haptics = rememberEmberHaptics()
    val density = LocalDensity.current.density
    val scope = rememberCoroutineScope()

    val accentStart = Color(habit.accent.startHex)
    val accentEnd = Color(habit.accent.endHex)
    val accentGlow = Color(habit.accent.glowHex)

    val todayIso = remember(sevenDays) { sevenDays.lastOrNull { it.isToday }?.dateIso }
    val isFreshStart = !isCompletedToday &&
        habit.currentStreak == 0 &&
        habit.resetNoticeDate != null &&
        todayIso != null &&
        habit.resetNoticeDate == todayIso

    // 1. Staggered 3D entrance (never replays once entered when scrolling LazyColumn)
    var hasEntered by rememberSaveable(habit.id) { mutableStateOf(false) }
    val entranceProgress = remember(habit.id) { Animatable(if (hasEntered) 1f else 0f) }
    LaunchedEffect(habit.id) {
        if (!hasEntered) {
            if (entranceDelayMs > 0) delay(entranceDelayMs.toLong())
            entranceProgress.animateTo(
                targetValue = 1f,
                animationSpec = EmberMotion.EntranceSpring
            )
            hasEntered = true
        }
    }

    // 2. Interactive 3D touch tilt + specular sheen coordinates
    var targetTiltX by remember { mutableFloatStateOf(0f) }
    var targetTiltY by remember { mutableFloatStateOf(0f) }
    var touchNormX by remember { mutableFloatStateOf(0.32f) }
    var touchNormY by remember { mutableFloatStateOf(0.20f) }
    var isPressed by remember { mutableStateOf(false) }

    val tiltX = animateFloatAsState(
        targetValue = targetTiltX,
        animationSpec = EmberMotion.CardTiltSpring,
        label = "cardTiltX"
    )
    val tiltY = animateFloatAsState(
        targetValue = targetTiltY,
        animationSpec = EmberMotion.CardTiltSpring,
        label = "cardTiltY"
    )
    val pressScale = animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = EmberMotion.TactileSpring,
        label = "cardPressScale"
    )
    val sheenAlpha = animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = tween(durationMillis = 260, easing = EmberMotion.CrispEase),
        label = "cardSheenAlpha"
    )

    // 3. Full 180° 3D Flip
    var isFlipped by remember(habit.id) { mutableStateOf(false) }
    val flipAngle = animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = EmberMotion.FlipSpring,
        label = "cardFlipAngle"
    )

    // 4. Micro-celebration scale pulse on complete
    val celebrationPulse = remember(habit.id) { Animatable(1f) }
    val checkProgressState = animateFloatAsState(
        targetValue = if (isCompletedToday) 1f else 0f,
        animationSpec = if (isCompletedToday) {
            tween(durationMillis = 360, easing = EmberMotion.CrispEase)
        } else {
            tween(durationMillis = 160, easing = FastOutSlowInEasing)
        },
        label = "habitCheckProgress"
    )
    val checkProgress: () -> Float = remember(checkProgressState) {
        { checkProgressState.value }
    }

    // Subtle breathing glow halo ONLY when completed today (zero idle transition when pending)
    val haloBreathState: State<Float>? = if (isCompletedToday) {
        val haloTransition = rememberInfiniteTransition(label = "cardHaloBreath")
        haloTransition.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2_800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "haloScale"
        )
    } else {
        null
    }
    val haloBreath: () -> Float = remember(haloBreathState) {
        { haloBreathState?.value ?: 0f }
    }

    val cardShape = RoundedCornerShape(28.dp)
    val borderTopColor by animateColorAsState(
        targetValue = when {
            isCompletedToday -> accentGlow.copy(alpha = if (colors.isDark) 0.72f else 0.82f)
            isFreshStart -> colors.warningMuted.copy(alpha = if (colors.isDark) 0.52f else 0.62f)
            else -> if (colors.isDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.90f)
        },
        animationSpec = tween(durationMillis = 320, easing = EmberMotion.CrispEase),
        label = "cardBorderTop"
    )
    val borderBottomColor by animateColorAsState(
        targetValue = when {
            isCompletedToday -> accentEnd.copy(alpha = if (colors.isDark) 0.34f else 0.38f)
            isFreshStart -> colors.warningMuted.copy(alpha = 0.18f)
            else -> colors.glassBorder
        },
        animationSpec = tween(durationMillis = 320, easing = EmberMotion.CrispEase),
        label = "cardBorderBottom"
    )

    val surfaceTop = when {
        isCompletedToday && colors.isDark -> Color(0xCC181E2D)
        isCompletedToday && !colors.isDark -> Color(0xF5FFFFFF)
        isFreshStart && colors.isDark -> Color(0xC21A171C)
        else -> colors.surfaceGlass
    }
    val surfaceBottom = when {
        colors.isDark -> colors.surface.copy(alpha = 0.82f)
        else -> Color(0xEBFFFFFF)
    }

    val cardInteractionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val e = entranceProgress.value
                val inv = 1f - e
                rotationX = inv * 16f + tiltX.value
                rotationY = flipAngle.value + tiltY.value
                cameraDistance = 16f * density
                translationY = inv * 44f * density
                val combinedScale = (0.94f + 0.06f * e) * pressScale.value * celebrationPulse.value
                scaleX = combinedScale
                scaleY = combinedScale
                alpha = e.coerceIn(0f, 1f)
                shadowElevation = (if (isCompletedToday) 18f else 10f) * density * e
                shape = cardShape
                clip = true
                ambientShadowColor = if (isCompletedToday) accentStart.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.35f)
                spotShadowColor = if (isCompletedToday) accentEnd.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.42f)
            }
            .background(
                brush = Brush.verticalGradient(colors = listOf(surfaceTop, surfaceBottom))
            )
            // Subtle inner ambient accent glow when completed or fresh start
            .drawBehind {
                if (isCompletedToday) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentStart.copy(alpha = if (colors.isDark) 0.16f else 0.10f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.88f, size.height * 0.82f),
                            radius = size.width * 0.62f
                        ),
                        radius = size.width * 0.62f,
                        center = Offset(size.width * 0.88f, size.height * 0.82f)
                    )
                } else if (isFreshStart) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                colors.warningMuted.copy(alpha = if (colors.isDark) 0.11f else 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.18f, size.height * 0.18f),
                            radius = size.width * 0.56f
                        ),
                        radius = size.width * 0.56f,
                        center = Offset(size.width * 0.18f, size.height * 0.18f)
                    )
                }
            }
            // Moving glass specular sheen following finger position
            .drawWithContent {
                drawContent()
                val sheen = sheenAlpha.value
                if (sheen > 0.01f) {
                    val center = Offset(size.width * touchNormX, size.height * touchNormY)
                    val radius = size.width * 0.72f
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = (if (colors.isDark) 0.13f else 0.30f) * sheen),
                                accentGlow.copy(alpha = (if (colors.isDark) 0.06f else 0.10f) * sheen),
                                Color.Transparent
                            ),
                            center = center,
                            radius = radius
                        )
                    )
                }
            }
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(borderTopColor, borderBottomColor),
                    start = Offset.Zero,
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                ),
                shape = cardShape
            )
            // Non-blocking pointer tracking for 3D tilt (yields cleanly to vertical scroll)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val w = size.width.coerceAtLeast(1)
                    val h = size.height.coerceAtLeast(1)

                    fun applyTilt(pos: Offset) {
                        val nx = ((pos.x / w) * 2f - 1f).coerceIn(-1f, 1f)
                        val ny = ((pos.y / h) * 2f - 1f).coerceIn(-1f, 1f)
                        touchNormX = (pos.x / w).coerceIn(0f, 1f)
                        touchNormY = (pos.y / h).coerceIn(0f, 1f)
                        targetTiltX = -ny * 7f
                        targetTiltY = nx * 7f
                    }

                    isPressed = true
                    applyTilt(down.position)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                                ?: break
                            if (!change.pressed || change.isConsumed) break
                            applyTilt(change.position)
                        }
                    } finally {
                        isPressed = false
                        targetTiltX = 0f
                        targetTiltY = 0f
                    }
                }
            }
            .clickable(
                interactionSource = cardInteractionSource,
                indication = null,
                onClickLabel = if (isFlipped) "Flip card to front" else "Flip card for stats and actions"
            ) {
                haptics.tick()
                isFlipped = !isFlipped
            }
            .defaultMinSize(minHeight = 204.dp)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        // Keep both faces composed and laid out together to prevent height pop & midpoint recomposition
        HabitCardFrontFace(
            habit = habit,
            accentStart = accentStart,
            accentEnd = accentEnd,
            accentGlow = accentGlow,
            isCompletedToday = isCompletedToday,
            isFreshStart = isFreshStart,
            sevenDays = sevenDays,
            checkProgress = checkProgress,
            haloBreath = haloBreath,
            interactive = !isFlipped,
            onToggleComplete = {
                if (!isCompletedToday) {
                    haptics.complete()
                    scope.launch {
                        celebrationPulse.snapTo(1f)
                        celebrationPulse.animateTo(
                            targetValue = 1.032f,
                            animationSpec = tween(durationMillis = 120, easing = EmberMotion.CrispEase)
                        )
                        celebrationPulse.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(dampingRatio = 0.56f, stiffness = 420f)
                        )
                    }
                    onComplete()
                } else {
                    haptics.undo()
                    onUndo()
                }
            },
            modifier = Modifier
                .graphicsLayer {
                    alpha = if (flipAngle.value > 90f) 0f else 1f
                }
                .then(if (isFlipped) Modifier.clearAndSetSemantics {} else Modifier)
        )

        HabitCardBackFace(
            habit = habit,
            accentStart = accentStart,
            accentEnd = accentEnd,
            accentGlow = accentGlow,
            isCompletedToday = isCompletedToday,
            isFlipped = isFlipped,
            onTick = { haptics.tick() },
            onUndo = {
                haptics.undo()
                onUndo()
            },
            onEdit = {
                haptics.press()
                isFlipped = false
                onEdit()
            },
            onDelete = {
                haptics.undo()
                isFlipped = false
                onDelete()
            },
            modifier = Modifier
                .graphicsLayer {
                    // Counter-rotate back face so typography is razor-sharp and never mirrored
                    rotationY = 180f
                    alpha = if (flipAngle.value > 90f) 1f else 0f
                }
                .then(if (!isFlipped) Modifier.clearAndSetSemantics {} else Modifier)
        )
    }
}

@Composable
private fun HabitCardFrontFace(
    habit: Habit,
    accentStart: Color,
    accentEnd: Color,
    accentGlow: Color,
    isCompletedToday: Boolean,
    isFreshStart: Boolean,
    sevenDays: List<DayDot>,
    checkProgress: () -> Float,
    haloBreath: () -> Float,
    interactive: Boolean,
    onToggleComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = EmberTheme.colors
    val tier = habit.tier

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Top row: Glowing icon orb + title/subtitle + calm tier pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                // Soft breathing aura ring when completed today
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .graphicsLayer {
                            val breath = haloBreath()
                            val active = isCompletedToday && breath > 0f
                            val s = if (active) breath else 1f
                            scaleX = s
                            scaleY = s
                            alpha = if (active) 0.55f else 0f
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(accentStart.copy(alpha = 0.52f), Color.Transparent)
                            )
                        )
                )

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = if (isCompletedToday) {
                                    listOf(accentStart.copy(alpha = 0.30f), accentEnd.copy(alpha = 0.16f))
                                } else {
                                    listOf(accentStart.copy(alpha = 0.16f), accentEnd.copy(alpha = 0.08f))
                                }
                            )
                        )
                        .border(
                            width = 1.dp,
                            color = accentGlow.copy(alpha = if (isCompletedToday) 0.52f else 0.24f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    HabitGlyph(
                        icon = habit.icon,
                        tint = if (colors.isDark) accentGlow else accentEnd,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = habit.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (habit.subtitle.isNotBlank()) {
                    Text(
                        text = habit.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Tier pill or gentle "Fresh Start" badge (never shaming)
            val pillLabel = if (isFreshStart) "FRESH START" else tier.title.uppercase()
            val pillTint = if (isFreshStart) {
                colors.warningMuted
            } else {
                Color(tier.primaryHex)
            }
            val pillStrokeTint = if (colors.isDark) {
                pillTint
            } else if (isFreshStart) {
                colors.warningMuted
            } else {
                Color(tier.secondaryHex)
            }
            val pillTextColor = if (colors.isDark) {
                pillTint
            } else {
                lerp(pillStrokeTint, Color(0xFF0F172A), 0.30f)
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(pillStrokeTint.copy(alpha = if (colors.isDark) 0.15f else 0.12f))
                    .border(
                        width = 0.8.dp,
                        color = pillStrokeTint.copy(alpha = 0.36f),
                        shape = CircleShape
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = pillLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.7.sp
                    ),
                    color = pillTextColor,
                    maxLines = 1
                )
            }
        }

        // Bottom row: Giant rolling streak numeral + 7-day dot strip + independent check button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimatedContent(
                        targetState = habit.currentStreak,
                        transitionSpec = {
                            val dir = if (targetState >= initialState) 1 else -1
                            (slideInVertically(
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f)
                            ) { height -> dir * (height / 2) } + fadeIn(tween(180))) togetherWith
                                (slideOutVertically(
                                    animationSpec = tween(160, easing = EmberMotion.CrispEase)
                                ) { height -> -dir * (height / 2) } + fadeOut(tween(140)))
                        },
                        label = "streakCounterRoll"
                    ) { count ->
                        Text(
                            text = count.toString(),
                            style = TabularStyle.copy(
                                fontSize = 44.sp,
                                lineHeight = 44.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-1.6).sp
                            ),
                            color = colors.textPrimary
                        )
                    }

                    Row(
                        modifier = Modifier.padding(bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FlameGlyph(
                            tint = if (habit.currentStreak > 0) accentStart else colors.textTertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "day streak",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = if (isCompletedToday) colors.textPrimary.copy(alpha = 0.85f) else colors.textSecondary
                        )
                    }
                }

                // Minimalist 7-day dot/capsule strip
                SevenDayStrip(
                    sevenDays = sevenDays,
                    accentStart = accentStart,
                    accentEnd = accentEnd
                )
            }

            // Independent tactile Complete / Undo check ring button
            CompleteCheckButton(
                isCompleted = isCompletedToday,
                checkProgress = checkProgress,
                accentStart = accentStart,
                accentEnd = accentEnd,
                accentGlow = accentGlow,
                interactive = interactive,
                onClick = onToggleComplete
            )
        }
    }
}

@Composable
private fun SevenDayStrip(
    sevenDays: List<DayDot>,
    accentStart: Color,
    accentEnd: Color
) {
    val colors = EmberTheme.colors
    Row(
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        sevenDays.forEach { dot ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val pillWidth = if (dot.isToday) 18.dp else 9.dp
                Box(
                    modifier = Modifier
                        .width(pillWidth)
                        .height(7.dp)
                        .clip(CircleShape)
                        .then(
                            when {
                                dot.completed -> Modifier.background(
                                    Brush.horizontalGradient(listOf(accentStart, accentEnd))
                                )

                                dot.isToday -> Modifier
                                    .background(accentStart.copy(alpha = 0.14f))
                                    .border(
                                        width = 1.dp,
                                        color = accentStart.copy(alpha = 0.65f),
                                        shape = CircleShape
                                    )

                                dot.isMissed -> Modifier.background(
                                    colors.warningMuted.copy(alpha = if (colors.isDark) 0.28f else 0.34f)
                                )

                                else -> Modifier.background(
                                    colors.textTertiary.copy(alpha = if (colors.isDark) 0.22f else 0.24f)
                                )
                            }
                        )
                )
                Text(
                    text = dot.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        lineHeight = 10.sp,
                        fontWeight = if (dot.isToday) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = when {
                        dot.isToday -> colors.textPrimary
                        dot.completed -> colors.textSecondary
                        else -> colors.textTertiary
                    }
                )
            }
        }
    }
}

@Composable
private fun CompleteCheckButton(
    isCompleted: Boolean,
    checkProgress: () -> Float,
    accentStart: Color,
    accentEnd: Color,
    accentGlow: Color,
    interactive: Boolean,
    onClick: () -> Unit
) {
    val colors = EmberTheme.colors
    var buttonPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (buttonPressed && interactive) 0.88f else 1f,
        animationSpec = EmberMotion.TactileSpring,
        label = "checkBtnScale"
    )
    val fillAlpha by animateFloatAsState(
        targetValue = if (isCompleted) 1f else 0f,
        animationSpec = tween(durationMillis = 260, easing = EmberMotion.CrispEase),
        label = "checkBtnFill"
    )

    Box(
        modifier = Modifier
            .size(58.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .pointerInput(interactive) {
                if (!interactive) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    buttonPressed = true
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed || change.isConsumed) break
                        }
                    } finally {
                        buttonPressed = false
                    }
                }
            }
            .then(
                if (interactive) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClickLabel = if (isCompleted) "Undo today's completion" else "Mark completed today",
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        // Pending ring + soft inner dot
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(accentStart.copy(alpha = if (colors.isDark) 0.10f else 0.08f))
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(
                        listOf(accentStart.copy(alpha = 0.85f), accentEnd.copy(alpha = 0.65f))
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (!isCompleted) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .graphicsLayer { alpha = 1f - fillAlpha }
                        .clip(CircleShape)
                        .background(accentGlow.copy(alpha = 0.72f))
                )
            }
        }

        // Completed luminous gradient fill
        Box(
            modifier = Modifier
                .size(56.dp)
                .graphicsLayer {
                    alpha = fillAlpha
                    val s = 0.65f + 0.35f * fillAlpha
                    scaleX = s
                    scaleY = s
                }
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(accentStart, accentEnd),
                        start = Offset.Zero,
                        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                    )
                )
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.42f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            AnimatedCheckGlyph(
                progress = checkProgress,
                tint = Color.White,
                modifier = Modifier.size(26.dp),
                strokeWidthDp = 2.8f
            )
        }
    }
}

@Composable
private fun HabitCardBackFace(
    habit: Habit,
    accentStart: Color,
    accentEnd: Color,
    accentGlow: Color,
    isCompletedToday: Boolean,
    isFlipped: Boolean,
    onTick: () -> Unit,
    onUndo: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = EmberTheme.colors
    val currentTier = habit.tier
    val nextTier = RewardTier.nextAfter(currentTier)
    val progressFraction = if (nextTier != null) {
        val span = (nextTier.minDays - currentTier.minDays).coerceAtLeast(1)
        ((habit.currentStreak - currentTier.minDays).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    } else {
        1f
    }

    var confirmDelete by remember(habit.id) { mutableStateOf(false) }
    LaunchedEffect(confirmDelete, isFlipped) {
        if (!isFlipped) {
            confirmDelete = false
        } else if (confirmDelete) {
            delay(3_000L)
            confirmDelete = false
        }
    }

    val roseTint = if (colors.isDark) Color(0xFFFB7185) else Color(0xFFE11D48)

    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 200f),
        label = "tierProgressBar"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Back Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(accentStart.copy(alpha = 0.18f))
                        .border(1.dp, accentGlow.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    HabitGlyph(
                        icon = habit.icon,
                        tint = if (colors.isDark) accentGlow else accentEnd,
                        modifier = Modifier.size(16.dp),
                        strokeWidthDp = 2f
                    )
                }
                Text(
                    text = habit.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            RotateGlyph(
                tint = colors.textTertiary,
                modifier = Modifier.size(18.dp),
                strokeWidthDp = 1.8f
            )
        }

        // 3 Glass Stat Chips: Current, Best, Total
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatChip(
                label = "Current",
                value = habit.currentStreak.toString(),
                modifier = Modifier.weight(1f)
            )
            StatChip(
                label = "Best",
                value = habit.bestStreak.toString(),
                modifier = Modifier.weight(1f)
            )
            StatChip(
                label = "Total",
                value = habit.totalCompletions.toString(),
                modifier = Modifier.weight(1f)
            )
        }

        // Next RewardTier progress bar
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (nextTier != null) {
                        "Next: ${nextTier.title} (${nextTier.minDays}d)"
                    } else {
                        "Eternal tier reached"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = colors.textSecondary
                )
                if (nextTier != null) {
                    val remaining = (nextTier.minDays - habit.currentStreak).coerceAtLeast(0)
                    Text(
                        text = "${remaining}d left",
                        style = TabularStyle.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (colors.isDark) accentGlow else accentEnd
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(colors.cardOverlay)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress.coerceAtLeast(0.03f))
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(listOf(accentStart, accentEnd))
                        )
                )
            }
        }

        // 3 Tactile Action Buttons: Undo, Edit, Delete (with 2-step confirmation pill)
        AnimatedContent(
            targetState = confirmDelete,
            transitionSpec = {
                fadeIn(tween(180, easing = EmberMotion.CrispEase)) togetherWith
                    fadeOut(tween(140, easing = EmberMotion.CrispEase))
            },
            label = "backFaceActions"
        ) { confirming ->
            if (!confirming) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CardActionButton(
                        label = "Undo",
                        enabled = isCompletedToday,
                        interactive = isFlipped,
                        tint = colors.textPrimary,
                        onClick = onUndo,
                        modifier = Modifier.weight(1f),
                        icon = { tint ->
                            UndoGlyph(tint = tint, modifier = Modifier.size(16.dp), strokeWidthDp = 1.9f)
                        }
                    )
                    CardActionButton(
                        label = "Edit",
                        enabled = true,
                        interactive = isFlipped,
                        tint = colors.textPrimary,
                        onClick = onEdit,
                        modifier = Modifier.weight(1f),
                        icon = { tint ->
                            EditGlyph(tint = tint, modifier = Modifier.size(16.dp), strokeWidthDp = 1.9f)
                        }
                    )
                    CardActionButton(
                        label = "Delete",
                        enabled = true,
                        interactive = isFlipped,
                        tint = roseTint,
                        onClick = {
                            onTick()
                            confirmDelete = true
                        },
                        modifier = Modifier.weight(1f),
                        icon = { tint ->
                            TrashGlyph(tint = tint, modifier = Modifier.size(16.dp), strokeWidthDp = 1.9f)
                        }
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CardActionButton(
                        label = "Cancel",
                        enabled = true,
                        interactive = isFlipped,
                        tint = colors.textSecondary,
                        onClick = {
                            onTick()
                            confirmDelete = false
                        },
                        modifier = Modifier.weight(1f),
                        icon = { tint ->
                            CloseGlyph(tint = tint, modifier = Modifier.size(15.dp), strokeWidthDp = 1.9f)
                        }
                    )
                    CardActionButton(
                        label = "Tap to confirm",
                        enabled = true,
                        interactive = isFlipped,
                        tint = roseTint,
                        containerTint = roseTint.copy(alpha = if (colors.isDark) 0.16f else 0.12f),
                        borderTint = roseTint.copy(alpha = 0.45f),
                        onClick = {
                            confirmDelete = false
                            onDelete()
                        },
                        modifier = Modifier.weight(2f),
                        icon = { tint ->
                            TrashGlyph(tint = tint, modifier = Modifier.size(16.dp), strokeWidthDp = 1.9f)
                        }
                    )
                }
            }
        }

        Text(
            text = "Tap card to flip back",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun StatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = EmberTheme.colors
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.cardOverlay)
            .border(width = 0.8.dp, color = colors.glassBorder, shape = shape)
            .padding(vertical = 8.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = TabularStyle.copy(
                fontSize = 18.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Bold
            ),
            color = colors.textPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textTertiary
        )
    }
}

@Composable
private fun CardActionButton(
    label: String,
    enabled: Boolean,
    interactive: Boolean,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerTint: Color? = null,
    borderTint: Color? = null,
    icon: @Composable (Color) -> Unit
) {
    val colors = EmberTheme.colors
    val shape = RoundedCornerShape(14.dp)
    val effectiveTint = if (enabled) tint else colors.textTertiary.copy(alpha = 0.55f)
    val backgroundColor = when {
        !enabled -> colors.cardOverlay.copy(alpha = 0.45f)
        containerTint != null -> containerTint
        else -> colors.cardOverlay
    }
    val effectiveBorder = when {
        !enabled -> colors.glassBorder.copy(alpha = 0.45f)
        borderTint != null -> borderTint
        else -> colors.glassBorder
    }

    Row(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor)
            .border(
                width = 0.8.dp,
                color = effectiveBorder,
                shape = shape
            )
            .then(
                when {
                    !interactive -> Modifier
                    enabled -> Modifier.clickable(onClick = onClick)
                    else -> Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = true)
                            waitForUpOrCancellation()?.consume()
                        }
                    }
                }
            )
            .padding(vertical = 9.dp, horizontal = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon(effectiveTint)
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = effectiveTint,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
