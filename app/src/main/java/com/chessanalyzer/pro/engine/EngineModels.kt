package com.chessanalyzer.pro.engine

sealed interface EngineStatus {
    data object Idle : EngineStatus
    data object Starting : EngineStatus
    data object Ready : EngineStatus
    data object Analyzing : EngineStatus
    data object Unavailable : EngineStatus
    data class Error(val detail: String) : EngineStatus
}

sealed interface EngineScore {
    /** Centipawns from White's absolute perspective (+ favors White, - favors Black). */
    data class Centipawns(val whiteCp: Int) : EngineScore

    /** Forced mate in N full moves from White's absolute perspective (+ White mates, - Black mates). */
    data class Mate(val whiteMoves: Int) : EngineScore

    fun formatWhitePerspective(): String = when (this) {
        is Centipawns -> {
            val pawns = whiteCp / 100.0
            when {
                whiteCp == 0 -> "0.00"
                whiteCp > 0 -> String.format(java.util.Locale.US, "+%.2f", pawns)
                else -> String.format(java.util.Locale.US, "%.2f", pawns)
            }
        }
        is Mate -> {
            when {
                whiteMoves > 0 -> "+M$whiteMoves"
                whiteMoves < 0 -> "-M${-whiteMoves}"
                else -> "M0"
            }
        }
    }

    /** Normalized [0f, 1f] fraction representing White's winning chances for the eval bar. */
    fun toWhiteBarFraction(): Float = when (this) {
        is Centipawns -> {
            // Smooth sigmoid mapping centipawns to bar height: ~0.73 at +200cp, ~0.88 at +500cp
            val sigmoid = 1.0 / (1.0 + kotlin.math.exp(-whiteCp / 260.0))
            sigmoid.toFloat().coerceIn(0.04f, 0.96f)
        }
        is Mate -> when {
            whiteMoves > 0 -> 1.0f
            whiteMoves < 0 -> 0.0f
            else -> 0.5f
        }
    }
}

data class EngineAnalysis(
    val fen: String = "",
    val depth: Int = 0,
    val selectiveDepth: Int = 0,
    val score: EngineScore? = null,
    val bestMoveUci: String? = null,
    val bestMoveSan: String? = null,
    val pvUci: List<String> = emptyList(),
    val pvSan: List<String> = emptyList(),
    val nodes: Long = 0L,
    val nps: Long = 0L,
    val engineName: String = "Stockfish 19",
    val isComplete: Boolean = false
)
