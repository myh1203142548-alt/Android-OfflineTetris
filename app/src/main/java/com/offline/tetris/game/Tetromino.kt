package com.offline.tetris.game

enum class TetrominoType {
    I, O, T, S, Z, J, L
}

data class CellOffset(val col: Int, val row: Int)

data class ActivePiece(
    val type: TetrominoType,
    val rotation: Int,
    val row: Int,
    val col: Int
) {
    fun cells(): List<CellOffset> = TetrominoShapes.getCells(type, rotation).map { offset ->
        CellOffset(col = col + offset.col, row = row + offset.row)
    }
}

object TetrominoShapes {
    private val shapes: Map<TetrominoType, Array<List<CellOffset>>> = mapOf(
        TetrominoType.I to arrayOf(
            listOf(CellOffset(0, 1), CellOffset(1, 1), CellOffset(2, 1), CellOffset(3, 1)),
            listOf(CellOffset(2, 0), CellOffset(2, 1), CellOffset(2, 2), CellOffset(2, 3)),
            listOf(CellOffset(0, 2), CellOffset(1, 2), CellOffset(2, 2), CellOffset(3, 2)),
            listOf(CellOffset(1, 0), CellOffset(1, 1), CellOffset(1, 2), CellOffset(1, 3))
        ),
        TetrominoType.O to arrayOf(
            listOf(CellOffset(1, 0), CellOffset(2, 0), CellOffset(1, 1), CellOffset(2, 1)),
            listOf(CellOffset(1, 0), CellOffset(2, 0), CellOffset(1, 1), CellOffset(2, 1)),
            listOf(CellOffset(1, 0), CellOffset(2, 0), CellOffset(1, 1), CellOffset(2, 1)),
            listOf(CellOffset(1, 0), CellOffset(2, 0), CellOffset(1, 1), CellOffset(2, 1))
        ),
        TetrominoType.T to arrayOf(
            listOf(CellOffset(1, 0), CellOffset(0, 1), CellOffset(1, 1), CellOffset(2, 1)),
            listOf(CellOffset(1, 0), CellOffset(1, 1), CellOffset(2, 1), CellOffset(1, 2)),
            listOf(CellOffset(0, 1), CellOffset(1, 1), CellOffset(2, 1), CellOffset(1, 2)),
            listOf(CellOffset(1, 0), CellOffset(0, 1), CellOffset(1, 1), CellOffset(1, 2))
        ),
        TetrominoType.S to arrayOf(
            listOf(CellOffset(1, 0), CellOffset(2, 0), CellOffset(0, 1), CellOffset(1, 1)),
            listOf(CellOffset(1, 0), CellOffset(1, 1), CellOffset(2, 1), CellOffset(2, 2)),
            listOf(CellOffset(1, 1), CellOffset(2, 1), CellOffset(0, 2), CellOffset(1, 2)),
            listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(1, 1), CellOffset(1, 2))
        ),
        TetrominoType.Z to arrayOf(
            listOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(1, 1), CellOffset(2, 1)),
            listOf(CellOffset(2, 0), CellOffset(1, 1), CellOffset(2, 1), CellOffset(1, 2)),
            listOf(CellOffset(0, 1), CellOffset(1, 1), CellOffset(1, 2), CellOffset(2, 2)),
            listOf(CellOffset(1, 0), CellOffset(0, 1), CellOffset(1, 1), CellOffset(0, 2))
        ),
        TetrominoType.J to arrayOf(
            listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(1, 1), CellOffset(2, 1)),
            listOf(CellOffset(1, 0), CellOffset(2, 0), CellOffset(1, 1), CellOffset(1, 2)),
            listOf(CellOffset(0, 1), CellOffset(1, 1), CellOffset(2, 1), CellOffset(2, 2)),
            listOf(CellOffset(1, 0), CellOffset(1, 1), CellOffset(0, 2), CellOffset(1, 2))
        ),
        TetrominoType.L to arrayOf(
            listOf(CellOffset(2, 0), CellOffset(0, 1), CellOffset(1, 1), CellOffset(2, 1)),
            listOf(CellOffset(1, 0), CellOffset(1, 1), CellOffset(1, 2), CellOffset(2, 2)),
            listOf(CellOffset(0, 1), CellOffset(1, 1), CellOffset(2, 1), CellOffset(0, 2)),
            listOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(1, 1), CellOffset(1, 2))
        )
    )

    fun getCells(type: TetrominoType, rotation: Int): List<CellOffset> {
        val normRot = ((rotation % 4) + 4) % 4
        return shapes.getValue(type)[normRot]
    }
}

/**
 * SRS wall-kick offsets in (dCol, dRow) where +dCol is right and +dRow is down.
 */
object SrsKickTable {
    private val jlstzKicks: Map<Pair<Int, Int>, List<CellOffset>> = mapOf(
        (0 to 1) to listOf(CellOffset(0, 0), CellOffset(-1, 0), CellOffset(-1, -1), CellOffset(0, 2), CellOffset(-1, 2)),
        (2 to 1) to listOf(CellOffset(0, 0), CellOffset(-1, 0), CellOffset(-1, -1), CellOffset(0, 2), CellOffset(-1, 2)),
        (1 to 0) to listOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(1, 1), CellOffset(0, -2), CellOffset(1, -2)),
        (1 to 2) to listOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(1, 1), CellOffset(0, -2), CellOffset(1, -2)),
        (2 to 3) to listOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(1, -1), CellOffset(0, 2), CellOffset(1, 2)),
        (0 to 3) to listOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(1, -1), CellOffset(0, 2), CellOffset(1, 2)),
        (3 to 2) to listOf(CellOffset(0, 0), CellOffset(-1, 0), CellOffset(-1, 1), CellOffset(0, -2), CellOffset(-1, -2)),
        (3 to 0) to listOf(CellOffset(0, 0), CellOffset(-1, 0), CellOffset(-1, 1), CellOffset(0, -2), CellOffset(-1, -2))
    )

    private val iKicks: Map<Pair<Int, Int>, List<CellOffset>> = mapOf(
        (0 to 1) to listOf(CellOffset(0, 0), CellOffset(-2, 0), CellOffset(1, 0), CellOffset(-2, 1), CellOffset(1, -2)),
        (3 to 2) to listOf(CellOffset(0, 0), CellOffset(-2, 0), CellOffset(1, 0), CellOffset(-2, 1), CellOffset(1, -2)),
        (1 to 0) to listOf(CellOffset(0, 0), CellOffset(2, 0), CellOffset(-1, 0), CellOffset(2, -1), CellOffset(-1, 2)),
        (2 to 3) to listOf(CellOffset(0, 0), CellOffset(2, 0), CellOffset(-1, 0), CellOffset(2, -1), CellOffset(-1, 2)),
        (1 to 2) to listOf(CellOffset(0, 0), CellOffset(-1, 0), CellOffset(2, 0), CellOffset(-1, -2), CellOffset(2, 1)),
        (0 to 3) to listOf(CellOffset(0, 0), CellOffset(-1, 0), CellOffset(2, 0), CellOffset(-1, -2), CellOffset(2, 1)),
        (2 to 1) to listOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(-2, 0), CellOffset(1, 2), CellOffset(-2, -1)),
        (3 to 0) to listOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(-2, 0), CellOffset(1, 2), CellOffset(-2, -1))
    )

    private val oKicks = listOf(CellOffset(0, 0))

    fun getKicks(type: TetrominoType, fromRot: Int, toRot: Int): List<CellOffset> {
        val from = ((fromRot % 4) + 4) % 4
        val to = ((toRot % 4) + 4) % 4
        return when (type) {
            TetrominoType.O -> oKicks
            TetrominoType.I -> iKicks[from to to] ?: oKicks
            else -> jlstzKicks[from to to] ?: oKicks
        }
    }
}
