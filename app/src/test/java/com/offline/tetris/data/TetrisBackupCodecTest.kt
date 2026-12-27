package com.offline.tetris.data

import com.offline.tetris.game.ActivePiece
import com.offline.tetris.game.GameConstants
import com.offline.tetris.game.GameMode
import com.offline.tetris.game.GameStatus
import com.offline.tetris.game.SavedGameSnapshot
import com.offline.tetris.game.TetrominoType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TetrisBackupCodecTest {

    private fun sampleSnapshot(): SavedGameSnapshot {
        val board = MutableList(GameConstants.TOTAL_ROWS) { r ->
            MutableList<TetrominoType?>(GameConstants.BOARD_COLS) { c ->
                if (r == GameConstants.TOTAL_ROWS - 1 && c < 4) TetrominoType.I else null
            }
        }
        return SavedGameSnapshot(
            mode = GameMode.CLASSIC,
            totalBoard = board,
            activePiece = ActivePiece(TetrominoType.T, rotation = 2, row = 6, col = 4),
            holdPiece = TetrominoType.O,
            canHold = false,
            bagQueue = listOf(TetrominoType.L, TetrominoType.J, TetrominoType.S, TetrominoType.Z),
            score = 1520L,
            lines = 8,
            level = 2,
            startLevel = 1,
            combo = 1,
            maxCombo = 2,
            backToBack = true,
            tetrises = 1,
            elapsedMs = 45_200L,
            remainingMs = GameConstants.ULTRA_DURATION_MS
        )
    }

    private fun samplePayload(): TetrisBackupPayload {
        return TetrisBackupPayload(
            exportedAtMs = 1_735_000_000_000L,
            settings = UserSettings(
                soundEnabled = false,
                hapticsEnabled = true,
                showGhostPiece = false,
                touchGesturesEnabled = true,
                startLevel = 5,
                theme = GameTheme.RETRO_LCD
            ),
            highScores = HighScores(
                classicBestScore = 12_800L,
                classicBestLines = 42,
                classicBestLevel = 5,
                sprintBestTimeMs = 68_400L,
                ultraBestScore = 9_600L,
                totalGames = 7,
                totalLines = 156,
                totalTetrises = 8
            ),
            matchHistory = listOf(
                MatchRecord(
                    id = "m-2",
                    timestampMs = 1_734_999_000_000L,
                    mode = GameMode.SPRINT_40,
                    outcome = GameStatus.VICTORY,
                    score = 5400L,
                    lines = 40,
                    level = 1,
                    elapsedMs = 68_400L,
                    maxCombo = 3,
                    tetrises = 4,
                    isNewRecord = true
                ),
                MatchRecord(
                    id = "m-1",
                    timestampMs = 1_734_990_000_000L,
                    mode = GameMode.CLASSIC,
                    outcome = GameStatus.GAME_OVER,
                    score = 12_800L,
                    lines = 42,
                    level = 5,
                    elapsedMs = 210_500L,
                    maxCombo = 4,
                    tetrises = 3,
                    isNewRecord = true
                )
            ),
            savedSnapshot = sampleSnapshot()
        )
    }

    @Test
    fun jsonBackupRoundTripPreservesAllDataAndSnapshot() {
        val original = samplePayload()
        val json = TetrisBackupCodec.encodeToJson(original, pretty = true)
        val decoded = TetrisBackupCodec.decodeFromJson(json).getOrThrow()

        assertEquals(original.exportedAtMs, decoded.exportedAtMs)
        assertEquals(original.settings, decoded.settings)
        assertEquals(original.highScores, decoded.highScores)
        assertEquals(original.matchHistory, decoded.matchHistory)
        assertEquals(original.savedSnapshot, decoded.savedSnapshot)
    }

    @Test
    fun transferCodeRoundTripHandlesWhitespaceAndNewlines() {
        val original = samplePayload()
        val code = TetrisBackupCodec.encodeTransferCode(original)
        assertTrue(code.startsWith("TETRIS1:"))

        val wrappedWithWhitespace = code.chunked(40).joinToString("\n  ")
        val decoded = TetrisBackupCodec.decodeTransferCode("  $wrappedWithWhitespace \r\n").getOrThrow()

        assertEquals(original.highScores, decoded.highScores)
        assertEquals(original.matchHistory, decoded.matchHistory)
        assertEquals(original.savedSnapshot, decoded.savedSnapshot)
        assertEquals(original.settings, decoded.settings)
    }

    @Test
    fun corruptedJsonChecksumFailsValidation() {
        val json = TetrisBackupCodec.encodeToJson(samplePayload(), pretty = true)
        val tampered = json.replace("12800", "99999")
        val result = TetrisBackupCodec.decodeFromJson(tampered)
        assertTrue(result.isFailure)
        assertNotNull(result.exceptionOrNull()?.message)
    }

    @Test
    fun corruptedTransferCodeFailsValidation() {
        val code = TetrisBackupCodec.encodeTransferCode(samplePayload())
        val lastChar = code.last()
        val replacement = if (lastChar == 'A') 'B' else 'A'
        val tampered = code.dropLast(1) + replacement
        assertTrue(TetrisBackupCodec.decodeTransferCode(tampered).isFailure)
        assertTrue(TetrisBackupCodec.decodeTransferCode("INVALID:abc").isFailure)
    }

    @Test
    fun smartMergeDeduplicatesMatchesAndIsIdempotent() {
        val local = samplePayload()
        val mergedOnce = TetrisBackupCodec.mergePayloads(local, local, nowMs = 1_735_001_000_000L)
        val mergedTwice = TetrisBackupCodec.mergePayloads(mergedOnce, local, nowMs = 1_735_002_000_000L)

        assertEquals(local.matchHistory.size, mergedOnce.matchHistory.size)
        assertEquals(local.highScores.totalGames, mergedOnce.highScores.totalGames)
        assertEquals(local.highScores.totalLines, mergedOnce.highScores.totalLines)
        assertEquals(local.highScores.totalTetrises, mergedOnce.highScores.totalTetrises)
        assertEquals(mergedOnce.matchHistory, mergedTwice.matchHistory)
        assertEquals(mergedOnce.highScores, mergedTwice.highScores)
    }

    @Test
    fun smartMergeCombinesDisjointMatchesAndBestRecords() {
        val local = samplePayload().copy(
            settings = UserSettings(theme = GameTheme.CLEAN_LIGHT, soundEnabled = true)
        )
        val incoming = TetrisBackupPayload(
            exportedAtMs = 1_735_010_000_000L,
            settings = UserSettings(theme = GameTheme.CYBER_DARK, soundEnabled = false),
            highScores = HighScores(
                classicBestScore = 20_000L,
                classicBestLines = 30,
                classicBestLevel = 4,
                sprintBestTimeMs = 55_000L, // faster than local 68_400L
                ultraBestScore = 7_000L,
                totalGames = 3,
                totalLines = 80,
                totalTetrises = 5
            ),
            matchHistory = listOf(
                MatchRecord(
                    id = "m-3",
                    timestampMs = 1_735_005_000_000L,
                    mode = GameMode.CLASSIC,
                    outcome = GameStatus.GAME_OVER,
                    score = 20_000L,
                    lines = 30,
                    level = 4,
                    elapsedMs = 180_000L,
                    maxCombo = 2,
                    tetrises = 2,
                    isNewRecord = true
                ),
                // Duplicate id m-1 should not double-count
                local.matchHistory.last()
            ),
            savedSnapshot = null
        )

        val merged = TetrisBackupCodec.mergePayloads(local, incoming, nowMs = 1_735_020_000_000L)
        assertEquals(3, merged.matchHistory.size)
        assertEquals("m-3", merged.matchHistory.first().id)
        assertEquals(20_000L, merged.highScores.classicBestScore)
        assertEquals(42, merged.highScores.classicBestLines)
        assertEquals(5, merged.highScores.classicBestLevel)
        assertEquals(55_000L, merged.highScores.sprintBestTimeMs)
        assertEquals(9_600L, merged.highScores.ultraBestScore)
        // local totalGames (7) + 1 newly added record (m-3) = 8
        assertEquals(8, merged.highScores.totalGames)
        assertEquals(186, merged.highScores.totalLines)
        assertEquals(10, merged.highScores.totalTetrises)
        // Preserves local settings and local saved snapshot on merge
        assertEquals(GameTheme.CLEAN_LIGHT, merged.settings.theme)
        assertEquals(local.savedSnapshot, merged.savedSnapshot)
    }

    @Test
    fun matchHistoryJsonRoundTripAndCapOrdering() {
        val many = (1..250).map { i ->
            MatchRecord(
                id = "id-$i",
                timestampMs = i.toLong() * 1000L,
                mode = GameMode.CLASSIC,
                outcome = GameStatus.GAME_OVER,
                score = i * 100L,
                lines = i % 50,
                level = 1 + (i % 10),
                elapsedMs = 10_000L + i,
                maxCombo = i % 5,
                tetrises = i % 3,
                isNewRecord = i % 20 == 0
            )
        }
        val encoded = TetrisBackupCodec.encodeMatchHistoryJson(many)
        val decoded = TetrisBackupCodec.decodeMatchHistoryJson(encoded)

        assertEquals(MAX_MATCH_HISTORY, decoded.size)
        assertEquals("id-250", decoded.first().id)
        assertEquals("id-51", decoded.last().id)
    }
}
