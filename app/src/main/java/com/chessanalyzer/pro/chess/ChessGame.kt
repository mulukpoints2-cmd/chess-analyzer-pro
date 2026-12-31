package com.chessanalyzer.pro.chess

/**
 * Tracks a chess game's position history, move list, undo stack, repetition counts,
 * and supports jumping to any ply for review or branching.
 */
data class ChessGameSnapshot(
    val initialFen: String,
    val positions: List<ChessPosition>,
    val moves: List<MoveRecord>,
    val currentPly: Int
) {
    val currentPosition: ChessPosition get() = positions[currentPly]

    val lastMove: ChessMove?
        get() = if (currentPly > 0) moves[currentPly - 1].move else null

    val canUndo: Boolean get() = currentPly > 0

    val canRedo: Boolean get() = currentPly < moves.size

    val repetitionCount: Int
        get() {
            val targetKey = currentPosition.positionKey()
            var count = 0
            for (i in 0..currentPly) {
                if (positions[i].positionKey() == targetKey) count++
            }
            return count
        }

    val status: GameStatus
        get() = currentPosition.evaluateStatus(repetitionCount)

    fun makeMove(move: ChessMove): ChessGameSnapshot {
        val pos = currentPosition
        val san = SanNotation.toSan(pos, move)
        val uci = move.toUci()
        val nextPos = pos.applyMove(move)
        val record = MoveRecord(
            move = move,
            san = san,
            uci = uci,
            fenAfter = nextPos.toFen(),
            movedBy = pos.sideToMove,
            fullMoveNumber = pos.fullMoveNumber
        )

        // Branch cleanly from currentPly if user had jumped back earlier
        val truncatedPositions = positions.subList(0, currentPly + 1) + nextPos
        val truncatedMoves = moves.subList(0, currentPly) + record

        return ChessGameSnapshot(
            initialFen = initialFen,
            positions = truncatedPositions,
            moves = truncatedMoves,
            currentPly = currentPly + 1
        )
    }

    fun undo(): ChessGameSnapshot {
        if (!canUndo) return this
        return copy(currentPly = currentPly - 1)
    }

    fun redo(): ChessGameSnapshot {
        if (!canRedo) return this
        return copy(currentPly = currentPly + 1)
    }

    fun jumpToPly(ply: Int): ChessGameSnapshot {
        val clamped = ply.coerceIn(0, moves.size)
        if (clamped == currentPly) return this
        return copy(currentPly = clamped)
    }

    fun reset(): ChessGameSnapshot = initial()

    companion object {
        fun initial(): ChessGameSnapshot {
            val start = ChessPosition.initial()
            return ChessGameSnapshot(
                initialFen = ChessPosition.STARTING_FEN,
                positions = listOf(start),
                moves = emptyList(),
                currentPly = 0
            )
        }

        fun fromFen(fen: String): ChessGameSnapshot? {
            val pos = ChessPosition.fromFen(fen) ?: return null
            val normalizedFen = pos.toFen()
            return ChessGameSnapshot(
                initialFen = normalizedFen,
                positions = listOf(pos),
                moves = emptyList(),
                currentPly = 0
            )
        }
    }
}
