package com.offline.tetris.ui

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.offline.tetris.data.GameTheme
import com.offline.tetris.data.HighScores
import com.offline.tetris.data.MatchRecord
import com.offline.tetris.data.RestoreStrategy
import com.offline.tetris.data.SoundEngine
import com.offline.tetris.data.TetrisBackupCodec
import com.offline.tetris.data.TetrisBackupPayload
import com.offline.tetris.data.TetrisStorage
import com.offline.tetris.data.UserSettings
import com.offline.tetris.game.GameMode
import com.offline.tetris.game.GameSoundEvent
import com.offline.tetris.game.GameStatus
import com.offline.tetris.game.SavedGameSnapshot
import com.offline.tetris.game.TetrisEngine
import com.offline.tetris.game.TetrisState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class UiScreen {
    HOME,
    GAME
}

data class TetrisUiState(
    val screen: UiScreen = UiScreen.HOME,
    val selectedMode: GameMode = GameMode.CLASSIC,
    val game: TetrisState = TetrisState(),
    val settings: UserSettings = UserSettings(),
    val highScores: HighScores = HighScores(),
    val matchHistory: List<MatchRecord> = emptyList(),
    val savedSnapshot: SavedGameSnapshot? = null,
    val lastBackupAtMs: Long? = null,
    val pendingImport: TetrisBackupPayload? = null,
    val backupFeedback: String? = null,
    val backupFeedbackIsError: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showStatsDialog: Boolean = false
)

class TetrisViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val storage = TetrisStorage(appContext)
    private val engine = TetrisEngine()
    private val soundEngine = SoundEngine()

    private val _uiState = MutableStateFlow(
        TetrisUiState(
            settings = storage.loadSettings(),
            highScores = storage.loadHighScores(),
            matchHistory = storage.loadMatchHistory(),
            savedSnapshot = storage.loadSnapshot(),
            lastBackupAtMs = storage.loadLastBackupAtMs()
        )
    )
    val uiState: StateFlow<TetrisUiState> = _uiState.asStateFlow()

    private var gameLoopJob: Job? = null
    private var resultRecordedForCurrentGame = false

    fun selectMode(mode: GameMode) {
        _uiState.update { it.copy(selectedMode = mode) }
    }

    fun startNewGame(mode: GameMode = _uiState.value.selectedMode) {
        resultRecordedForCurrentGame = false
        storage.clearSavedGame()
        engine.startNewGame(mode, _uiState.value.settings.startLevel)
        _uiState.update {
            it.copy(
                screen = UiScreen.GAME,
                selectedMode = mode,
                game = engine.getState(),
                savedSnapshot = null,
                showSettingsDialog = false,
                showStatsDialog = false
            )
        }
        startLoop()
    }

    fun resumeSavedGame() {
        val snapshot = _uiState.value.savedSnapshot ?: storage.loadSnapshot() ?: return
        resultRecordedForCurrentGame = false
        if (engine.restoreFromSnapshot(snapshot)) {
            _uiState.update {
                it.copy(
                    screen = UiScreen.GAME,
                    selectedMode = snapshot.mode,
                    game = engine.getState(),
                    showSettingsDialog = false,
                    showStatsDialog = false
                )
            }
            startLoop()
        } else {
            storage.clearSavedGame()
            _uiState.update { it.copy(savedSnapshot = null) }
        }
    }

    fun returnHome() {
        stopLoop()
        val currentState = engine.getState()
        val saved = if (currentState.status == GameStatus.PLAYING || currentState.status == GameStatus.PAUSED) {
            engine.pause()
            engine.exportSnapshot()?.also { storage.saveSnapshot(it) }
        } else {
            null
        }
        _uiState.update {
            it.copy(
                screen = UiScreen.HOME,
                game = engine.getState(),
                savedSnapshot = saved ?: if (currentState.status == GameStatus.GAME_OVER || currentState.status == GameStatus.VICTORY) null else it.savedSnapshot,
                highScores = storage.loadHighScores(),
                matchHistory = storage.loadMatchHistory()
            )
        }
    }

    fun onAppBackgrounded() {
        if (_uiState.value.screen != UiScreen.GAME) return
        val status = engine.getState().status
        if (status == GameStatus.PLAYING || status == GameStatus.PAUSED) {
            stopLoop()
            engine.pause()
            val snapshot = engine.exportSnapshot()
            if (snapshot != null) {
                storage.saveSnapshot(snapshot)
            }
            _uiState.update {
                it.copy(
                    game = engine.getState(),
                    savedSnapshot = snapshot ?: it.savedSnapshot
                )
            }
        }
    }

    fun togglePause() {
        if (_uiState.value.screen != UiScreen.GAME) return
        val status = engine.getState().status
        when (status) {
            GameStatus.PLAYING -> {
                engine.pause()
                stopLoop()
                val snapshot = engine.exportSnapshot()
                if (snapshot != null) {
                    storage.saveSnapshot(snapshot)
                }
                _uiState.update {
                    it.copy(game = engine.getState(), savedSnapshot = snapshot ?: it.savedSnapshot)
                }
            }

            GameStatus.PAUSED -> {
                engine.resume()
                _uiState.update { it.copy(game = engine.getState()) }
                startLoop()
            }

            else -> Unit
        }
    }

    fun moveLeft() = applyEngineAction { engine.moveLeft() }

    fun moveRight() = applyEngineAction { engine.moveRight() }

    fun softDrop() = applyEngineAction { engine.softDrop() }

    fun hardDrop() = applyEngineAction { engine.hardDrop() }

    fun rotateCw() = applyEngineAction { engine.rotateClockwise() }

    fun rotateCcw() = applyEngineAction { engine.rotateCounterClockwise() }

    fun hold() = applyEngineAction { engine.hold() }

    fun cycleTheme() {
        val all = GameTheme.entries
        val current = _uiState.value.settings.theme
        val next = all[(all.indexOf(current) + 1) % all.size]
        updateSettings { it.copy(theme = next) }
    }

    fun setStartLevel(level: Int) {
        updateSettings { it.copy(startLevel = level.coerceIn(1, 15)) }
    }

    fun toggleSoundQuick() {
        updateSettings { it.copy(soundEnabled = !it.soundEnabled) }
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        val updated = transform(_uiState.value.settings)
        storage.saveSettings(updated)
        _uiState.update { it.copy(settings = updated) }
    }

    fun openSettings() {
        if (_uiState.value.screen == UiScreen.GAME && engine.getState().status == GameStatus.PLAYING) {
            togglePause()
        }
        _uiState.update { it.copy(showSettingsDialog = true) }
    }

    fun closeSettings() {
        _uiState.update { it.copy(showSettingsDialog = false) }
    }

    fun openStats() {
        _uiState.update {
            it.copy(
                highScores = storage.loadHighScores(),
                matchHistory = storage.loadMatchHistory(),
                lastBackupAtMs = storage.loadLastBackupAtMs(),
                backupFeedback = null,
                backupFeedbackIsError = false,
                showStatsDialog = true
            )
        }
    }

    fun closeStats() {
        _uiState.update {
            it.copy(
                showStatsDialog = false,
                backupFeedback = null,
                backupFeedbackIsError = false
            )
        }
    }

    fun resetStats() {
        storage.resetStats()
        _uiState.update {
            it.copy(
                highScores = storage.loadHighScores(),
                matchHistory = storage.loadMatchHistory(),
                backupFeedback = "已清空本地战绩与对战记录",
                backupFeedbackIsError = false
            )
        }
    }

    fun suggestBackupFileName(): String {
        val fmt = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)
        return "offline_tetris_backup_${fmt.format(Date())}.json"
    }

    fun buildBackupJsonAndMarkExported(): String {
        val now = System.currentTimeMillis()
        val json = TetrisBackupCodec.encodeToJson(storage.exportBackupPayload(now), pretty = true)
        storage.recordBackupTimestamp(now)
        _uiState.update { it.copy(lastBackupAtMs = now) }
        return json
    }

    fun buildTransferCodeAndMarkExported(): String {
        val now = System.currentTimeMillis()
        val code = TetrisBackupCodec.encodeTransferCode(storage.exportBackupPayload(now))
        storage.recordBackupTimestamp(now)
        _uiState.update { it.copy(lastBackupAtMs = now) }
        return code
    }

    fun setBackupFeedback(message: String, isError: Boolean = false) {
        _uiState.update {
            it.copy(
                backupFeedback = message,
                backupFeedbackIsError = isError
            )
        }
    }

    fun clearBackupFeedback() {
        _uiState.update { it.copy(backupFeedback = null, backupFeedbackIsError = false) }
    }

    fun prepareShareBackupFile(): File? {
        return runCatching {
            val dir = File(appContext.cacheDir, "backups").apply { mkdirs() }
            val file = File(dir, suggestBackupFileName())
            file.writeText(buildBackupJsonAndMarkExported(), Charsets.UTF_8)
            file
        }.onFailure { err ->
            setBackupFeedback("生成分享文件失败：${err.message ?: "未知错误"}", isError = true)
        }.getOrNull()
    }

    fun exportBackupToUri(uri: Uri) {
        runCatching {
            val json = buildBackupJsonAndMarkExported()
            val stream = appContext.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("无法写入目标文件")
            stream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
        }.onSuccess {
            setBackupFeedback("已导出存档文件，卸载重装或换机后可随时恢复", isError = false)
        }.onFailure { err ->
            setBackupFeedback("导出失败：${err.message ?: "未知错误"}", isError = true)
        }
    }

    fun importBackupFromUri(uri: Uri) {
        val textResult = runCatching {
            val stream = appContext.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("无法读取所选文件")
            stream.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(4096)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read == -1) break
                    total += read
                    if (total > MAX_IMPORT_FILE_BYTES) {
                        throw IllegalArgumentException("备份文件过大（超过 4 MB）")
                    }
                    out.write(buf, 0, read)
                }
                out.toString(Charsets.UTF_8.name())
            }
        }
        textResult.onFailure { err ->
            setBackupFeedback("读取文件失败：${err.message ?: "未知错误"}", isError = true)
            return
        }
        val parsed = TetrisBackupCodec.decodeFromJson(textResult.getOrThrow())
        parsed.onSuccess { payload ->
            _uiState.update {
                it.copy(
                    pendingImport = payload,
                    backupFeedback = null,
                    backupFeedbackIsError = false
                )
            }
        }.onFailure { err ->
            setBackupFeedback("解析失败：${err.message ?: "文件格式无效"}", isError = true)
        }
    }

    fun parseTransferCodeForImport(code: String) {
        val trimmed = code.trim()
        if (trimmed.isEmpty()) {
            setBackupFeedback("请先粘贴离线迁移码", isError = true)
            return
        }
        TetrisBackupCodec.decodeTransferCode(trimmed)
            .onSuccess { payload ->
                _uiState.update {
                    it.copy(
                        pendingImport = payload,
                        backupFeedback = null,
                        backupFeedbackIsError = false
                    )
                }
            }
            .onFailure { err ->
                setBackupFeedback("解析失败：${err.message ?: "迁移码无效"}", isError = true)
            }
    }

    fun confirmImport(strategy: RestoreStrategy) {
        val incoming = _uiState.value.pendingImport ?: return
        val result = storage.restoreBackupPayload(incoming, strategy)
        val message = when (strategy) {
            RestoreStrategy.MERGE -> "已合并恢复数据（共 ${result.matchHistory.size} 条对战记录）"
            RestoreStrategy.OVERWRITE -> "已完整恢复存档数据（共 ${result.matchHistory.size} 条对战记录）"
        }
        _uiState.update {
            it.copy(
                settings = storage.loadSettings(),
                highScores = storage.loadHighScores(),
                matchHistory = storage.loadMatchHistory(),
                savedSnapshot = storage.loadSnapshot(),
                pendingImport = null,
                backupFeedback = message,
                backupFeedbackIsError = false
            )
        }
    }

    fun cancelPendingImport() {
        _uiState.update { it.copy(pendingImport = null) }
    }

    private fun applyEngineAction(action: () -> List<GameSoundEvent>) {
        if (_uiState.value.screen != UiScreen.GAME) return
        val events = action()
        if (events.isNotEmpty()) {
            playEvents(events)
        }
        syncGameStateAfterUpdate()
    }

    private fun startLoop() {
        stopLoop()
        gameLoopJob = viewModelScope.launch {
            var lastTime = SystemClock.elapsedRealtime()
            while (isActive && _uiState.value.screen == UiScreen.GAME && engine.getState().status == GameStatus.PLAYING) {
                delay(16L)
                val now = SystemClock.elapsedRealtime()
                val delta = (now - lastTime).coerceIn(0L, 50L)
                lastTime = now
                if (delta > 0L) {
                    val events = engine.advance(delta)
                    if (events.isNotEmpty()) {
                        playEvents(events)
                    }
                    syncGameStateAfterUpdate()
                }
            }
        }
    }

    private fun stopLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = null
    }

    private fun syncGameStateAfterUpdate() {
        val state = engine.getState()
        if ((state.status == GameStatus.GAME_OVER || state.status == GameStatus.VICTORY) && !resultRecordedForCurrentGame) {
            resultRecordedForCurrentGame = true
            stopLoop()
            storage.clearSavedGame()
            val newRecord = storage.recordGameResult(state)
            engine.markNewRecord(newRecord)
            _uiState.update {
                it.copy(
                    game = engine.getState(),
                    highScores = storage.loadHighScores(),
                    matchHistory = storage.loadMatchHistory(),
                    savedSnapshot = null
                )
            }
        } else {
            _uiState.update { it.copy(game = state) }
        }
    }

    private fun playEvents(events: List<GameSoundEvent>) {
        if (!_uiState.value.settings.soundEnabled) return
        events.forEach { soundEngine.play(it) }
    }

    override fun onCleared() {
        stopLoop()
        soundEngine.release()
        super.onCleared()
    }

    companion object {
        private const val MAX_IMPORT_FILE_BYTES = 4 * 1024 * 1024
    }
}
