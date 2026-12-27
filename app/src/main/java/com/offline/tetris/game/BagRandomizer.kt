package com.offline.tetris.game

import kotlin.random.Random

class BagRandomizer(private val random: Random = Random.Default) {
    private val queue = ArrayDeque<TetrominoType>()

    fun next(): TetrominoType {
        ensureRefilled()
        val piece = queue.removeFirst()
        ensureRefilled()
        return piece
    }

    fun peek(count: Int): List<TetrominoType> {
        while (queue.size < count) {
            refillBag()
        }
        return queue.take(count)
    }

    fun exportQueue(): List<TetrominoType> = queue.toList()

    fun restoreQueue(items: List<TetrominoType>) {
        queue.clear()
        queue.addAll(items)
        ensureRefilled()
    }

    fun reset() {
        queue.clear()
        ensureRefilled()
    }

    private fun ensureRefilled() {
        if (queue.size < 7) {
            refillBag()
        }
    }

    private fun refillBag() {
        val bag = TetrominoType.entries.toMutableList()
        bag.shuffle(random)
        queue.addAll(bag)
    }
}
