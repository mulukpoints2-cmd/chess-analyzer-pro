package com.chessanalyzer.pro

import com.chessanalyzer.pro.chess.ChessPosition
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Verifies 100% chess legality across standard Perft benchmark positions
 * (castling, en passant, horizontal en passant pins, promotions, checks).
 */
class ChessRulesPerftTest {

    private fun perft(position: ChessPosition, depth: Int): Long {
        if (depth == 0) return 1L
        val moves = position.generateLegalMoves()
        if (depth == 1) return moves.size.toLong()
        var nodes = 0L
        for (move in moves) {
            nodes += perft(position.makeMoveUnchecked(move), depth - 1)
        }
        return nodes
    }

    @Test
    fun perft_startingPosition() {
        val pos = ChessPosition.initial()
        assertEquals(20L, perft(pos, 1))
        assertEquals(400L, perft(pos, 2))
        assertEquals(8902L, perft(pos, 3))
        assertEquals(197281L, perft(pos, 4))
    }

    @Test
    fun perft_kiwipetePosition() {
        val pos = ChessPosition.fromFen("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1")!!
        assertEquals(48L, perft(pos, 1))
        assertEquals(2039L, perft(pos, 2))
        assertEquals(97862L, perft(pos, 3))
    }

    @Test
    fun perft_position3_enPassantPins() {
        val pos = ChessPosition.fromFen("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1")!!
        assertEquals(14L, perft(pos, 1))
        assertEquals(191L, perft(pos, 2))
        assertEquals(2812L, perft(pos, 3))
        assertEquals(43238L, perft(pos, 4))
    }

    @Test
    fun perft_position4_promotionsAndCastling() {
        val pos = ChessPosition.fromFen("r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1 w kq - 0 1")!!
        assertEquals(6L, perft(pos, 1))
        assertEquals(264L, perft(pos, 2))
        assertEquals(9467L, perft(pos, 3))
    }

    @Test
    fun perft_position5_edwards() {
        val pos = ChessPosition.fromFen("rnbq1k1r/pp1Pbppp/2p5/8/2B5/8/PPP1NnPP/RNBQK2R w KQ - 1 8")!!
        assertEquals(44L, perft(pos, 1))
        assertEquals(1486L, perft(pos, 2))
        assertEquals(62379L, perft(pos, 3))
    }
}
