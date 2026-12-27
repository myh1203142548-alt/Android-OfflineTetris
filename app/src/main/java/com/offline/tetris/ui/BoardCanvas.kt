package com.offline.tetris.ui

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offline.tetris.game.CalloutBanner
import com.offline.tetris.game.GameConstants
import com.offline.tetris.game.GameStatus
import com.offline.tetris.game.TetrisState
import com.offline.tetris.game.TetrominoShapes
import kotlinx.coroutines.delay
import kotlin.math.abs

@Composable
fun BoardCanvas(
    state: TetrisState,
    palette: TetrisPalette,
    showGhostPiece: Boolean,
    touchGesturesEnabled: Boolean,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onSoftDrop: () -> Unit,
    onHardDrop: () -> Unit,
    onRotateCw: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trailAlpha = remember { Animatable(0f) }
    val trailId = state.hardDropTrail?.id
    LaunchedEffect(trailId) {
        if (trailId != null) {
            trailAlpha.snapTo(1f)
            trailAlpha.animateTo(0f, animationSpec = tween(durationMillis = 220))
        }
    }

    var visibleCallout by remember { mutableStateOf<CalloutBanner?>(null) }
    LaunchedEffect(state.callout?.id) {
        val current = state.callout
        if (current != null) {
            visibleCallout = current
            delay(950L)
            if (visibleCallout?.id == current.id) {
                visibleCallout = null
            }
        }
    }

    val currentStatus by rememberUpdatedState(state.status)
    val currentGesturesEnabled by rememberUpdatedState(touchGesturesEnabled)
    val currentMoveLeft by rememberUpdatedState(onMoveLeft)
    val currentMoveRight by rememberUpdatedState(onMoveRight)
    val currentSoftDrop by rememberUpdatedState(onSoftDrop)
    val currentHardDrop by rememberUpdatedState(onHardDrop)
    val currentRotateCw by rememberUpdatedState(onRotateCw)

    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(palette.boardBackground)
            .border(width = 2.dp, color = palette.boardBorder, shape = shape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!currentGesturesEnabled || currentStatus != GameStatus.PLAYING) {
                        return@awaitEachGesture
                    }
                    val cellW = (size.width / GameConstants.BOARD_COLS.toFloat()).coerceAtLeast(18f)
                    val horizontalStep = cellW * 0.85f
                    val verticalStep = cellW * 0.9f
                    val startTime = SystemClock.elapsedRealtime()
                    val startPos = down.position
                    var lastPos = startPos
                    var accX = 0f
                    var accY = 0f
                    var didDrag = false
                    var hardDropped = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            val elapsed = SystemClock.elapsedRealtime() - startTime
                            val totalDx = lastPos.x - startPos.x
                            val totalDy = lastPos.y - startPos.y
                            if (!hardDropped && elapsed < 190L && totalDy >= cellW * 2.5f && abs(totalDy) > abs(totalDx) * 1.6f) {
                                currentHardDrop()
                            } else if (!didDrag && elapsed < 260L && abs(totalDx) < cellW * 0.45f && abs(totalDy) < cellW * 0.45f) {
                                currentRotateCw()
                            }
                            break
                        }

                        val dx = change.position.x - lastPos.x
                        val dy = change.position.y - lastPos.y
                        lastPos = change.position
                        accX += dx
                        accY += dy

                        if (abs(change.position.x - startPos.x) > cellW * 0.4f || abs(change.position.y - startPos.y) > cellW * 0.4f) {
                            didDrag = true
                        }

                        while (accX >= horizontalStep) {
                            currentMoveRight()
                            accX -= horizontalStep
                            accY = 0f
                        }
                        while (accX <= -horizontalStep) {
                            currentMoveLeft()
                            accX += horizontalStep
                            accY = 0f
                        }
                        while (accY >= verticalStep) {
                            currentSoftDrop()
                            accY -= verticalStep
                            accX = 0f
                        }

                        val elapsed = SystemClock.elapsedRealtime() - startTime
                        val totalDy = change.position.y - startPos.y
                        val totalDx = change.position.x - startPos.x
                        if (!hardDropped && elapsed < 160L && totalDy >= cellW * 3.2f && abs(totalDy) > abs(totalDx) * 1.8f) {
                            currentHardDrop()
                            hardDropped = true
                        }
                        change.consume()
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cellSize = size.width / GameConstants.BOARD_COLS.toFloat()

            // Grid lines
            val strokeW = 1f
            for (c in 1 until GameConstants.BOARD_COLS) {
                val x = c * cellSize
                drawLine(
                    color = palette.gridLine,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = strokeW
                )
            }
            for (r in 1 until GameConstants.VISIBLE_ROWS) {
                val y = r * cellSize
                drawLine(
                    color = palette.gridLine,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = strokeW
                )
            }

            // Hard-drop beam trail
            val trail = state.hardDropTrail
            if (trail != null && trailAlpha.value > 0.01f) {
                val beamColor = if (palette.isRetroLcd) Color(0xFF306230) else palette.pieceColor(trail.type)
                val startRowVis = (trail.fromRow - GameConstants.HIDDEN_ROWS).coerceAtLeast(0)
                val endRowVis = (trail.toRow - GameConstants.HIDDEN_ROWS + 1).coerceIn(0, GameConstants.VISIBLE_ROWS)
                val topY = startRowVis * cellSize
                val height = ((endRowVis - startRowVis) * cellSize).coerceAtLeast(0f)
                if (height > 0f) {
                    val brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            beamColor.copy(alpha = 0.28f * trailAlpha.value)
                        ),
                        startY = topY,
                        endY = topY + height
                    )
                    trail.columns.forEach { col ->
                        drawRect(
                            brush = brush,
                            topLeft = Offset(col * cellSize, topY),
                            size = Size(cellSize, height)
                        )
                    }
                }
            }

            // Locked cells
            for (r in 0 until GameConstants.VISIBLE_ROWS) {
                val totalRow = r + GameConstants.HIDDEN_ROWS
                val isClearing = totalRow in state.clearingRows
                val rowData = state.visibleBoard[r]
                for (c in 0 until GameConstants.BOARD_COLS) {
                    val type = rowData[c] ?: continue
                    val x = c * cellSize
                    val y = r * cellSize
                    if (isClearing) {
                        drawRect(
                            color = if (palette.isRetroLcd) Color(0xFFE7F0C5) else Color.White.copy(alpha = 0.92f),
                            topLeft = Offset(x, y + 1f),
                            size = Size(cellSize, cellSize - 2f)
                        )
                    } else {
                        drawTetrisBlock(
                            x = x,
                            y = y,
                            size = cellSize,
                            baseColor = palette.pieceColor(type),
                            palette = palette
                        )
                    }
                }
            }

            // Ghost piece
            val active = state.activePiece
            val ghostRow = state.ghostRow
            if (showGhostPiece && active != null && ghostRow != null && state.clearingRows.isEmpty() && ghostRow != active.row) {
                val ghostColor = palette.pieceColor(active.type)
                TetrominoShapes.getCells(active.type, active.rotation).forEach { offset ->
                    val drawRow = ghostRow + offset.row - GameConstants.HIDDEN_ROWS
                    val drawCol = active.col + offset.col
                    if (drawRow in 0 until GameConstants.VISIBLE_ROWS && drawCol in 0 until GameConstants.BOARD_COLS) {
                        drawTetrisBlock(
                            x = drawCol * cellSize,
                            y = drawRow * cellSize,
                            size = cellSize,
                            baseColor = ghostColor,
                            palette = palette,
                            isGhost = true
                        )
                    }
                }
            }

            // Active falling piece
            if (active != null && state.clearingRows.isEmpty()) {
                val activeColor = palette.pieceColor(active.type)
                active.cells().forEach { cell ->
                    val drawRow = cell.row - GameConstants.HIDDEN_ROWS
                    if (drawRow in 0 until GameConstants.VISIBLE_ROWS && cell.col in 0 until GameConstants.BOARD_COLS) {
                        drawTetrisBlock(
                            x = cell.col * cellSize,
                            y = drawRow * cellSize,
                            size = cellSize,
                            baseColor = activeColor,
                            palette = palette
                        )
                    }
                }
            }
        }

        // Animated callout pill
        AnimatedVisibility(
            visible = visibleCallout != null && state.status == GameStatus.PLAYING,
            enter = fadeIn(tween(120)) + scaleIn(tween(160), initialScale = 0.85f),
            exit = fadeOut(tween(240)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 24.dp)
        ) {
            val callout = visibleCallout ?: return@AnimatedVisibility
            val bgColor = if (callout.isSpecial) palette.accent else palette.surfaceVariant.copy(alpha = 0.94f)
            val fgColor = if (callout.isSpecial) palette.accentOn else palette.textPrimary
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(bgColor)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = callout.title,
                    color = fgColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp
                )
                if (!callout.subtitle.isNullOrBlank()) {
                    Text(
                        text = callout.subtitle,
                        color = fgColor.copy(alpha = 0.88f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
