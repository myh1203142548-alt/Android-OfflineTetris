package com.offline.tetris.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TetrisEngineTest {

    private fun emptyTotalBoard(): MutableList<MutableList<TetrominoType?>> {
        return MutableList(GameConstants.TOTAL_ROWS) {
            MutableList<TetrominoType?>(GameConstants.BOARD_COLS) { null }
        }
    }

    private fun engineWithBoard(
        board: List<List<TetrominoType?>>,
        activePiece: ActivePiece,
        bagQueue: List<TetrominoType> = TetrominoType.entries.toList(),
        mode: GameMode = GameMode.CLASSIC,
        holdPiece: TetrominoType? = null,
        canHold: Boolean = true,
        level: Int = 1,
        startLevel: Int = 1,
        lines: Int = 0,
        score: Long = 0L,
        combo: Int = -1,
        backToBack: Boolean = false,
        remainingMs: Long = GameConstants.ULTRA_DURATION_MS,
        lineClearFlashMs: Long = 0L
    ): TetrisEngine {
        val engine = TetrisEngine(random = Random(42), lineClearFlashMs = lineClearFlashMs)
        val snapshot = SavedGameSnapshot(
            mode = mode,
            totalBoard = board,
            activePiece = activePiece,
            holdPiece = holdPiece,
            canHold = canHold,
            bagQueue = bagQueue,
            score = score,
            lines = lines,
            level = level,
            startLevel = startLevel,
            combo = combo,
            maxCombo = if (combo > 0) combo else 0,
            backToBack = backToBack,
            tetrises = 0,
            elapsedMs = 0L,
            remainingMs = remainingMs
        )
        assertTrue(engine.restoreFromSnapshot(snapshot))
        return engine
    }

    @Test
    fun bagRandomizerYieldsAllSevenPiecesPerBag() {
        val bag = BagRandomizer(Random(12345))
        repeat(5) {
            val drawn = (0 until 7).map { bag.next() }
            assertEquals(7, drawn.toSet().size)
            assertEquals(TetrominoType.entries.toSet(), drawn.toSet())
        }
    }

    @Test
    fun moveLeftRightAndClampAtWalls() {
        val engine = engineWithBoard(
            board = emptyTotalBoard(),
            activePiece = ActivePiece(TetrominoType.T, rotation = 0, row = 4, col = 3)
        )
        repeat(10) { engine.moveLeft() }
        assertEquals(0, engine.getState().activePiece!!.col)
        assertEquals(0, engine.getState().activePiece!!.cells().minOf { it.col })

        repeat(20) { engine.moveRight() }
        assertEquals(7, engine.getState().activePiece!!.col)
        assertEquals(GameConstants.BOARD_COLS - 1, engine.getState().activePiece!!.cells().maxOf { it.col })
    }

    @Test
    fun srsRotationAndWallKickAgainstLeftAndRightWalls() {
        // T-piece rotated 3 (vertical hugging left wall at col=-1? test actual col=0, rot 3 -> cells cols 0,1)
        // Place T in rot 1 at col=-1 (cells col 0 and 1, row 5..7) then rotate CCW to 0 -> must kick right (+1 col)
        val tEngineLeft = engineWithBoard(
            board = emptyTotalBoard(),
            activePiece = ActivePiece(TetrominoType.T, rotation = 1, row = 5, col = -1)
        )
        assertTrue(tEngineLeft.rotateCounterClockwise().contains(GameSoundEvent.ROTATE))
        val tAfterLeftKick = tEngineLeft.getState().activePiece!!
        assertEquals(0, tAfterLeftKick.rotation)
        assertEquals(0, tAfterLeftKick.col)

        // T-piece in rot 3 hugging right wall (col = 8, cells at cols 8, 9) -> rotate CW to 0 must kick left (-1 col)
        val tEngineRight = engineWithBoard(
            board = emptyTotalBoard(),
            activePiece = ActivePiece(TetrominoType.T, rotation = 3, row = 5, col = 8)
        )
        assertTrue(tEngineRight.rotateClockwise().contains(GameSoundEvent.ROTATE))
        val tAfterRightKick = tEngineRight.getState().activePiece!!
        assertEquals(0, tAfterRightKick.rotation)
        assertEquals(7, tAfterRightKick.col)

        // I-piece vertical at col=7 (rot 1 occupies col 9) -> rotate CW to 2 must kick left
        val iEngineRight = engineWithBoard(
            board = emptyTotalBoard(),
            activePiece = ActivePiece(TetrominoType.I, rotation = 1, row = 5, col = 7)
        )
        assertTrue(iEngineRight.rotateClockwise().contains(GameSoundEvent.ROTATE))
        val iAfterRightKick = iEngineRight.getState().activePiece!!
        assertEquals(2, iAfterRightKick.rotation)
        assertTrue(iAfterRightKick.cells().all { it.col in 0 until GameConstants.BOARD_COLS })

        // I-piece vertical at col=-2 (rot 1 occupies col 0) -> rotate CCW to 0 must kick right
        val iEngineLeft = engineWithBoard(
            board = emptyTotalBoard(),
            activePiece = ActivePiece(TetrominoType.I, rotation = 1, row = 5, col = -2)
        )
        assertTrue(iEngineLeft.rotateCounterClockwise().contains(GameSoundEvent.ROTATE))
        val iAfterLeftKick = iEngineLeft.getState().activePiece!!
        assertEquals(0, iAfterLeftKick.rotation)
        assertTrue(iAfterLeftKick.cells().all { it.col in 0 until GameConstants.BOARD_COLS })
    }

    @Test
    fun hardDropMatchesGhostRowAndAwardsDoublePoints() {
        val engine = engineWithBoard(
            board = emptyTotalBoard(),
            activePiece = ActivePiece(TetrominoType.O, rotation = 0, row = 2, col = 4)
        )
        val ghostRow = engine.getState().ghostRow!!
        assertEquals(20, ghostRow)
        val expectedDistance = ghostRow - 2
        val events = engine.hardDrop()
        assertTrue(events.contains(GameSoundEvent.HARD_DROP))
        assertEquals(expectedDistance * 2L, engine.getState().score)
        assertEquals(TetrominoType.O, engine.getState().visibleBoard[19][5])
        assertEquals(TetrominoType.O, engine.getState().visibleBoard[18][6])
    }

    @Test
    fun softDropAwardsOnePointPerRow() {
        val engine = engineWithBoard(
            board = emptyTotalBoard(),
            activePiece = ActivePiece(TetrominoType.O, rotation = 0, row = 4, col = 4)
        )
        repeat(5) {
            assertTrue(engine.softDrop().contains(GameSoundEvent.SOFT_DROP))
        }
        assertEquals(9, engine.getState().activePiece!!.row)
        assertEquals(5L, engine.getState().score)
    }

    @Test
    fun singleDoubleTripleAndTetrisLineClearsScoreAndLevelUp() {
        // Single (100 * 1)
        val singleBoard = emptyTotalBoard()
        for (c in 0 until 9) singleBoard[21][c] = TetrominoType.J
        val e1 = engineWithBoard(singleBoard, ActivePiece(TetrominoType.I, 1, 18, 7))
        e1.hardDrop() // drops 0 rows, fills col 9 rows 18..21 -> clears row 21 only
        assertEquals(1, e1.getState().lines)
        assertEquals(100L, e1.getState().score)

        // Double (300 * 1)
        val doubleBoard = emptyTotalBoard()
        for (r in 20..21) for (c in 0 until 9) doubleBoard[r][c] = TetrominoType.J
        val e2 = engineWithBoard(doubleBoard, ActivePiece(TetrominoType.I, 1, 18, 7))
        e2.hardDrop()
        assertEquals(2, e2.getState().lines)
        assertEquals(300L, e2.getState().score)

        // Triple (500 * 1)
        val tripleBoard = emptyTotalBoard()
        for (r in 19..21) for (c in 0 until 9) tripleBoard[r][c] = TetrominoType.J
        val e3 = engineWithBoard(tripleBoard, ActivePiece(TetrominoType.I, 1, 18, 7))
        e3.hardDrop()
        assertEquals(3, e3.getState().lines)
        assertEquals(500L, e3.getState().score)

        // Tetris (800 * 1) + level up from 9 -> 13 lines (keep one extra block so it's not a Perfect Clear)
        val tetrisBoard = emptyTotalBoard()
        for (r in 18..21) for (c in 0 until 9) tetrisBoard[r][c] = TetrominoType.J
        tetrisBoard[17][0] = TetrominoType.O
        val e4 = engineWithBoard(tetrisBoard, ActivePiece(TetrominoType.I, 1, 18, 7), lines = 9, level = 1)
        val events = e4.hardDrop()
        assertEquals(13, e4.getState().lines)
        assertEquals(2, e4.getState().level)
        assertEquals(1, e4.getState().tetrises)
        assertEquals(800L, e4.getState().score)
        assertTrue(events.contains(GameSoundEvent.SPECIAL_CLEAR))
        assertTrue(events.contains(GameSoundEvent.LEVEL_UP))
    }

    @Test
    fun holdSwapsOncePerPieceAndResetsAfterLock() {
        val engine = engineWithBoard(
            board = emptyTotalBoard(),
            activePiece = ActivePiece(TetrominoType.T, 0, 2, 3),
            bagQueue = listOf(TetrominoType.I, TetrominoType.O, TetrominoType.L, TetrominoType.J, TetrominoType.S, TetrominoType.Z, TetrominoType.T)
        )
        assertTrue(engine.hold().contains(GameSoundEvent.HOLD))
        assertEquals(TetrominoType.T, engine.getState().holdPiece)
        assertEquals(TetrominoType.I, engine.getState().activePiece!!.type)
        assertFalse(engine.getState().canHold)

        // Second hold before locking is blocked
        assertTrue(engine.hold().isEmpty())
        assertEquals(TetrominoType.I, engine.getState().activePiece!!.type)

        // After locking, hold re-enables and swaps back to T
        engine.hardDrop()
        assertTrue(engine.getState().canHold)
        assertTrue(engine.hold().contains(GameSoundEvent.HOLD))
        assertEquals(TetrominoType.T, engine.getState().activePiece!!.type)
    }

    @Test
    fun lockDelayResetsOnMoveUpToMaxResetsThenLocks() {
        val engine = engineWithBoard(
            board = emptyTotalBoard(),
            activePiece = ActivePiece(TetrominoType.O, 0, 20, 4) // grounded on row 21
        )
        // Advance 400ms (still under 500ms lock delay)
        engine.advance(400L)
        assertNotNull(engine.getState().activePiece)
        assertEquals(20, engine.getState().activePiece!!.row)

        // Move right & left alternating 16 times; first 15 resets timer, 16th does not
        for (i in 0 until GameConstants.MAX_LOCK_RESETS) {
            if (i % 2 == 0) engine.moveRight() else engine.moveLeft()
            engine.advance(400L)
            assertEquals(20, engine.getState().activePiece!!.row)
        }
        // Exhausted resets: shifting does not reset lockTimerMs (currently 400ms), so 120ms locks it
        engine.moveRight()
        val events = engine.advance(120L)
        assertTrue(events.contains(GameSoundEvent.LOCK))
        assertEquals(0, engine.getState().activePiece!!.row) // new piece spawned at top
    }

    @Test
    fun tSpinDetectionAndScoring() {
        // Set up T-Spin Single slot:
        // Row 21 filled except col 4; Row 20 has corners at (3,19)? Fill (3,19),(3,21),(5,21) -> 3 corners occupied around piece origin (row=19,col=3)
        // Better: classic T-Spin Double slot
        val board = emptyTotalBoard()
        // Fill row 21 except col 4
        for (c in 0 until 10) if (c != 4) board[21][c] = TetrominoType.J
        // Fill row 20 except cols 3,4,5
        for (c in 0 until 10) if (c !in 3..5) board[20][c] = TetrominoType.J
        // Overhang at (3,19) and open (5,19) -> corners around (col=3,row=19): (3,19)=J, (5,19)=null, (3,21)=J, (5,21)=J -> 3 corners!
        board[19][3] = TetrominoType.L

        // Start T in rotation 1 at (row=19, col=3): cells (4,19),(4,20),(5,20),(4,21) -> all empty!
        val engine = engineWithBoard(board, ActivePiece(TetrominoType.T, 1, 19, 3))
        assertTrue(engine.rotateClockwise().contains(GameSoundEvent.ROTATE))
        // Now T is rotation 2 at (row=19,col=3): cells (3,20),(4,20),(5,20),(4,21) -> fills both rows 20 and 21!
        val events = engine.hardDrop()
        assertTrue(events.contains(GameSoundEvent.SPECIAL_CLEAR))
        assertEquals(2, engine.getState().lines)
        assertEquals(1200L, engine.getState().score)
        assertTrue(engine.getState().backToBack)
        assertEquals("T-SPIN 双消!", engine.getState().callout?.title)
    }

    @Test
    fun backToBackAndComboBonuses() {
        val board = emptyTotalBoard()
        // Two stacked 4-row Tetris wells at col 9 (rows 14..21)
        for (r in 14..21) for (c in 0 until 9) board[r][c] = TetrominoType.S
        val engine = engineWithBoard(
            board = board,
            activePiece = ActivePiece(TetrominoType.I, 1, 18, 7),
            bagQueue = listOf(TetrominoType.I, TetrominoType.O, TetrominoType.T, TetrominoType.J, TetrominoType.L, TetrominoType.S, TetrominoType.Z)
        )
        // First Tetris: 800 * 1 = 800, combo=0, b2b=true
        engine.hardDrop()
        assertEquals(800L, engine.getState().score)
        assertTrue(engine.getState().backToBack)
        assertEquals(0, engine.getState().combo)

        // Second consecutive Tetris: rotate spawned I to vertical, move right 4 to col 7 (occupies col 9), hard drop
        engine.rotateClockwise()
        repeat(4) { engine.moveRight() }
        engine.hardDrop()
        // Distance = 18 - 0 = 18 -> +36 hard drop, B2B Tetris = 1200, combo=1 -> +50, Perfect Clear = +2000
        assertEquals(800L + 36L + 1200L + 50L + 2000L, engine.getState().score)
        assertEquals(1, engine.getState().combo)
        assertEquals(1, engine.getState().maxCombo)
        assertEquals(2, engine.getState().tetrises)
    }

    @Test
    fun perfectClearAwardsBonus() {
        val board = emptyTotalBoard()
        // Row 21 filled except cols 3..6 -> horizontal I piece completes and empties the entire board
        for (c in 0 until 10) {
            if (c !in 3..6) board[21][c] = TetrominoType.L
        }
        val engine = engineWithBoard(
            board = board,
            activePiece = ActivePiece(TetrominoType.I, 0, 20, 3) // cells at row 21, cols 3..6
        )
        engine.hardDrop()
        // Single (100) + Perfect Clear (2000) = 2100
        assertEquals(2100L, engine.getState().score)
        assertEquals("全消!", engine.getState().callout?.title)
        assertTrue(engine.getState().visibleBoard.all { row -> row.all { it == null } })
    }

    @Test
    fun sprint40VictoryCondition() {
        val board = emptyTotalBoard()
        for (c in 0 until 9) board[21][c] = TetrominoType.J
        val engine = engineWithBoard(
            board = board,
            activePiece = ActivePiece(TetrominoType.I, 1, 18, 7),
            mode = GameMode.SPRINT_40,
            lines = 39
        )
        val events = engine.hardDrop()
        assertEquals(GameStatus.VICTORY, engine.getState().status)
        assertEquals(40, engine.getState().lines)
        assertTrue(events.contains(GameSoundEvent.VICTORY))
    }

    @Test
    fun ultraModeEndsAfterTwoMinutes() {
        val engine = TetrisEngine(random = Random(1), lineClearFlashMs = 0L)
        engine.startNewGame(GameMode.ULTRA_2M)
        engine.advance(119_500L)
        assertEquals(GameStatus.PLAYING, engine.getState().status)
        assertEquals(500L, engine.getState().remainingMs)

        val events = engine.advance(500L)
        assertEquals(GameStatus.VICTORY, engine.getState().status)
        assertEquals(0L, engine.getState().remainingMs)
        assertTrue(events.contains(GameSoundEvent.VICTORY))
    }

    @Test
    fun gameOverOnTopOut() {
        val board = emptyTotalBoard()
        // Fill spawn area (row 1, col 3..6)
        for (c in 2..7) {
            board[2][c] = TetrominoType.Z
            board[1][c] = TetrominoType.Z
        }
        val engine = engineWithBoard(
            board = board,
            activePiece = ActivePiece(TetrominoType.O, 0, 0, 0)
        )
        // Lock O piece completely inside hidden rows (0..1) -> top-out game over
        val events = engine.hardDrop()
        assertEquals(GameStatus.GAME_OVER, engine.getState().status)
        assertTrue(events.contains(GameSoundEvent.GAME_OVER))
    }

    @Test
    fun snapshotExportAndRestorePreservesExactState() {
        val engine = TetrisEngine(random = Random(99), lineClearFlashMs = 180L)
        engine.startNewGame(GameMode.CLASSIC, initialLevel = 3)
        engine.moveLeft()
        engine.rotateClockwise()
        engine.hold()
        engine.softDrop()
        engine.advance(250L)

        val snapshot = engine.exportSnapshot()
        assertNotNull(snapshot)

        val restored = TetrisEngine(random = Random(1), lineClearFlashMs = 180L)
        assertTrue(restored.restoreFromSnapshot(snapshot!!))

        val originalState = engine.getState()
        val restoredState = restored.getState()
        assertEquals(originalState.mode, restoredState.mode)
        assertEquals(originalState.score, restoredState.score)
        assertEquals(originalState.lines, restoredState.lines)
        assertEquals(originalState.level, restoredState.level)
        assertEquals(originalState.holdPiece, restoredState.holdPiece)
        assertEquals(originalState.canHold, restoredState.canHold)
        assertEquals(originalState.activePiece, restoredState.activePiece)
        assertEquals(originalState.nextPieces, restoredState.nextPieces)
        assertEquals(originalState.visibleBoard, restoredState.visibleBoard)
        assertNotEquals(GameStatus.IDLE, restoredState.status)
    }
}
