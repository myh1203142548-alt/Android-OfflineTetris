package com.offline.tetris.game

import kotlin.math.max
import kotlin.random.Random

class TetrisEngine(
    random: Random = Random.Default,
    private val lineClearFlashMs: Long = GameConstants.LINE_CLEAR_FLASH_MS
) {
    private val bag = BagRandomizer(random)
    private var totalBoard: Array<Array<TetrominoType?>> = createEmptyBoard()

    private var mode: GameMode = GameMode.CLASSIC
    private var status: GameStatus = GameStatus.IDLE
    private var activePiece: ActivePiece? = null
    private var holdPiece: TetrominoType? = null
    private var canHold: Boolean = true
    private var clearingRows: Set<Int> = emptySet()

    private var score: Long = 0L
    private var lines: Int = 0
    private var level: Int = 1
    private var startLevel: Int = 1
    private var combo: Int = -1
    private var maxCombo: Int = 0
    private var backToBack: Boolean = false
    private var tetrises: Int = 0
    private var elapsedMs: Long = 0L
    private var remainingMs: Long = GameConstants.ULTRA_DURATION_MS

    private var gravityAccMs: Long = 0L
    private var lockTimerMs: Long = 0L
    private var lockResetCount: Int = 0
    private var clearTimerMs: Long = 0L
    private var lastMoveWasRotation: Boolean = false
    private var pendingGameOverAfterClear: Boolean = false
    private var calloutSeq: Long = 0L
    private var trailSeq: Long = 0L
    private var callout: CalloutBanner? = null
    private var hardDropTrail: HardDropTrail? = null
    private var isNewRecord: Boolean = false

    fun getState(): TetrisState {
        val visible = ArrayList<List<TetrominoType?>>(GameConstants.VISIBLE_ROWS)
        for (row in GameConstants.HIDDEN_ROWS until GameConstants.TOTAL_ROWS) {
            visible.add(totalBoard[row].toList())
        }
        return TetrisState(
            mode = mode,
            status = status,
            visibleBoard = visible,
            activePiece = activePiece,
            ghostRow = activePiece?.let { computeGhostRow(it) },
            holdPiece = holdPiece,
            canHold = canHold,
            nextPieces = bag.peek(GameConstants.NEXT_PREVIEW_COUNT),
            clearingRows = clearingRows,
            score = score,
            lines = lines,
            level = level,
            startLevel = startLevel,
            combo = combo,
            maxCombo = maxCombo,
            backToBack = backToBack,
            tetrises = tetrises,
            elapsedMs = elapsedMs,
            remainingMs = remainingMs,
            callout = callout,
            hardDropTrail = hardDropTrail,
            isNewRecord = isNewRecord
        )
    }

    fun startNewGame(gameMode: GameMode, initialLevel: Int = 1) {
        mode = gameMode
        status = GameStatus.PLAYING
        totalBoard = createEmptyBoard()
        holdPiece = null
        canHold = true
        clearingRows = emptySet()
        score = 0L
        lines = 0
        startLevel = if (gameMode == GameMode.CLASSIC) {
            initialLevel.coerceIn(1, GameConstants.MAX_LEVEL)
        } else {
            1
        }
        level = startLevel
        combo = -1
        maxCombo = 0
        backToBack = false
        tetrises = 0
        elapsedMs = 0L
        remainingMs = GameConstants.ULTRA_DURATION_MS
        gravityAccMs = 0L
        lockTimerMs = 0L
        lockResetCount = 0
        clearTimerMs = 0L
        lastMoveWasRotation = false
        pendingGameOverAfterClear = false
        callout = null
        hardDropTrail = null
        isNewRecord = false
        bag.reset()
        spawnNextPiece()
    }

    fun pause() {
        if (status == GameStatus.PLAYING) {
            status = GameStatus.PAUSED
        }
    }

    fun resume() {
        if (status == GameStatus.PAUSED) {
            status = GameStatus.PLAYING
        }
    }

    fun markNewRecord(value: Boolean) {
        isNewRecord = value
    }

    fun advance(deltaMs: Long): List<GameSoundEvent> {
        if (status != GameStatus.PLAYING || deltaMs <= 0L) return emptyList()
        val events = mutableListOf<GameSoundEvent>()

        elapsedMs += deltaMs
        if (mode == GameMode.ULTRA_2M) {
            remainingMs = (remainingMs - deltaMs).coerceAtLeast(0L)
            if (remainingMs == 0L) {
                if (clearingRows.isNotEmpty()) {
                    collapseRows(clearingRows)
                    clearingRows = emptySet()
                    clearTimerMs = 0L
                }
                status = GameStatus.VICTORY
                callout = CalloutBanner(++calloutSeq, "时间到!", "${score} 分", isSpecial = true)
                events.add(GameSoundEvent.VICTORY)
                return events
            }
        }

        if (clearingRows.isNotEmpty()) {
            clearTimerMs += deltaMs
            if (clearTimerMs >= lineClearFlashMs) {
                finalizePendingLineClear(events)
            }
            return events
        }

        val piece = activePiece ?: return events
        if (isGrounded(piece)) {
            lockTimerMs += deltaMs
            if (lockTimerMs >= GameConstants.LOCK_DELAY_MS) {
                lockActivePiece(events, fromHardDrop = false)
            }
            return events
        }

        gravityAccMs += deltaMs
        val interval = gravityIntervalMs(level)
        while (gravityAccMs >= interval) {
            gravityAccMs -= interval
            val current = activePiece ?: break
            val moved = current.copy(row = current.row + 1)
            if (canPlace(moved)) {
                activePiece = moved
                lastMoveWasRotation = false
                if (isGrounded(moved)) {
                    lockTimerMs = 0L
                    gravityAccMs = 0L
                    break
                }
            } else {
                gravityAccMs = 0L
                break
            }
        }

        return events
    }

    fun moveLeft(): List<GameSoundEvent> = tryShiftHorizontal(-1)

    fun moveRight(): List<GameSoundEvent> = tryShiftHorizontal(1)

    fun softDrop(): List<GameSoundEvent> {
        val piece = editablePiece() ?: return emptyList()
        val moved = piece.copy(row = piece.row + 1)
        if (!canPlace(moved)) return emptyList()
        activePiece = moved
        score += 1L
        gravityAccMs = 0L
        lastMoveWasRotation = false
        if (isGrounded(moved)) {
            lockTimerMs = 0L
        }
        return listOf(GameSoundEvent.SOFT_DROP)
    }

    fun hardDrop(): List<GameSoundEvent> {
        val piece = editablePiece() ?: return emptyList()
        val targetRow = computeGhostRow(piece)
        val distance = (targetRow - piece.row).coerceAtLeast(0)
        if (distance > 0) {
            score += distance * 2L
        }
        val dropped = piece.copy(row = targetRow)
        hardDropTrail = HardDropTrail(
            id = ++trailSeq,
            columns = piece.cells().map { it.col }.distinct(),
            fromRow = piece.row,
            toRow = targetRow,
            type = piece.type
        )
        activePiece = dropped
        val events = mutableListOf(GameSoundEvent.HARD_DROP)
        lockActivePiece(events, fromHardDrop = true)
        return events
    }

    fun rotateClockwise(): List<GameSoundEvent> = tryRotate(1)

    fun rotateCounterClockwise(): List<GameSoundEvent> = tryRotate(-1)

    fun hold(): List<GameSoundEvent> {
        val current = editablePiece() ?: return emptyList()
        if (!canHold) return emptyList()

        val previousHold = holdPiece
        holdPiece = current.type
        canHold = false
        gravityAccMs = 0L
        lockTimerMs = 0L
        lockResetCount = 0
        lastMoveWasRotation = false

        val nextType = previousHold ?: bag.next()
        val spawned = ActivePiece(
            type = nextType,
            rotation = 0,
            row = GameConstants.SPAWN_ROW,
            col = GameConstants.SPAWN_COL
        )
        if (!canPlace(spawned)) {
            activePiece = spawned
            status = GameStatus.GAME_OVER
            return listOf(GameSoundEvent.GAME_OVER)
        }
        activePiece = spawned
        return listOf(GameSoundEvent.HOLD)
    }

    fun exportSnapshot(): SavedGameSnapshot? {
        if (status != GameStatus.PLAYING && status != GameStatus.PAUSED) {
            return null
        }
        // Flush any in-progress line-clear animation before persisting so restoration stays consistent.
        if (clearingRows.isNotEmpty()) {
            collapseRows(clearingRows)
            clearingRows = emptySet()
            clearTimerMs = 0L
            if (!pendingGameOverAfterClear) {
                if (!spawnNextPiece()) {
                    return null
                }
            } else {
                pendingGameOverAfterClear = false
                status = GameStatus.GAME_OVER
                return null
            }
        }
        val boardCopy = totalBoard.map { it.toList() }
        return SavedGameSnapshot(
            mode = mode,
            totalBoard = boardCopy,
            activePiece = activePiece,
            holdPiece = holdPiece,
            canHold = canHold,
            bagQueue = bag.exportQueue(),
            score = score,
            lines = lines,
            level = level,
            startLevel = startLevel,
            combo = combo,
            maxCombo = maxCombo,
            backToBack = backToBack,
            tetrises = tetrises,
            elapsedMs = elapsedMs,
            remainingMs = remainingMs
        )
    }

    fun restoreFromSnapshot(snapshot: SavedGameSnapshot): Boolean {
        if (snapshot.totalBoard.size != GameConstants.TOTAL_ROWS ||
            snapshot.totalBoard.any { it.size != GameConstants.BOARD_COLS }
        ) {
            return false
        }
        mode = snapshot.mode
        totalBoard = Array(GameConstants.TOTAL_ROWS) { r ->
            Array(GameConstants.BOARD_COLS) { c -> snapshot.totalBoard[r][c] }
        }
        activePiece = snapshot.activePiece
        holdPiece = snapshot.holdPiece
        canHold = snapshot.canHold
        bag.restoreQueue(snapshot.bagQueue)
        score = snapshot.score
        lines = snapshot.lines
        level = snapshot.level.coerceIn(1, GameConstants.MAX_LEVEL)
        startLevel = snapshot.startLevel.coerceIn(1, GameConstants.MAX_LEVEL)
        combo = snapshot.combo
        maxCombo = snapshot.maxCombo
        backToBack = snapshot.backToBack
        tetrises = snapshot.tetrises
        elapsedMs = snapshot.elapsedMs
        remainingMs = snapshot.remainingMs
        clearingRows = emptySet()
        gravityAccMs = 0L
        lockTimerMs = 0L
        lockResetCount = 0
        clearTimerMs = 0L
        lastMoveWasRotation = false
        pendingGameOverAfterClear = false
        callout = null
        hardDropTrail = null
        isNewRecord = false
        status = GameStatus.PLAYING
        return true
    }

    private fun editablePiece(): ActivePiece? {
        if (status != GameStatus.PLAYING || clearingRows.isNotEmpty()) return null
        return activePiece
    }

    private fun tryShiftHorizontal(deltaCol: Int): List<GameSoundEvent> {
        val piece = editablePiece() ?: return emptyList()
        val moved = piece.copy(col = piece.col + deltaCol)
        if (!canPlace(moved)) return emptyList()
        activePiece = moved
        lastMoveWasRotation = false
        resetLockDelayIfGrounded()
        return listOf(GameSoundEvent.MOVE)
    }

    private fun tryRotate(step: Int): List<GameSoundEvent> {
        val piece = editablePiece() ?: return emptyList()
        val nextRot = ((piece.rotation + step) % 4 + 4) % 4
        val kicks = SrsKickTable.getKicks(piece.type, piece.rotation, nextRot)
        for (kick in kicks) {
            val candidate = piece.copy(
                rotation = nextRot,
                col = piece.col + kick.col,
                row = piece.row + kick.row
            )
            if (canPlace(candidate)) {
                activePiece = candidate
                lastMoveWasRotation = true
                resetLockDelayIfGrounded()
                return listOf(GameSoundEvent.ROTATE)
            }
        }
        return emptyList()
    }

    private fun resetLockDelayIfGrounded() {
        val current = activePiece ?: return
        if (isGrounded(current) && lockResetCount < GameConstants.MAX_LOCK_RESETS) {
            lockTimerMs = 0L
            lockResetCount += 1
        }
    }

    private fun lockActivePiece(events: MutableList<GameSoundEvent>, fromHardDrop: Boolean) {
        val piece = activePiece ?: return
        val cells = piece.cells()
        for (cell in cells) {
            if (cell.row in 0 until GameConstants.TOTAL_ROWS &&
                cell.col in 0 until GameConstants.BOARD_COLS
            ) {
                totalBoard[cell.row][cell.col] = piece.type
            }
        }

        val isTSpin = detectTSpin(piece)
        val lockedCompletelyAboveVisible = cells.all { it.row < GameConstants.HIDDEN_ROWS }
        val fullRows = (0 until GameConstants.TOTAL_ROWS).filter { r ->
            totalBoard[r].all { it != null }
        }.toSet()

        activePiece = null
        gravityAccMs = 0L
        lockTimerMs = 0L
        lockResetCount = 0
        lastMoveWasRotation = false

        if (fullRows.isNotEmpty()) {
            val clearedCount = fullRows.size
            val isDifficult = clearedCount == 4 || isTSpin
            var basePoints = when {
                isTSpin && clearedCount == 1 -> 800
                isTSpin && clearedCount == 2 -> 1200
                isTSpin && clearedCount == 3 -> 1600
                clearedCount == 1 -> 100
                clearedCount == 2 -> 300
                clearedCount == 3 -> 500
                clearedCount == 4 -> 800
                else -> 0
            }

            val appliedB2B = isDifficult && backToBack
            if (appliedB2B) {
                basePoints = (basePoints * 3) / 2
            }
            backToBack = isDifficult

            score += basePoints.toLong() * level

            combo += 1
            if (combo > 0) {
                score += 50L * combo * level
                maxCombo = max(maxCombo, combo)
            }

            val isPerfectClear = willBeEmptyAfterClearing(fullRows)
            if (isPerfectClear) {
                score += 2000L * level
            }

            lines += clearedCount
            if (clearedCount == 4) {
                tetrises += 1
            }

            val levelBefore = level
            if (mode == GameMode.CLASSIC) {
                level = max(startLevel, (lines / 10) + 1).coerceAtMost(GameConstants.MAX_LEVEL)
            }

            val title = when {
                isPerfectClear -> "全消!"
                isTSpin && clearedCount == 3 -> "T-SPIN 三消!"
                isTSpin && clearedCount == 2 -> "T-SPIN 双消!"
                isTSpin -> "T-SPIN 单消!"
                clearedCount == 4 -> "TETRIS!"
                clearedCount == 3 -> "三连消!"
                clearedCount == 2 -> "双消"
                else -> null
            }
            val subParts = mutableListOf<String>()
            if (appliedB2B) subParts.add("背靠背")
            if (combo > 0) subParts.add("连击 x$combo")
            if (title != null || subParts.isNotEmpty()) {
                callout = CalloutBanner(
                    id = ++calloutSeq,
                    title = title ?: "连击 x$combo",
                    subtitle = if (title != null && subParts.isNotEmpty()) subParts.joinToString(" · ") else null,
                    isSpecial = isDifficult || isPerfectClear || combo >= 2
                )
            }

            events.add(if (isDifficult || isPerfectClear) GameSoundEvent.SPECIAL_CLEAR else GameSoundEvent.LINE_CLEAR)
            if (level > levelBefore) {
                events.add(GameSoundEvent.LEVEL_UP)
            }

            if (mode == GameMode.SPRINT_40 && lines >= GameConstants.SPRINT_TARGET_LINES) {
                collapseRows(fullRows)
                clearingRows = emptySet()
                status = GameStatus.VICTORY
                callout = CalloutBanner(++calloutSeq, "40行达成!", formatElapsed(elapsedMs), isSpecial = true)
                events.add(GameSoundEvent.VICTORY)
                return
            }

            pendingGameOverAfterClear = false
            if (lineClearFlashMs > 0L) {
                clearingRows = fullRows
                clearTimerMs = 0L
            } else {
                collapseRows(fullRows)
                canHold = true
                if (!spawnNextPiece()) {
                    events.add(GameSoundEvent.GAME_OVER)
                }
            }
        } else {
            if (!fromHardDrop) {
                events.add(GameSoundEvent.LOCK)
            }
            if (isTSpin) {
                score += 400L * level
                callout = CalloutBanner(++calloutSeq, "T-SPIN!", isSpecial = true)
                events.add(GameSoundEvent.SPECIAL_CLEAR)
            }
            combo = -1
            if (lockedCompletelyAboveVisible) {
                status = GameStatus.GAME_OVER
                events.add(GameSoundEvent.GAME_OVER)
                return
            }
            canHold = true
            if (!spawnNextPiece()) {
                events.add(GameSoundEvent.GAME_OVER)
            }
        }
    }

    private fun finalizePendingLineClear(events: MutableList<GameSoundEvent>) {
        collapseRows(clearingRows)
        clearingRows = emptySet()
        clearTimerMs = 0L
        canHold = true
        if (pendingGameOverAfterClear || !spawnNextPiece()) {
            pendingGameOverAfterClear = false
            status = GameStatus.GAME_OVER
            events.add(GameSoundEvent.GAME_OVER)
        }
    }

    private fun spawnNextPiece(): Boolean {
        val nextType = bag.next()
        val spawned = ActivePiece(
            type = nextType,
            rotation = 0,
            row = GameConstants.SPAWN_ROW,
            col = GameConstants.SPAWN_COL
        )
        if (!canPlace(spawned)) {
            activePiece = spawned
            status = GameStatus.GAME_OVER
            return false
        }
        activePiece = spawned
        gravityAccMs = 0L
        lockTimerMs = 0L
        lockResetCount = 0
        lastMoveWasRotation = false
        return true
    }

    private fun detectTSpin(piece: ActivePiece): Boolean {
        if (piece.type != TetrominoType.T || !lastMoveWasRotation) return false
        val corners = listOf(
            CellOffset(piece.col, piece.row),
            CellOffset(piece.col + 2, piece.row),
            CellOffset(piece.col, piece.row + 2),
            CellOffset(piece.col + 2, piece.row + 2)
        )
        val occupied = corners.count { corner ->
            corner.col < 0 ||
                corner.col >= GameConstants.BOARD_COLS ||
                corner.row < 0 ||
                corner.row >= GameConstants.TOTAL_ROWS ||
                totalBoard[corner.row][corner.col] != null
        }
        return occupied >= 3
    }

    private fun willBeEmptyAfterClearing(rowsToClear: Set<Int>): Boolean {
        for (r in 0 until GameConstants.TOTAL_ROWS) {
            if (r in rowsToClear) continue
            if (totalBoard[r].any { it != null }) return false
        }
        return true
    }

    private fun collapseRows(rowsToClear: Set<Int>) {
        if (rowsToClear.isEmpty()) return
        val newBoard = createEmptyBoard()
        var writeRow = GameConstants.TOTAL_ROWS - 1
        for (readRow in GameConstants.TOTAL_ROWS - 1 downTo 0) {
            if (readRow !in rowsToClear) {
                newBoard[writeRow] = totalBoard[readRow]
                writeRow -= 1
            }
        }
        totalBoard = newBoard
    }

    private fun computeGhostRow(piece: ActivePiece): Int {
        var row = piece.row
        while (canPlace(piece.copy(row = row + 1))) {
            row += 1
        }
        return row
    }

    private fun isGrounded(piece: ActivePiece): Boolean = !canPlace(piece.copy(row = piece.row + 1))

    private fun canPlace(piece: ActivePiece): Boolean {
        return piece.cells().all { cell ->
            cell.col in 0 until GameConstants.BOARD_COLS &&
                cell.row in 0 until GameConstants.TOTAL_ROWS &&
                totalBoard[cell.row][cell.col] == null
        }
    }

    private fun createEmptyBoard(): Array<Array<TetrominoType?>> {
        return Array(GameConstants.TOTAL_ROWS) { arrayOfNulls(GameConstants.BOARD_COLS) }
    }

    companion object {
        private val GRAVITY_MS_BY_LEVEL = longArrayOf(
            800L, 710L, 620L, 530L, 450L,
            380L, 315L, 260L, 210L, 170L,
            138L, 112L, 92L, 76L, 65L,
            58L, 52L, 48L, 45L, 42L
        )

        fun gravityIntervalMs(level: Int): Long {
            val idx = (level - 1).coerceIn(0, GRAVITY_MS_BY_LEVEL.lastIndex)
            return GRAVITY_MS_BY_LEVEL[idx]
        }

        fun formatElapsed(ms: Long): String {
            val totalTenths = (ms / 100L).coerceAtLeast(0L)
            val minutes = totalTenths / 600L
            val seconds = (totalTenths % 600L) / 10L
            val tenths = totalTenths % 10L
            return if (minutes > 0L) {
                "%d:%02d.%d".format(minutes, seconds, tenths)
            } else {
                "%02d.%d 秒".format(seconds, tenths)
            }
        }
    }
}
