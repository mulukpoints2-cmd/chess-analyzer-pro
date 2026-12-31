package com.chessanalyzer.pro

import com.chessanalyzer.pro.chess.ChessPosition
import com.chessanalyzer.pro.chess.GameStatus
import com.chessanalyzer.pro.chess.PieceType
import com.chessanalyzer.pro.chess.SanNotation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SanAndFenTest {

    @Test
    fun fenRoundTrip_startingAndComplex() {
        val fens = listOf(
            ChessPosition.STARTING_FEN,
            "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1",
            "8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1",
            "rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq e6 0 2"
        )
        for (fen in fens) {
            val pos = ChessPosition.fromFen(fen)
            assertNotNull("Expected valid FEN: $fen", pos)
            assertEquals(fen, pos!!.toFen())
        }
    }

    @Test
    fun scholarsMate_sanAndCheckmateDetection() {
        var pos = ChessPosition.initial()
        val line = listOf("e4", "e5", "Qh5", "Nc6", "Bc4", "Nf6", "Qxf7#")
        val generated = mutableListOf<String>()
        for (token in line) {
            val move = SanNotation.parseMove(pos, token)
            assertNotNull("Expected legal move for $token", move)
            generated.add(SanNotation.toSan(pos, move!!))
            pos = pos.applyMove(move)
        }
        assertEquals(line, generated)
        assertEquals(GameStatus.CHECKMATE_WHITE_WINS, pos.evaluateStatus())
    }

    @Test
    fun disambiguation_fileAndRank() {
        // Two white knights on b1 and f3 can both reach d2
        val pos = ChessPosition.fromFen("4k3/8/8/8/8/5N2/8/1N2K3 w - - 0 1")!!
        val moveFromB1 = pos.parseUci("b1d2")!!
        val moveFromF3 = pos.parseUci("f3d2")!!
        assertEquals("Nbd2", SanNotation.toSan(pos, moveFromB1))
        assertEquals("Nfd2", SanNotation.toSan(pos, moveFromF3))
        assertEquals("b1d2", SanNotation.parseMove(pos, "Nbd2")!!.toUci())
        assertEquals("f3d2", SanNotation.parseMove(pos, "Nfd2")!!.toUci())

        // Two white rooks on a1 and a8 can both reach a4 (need rank disambiguation)
        val rookPos = ChessPosition.fromFen("R7/4k3/8/8/8/8/8/R3K3 w - - 0 1")!!
        val rookLow = rookPos.parseUci("a1a4")!!
        val rookHigh = rookPos.parseUci("a8a4")!!
        assertEquals("R1a4", SanNotation.toSan(rookPos, rookLow))
        assertEquals("R8a4", SanNotation.toSan(rookPos, rookHigh))
    }

    @Test
    fun promotionAndCastling_parseBothSanAndUci() {
        val promoPos = ChessPosition.fromFen("4k3/P7/8/8/8/8/8/4K3 w - - 0 1")!!
        val promoSan = SanNotation.parseMove(promoPos, "a8=Q+")
        val promoUci = SanNotation.parseMove(promoPos, "a7a8q")
        assertNotNull(promoSan)
        assertEquals(PieceType.QUEEN, promoSan!!.promotion)
        assertEquals(promoSan.toUci(), promoUci!!.toUci())
        assertEquals("a8=Q+", SanNotation.toSan(promoPos, promoSan))

        val castlePos = ChessPosition.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")!!
        val oO = SanNotation.parseMove(castlePos, "O-O")
        val zeroZero = SanNotation.parseMove(castlePos, "0-0")
        assertNotNull(oO)
        assertTrue(oO!!.isCastleKingSide)
        assertEquals(oO.toUci(), zeroZero!!.toUci())
        assertEquals("O-O", SanNotation.toSan(castlePos, oO))
    }

    @Test
    fun invalidMovesAndIllegalMoves_rejected() {
        val pos = ChessPosition.initial()
        assertNull(SanNotation.parseMove(pos, "e5")) // White cannot move pawn directly to e5 from e2
        assertNull(SanNotation.parseMove(pos, "Ke2")) // King blocked
        assertNull(SanNotation.parseMove(pos, "O-O")) // Pieces blocking castling
        assertNull(SanNotation.parseMove(pos, "xyz"))
    }

    @Test
    fun tokenizeMoveSequence_stripsNumbersAndResults() {
        val tokens = SanNotation.tokenizeMoveSequence("1. e4 e5 {King's Pawn} 2. Nf3 Nc6 3. Bb5 a6 1-0")
        assertEquals(listOf("e4", "e5", "Nf3", "Nc6", "Bb5", "a6"), tokens)
    }

    @Test
    fun uciLineToSan_convertsPrincipalVariation() {
        val pos = ChessPosition.initial()
        val pv = SanNotation.uciLineToSan(pos, listOf("e2e4", "e7e5", "g1f3", "b8c6", "f1b5"))
        assertEquals(listOf("e4", "e5", "Nf3", "Nc6", "Bb5"), pv)
    }
}
