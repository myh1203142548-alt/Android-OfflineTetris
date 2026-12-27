package com.offline.tetris.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.offline.tetris.data.GameTheme
import com.offline.tetris.game.TetrominoType

@Immutable
data class TetrisPalette(
    val theme: GameTheme,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val boardBackground: Color,
    val boardBorder: Color,
    val gridLine: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val accentOn: Color,
    val danger: Color,
    val success: Color,
    val controlBg: Color,
    val controlPressedBg: Color,
    val controlBorder: Color,
    val overlayScrim: Color,
    val isRetroLcd: Boolean,
    val isLight: Boolean,
    private val pieceColors: Map<TetrominoType, Color>
) {
    fun pieceColor(type: TetrominoType): Color = pieceColors.getValue(type)
}

fun paletteFor(theme: GameTheme): TetrisPalette = when (theme) {
    GameTheme.CYBER_DARK -> TetrisPalette(
        theme = theme,
        background = Color(0xFF0B1020),
        surface = Color(0xFF131B31),
        surfaceVariant = Color(0xFF1A2542),
        boardBackground = Color(0xFF070B16),
        boardBorder = Color(0xFF28375E),
        gridLine = Color(0xFF162039),
        textPrimary = Color(0xFFF1F5F9),
        textSecondary = Color(0xFF94A3B8),
        accent = Color(0xFF22D3EE),
        accentOn = Color(0xFF04242D),
        danger = Color(0xFFFB7185),
        success = Color(0xFF4ADE80),
        controlBg = Color(0xFF16203A),
        controlPressedBg = Color(0xFF24355E),
        controlBorder = Color(0xFF2C3E6B),
        overlayScrim = Color(0xC8050811),
        isRetroLcd = false,
        isLight = false,
        pieceColors = mapOf(
            TetrominoType.I to Color(0xFF22D3EE),
            TetrominoType.O to Color(0xFFFACC15),
            TetrominoType.T to Color(0xFFC084FC),
            TetrominoType.S to Color(0xFF4ADE80),
            TetrominoType.Z to Color(0xFFFB7185),
            TetrominoType.J to Color(0xFF60A5FA),
            TetrominoType.L to Color(0xFFFB923C)
        )
    )

    GameTheme.RETRO_LCD -> TetrisPalette(
        theme = theme,
        background = Color(0xFF2A2F22),
        surface = Color(0xFF39402E),
        surfaceVariant = Color(0xFF474F39),
        boardBackground = Color(0xFF9BBC0F),
        boardBorder = Color(0xFF0F380F),
        gridLine = Color(0xFF8BAC0F),
        textPrimary = Color(0xFFE7F0C5),
        textSecondary = Color(0xFFB7C493),
        accent = Color(0xFF9BBC0F),
        accentOn = Color(0xFF0F380F),
        danger = Color(0xFFE07A5F),
        success = Color(0xFFB4D455),
        controlBg = Color(0xFF434A36),
        controlPressedBg = Color(0xFF5A6449),
        controlBorder = Color(0xFF6B7756),
        overlayScrim = Color(0xD61A1E15),
        isRetroLcd = true,
        isLight = false,
        pieceColors = mapOf(
            TetrominoType.I to Color(0xFF0F380F),
            TetrominoType.O to Color(0xFF0F380F),
            TetrominoType.T to Color(0xFF0F380F),
            TetrominoType.S to Color(0xFF306230),
            TetrominoType.Z to Color(0xFF306230),
            TetrominoType.J to Color(0xFF0F380F),
            TetrominoType.L to Color(0xFF306230)
        )
    )

    GameTheme.CLEAN_LIGHT -> TetrisPalette(
        theme = theme,
        background = Color(0xFFF3F6FB),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFE6ECF6),
        boardBackground = Color(0xFFECF1F8),
        boardBorder = Color(0xFFCBD5E1),
        gridLine = Color(0xFFD9E2EE),
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF64748B),
        accent = Color(0xFF2563EB),
        accentOn = Color(0xFFFFFFFF),
        danger = Color(0xFFE11D48),
        success = Color(0xFF16A34A),
        controlBg = Color(0xFFFFFFFF),
        controlPressedBg = Color(0xFFDBEAFE),
        controlBorder = Color(0xFFCBD5E1),
        overlayScrim = Color(0xC2E2E8F0),
        isRetroLcd = false,
        isLight = true,
        pieceColors = mapOf(
            TetrominoType.I to Color(0xFF06B6D4),
            TetrominoType.O to Color(0xFFEAB308),
            TetrominoType.T to Color(0xFF9333EA),
            TetrominoType.S to Color(0xFF16A34A),
            TetrominoType.Z to Color(0xFFE11D48),
            TetrominoType.J to Color(0xFF2563EB),
            TetrominoType.L to Color(0xFFEA580C)
        )
    )
}
