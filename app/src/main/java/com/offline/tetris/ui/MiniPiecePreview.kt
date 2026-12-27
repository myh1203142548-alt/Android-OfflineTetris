package com.offline.tetris.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.offline.tetris.game.TetrominoShapes
import com.offline.tetris.game.TetrominoType

fun DrawScope.drawTetrisBlock(
    x: Float,
    y: Float,
    size: Float,
    baseColor: Color,
    palette: TetrisPalette,
    alpha: Float = 1f,
    isGhost: Boolean = false
) {
    if (isGhost) {
        val inset = size * 0.08f
        val boxSize = size - inset * 2f
        val ghostColor = if (palette.isRetroLcd) Color(0xFF306230) else baseColor
        drawRoundRect(
            color = ghostColor.copy(alpha = if (palette.isRetroLcd) 0.22f else 0.14f),
            topLeft = Offset(x + inset, y + inset),
            size = Size(boxSize, boxSize),
            cornerRadius = CornerRadius(size * 0.14f, size * 0.14f)
        )
        drawRoundRect(
            color = ghostColor.copy(alpha = if (palette.isRetroLcd) 0.65f else 0.62f),
            topLeft = Offset(x + inset, y + inset),
            size = Size(boxSize, boxSize),
            cornerRadius = CornerRadius(size * 0.14f, size * 0.14f),
            style = Stroke(width = (size * 0.09f).coerceAtLeast(1.5f))
        )
        return
    }

    if (palette.isRetroLcd) {
        val pad = size * 0.06f
        val outer = size - pad * 2f
        drawRect(
            color = baseColor.copy(alpha = alpha),
            topLeft = Offset(x + pad, y + pad),
            size = Size(outer, outer)
        )
        val innerGap = size * 0.17f
        val innerSize = size - innerGap * 2f
        drawRect(
            color = palette.boardBackground.copy(alpha = alpha),
            topLeft = Offset(x + innerGap, y + innerGap),
            size = Size(innerSize, innerSize)
        )
        val coreGap = size * 0.28f
        val coreSize = size - coreGap * 2f
        drawRect(
            color = baseColor.copy(alpha = alpha),
            topLeft = Offset(x + coreGap, y + coreGap),
            size = Size(coreSize, coreSize)
        )
        return
    }

    val pad = size * 0.045f
    val inner = size - pad * 2f
    val radius = CornerRadius(size * 0.16f, size * 0.16f)
    val left = x + pad
    val top = y + pad

    drawRoundRect(
        color = baseColor.copy(alpha = alpha),
        topLeft = Offset(left, top),
        size = Size(inner, inner),
        cornerRadius = radius
    )

    val bevel = (inner * 0.15f).coerceAtLeast(2f)
    // Top & left crisp specular highlight
    drawRoundRect(
        color = Color.White.copy(alpha = 0.34f * alpha),
        topLeft = Offset(left + inner * 0.08f, top + inner * 0.06f),
        size = Size(inner * 0.84f, bevel),
        cornerRadius = CornerRadius(bevel * 0.5f, bevel * 0.5f)
    )
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.22f * alpha),
        topLeft = Offset(left + inner * 0.06f, top + inner - bevel - inner * 0.04f),
        size = Size(inner * 0.88f, bevel),
        cornerRadius = CornerRadius(bevel * 0.5f, bevel * 0.5f)
    )
    // Inner face gleam
    val centerPad = inner * 0.24f
    val centerSize = inner - centerPad * 2f
    drawRoundRect(
        color = Color.White.copy(alpha = 0.12f * alpha),
        topLeft = Offset(left + centerPad, top + centerPad),
        size = Size(centerSize, centerSize),
        cornerRadius = CornerRadius(size * 0.08f, size * 0.08f)
    )
}

@Composable
fun MiniPiecePreview(
    type: TetrominoType?,
    palette: TetrisPalette,
    modifier: Modifier = Modifier,
    dimmed: Boolean = false
) {
    Canvas(modifier = modifier) {
        if (type == null) return@Canvas
        val cells = TetrominoShapes.getCells(type, rotation = 0)
        val minCol = cells.minOf { it.col }
        val maxCol = cells.maxOf { it.col }
        val minRow = cells.minOf { it.row }
        val maxRow = cells.maxOf { it.row }
        val spanCols = maxCol - minCol + 1
        val spanRows = maxRow - minRow + 1

        val cellSize = minOf(
            size.width / (spanCols.coerceAtLeast(3) + 0.5f),
            size.height / (spanRows.coerceAtLeast(2) + 0.5f)
        )
        val totalW = spanCols * cellSize
        val totalH = spanRows * cellSize
        val startX = (size.width - totalW) / 2f
        val startY = (size.height - totalH) / 2f
        val color = palette.pieceColor(type)
        val alpha = if (dimmed) 0.42f else 1f

        cells.forEach { cell ->
            val dx = (cell.col - minCol) * cellSize
            val dy = (cell.row - minRow) * cellSize
            drawTetrisBlock(
                x = startX + dx,
                y = startY + dy,
                size = cellSize,
                baseColor = color,
                palette = palette,
                alpha = alpha
            )
        }
    }
}
