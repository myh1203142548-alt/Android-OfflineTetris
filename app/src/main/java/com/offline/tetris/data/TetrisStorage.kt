package com.offline.tetris.data

import android.content.Context
import com.offline.tetris.game.ActivePiece
import com.offline.tetris.game.GameConstants
import com.offline.tetris.game.GameMode
import com.offline.tetris.game.GameStatus
import com.offline.tetris.game.SavedGameSnapshot
import com.offline.tetris.game.TetrisState
import com.offline.tetris.game.TetrominoType
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class TetrisStorage(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(): UserSettings {
        val themeName = prefs.getString(KEY_THEME, GameTheme.CYBER_DARK.name)
        val theme = GameTheme.entries.firstOrNull { it.name == themeName } ?: GameTheme.CYBER_DARK
        return UserSettings(
            soundEnabled = prefs.getBoolean(KEY_SOUND, true),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
            showGhostPiece = prefs.getBoolean(KEY_GHOST, true),
            touchGesturesEnabled = prefs.getBoolean(KEY_GESTURES, true),
            startLevel = prefs.getInt(KEY_START_LEVEL, 1).coerceIn(1, 15),
            theme = theme
        )
    }

    fun saveSettings(settings: UserSettings) {
        prefs.edit()
            .putBoolean(KEY_SOUND, settings.soundEnabled)
            .putBoolean(KEY_HAPTICS, settings.hapticsEnabled)
            .putBoolean(KEY_GHOST, settings.showGhostPiece)
            .putBoolean(KEY_GESTURES, settings.touchGesturesEnabled)
            .putInt(KEY_START_LEVEL, settings.startLevel.coerceIn(1, 15))
            .putString(KEY_THEME, settings.theme.name)
            .apply()
    }

    fun loadHighScores(): HighScores {
        val sprintTime = if (prefs.contains(KEY_SPRINT_BEST_TIME)) {
            prefs.getLong(KEY_SPRINT_BEST_TIME, 0L).takeIf { it > 0L }
        } else {
            null
        }
        return HighScores(
            classicBestScore = prefs.getLong(KEY_CLASSIC_BEST_SCORE, 0L),
            classicBestLines = prefs.getInt(KEY_CLASSIC_BEST_LINES, 0),
            classicBestLevel = prefs.getInt(KEY_CLASSIC_BEST_LEVEL, 1),
            sprintBestTimeMs = sprintTime,
            ultraBestScore = prefs.getLong(KEY_ULTRA_BEST_SCORE, 0L),
            totalGames = prefs.getInt(KEY_TOTAL_GAMES, 0),
            totalLines = prefs.getInt(KEY_TOTAL_LINES, 0),
            totalTetrises = prefs.getInt(KEY_TOTAL_TETRISES, 0)
        )
    }

    fun loadMatchHistory(): List<MatchRecord> {
        val raw = prefs.getString(KEY_MATCH_HISTORY, null) ?: return emptyList()
        return TetrisBackupCodec.decodeMatchHistoryJson(raw)
    }

    fun saveMatchHistory(records: List<MatchRecord>) {
        val trimmed = records
            .distinctBy { it.id }
            .sortedByDescending { it.timestampMs }
            .take(MAX_MATCH_HISTORY)
        prefs.edit()
            .putString(KEY_MATCH_HISTORY, TetrisBackupCodec.encodeMatchHistoryJson(trimmed))
            .apply()
    }

    fun recordGameResult(state: TetrisState): Boolean {
        val current = loadHighScores()
        val editor = prefs.edit()
            .putInt(KEY_TOTAL_GAMES, current.totalGames + 1)
            .putInt(KEY_TOTAL_LINES, current.totalLines + state.lines)
            .putInt(KEY_TOTAL_TETRISES, current.totalTetrises + state.tetrises)

        var isNewRecord = false
        when (state.mode) {
            GameMode.CLASSIC -> {
                if (state.score > current.classicBestScore) {
                    editor.putLong(KEY_CLASSIC_BEST_SCORE, state.score)
                    isNewRecord = state.score > 0L
                }
                if (state.lines > current.classicBestLines) {
                    editor.putInt(KEY_CLASSIC_BEST_LINES, state.lines)
                }
                if (state.level > current.classicBestLevel) {
                    editor.putInt(KEY_CLASSIC_BEST_LEVEL, state.level)
                }
            }

            GameMode.SPRINT_40 -> {
                if (state.status == GameStatus.VICTORY) {
                    val prev = current.sprintBestTimeMs
                    if (prev == null || state.elapsedMs < prev) {
                        editor.putLong(KEY_SPRINT_BEST_TIME, state.elapsedMs.coerceAtLeast(1L))
                        isNewRecord = true
                    }
                }
            }

            GameMode.ULTRA_2M -> {
                if (state.score > current.ultraBestScore) {
                    editor.putLong(KEY_ULTRA_BEST_SCORE, state.score)
                    isNewRecord = state.score > 0L
                }
            }
        }

        val record = MatchRecord(
            id = UUID.randomUUID().toString(),
            timestampMs = System.currentTimeMillis(),
            mode = state.mode,
            outcome = state.status,
            score = state.score,
            lines = state.lines,
            level = state.level,
            elapsedMs = state.elapsedMs,
            maxCombo = state.maxCombo,
            tetrises = state.tetrises,
            isNewRecord = isNewRecord
        )
        val updatedHistory = (listOf(record) + loadMatchHistory()).take(MAX_MATCH_HISTORY)
        editor.putString(KEY_MATCH_HISTORY, TetrisBackupCodec.encodeMatchHistoryJson(updatedHistory))
        editor.apply()
        return isNewRecord
    }

    fun resetStats() {
        prefs.edit()
            .remove(KEY_CLASSIC_BEST_SCORE)
            .remove(KEY_CLASSIC_BEST_LINES)
            .remove(KEY_CLASSIC_BEST_LEVEL)
            .remove(KEY_SPRINT_BEST_TIME)
            .remove(KEY_ULTRA_BEST_SCORE)
            .remove(KEY_TOTAL_GAMES)
            .remove(KEY_TOTAL_LINES)
            .remove(KEY_TOTAL_TETRISES)
            .remove(KEY_MATCH_HISTORY)
            .apply()
    }

    fun loadLastBackupAtMs(): Long? {
        return if (prefs.contains(KEY_LAST_BACKUP_AT)) {
            prefs.getLong(KEY_LAST_BACKUP_AT, 0L).takeIf { it > 0L }
        } else {
            null
        }
    }

    fun recordBackupTimestamp(timestampMs: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(KEY_LAST_BACKUP_AT, timestampMs).apply()
    }

    fun exportBackupPayload(nowMs: Long = System.currentTimeMillis()): TetrisBackupPayload {
        return TetrisBackupPayload(
            schemaVersion = BACKUP_SCHEMA_VERSION,
            exportedAtMs = nowMs,
            settings = loadSettings(),
            highScores = loadHighScores(),
            matchHistory = loadMatchHistory(),
            savedSnapshot = loadSnapshot()
        )
    }

    fun restoreBackupPayload(
        incoming: TetrisBackupPayload,
        strategy: RestoreStrategy,
        nowMs: Long = System.currentTimeMillis()
    ): TetrisBackupPayload {
        val target = when (strategy) {
            RestoreStrategy.MERGE -> TetrisBackupCodec.mergePayloads(
                local = exportBackupPayload(nowMs),
                incoming = incoming,
                nowMs = nowMs
            )
            RestoreStrategy.OVERWRITE -> incoming
        }

        val editor = prefs.edit()
            .putLong(KEY_CLASSIC_BEST_SCORE, target.highScores.classicBestScore)
            .putInt(KEY_CLASSIC_BEST_LINES, target.highScores.classicBestLines)
            .putInt(KEY_CLASSIC_BEST_LEVEL, target.highScores.classicBestLevel)
            .putLong(KEY_ULTRA_BEST_SCORE, target.highScores.ultraBestScore)
            .putInt(KEY_TOTAL_GAMES, target.highScores.totalGames)
            .putInt(KEY_TOTAL_LINES, target.highScores.totalLines)
            .putInt(KEY_TOTAL_TETRISES, target.highScores.totalTetrises)
            .putString(
                KEY_MATCH_HISTORY,
                TetrisBackupCodec.encodeMatchHistoryJson(target.matchHistory)
            )

        if (target.highScores.sprintBestTimeMs != null && target.highScores.sprintBestTimeMs > 0L) {
            editor.putLong(KEY_SPRINT_BEST_TIME, target.highScores.sprintBestTimeMs)
        } else {
            editor.remove(KEY_SPRINT_BEST_TIME)
        }

        if (strategy == RestoreStrategy.OVERWRITE) {
            editor
                .putBoolean(KEY_SOUND, target.settings.soundEnabled)
                .putBoolean(KEY_HAPTICS, target.settings.hapticsEnabled)
                .putBoolean(KEY_GHOST, target.settings.showGhostPiece)
                .putBoolean(KEY_GESTURES, target.settings.touchGesturesEnabled)
                .putInt(KEY_START_LEVEL, target.settings.startLevel.coerceIn(1, 15))
                .putString(KEY_THEME, target.settings.theme.name)
        }

        if (target.savedSnapshot != null) {
            editor.putString(KEY_SAVED_GAME, encodeSnapshotJson(target.savedSnapshot))
        } else if (strategy == RestoreStrategy.OVERWRITE) {
            editor.remove(KEY_SAVED_GAME)
        }

        editor.apply()
        return target
    }

    fun saveSnapshot(snapshot: SavedGameSnapshot) {
        prefs.edit().putString(KEY_SAVED_GAME, encodeSnapshotJson(snapshot)).apply()
    }

    private fun encodeSnapshotJson(snapshot: SavedGameSnapshot): String {
        val root = JSONObject().apply {
            put("mode", snapshot.mode.name)
            put("score", snapshot.score)
            put("lines", snapshot.lines)
            put("level", snapshot.level)
            put("startLevel", snapshot.startLevel)
            put("combo", snapshot.combo)
            put("maxCombo", snapshot.maxCombo)
            put("backToBack", snapshot.backToBack)
            put("tetrises", snapshot.tetrises)
            put("elapsedMs", snapshot.elapsedMs)
            put("remainingMs", snapshot.remainingMs)
            put("canHold", snapshot.canHold)
            put("holdPiece", snapshot.holdPiece?.name ?: JSONObject.NULL)

            val activeJson = snapshot.activePiece?.let { p ->
                JSONObject().apply {
                    put("type", p.type.name)
                    put("rotation", p.rotation)
                    put("row", p.row)
                    put("col", p.col)
                }
            } ?: JSONObject.NULL
            put("activePiece", activeJson)

            val bagJson = JSONArray()
            snapshot.bagQueue.forEach { bagJson.put(it.name) }
            put("bagQueue", bagJson)

            val boardJson = JSONArray()
            for (row in snapshot.totalBoard) {
                val rowJson = JSONArray()
                for (cell in row) {
                    rowJson.put(cell?.name ?: JSONObject.NULL)
                }
                boardJson.put(rowJson)
            }
            put("totalBoard", boardJson)
        }
        return root.toString()
    }

    fun loadSnapshot(): SavedGameSnapshot? {
        val raw = prefs.getString(KEY_SAVED_GAME, null) ?: return null
        return runCatching {
            val root = JSONObject(raw)
            val mode = GameMode.valueOf(root.getString("mode"))

            val boardJson = root.getJSONArray("totalBoard")
            if (boardJson.length() != GameConstants.TOTAL_ROWS) return null
            val board = ArrayList<List<TetrominoType?>>(GameConstants.TOTAL_ROWS)
            for (r in 0 until boardJson.length()) {
                val rowJson = boardJson.getJSONArray(r)
                if (rowJson.length() != GameConstants.BOARD_COLS) return null
                val rowList = ArrayList<TetrominoType?>(GameConstants.BOARD_COLS)
                for (c in 0 until rowJson.length()) {
                    if (rowJson.isNull(c)) {
                        rowList.add(null)
                    } else {
                        rowList.add(TetrominoType.valueOf(rowJson.getString(c)))
                    }
                }
                board.add(rowList)
            }

            val activePiece = if (root.isNull("activePiece")) {
                null
            } else {
                val p = root.getJSONObject("activePiece")
                ActivePiece(
                    type = TetrominoType.valueOf(p.getString("type")),
                    rotation = p.getInt("rotation"),
                    row = p.getInt("row"),
                    col = p.getInt("col")
                )
            }

            val holdPiece = if (root.isNull("holdPiece")) {
                null
            } else {
                TetrominoType.valueOf(root.getString("holdPiece"))
            }

            val bagJson = root.getJSONArray("bagQueue")
            val bagList = ArrayList<TetrominoType>(bagJson.length())
            for (i in 0 until bagJson.length()) {
                bagList.add(TetrominoType.valueOf(bagJson.getString(i)))
            }

            SavedGameSnapshot(
                mode = mode,
                totalBoard = board,
                activePiece = activePiece,
                holdPiece = holdPiece,
                canHold = root.getBoolean("canHold"),
                bagQueue = bagList,
                score = root.getLong("score"),
                lines = root.getInt("lines"),
                level = root.getInt("level"),
                startLevel = root.optInt("startLevel", 1),
                combo = root.optInt("combo", -1),
                maxCombo = root.optInt("maxCombo", 0),
                backToBack = root.optBoolean("backToBack", false),
                tetrises = root.optInt("tetrises", 0),
                elapsedMs = root.getLong("elapsedMs"),
                remainingMs = root.optLong("remainingMs", GameConstants.ULTRA_DURATION_MS)
            )
        }.getOrNull()
    }

    fun clearSavedGame() {
        prefs.edit().remove(KEY_SAVED_GAME).apply()
    }

    companion object {
        private const val PREFS_NAME = "offline_tetris_prefs"
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val KEY_GHOST = "show_ghost"
        private const val KEY_GESTURES = "touch_gestures"
        private const val KEY_START_LEVEL = "start_level"
        private const val KEY_THEME = "theme"

        private const val KEY_CLASSIC_BEST_SCORE = "classic_best_score"
        private const val KEY_CLASSIC_BEST_LINES = "classic_best_lines"
        private const val KEY_CLASSIC_BEST_LEVEL = "classic_best_level"
        private const val KEY_SPRINT_BEST_TIME = "sprint_best_time"
        private const val KEY_ULTRA_BEST_SCORE = "ultra_best_score"
        private const val KEY_TOTAL_GAMES = "total_games"
        private const val KEY_TOTAL_LINES = "total_lines"
        private const val KEY_TOTAL_TETRISES = "total_tetrises"

        private const val KEY_MATCH_HISTORY = "match_history_json"
        private const val KEY_LAST_BACKUP_AT = "last_backup_at_ms"
        private const val KEY_SAVED_GAME = "saved_game_snapshot"
    }
}
