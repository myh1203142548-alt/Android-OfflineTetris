package com.offline.tetris.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ControlDeck(
    palette: TetrisPalette,
    enabled: Boolean,
    canHold: Boolean,
    hapticsEnabled: Boolean,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onSoftDrop: () -> Unit,
    onHardDrop: () -> Unit,
    onRotateCw: () -> Unit,
    onRotateCcw: () -> Unit,
    onHold: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(152.dp)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left cluster: direction controls with DAS/ARR repeat
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.15f),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RepeatableArcadeButton(
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    label = "左移",
                    description = "左移",
                    palette = palette,
                    enabled = enabled,
                    hapticsEnabled = hapticsEnabled,
                    initialDelayMs = 160L,
                    repeatIntervalMs = 55L,
                    onTrigger = onMoveLeft,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                RepeatableArcadeButton(
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    label = "右移",
                    description = "右移",
                    palette = palette,
                    enabled = enabled,
                    hapticsEnabled = hapticsEnabled,
                    initialDelayMs = 160L,
                    repeatIntervalMs = 55L,
                    onTrigger = onMoveRight,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
            RepeatableArcadeButton(
                icon = Icons.Rounded.KeyboardArrowDown,
                label = "软降",
                description = "软降",
                palette = palette,
                enabled = enabled,
                hapticsEnabled = hapticsEnabled,
                initialDelayMs = 120L,
                repeatIntervalMs = 45L,
                onTrigger = onSoftDrop,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.9f)
            )
        }

        // Right cluster: hold, rotate CCW, hard drop, rotate CW
        Column(
            modifier = Modifier
                .weight(1.05f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.86f),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ArcadeActionButton(
                    icon = Icons.AutoMirrored.Rounded.RotateLeft,
                    label = "逆转",
                    description = "逆时针旋转",
                    palette = palette,
                    enabled = enabled,
                    hapticsEnabled = hapticsEnabled,
                    emphasized = false,
                    onTrigger = onRotateCcw,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                ArcadeActionButton(
                    icon = Icons.Rounded.SwapHoriz,
                    label = "暂存",
                    description = "暂存方块",
                    palette = palette,
                    enabled = enabled && canHold,
                    hapticsEnabled = hapticsEnabled,
                    emphasized = false,
                    onTrigger = onHold,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.18f),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ArcadeActionButton(
                    icon = Icons.Rounded.VerticalAlignBottom,
                    label = "硬降",
                    description = "硬降到底",
                    palette = palette,
                    enabled = enabled,
                    hapticsEnabled = hapticsEnabled,
                    emphasized = false,
                    accentTint = palette.danger,
                    onTrigger = onHardDrop,
                    modifier = Modifier
                        .weight(0.88f)
                        .fillMaxHeight()
                )
                ArcadeActionButton(
                    icon = Icons.AutoMirrored.Rounded.RotateRight,
                    label = "旋转",
                    description = "顺时针旋转",
                    palette = palette,
                    enabled = enabled,
                    hapticsEnabled = hapticsEnabled,
                    emphasized = true,
                    onTrigger = onRotateCw,
                    modifier = Modifier
                        .weight(1.12f)
                        .fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun RepeatableArcadeButton(
    icon: ImageVector,
    label: String,
    description: String,
    palette: TetrisPalette,
    enabled: Boolean,
    hapticsEnabled: Boolean,
    initialDelayMs: Long,
    repeatIntervalMs: Long,
    onTrigger: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }
    val currentEnabled by rememberUpdatedState(enabled)
    val currentHaptics by rememberUpdatedState(hapticsEnabled)
    val currentTrigger by rememberUpdatedState(onTrigger)

    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.94f else 1f,
        animationSpec = tween(durationMillis = 70),
        label = "repeatScale"
    )
    val bgColor = when {
        !enabled -> palette.controlBg.copy(alpha = 0.55f)
        pressed -> palette.controlPressedBg
        else -> palette.controlBg
    }
    val shape = RoundedCornerShape(14.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bgColor)
            .border(1.dp, palette.controlBorder, shape)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                role = Role.Button
                onClick(label = description) {
                    if (currentEnabled) {
                        currentTrigger()
                        true
                    } else {
                        false
                    }
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    if (!currentEnabled) return@awaitEachGesture
                    pressed = true
                    if (currentHaptics) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    currentTrigger()
                    val repeatJob = scope.launch {
                        delay(initialDelayMs)
                        while (currentEnabled) {
                            currentTrigger()
                            delay(repeatIntervalMs)
                        }
                    }
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        repeatJob.cancel()
                        pressed = false
                    }
                }
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) palette.textPrimary else palette.textSecondary.copy(alpha = 0.5f),
                modifier = Modifier.size(28.dp)
            )
            if (label == "软降") {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = label,
                    color = if (enabled) palette.textPrimary else palette.textSecondary.copy(alpha = 0.5f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ArcadeActionButton(
    icon: ImageVector,
    label: String,
    description: String,
    palette: TetrisPalette,
    enabled: Boolean,
    hapticsEnabled: Boolean,
    emphasized: Boolean,
    accentTint: Color? = null,
    onTrigger: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }
    val currentEnabled by rememberUpdatedState(enabled)
    val currentHaptics by rememberUpdatedState(hapticsEnabled)
    val currentTrigger by rememberUpdatedState(onTrigger)

    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.94f else 1f,
        animationSpec = tween(durationMillis = 70),
        label = "actionScale"
    )
    val shape = RoundedCornerShape(14.dp)
    val bgColor = when {
        emphasized && enabled && pressed -> palette.accent.copy(alpha = 0.82f)
        emphasized && enabled -> palette.accent
        !enabled -> palette.controlBg.copy(alpha = 0.5f)
        pressed -> palette.controlPressedBg
        else -> palette.controlBg
    }
    val fgColor = when {
        emphasized && enabled -> palette.accentOn
        !enabled -> palette.textSecondary.copy(alpha = 0.45f)
        accentTint != null -> accentTint
        else -> palette.textPrimary
    }
    val borderColor = if (emphasized && enabled) palette.accent else palette.controlBorder

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                role = Role.Button
                onClick(label = description) {
                    if (currentEnabled) {
                        currentTrigger()
                        true
                    } else {
                        false
                    }
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    if (!currentEnabled) return@awaitEachGesture
                    pressed = true
                    if (currentHaptics) {
                        haptics.performHapticFeedback(
                            if (accentTint != null) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                        )
                    }
                    currentTrigger()
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        pressed = false
                    }
                }
            }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(if (emphasized) 28.dp else 21.dp)
            )
            Text(
                text = label,
                color = fgColor,
                fontSize = if (emphasized) 12.sp else 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
