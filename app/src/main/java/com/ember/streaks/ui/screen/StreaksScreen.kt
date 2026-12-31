package com.ember.streaks.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ember.streaks.domain.model.RewardTier
import com.ember.streaks.ui.components.AmbientBackdrop
import com.ember.streaks.ui.components.CloseGlyph
import com.ember.streaks.ui.components.FlameGlyph
import com.ember.streaks.ui.components.HabitCard3D
import com.ember.streaks.ui.components.HabitEditorSheet
import com.ember.streaks.ui.components.HeroProgressHeader
import com.ember.streaks.ui.components.MilestoneCelebrationOverlay
import com.ember.streaks.ui.components.ParticleBurstOverlay
import com.ember.streaks.ui.components.StreakSkeletonScreen
import com.ember.streaks.ui.components.TrophiesSheet
import com.ember.streaks.ui.components.rememberEmberHaptics
import com.ember.streaks.ui.state.StreakViewModel
import com.ember.streaks.ui.theme.EmberMotion
import com.ember.streaks.ui.theme.EmberTheme
import kotlinx.coroutines.delay

@Composable
fun StreaksScreen(
    viewModel: StreakViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = EmberTheme.colors
    val haptics = rememberEmberHaptics()

    // Trigger milestone haptic pattern whenever a new celebration appears.
    val celebrationKey = state.pendingCelebration?.let { "${it.habitId}-${it.tier.name}-${it.streakCount}" }
    LaunchedEffect(celebrationKey) {
        if (state.pendingCelebration != null) {
            haptics.milestone()
        }
    }

    // Auto-dismiss transient error banner after 4 seconds.
    LaunchedEffect(state.errorMessage) {
        if (state.errorMessage != null) {
            delay(4_000L)
            viewModel.onDismissError()
        }
    }

    val backdropTint = remember(state.burstTriggerId, state.burstAccent, state.highestTier, colors.accentPrimary) {
        when {
            state.burstTriggerId > 0L -> Color(state.burstAccent.startHex)
            state.highestTier != RewardTier.SEED -> Color(state.highestTier.primaryHex)
            else -> colors.accentPrimary
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AmbientBackdrop(primaryAccent = backdropTint)

        AnimatedContent(
            targetState = state.isLoading,
            transitionSpec = {
                (fadeIn(animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)) +
                    scaleIn(
                        initialScale = 0.985f,
                        animationSpec = tween(durationMillis = 380, easing = EmberMotion.CrispEase),
                    )) togetherWith fadeOut(
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                )
            },
            label = "loadingToContent",
            modifier = Modifier.fillMaxSize(),
        ) { loading ->
            if (loading) {
                StreakSkeletonScreen(
                    modifier = Modifier
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                )
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    val layoutDirection = LocalLayoutDirection.current
                    val insetsPadding = WindowInsets.systemBars
                        .union(WindowInsets.displayCutout)
                        .asPaddingValues()

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 20.dp + insetsPadding.calculateStartPadding(layoutDirection),
                            end = 20.dp + insetsPadding.calculateEndPadding(layoutDirection),
                            top = 14.dp + insetsPadding.calculateTopPadding(),
                            bottom = 36.dp + insetsPadding.calculateBottomPadding(),
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        item(key = "hero_header") {
                            HeroProgressHeader(
                                todayLabel = state.todayLabel,
                                completedCount = state.completedTodayCount,
                                totalCount = state.totalHabitsCount,
                                combinedActiveStreak = state.combinedActiveStreak,
                                highestTier = state.highestTier,
                                onOpenTrophies = viewModel::onOpenTrophies,
                                onAddHabit = viewModel::onOpenCreateEditor,
                                modifier = Modifier.padding(bottom = 4.dp),
                            )
                        }

                        if (state.habits.isEmpty()) {
                            item(key = "empty_state") {
                                EmptyHabitsState(
                                    onAddHabit = {
                                        haptics.press()
                                        viewModel.onOpenCreateEditor()
                                    },
                                )
                            }
                        } else {
                            itemsIndexed(
                                items = state.habits,
                                key = { _, habit -> habit.id },
                            ) { index, habit ->
                                val sevenDays = remember(state.todayIso, habit) {
                                    viewModel.lastSevenDays(habit)
                                }
                                val isCompletedToday = habit.isCompletedOn(state.todayIso)

                                HabitCard3D(
                                    habit = habit,
                                    isCompletedToday = isCompletedToday,
                                    sevenDays = sevenDays,
                                    entranceDelayMs = (index * 55).coerceAtMost(330),
                                    onComplete = { viewModel.onCompleteHabit(habit.id) },
                                    onUndo = { viewModel.onUndoHabit(habit.id) },
                                    onEdit = { viewModel.onOpenEditEditor(habit) },
                                    onDelete = { viewModel.onDeleteHabit(habit.id) },
                                )
                            }
                        }
                    }

                    // Non-blocking 120fps particle burst layer over cards
                    ParticleBurstOverlay(
                        triggerId = state.burstTriggerId,
                        accent = state.burstAccent,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        // Apple Fitness-style milestone award overlay
        MilestoneCelebrationOverlay(
            unlock = state.pendingCelebration,
            onDismiss = viewModel::onDismissCelebration,
        )

        // Subtle floating bottom error banner
        AnimatedVisibility(
            visible = state.errorMessage != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(tween(220)),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            state.errorMessage?.let { message ->
                ErrorGlassBanner(
                    message = message,
                    onDismiss = viewModel::onDismissError,
                )
            }
        }

        if (state.showTrophiesSheet) {
            TrophiesSheet(
                unlockedTiers = state.unlockedTiers,
                onDismiss = viewModel::onDismissTrophies,
            )
        }

        if (state.showEditorSheet) {
            HabitEditorSheet(
                existing = state.editorTarget,
                onSave = viewModel::onSaveHabit,
                onDismiss = viewModel::onDismissEditor,
            )
        }
    }
}

@Composable
private fun EmptyHabitsState(
    onAddHabit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = EmberTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val buttonScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = EmberMotion.TactileSpring,
        label = "emptyAddScale",
    )
    val cardShape = RoundedCornerShape(28.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(cardShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = if (colors.isDark) {
                        listOf(Color(0xB8141824), Color(0x990D1019))
                    } else {
                        listOf(Color(0xF5FFFFFF), Color(0xE8F5F7FC))
                    },
                ),
            )
            .border(width = 1.dp, color = colors.glassBorder, shape = cardShape)
            .padding(horizontal = 28.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(colors.accentPrimary.copy(alpha = if (colors.isDark) 0.16f else 0.12f))
                .border(
                    width = 1.dp,
                    color = colors.accentPrimary.copy(alpha = 0.34f),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            FlameGlyph(
                tint = colors.accentPrimary,
                modifier = Modifier.size(28.dp),
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "No rituals yet",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.3).sp,
            ),
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Create a daily habit to start building an independent streak.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 260.dp),
        )

        Spacer(modifier = Modifier.height(24.dp))

        Box(
            modifier = Modifier
                .height(48.dp)
                .graphicsLayer {
                    scaleX = buttonScale
                    scaleY = buttonScale
                }
                .clip(CircleShape)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(colors.accentGlow, colors.accentPrimary),
                    ),
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onAddHabit,
                )
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Add your first habit",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                ),
                color = Color(0xFF0B0705),
            )
        }
    }
}

@Composable
private fun ErrorGlassBanner(
    message: String,
    onDismiss: () -> Unit,
) {
    val colors = EmberTheme.colors
    val shape = RoundedCornerShape(18.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (colors.isDark) Color(0xEE1A1E2B) else Color(0xF5FFFFFF))
            .border(
                width = 1.dp,
                color = Color(0xFFFB7185).copy(alpha = 0.45f),
                shape = shape,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            CloseGlyph(
                tint = colors.textSecondary,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}
