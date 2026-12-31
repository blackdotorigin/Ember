package com.ember.streaks.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ember.streaks.domain.model.Habit
import com.ember.streaks.domain.model.HabitAccent
import com.ember.streaks.domain.model.HabitIcon
import com.ember.streaks.ui.theme.EmberMotion
import com.ember.streaks.ui.theme.EmberTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitEditorSheet(
    existing: Habit?,
    onSave: (id: String?, title: String, subtitle: String, icon: HabitIcon, accent: HabitAccent) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = EmberTheme.colors
    val haptics = rememberEmberHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current.density

    var title by remember(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
    var subtitle by remember(existing?.id) { mutableStateOf(existing?.subtitle.orEmpty()) }
    var selectedIcon by remember(existing?.id) { mutableStateOf(existing?.icon ?: HabitIcon.WATER) }
    var selectedAccent by remember(existing?.id) { mutableStateOf(existing?.accent ?: HabitAccent.AZURE) }
    var showTitleError by remember { mutableStateOf(false) }
    var isClosing by remember { mutableStateOf(false) }

    val startColor by animateColorAsState(
        targetValue = Color(selectedAccent.startHex),
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "editorAccentStart",
    )
    val endColor by animateColorAsState(
        targetValue = Color(selectedAccent.endHex),
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "editorAccentEnd",
    )
    val glowColor by animateColorAsState(
        targetValue = Color(selectedAccent.glowHex),
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "editorAccentGlow",
    )
    val onAccentColor by animateColorAsState(
        targetValue = if (Color(selectedAccent.startHex).luminance() > 0.55f) {
            Color(0xFF0F172A)
        } else {
            Color.White
        },
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "editorOnAccent",
    )

    fun dismissWithAnimation(afterDismiss: () -> Unit = onDismiss) {
        if (isClosing) return
        isClosing = true
        scope.launch {
            sheetState.hide()
        }.invokeOnCompletion {
            if (!sheetState.isVisible) {
                afterDismiss()
            } else {
                isClosing = false
            }
        }
    }

    fun attemptSave() {
        if (isClosing) return
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) {
            showTitleError = true
            haptics.undo()
            return
        }
        haptics.complete()
        val id = existing?.id
        val trimmedSubtitle = subtitle.trim()
        val icon = selectedIcon
        val accent = selectedAccent
        dismissWithAnimation {
            onSave(id, trimmedTitle, trimmedSubtitle, icon, accent)
        }
    }

    ModalBottomSheet(
        onDismissRequest = { dismissWithAnimation() },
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
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(top = 6.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Header row with title + live miniature 3D-glowing badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (existing == null) "New Habit" else "Edit Habit",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp,
                        ),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = selectedAccent.displayName + " · " + selectedIcon.displayName,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }

                // Live miniature 3D preview badge
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .graphicsLayer {
                            rotationX = 8f
                            rotationY = -8f
                            cameraDistance = 12f * density
                        }
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        glowColor.copy(alpha = 0.42f),
                                        Color.Transparent,
                                    ),
                                    radius = size.minDimension * 0.72f,
                                ),
                                radius = size.minDimension * 0.72f,
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                brush = Brush.linearGradient(
                                    colors = listOf(startColor, endColor),
                                ),
                            )
                            .border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = 0.34f),
                                shape = RoundedCornerShape(18.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        HabitGlyph(
                            icon = selectedIcon,
                            tint = onAccentColor,
                            modifier = Modifier.size(26.dp),
                            strokeWidthDp = 2.2f,
                        )
                    }
                }
            }

            // Text inputs
            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = startColor,
                unfocusedBorderColor = colors.glassBorder,
                errorBorderColor = Color(0xFFFB7185),
                focusedLabelColor = startColor,
                unfocusedLabelColor = colors.textSecondary,
                cursorColor = startColor,
                focusedContainerColor = if (colors.isDark) Color(0xFF141824) else Color(0xFFF6F7FB),
                unfocusedContainerColor = if (colors.isDark) Color(0xFF121622) else Color(0xFFF6F7FB),
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
            )

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (showTitleError && it.isNotBlank()) showTitleError = false
                    },
                    label = { Text("Habit name") },
                    placeholder = {
                        Text(
                            text = "Drink 4L of Water",
                            color = colors.textTertiary,
                        )
                    },
                    singleLine = true,
                    isError = showTitleError,
                    supportingText = if (showTitleError) {
                        { Text("Please enter a habit name.") }
                    } else {
                        null
                    },
                    shape = RoundedCornerShape(18.dp),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("Short note (optional)") },
                    placeholder = {
                        Text(
                            text = "4 liters daily",
                            color = colors.textTertiary,
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { attemptSave() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Accent swatch selector
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "ACCENT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textTertiary,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HabitAccent.entries.forEach { accent ->
                        val isSelected = accent == selectedAccent
                        val ringScale by animateFloatAsState(
                            targetValue = if (isSelected) 1f else 0.84f,
                            animationSpec = EmberMotion.TactileSpring,
                            label = "accentSwatchScale",
                        )
                        val orbStart = Color(accent.startHex)
                        val orbEnd = Color(accent.endHex)

                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .graphicsLayer {
                                    scaleX = ringScale
                                    scaleY = ringScale
                                }
                                .semantics {
                                    contentDescription = "${accent.displayName} accent"
                                }
                                .clip(CircleShape)
                                .border(
                                    width = if (isSelected) 2.dp else 0.dp,
                                    color = if (isSelected) orbStart else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.RadioButton,
                                    onClick = {
                                        haptics.tick()
                                        selectedAccent = accent
                                    },
                                )
                                .padding(5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        brush = Brush.linearGradient(
                                            colors = listOf(orbStart, orbEnd),
                                        ),
                                    ),
                            )
                        }
                    }
                }
            }

            // 4x2 Icon glyph picker
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "ICON",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textTertiary,
                )

                val iconRows = remember { HabitIcon.entries.chunked(4) }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    iconRows.forEach { rowIcons ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowIcons.forEach { icon ->
                                val isSelected = icon == selectedIcon
                                val tileScale by animateFloatAsState(
                                    targetValue = if (isSelected) 1f else 0.96f,
                                    animationSpec = EmberMotion.TactileSpring,
                                    label = "iconTileScale",
                                )
                                val tileShape = RoundedCornerShape(18.dp)

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .graphicsLayer {
                                            scaleX = tileScale
                                            scaleY = tileScale
                                        }
                                        .clip(tileShape)
                                        .background(
                                            if (isSelected) {
                                                startColor.copy(alpha = if (colors.isDark) 0.22f else 0.14f)
                                            } else {
                                                if (colors.isDark) Color(0xFF141824) else Color(0xFFF3F5FA)
                                            },
                                        )
                                        .border(
                                            width = if (isSelected) 1.4.dp else 1.dp,
                                            color = if (isSelected) startColor.copy(alpha = 0.72f) else colors.glassBorder,
                                            shape = tileShape,
                                        )
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            role = Role.RadioButton,
                                            onClick = {
                                                haptics.tick()
                                                selectedIcon = icon
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    HabitGlyph(
                                        icon = icon,
                                        tint = if (isSelected) startColor else colors.textSecondary,
                                        modifier = Modifier.size(24.dp),
                                        strokeWidthDp = 2.0f,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Sleek full-width pill save button
            val saveInteraction = remember { MutableInteractionSource() }
            val savePressed by saveInteraction.collectIsPressedAsState()
            val saveScale by animateFloatAsState(
                targetValue = if (savePressed) 0.97f else 1f,
                animationSpec = EmberMotion.TactileSpring,
                label = "saveButtonScale",
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .graphicsLayer {
                        scaleX = saveScale
                        scaleY = saveScale
                    }
                    .clip(CircleShape)
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(startColor, endColor),
                        ),
                    )
                    .clickable(
                        interactionSource = saveInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = ::attemptSave,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (existing == null) "Add Habit" else "Save Changes",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.2.sp,
                    ),
                    color = onAccentColor,
                )
            }
        }
    }
}
