package com.offline.tetris.data

import com.offline.tetris.game.GameMode
import com.offline.tetris.game.GameStatus
import com.offline.tetris.game.SavedGameSnapshot

const val BACKUP_SCHEMA_VERSION = 1
const val MAX_MATCH_HISTORY = 200

enum class GameTheme(val titleZh: String) {
    CYBER_DARK("深空霓虹"),
    RETRO_LCD("经典掌机"),
    CLEAN_LIGHT("极简日间")
}

enum class RestoreStrategy {
    MERGE,
    OVERWRITE
}

data class UserSettings(
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val showGhostPiece: Boolean = true,
    val touchGesturesEnabled: Boolean = true,
    val startLevel: Int = 1,
    val theme: GameTheme = GameTheme.CYBER_DARK
)

data class HighScores(
    val classicBestScore: Long = 0L,
    val classicBestLines: Int = 0,
    val classicBestLevel: Int = 1,
    val sprintBestTimeMs: Long? = null,
    val ultraBestScore: Long = 0L,
    val totalGames: Int = 0,
    val totalLines: Int = 0,
    val totalTetrises: Int = 0
)

data class MatchRecord(
    val id: String,
    val timestampMs: Long,
    val mode: GameMode,
    val outcome: GameStatus,
    val score: Long,
    val lines: Int,
    val level: Int,
    val elapsedMs: Long,
    val maxCombo: Int,
    val tetrises: Int,
    val isNewRecord: Boolean = false
)

data class TetrisBackupPayload(
    val schemaVersion: Int = BACKUP_SCHEMA_VERSION,
    val exportedAtMs: Long,
    val appVersion: String = "1.0.0",
    val settings: UserSettings,
    val highScores: HighScores,
    val matchHistory: List<MatchRecord>,
    val savedSnapshot: SavedGameSnapshot?
)
