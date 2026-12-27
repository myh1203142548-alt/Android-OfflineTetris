package com.offline.tetris.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offline.tetris.data.HighScores
import com.offline.tetris.game.GameMode
import com.offline.tetris.game.SavedGameSnapshot
import com.offline.tetris.game.TetrisEngine
import com.offline.tetris.game.TetrominoType
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    uiState: TetrisUiState,
    palette: TetrisPalette,
    onSelectMode: (GameMode) -> Unit,
    onStartLevelChange: (Int) -> Unit,
    onStartNewGame: () -> Unit,
    onResumeSavedGame: () -> Unit,
    onCycleTheme: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top status pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.boardBorder, RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WifiOff,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "完全离线 · 无需联网",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.boardBorder, RoundedCornerShape(999.dp))
                    .clickable(onClick = onCycleTheme)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = "切换主题",
                    tint = palette.accent,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = palette.theme.titleZh,
                    color = palette.textPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(26.dp))

        // Stylized emblem
        TetrisEmblem(palette = palette)

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "俄罗斯方块",
            color = palette.textPrimary,
            fontSize = 34.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 2.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "7-Bag 随机 · SRS 踢墙 · 触控与按键双模式",
            color = palette.textSecondary,
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Resume card if saved game exists
        val snapshot = uiState.savedSnapshot
        if (snapshot != null) {
            ResumeSavedCard(
                snapshot = snapshot,
                palette = palette,
                onClick = onResumeSavedGame
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Mode selector
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GameMode.entries.forEach { mode ->
                ModeCard(
                    mode = mode,
                    selected = uiState.selectedMode == mode,
                    bestLabel = bestRecordLabel(mode, uiState.highScores),
                    palette = palette,
                    onClick = { onSelectMode(mode) }
                )
            }
        }

        // Start level selector (Classic mode only)
        if (uiState.selectedMode == GameMode.CLASSIC) {
            Spacer(modifier = Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.boardBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "起始等级",
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "LV ${uiState.settings.startLevel}",
                        color = palette.accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Slider(
                    value = uiState.settings.startLevel.toFloat(),
                    onValueChange = { onStartLevelChange(it.roundToInt()) },
                    valueRange = 1f..15f,
                    steps = 13,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.accent,
                        activeTrackColor = palette.accent,
                        inactiveTrackColor = palette.surfaceVariant
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Start button
        Button(
            onClick = onStartNewGame,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.accent,
                contentColor = palette.accentOn
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "开始游戏",
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Footer actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FooterButton(
                icon = Icons.Rounded.BarChart,
                label = "战绩与备份",
                palette = palette,
                onClick = onOpenStats,
                modifier = Modifier.weight(1f)
            )
            FooterButton(
                icon = Icons.Rounded.Settings,
                label = "游戏设置",
                palette = palette,
                onClick = onOpenSettings,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun TetrisEmblem(palette: TetrisPalette) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(92.dp)
            .clip(shape)
            .background(palette.surface)
            .border(2.dp, palette.boardBorder, shape)
    ) {
        Canvas(modifier = Modifier.size(64.dp)) {
            val s = size.width / 3f
            // T-piece on top
            drawTetrisBlock(s, 0f, s, palette.pieceColor(TetrominoType.T), palette)
            drawTetrisBlock(0f, s, s, palette.pieceColor(TetrominoType.T), palette)
            drawTetrisBlock(s, s, s, palette.pieceColor(TetrominoType.T), palette)
            drawTetrisBlock(s * 2f, s, s, palette.pieceColor(TetrominoType.T), palette)
            // Accent base row
            drawTetrisBlock(0f, s * 2f, s, palette.pieceColor(TetrominoType.I), palette)
            drawTetrisBlock(s, s * 2f, s, palette.pieceColor(TetrominoType.O), palette)
            drawTetrisBlock(s * 2f, s * 2f, s, palette.pieceColor(TetrominoType.L), palette)
        }
    }
}

@Composable
private fun ResumeSavedCard(
    snapshot: SavedGameSnapshot,
    palette: TetrisPalette,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.surfaceVariant)
            .border(1.5.dp, palette.accent.copy(alpha = 0.7f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "继续上次对局",
                color = palette.accent,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${snapshot.mode.titleZh} · ${snapshot.score}分 · ${snapshot.lines}行 · LV ${snapshot.level}",
                color = palette.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.accent)
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "继续游戏",
                tint = palette.accentOn,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun ModeCard(
    mode: GameMode,
    selected: Boolean,
    bestLabel: String,
    palette: TetrisPalette,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val bg = if (selected) palette.surfaceVariant else palette.surface
    val border = if (selected) palette.accent else palette.boardBorder
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .border(width = if (selected) 2.dp else 1.dp, color = border, shape = shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = mode.titleZh,
                color = palette.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = mode.subtitleZh,
                color = palette.textSecondary,
                fontSize = 12.sp
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "最佳记录",
                color = palette.textSecondary,
                fontSize = 10.sp
            )
            Text(
                text = bestLabel,
                color = if (selected) palette.accent else palette.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun FooterButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    palette: TetrisPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(palette.surface)
            .border(1.dp, palette.boardBorder, shape)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = palette.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun bestRecordLabel(mode: GameMode, highScores: HighScores): String = when (mode) {
    GameMode.CLASSIC -> if (highScores.classicBestScore > 0L) "${highScores.classicBestScore}" else "暂无"
    GameMode.SPRINT_40 -> highScores.sprintBestTimeMs?.let { TetrisEngine.formatElapsed(it) } ?: "暂无"
    GameMode.ULTRA_2M -> if (highScores.ultraBestScore > 0L) "${highScores.ultraBestScore}" else "暂无"
}
