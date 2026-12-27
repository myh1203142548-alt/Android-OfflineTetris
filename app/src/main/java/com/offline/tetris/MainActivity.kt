package com.offline.tetris

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.offline.tetris.game.GameStatus
import com.offline.tetris.ui.GameScreen
import com.offline.tetris.ui.HomeScreen
import com.offline.tetris.ui.ImportPreviewDialog
import com.offline.tetris.ui.SettingsDialog
import com.offline.tetris.ui.StatsAndBackupDialog
import com.offline.tetris.ui.TetrisViewModel
import com.offline.tetris.ui.UiScreen
import com.offline.tetris.ui.paletteFor

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TetrisApp()
        }
    }
}

@Composable
private fun TetrisApp(vm: TetrisViewModel = viewModel()) {
    val uiState by vm.uiState.collectAsState()
    val palette = paletteFor(uiState.settings.theme)
    val context = LocalContext.current
    val keepScreenOn = uiState.screen == UiScreen.GAME && uiState.game.status == GameStatus.PLAYING

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            vm.exportBackupToUri(uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            vm.importBackupFromUri(uri)
        }
    }

    val view = LocalView.current
    DisposableEffect(palette.isLight, view) {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = palette.isLight
            controller.isAppearanceLightNavigationBars = palette.isLight
        }
        onDispose {}
    }
    DisposableEffect(keepScreenOn, view) {
        val window = (view.context as? Activity)?.window
        if (keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    when (uiState.screen) {
        UiScreen.HOME -> {
            HomeScreen(
                uiState = uiState,
                palette = palette,
                onSelectMode = vm::selectMode,
                onStartLevelChange = vm::setStartLevel,
                onStartNewGame = { vm.startNewGame(uiState.selectedMode) },
                onResumeSavedGame = vm::resumeSavedGame,
                onCycleTheme = vm::cycleTheme,
                onOpenStats = vm::openStats,
                onOpenSettings = vm::openSettings
            )
        }

        UiScreen.GAME -> {
            GameScreen(
                uiState = uiState,
                palette = palette,
                onMoveLeft = vm::moveLeft,
                onMoveRight = vm::moveRight,
                onSoftDrop = vm::softDrop,
                onHardDrop = vm::hardDrop,
                onRotateCw = vm::rotateCw,
                onRotateCcw = vm::rotateCcw,
                onHold = vm::hold,
                onTogglePause = vm::togglePause,
                onRestart = { vm.startNewGame(uiState.game.mode) },
                onReturnHome = vm::returnHome,
                onToggleSound = vm::toggleSoundQuick,
                onOpenSettings = vm::openSettings,
                onBackgrounded = vm::onAppBackgrounded
            )
        }
    }

    if (uiState.showSettingsDialog) {
        SettingsDialog(
            settings = uiState.settings,
            palette = palette,
            onUpdate = vm::updateSettings,
            onDismiss = vm::closeSettings
        )
    }

    if (uiState.showStatsDialog) {
        StatsAndBackupDialog(
            highScores = uiState.highScores,
            matchHistory = uiState.matchHistory,
            lastBackupAtMs = uiState.lastBackupAtMs,
            backupFeedback = uiState.backupFeedback,
            backupFeedbackIsError = uiState.backupFeedbackIsError,
            palette = palette,
            onExportFile = { exportLauncher.launch(vm.suggestBackupFileName()) },
            onShareFile = {
                val file = vm.prepareShareBackupFile() ?: return@StatsAndBackupDialog
                runCatching {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file
                    )
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "俄罗斯方块离线存档备份")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "分享存档备份"))
                    vm.setBackupFeedback("已打开分享面板，可发送至新手机或保存到备忘录")
                }.onFailure { err ->
                    vm.setBackupFeedback("分享失败：${err.message ?: "未知错误"}", isError = true)
                }
            },
            onImportFile = {
                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onCopyTransferCode = {
                val clipboard = context.getSystemService(ClipboardManager::class.java)
                val code = vm.buildTransferCodeAndMarkExported()
                if (clipboard != null) {
                    clipboard.setPrimaryClip(ClipData.newPlainText("offline_tetris_backup", code))
                    vm.setBackupFeedback("已复制离线迁移码（${code.length} 字符），卸载重装或换机后粘贴即可恢复")
                } else {
                    vm.setBackupFeedback("无法访问系统剪贴板", isError = true)
                }
            },
            onParseTransferCode = vm::parseTransferCodeForImport,
            onReadClipboardText = {
                val clipboard = context.getSystemService(ClipboardManager::class.java)
                val item = clipboard?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)
                item?.coerceToText(context)?.toString()
            },
            onResetStats = vm::resetStats,
            onDismiss = vm::closeStats
        )
    }

    val pendingImport = uiState.pendingImport
    if (pendingImport != null) {
        ImportPreviewDialog(
            payload = pendingImport,
            palette = palette,
            onConfirm = vm::confirmImport,
            onCancel = vm::cancelPendingImport
        )
    }
}
