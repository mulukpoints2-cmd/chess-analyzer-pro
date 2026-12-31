package com.chessanalyzer.pro.engine

import com.chessanalyzer.pro.chess.PieceColor

sealed interface UciEvent {
    data class EngineIdName(val name: String) : UciEvent
    data object UciOk : UciEvent
    data object ReadyOk : UciEvent
    data class Info(
        val depth: Int,
        val selDepth: Int,
        val score: EngineScore?,
        val nodes: Long,
        val nps: Long,
        val multiPv: Int,
        val pvMoves: List<String>
    ) : UciEvent

    data class BestMove(
        val bestMoveUci: String?,
        val ponderUci: String?
    ) : UciEvent
}

/**
 * Pure Kotlin parser for Stockfish UCI output lines.
 * Normalizes side-to-move-relative `score cp` / `score mate` into White's absolute perspective.
 */
object UciParser {

    fun parseLine(line: String, sideToMove: PieceColor): UciEvent? {
        val trimmed = line.trim()
        if (trimmed.isEmpty()) return null

        return when {
            trimmed == "uciok" -> UciEvent.UciOk
            trimmed == "readyok" -> UciEvent.ReadyOk
            trimmed.startsWith("id name ") -> {
                UciEvent.EngineIdName(trimmed.removePrefix("id name ").trim())
            }
            trimmed.startsWith("bestmove ") -> parseBestMove(trimmed)
            trimmed.startsWith("info ") -> parseInfo(trimmed, sideToMove)
            else -> null
        }
    }

    private fun parseBestMove(line: String): UciEvent.BestMove {
        val tokens = line.split(Regex("\\s+"))
        val best = tokens.getOrNull(1)?.takeIf { it != "(none)" && it != "0000" }
        val ponderIdx = tokens.indexOf("ponder")
        val ponder = if (ponderIdx != -1) {
            tokens.getOrNull(ponderIdx + 1)?.takeIf { it != "(none)" && it != "0000" }
        } else {
            null
        }
        return UciEvent.BestMove(best, ponder)
    }

    private fun parseInfo(line: String, sideToMove: PieceColor): UciEvent.Info? {
        // Ignore pure string/currmove/bound noise without depth
        val tokens = line.split(Regex("\\s+"))
        if (tokens.contains("string")) return null

        var depth = -1
        var selDepth = 0
        var nodes = 0L
        var nps = 0L
        var multiPv = 1
        var score: EngineScore? = null
        var pvMoves: List<String> = emptyList()

        val sign = if (sideToMove == PieceColor.WHITE) 1 else -1

        var i = 1
        while (i < tokens.size) {
            when (tokens[i]) {
                "depth" -> {
                    depth = tokens.getOrNull(i + 1)?.toIntOrNull() ?: -1
                    i += 2
                }
                "seldepth" -> {
                    selDepth = tokens.getOrNull(i + 1)?.toIntOrNull() ?: 0
                    i += 2
                }
                "multipv" -> {
                    multiPv = tokens.getOrNull(i + 1)?.toIntOrNull() ?: 1
                    i += 2
                }
                "nodes" -> {
                    nodes = tokens.getOrNull(i + 1)?.toLongOrNull() ?: 0L
                    i += 2
                }
                "nps" -> {
                    nps = tokens.getOrNull(i + 1)?.toLongOrNull() ?: 0L
                    i += 2
                }
                "score" -> {
                    val kind = tokens.getOrNull(i + 1)
                    val value = tokens.getOrNull(i + 2)?.toIntOrNull()
                    if (kind == "cp" && value != null) {
                        score = EngineScore.Centipawns(value * sign)
                        i += 3
                    } else if (kind == "mate" && value != null) {
                        score = EngineScore.Mate(value * sign)
                        i += 3
                    } else {
                        i += 2
                    }
                    // Skip optional bound tokens ("lowerbound" / "upperbound")
                    if (tokens.getOrNull(i) == "lowerbound" || tokens.getOrNull(i) == "upperbound") {
                        i += 1
                    }
                }
                "pv" -> {
                    pvMoves = tokens.subList(i + 1, tokens.size)
                        .takeWhile { isUciMoveToken(it) }
                    break
                }
                else -> i += 1
            }
        }

        if (depth <= 0 || (score == null && pvMoves.isEmpty())) return null

        return UciEvent.Info(
            depth = depth,
            selDepth = selDepth,
            score = score,
            nodes = nodes,
            nps = nps,
            multiPv = multiPv,
            pvMoves = pvMoves
        )
    }

    private fun isUciMoveToken(token: String): Boolean {
        if (token.length !in 4..5) return false
        return token[0] in 'a'..'h' &&
            token[1] in '1'..'8' &&
            token[2] in 'a'..'h' &&
            token[3] in '1'..'8' &&
            (token.length == 4 || token[4] in "qrbn")
    }
}
