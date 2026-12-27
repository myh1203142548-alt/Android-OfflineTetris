package com.offline.tetris.game

object GameConstants {
    const val BOARD_COLS = 10
    const val HIDDEN_ROWS = 2
    const val VISIBLE_ROWS = 20
    const val TOTAL_ROWS = VISIBLE_ROWS + HIDDEN_ROWS
    const val SPRINT_TARGET_LINES = 40
    const val ULTRA_DURATION_MS = 120_000L
    const val LOCK_DELAY_MS = 500L
    const val MAX_LOCK_RESETS = 15
    const val LINE_CLEAR_FLASH_MS = 180L
    const val SPAWN_ROW = 0
    const val SPAWN_COL = 3
    const val NEXT_PREVIEW_COUNT = 3
    const val MAX_LEVEL = 20
}

enum class GameMode(val titleZh: String, val subtitleZh: String) {
    CLASSIC("经典无尽", "速度随消行提升，冲击最高分"),
    SPRINT_40("40行竞速", "最快速度消除40行"),
    ULTRA_2M("2分钟限时", "120秒内挑战极限得分")
}

enum class GameStatus {
    IDLE,
    PLAYING,
    PAUSED,
    GAME_OVER,
    VICTORY
}

enum class GameSoundEvent {
    MOVE,
    ROTATE,
    SOFT_DROP,
    HARD_DROP,
    LOCK,
    LINE_CLEAR,
    SPECIAL_CLEAR,
    LEVEL_UP,
    HOLD,
    GAME_OVER,
    VICTORY
}

data class CalloutBanner(
    val id: Long,
    val title: String,
    val subtitle: String? = null,
    val isSpecial: Boolean = false
)

data class HardDropTrail(
    val id: Long,
    val columns: List<Int>,
    val fromRow: Int,
    val toRow: Int,
    val type: TetrominoType
)

data class TetrisState(
    val mode: GameMode = GameMode.CLASSIC,
    val status: GameStatus = GameStatus.IDLE,
    val visibleBoard: List<List<TetrominoType?>> = List(GameConstants.VISIBLE_ROWS) {
        List(GameConstants.BOARD_COLS) { null }
    },
    val activePiece: ActivePiece? = null,
    val ghostRow: Int? = null,
    val holdPiece: TetrominoType? = null,
    val canHold: Boolean = true,
    val nextPieces: List<TetrominoType> = emptyList(),
    val clearingRows: Set<Int> = emptySet(),
    val score: Long = 0L,
    val lines: Int = 0,
    val level: Int = 1,
    val startLevel: Int = 1,
    val combo: Int = -1,
    val maxCombo: Int = 0,
    val backToBack: Boolean = false,
    val tetrises: Int = 0,
    val elapsedMs: Long = 0L,
    val remainingMs: Long = GameConstants.ULTRA_DURATION_MS,
    val callout: CalloutBanner? = null,
    val hardDropTrail: HardDropTrail? = null,
    val isNewRecord: Boolean = false
)

data class SavedGameSnapshot(
    val mode: GameMode,
    val totalBoard: List<List<TetrominoType?>>,
    val activePiece: ActivePiece?,
    val holdPiece: TetrominoType?,
    val canHold: Boolean,
    val bagQueue: List<TetrominoType>,
    val score: Long,
    val lines: Int,
    val level: Int,
    val startLevel: Int,
    val combo: Int,
    val maxCombo: Int,
    val backToBack: Boolean,
    val tetrises: Int,
    val elapsedMs: Long,
    val remainingMs: Long
)
