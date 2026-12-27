package com.offline.tetris.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.offline.tetris.game.GameConstants
import com.offline.tetris.game.GameMode
import com.offline.tetris.game.GameStatus
import com.offline.tetris.game.TetrisEngine

@Composable
fun GameScreen(
    uiState: TetrisUiState,
    palette: TetrisPalette,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onSoftDrop: () -> Unit,
    onHardDrop: () -> Unit,
    onRotateCw: () -> Unit,
    onRotateCcw: () -> Unit,
    onHold: () -> Unit,
    onTogglePause: () -> Unit,
    onRestart: () -> Unit,
    onReturnHome: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenSettings: () -> Unit,
    onBackgrounded: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                onBackgrounded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val game = uiState.game
    val isPlaying = game.status == GameStatus.PLAYING

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (keyEvent.key) {
                    Key.DirectionLeft, Key.A -> {
                        onMoveLeft(); true
                    }
                    Key.DirectionRight, Key.D -> {
                        onMoveRight(); true
                    }
                    Key.DirectionDown, Key.S -> {
                        onSoftDrop(); true
                    }
                    Key.DirectionUp, Key.W, Key.X -> {
                        onRotateCw(); true
                    }
                    Key.Z -> {
                        onRotateCcw(); true
                    }
                    Key.Spacebar -> {
                        onHardDrop(); true
                    }
                    Key.C, Key.ShiftLeft, Key.ShiftRight -> {
                        onHold(); true
                    }
                    Key.P, Key.Escape -> {
                        onTogglePause(); true
                    }
                    else -> false
                }
            }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact Top HUD Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onReturnHome) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = "返回主页",
                            tint = palette.textPrimary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.surface)
                            .border(1.dp, palette.boardBorder, RoundedCornerShape(999.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = game.mode.titleZh,
                            color = palette.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleSound) {
                        Icon(
                            imageVector = if (uiState.settings.soundEnabled) {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            },
                            contentDescription = if (uiState.settings.soundEnabled) "关闭音效" else "开启音效",
                            tint = if (uiState.settings.soundEnabled) palette.textPrimary else palette.textSecondary
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "设置",
                            tint = palette.textPrimary
                        )
                    }
                    IconButton(
                        onClick = onTogglePause,
                        enabled = game.status == GameStatus.PLAYING || game.status == GameStatus.PAUSED
                    ) {
                        Icon(
                            imageVector = if (game.status == GameStatus.PAUSED) {
                                Icons.Rounded.PlayArrow
                            } else {
                                Icons.Rounded.Pause
                            },
                            contentDescription = if (game.status == GameStatus.PAUSED) "继续" else "暂停",
                            tint = palette.textPrimary
                        )
                    }
                }
            }

            // Center playfield + side rail
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                val sideRailWidth = 98.dp
                val gap = 10.dp
                val maxBoardW = (maxWidth - sideRailWidth - gap).coerceAtLeast(100.dp)
                val cellSize = minOf(maxBoardW / GameConstants.BOARD_COLS, maxHeight / GameConstants.VISIBLE_ROWS)
                val boardW = cellSize * GameConstants.BOARD_COLS
                val boardH = cellSize * GameConstants.VISIBLE_ROWS

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(gap)
                ) {
                    BoardCanvas(
                        state = game,
                        palette = palette,
                        showGhostPiece = uiState.settings.showGhostPiece,
                        touchGesturesEnabled = uiState.settings.touchGesturesEnabled,
                        onMoveLeft = onMoveLeft,
                        onMoveRight = onMoveRight,
                        onSoftDrop = onSoftDrop,
                        onHardDrop = onHardDrop,
                        onRotateCw = onRotateCw,
                        modifier = Modifier
                            .width(boardW)
                            .height(boardH)
                    )

                    SideRail(
                        uiState = uiState,
                        palette = palette,
                        onHoldClick = onHold,
                        modifier = Modifier
                            .width(sideRailWidth)
                            .height(boardH)
                    )
                }
            }

            // Bottom arcade control deck
            ControlDeck(
                palette = palette,
                enabled = isPlaying,
                canHold = game.canHold,
                hapticsEnabled = uiState.settings.hapticsEnabled,
                onMoveLeft = onMoveLeft,
                onMoveRight = onMoveRight,
                onSoftDrop = onSoftDrop,
                onHardDrop = onHardDrop,
                onRotateCw = onRotateCw,
                onRotateCcw = onRotateCcw,
                onHold = onHold
            )
        }

        // Pause / Game Over / Victory overlay
        if (game.status == GameStatus.PAUSED || game.status == GameStatus.GAME_OVER || game.status == GameStatus.VICTORY) {
            GameStatusOverlay(
                uiState = uiState,
                palette = palette,
                onResume = onTogglePause,
                onRestart = onRestart,
                onReturnHome = onReturnHome
            )
        }
    }
}

@Composable
private fun SideRail(
    uiState: TetrisUiState,
    palette: TetrisPalette,
    onHoldClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val game = uiState.game
    val highScores = uiState.highScores

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Hold panel
        RailCard(
            title = "暂存",
            palette = palette,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = game.status == GameStatus.PLAYING && game.canHold, onClick = onHoldClick)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                contentAlignment = Alignment.Center
            ) {
                if (game.holdPiece != null) {
                    MiniPiecePreview(
                        type = game.holdPiece,
                        palette = palette,
                        dimmed = !game.canHold,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = "空",
                        color = palette.textSecondary.copy(alpha = 0.6f),
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Next 3 pieces panel
        RailCard(
            title = "下一个",
            palette = palette,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                game.nextPieces.forEachIndexed { idx, pieceType ->
                    MiniPiecePreview(
                        type = pieceType,
                        palette = palette,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (idx == 0) 44.dp else 36.dp)
                    )
                }
            }
        }

        // Score panel
        RailCard(title = "分数", palette = palette, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "${game.score}",
                color = palette.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1
            )
        }

        // Mode-specific metric card
        when (game.mode) {
            GameMode.CLASSIC -> {
                RailCard(title = "最高分", palette = palette, modifier = Modifier.fillMaxWidth()) {
                    val best = maxOf(highScores.classicBestScore, game.score)
                    Text(
                        text = "$best",
                        color = palette.accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1
                    )
                }
            }

            GameMode.SPRINT_40 -> {
                val left = (GameConstants.SPRINT_TARGET_LINES - game.lines).coerceAtLeast(0)
                RailCard(title = "剩余 / 用时", palette = palette, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "$left 行",
                        color = palette.accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                    Text(
                        text = TetrisEngine.formatElapsed(game.elapsedMs),
                        color = palette.textSecondary,
                        fontSize = 10.sp,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }

            GameMode.ULTRA_2M -> {
                val isLowTime = game.remainingMs <= 15_000L
                RailCard(title = "倒计时", palette = palette, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = TetrisEngine.formatElapsed(game.remainingMs),
                        color = if (isLowTime) palette.danger else palette.accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1
                    )
                }
            }
        }

        // Compact Level & Lines row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CompactStatBox(
                label = "等级",
                value = "${game.level}",
                palette = palette,
                modifier = Modifier.weight(1f)
            )
            CompactStatBox(
                label = "消行",
                value = "${game.lines}",
                palette = palette,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun RailCard(
    title: String,
    palette: TetrisPalette,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(shape)
            .background(palette.surface)
            .border(1.dp, palette.boardBorder, shape)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(
            text = title,
            color = palette.textSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(2.dp))
        content()
    }
}

@Composable
private fun CompactStatBox(
    label: String,
    value: String,
    palette: TetrisPalette,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(shape)
            .background(palette.surface)
            .border(1.dp, palette.boardBorder, shape)
            .padding(vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = palette.textSecondary,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            color = palette.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
    }
}

@Composable
private fun GameStatusOverlay(
    uiState: TetrisUiState,
    palette: TetrisPalette,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onReturnHome: () -> Unit
) {
    val game = uiState.game
    val title = when (game.status) {
        GameStatus.PAUSED -> "已暂停"
        GameStatus.VICTORY -> if (game.mode == GameMode.SPRINT_40) "40行达成!" else "挑战完成!"
        else -> "游戏结束"
    }
    val shape = RoundedCornerShape(22.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(palette.overlayScrim)
            .clickable(enabled = false) {}
            .padding(horizontal = 28.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(palette.surface)
                .border(1.5.dp, palette.boardBorder, shape)
                .padding(horizontal = 24.dp, vertical = 22.dp)
        ) {
            if (game.isNewRecord && game.status != GameStatus.PAUSED) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.accent)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "新纪录!",
                        color = palette.accentOn,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Text(
                text = title,
                color = palette.textPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = game.mode.titleZh,
                color = palette.textSecondary,
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surfaceVariant)
                    .padding(vertical = 12.dp, horizontal = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                OverlayStat("得分", "${game.score}", palette)
                OverlayStat("消行", "${game.lines}", palette)
                OverlayStat("用时", TetrisEngine.formatElapsed(game.elapsedMs), palette)
            }

            if (game.maxCombo > 0 || game.tetrises > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "最高连击 x${game.maxCombo} · 四连消 ${game.tetrises} 次",
                    color = palette.textSecondary,
                    fontSize = 11.sp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (game.status == GameStatus.PAUSED) {
                Button(
                    onClick = onResume,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.accentOn
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("继续游戏", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Button(
                onClick = onRestart,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (game.status == GameStatus.PAUSED) palette.surfaceVariant else palette.accent,
                    contentColor = if (game.status == GameStatus.PAUSED) palette.textPrimary else palette.accentOn
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (game.status == GameStatus.PAUSED) "重新开始" else "再来一局",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onReturnHome,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Text(
                    text = "返回主页",
                    color = palette.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun OverlayStat(label: String, value: String, palette: TetrisPalette) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = palette.textSecondary, fontSize = 10.sp)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = palette.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
    }
}
