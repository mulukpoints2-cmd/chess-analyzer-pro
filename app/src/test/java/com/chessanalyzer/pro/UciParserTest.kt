package com.chessanalyzer.pro

import com.chessanalyzer.pro.chess.PieceColor
import com.chessanalyzer.pro.engine.EngineScore
import com.chessanalyzer.pro.engine.UciEvent
import com.chessanalyzer.pro.engine.UciParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UciParserTest {

    @Test
    fun parseInfo_whiteToMove_keepsCentipawnSign() {
        val line = "info depth 18 seldepth 26 multipv 1 score cp 142 nodes 2354120 nps 1450000 time 1623 pv e2e4 e7e5 g1f3"
        val event = UciParser.parseLine(line, PieceColor.WHITE) as UciEvent.Info
        assertEquals(18, event.depth)
        assertEquals(26, event.selDepth)
        assertEquals(EngineScore.Centipawns(142), event.score)
        assertEquals("+1.42", event.score!!.formatWhitePerspective())
        assertEquals(listOf("e2e4", "e7e5", "g1f3"), event.pvMoves)
    }

    @Test
    fun parseInfo_blackToMove_flipsScoreToWhitePerspective() {
        val line = "info depth 20 seldepth 30 multipv 1 score cp 215 nodes 1000000 nps 900000 pv e7e5 g1f3"
        val event = UciParser.parseLine(line, PieceColor.BLACK) as UciEvent.Info
        // Black is +2.15 ahead -> White perspective is -2.15
        assertEquals(EngineScore.Centipawns(-215), event.score)
        assertEquals("-2.15", event.score!!.formatWhitePerspective())
    }

    @Test
    fun parseInfo_mateScore_normalizedToWhitePerspective() {
        val lineBlackMating = "info depth 15 seldepth 18 multipv 1 score mate 3 pv d8h4 g2g3 h4g3"
        val eventBlack = UciParser.parseLine(lineBlackMating, PieceColor.BLACK) as UciEvent.Info
        assertEquals(EngineScore.Mate(-3), eventBlack.score)
        assertEquals("-M3", eventBlack.score!!.formatWhitePerspective())
        assertEquals(0.0f, eventBlack.score!!.toWhiteBarFraction(), 0.001f)

        val lineWhiteMating = "info depth 12 multipv 1 score mate 2 pv h5f7"
        val eventWhite = UciParser.parseLine(lineWhiteMating, PieceColor.WHITE) as UciEvent.Info
        assertEquals(EngineScore.Mate(2), eventWhite.score)
        assertEquals("+M2", eventWhite.score!!.formatWhitePerspective())
        assertEquals(1.0f, eventWhite.score!!.toWhiteBarFraction(), 0.001f)
    }

    @Test
    fun parseBestMove_handlesNormalAndNone() {
        val normal = UciParser.parseLine("bestmove e2e4 ponder e7e5", PieceColor.WHITE) as UciEvent.BestMove
        assertEquals("e2e4", normal.bestMoveUci)
        assertEquals("e7e5", normal.ponderUci)

        val none = UciParser.parseLine("bestmove (none)", PieceColor.WHITE) as UciEvent.BestMove
        assertNull(none.bestMoveUci)
    }

    @Test
    fun parseHandshakeLines() {
        assertTrue(UciParser.parseLine("uciok", PieceColor.WHITE) is UciEvent.UciOk)
        assertTrue(UciParser.parseLine("readyok", PieceColor.WHITE) is UciEvent.ReadyOk)
        val id = UciParser.parseLine("id name Stockfish 19", PieceColor.WHITE) as UciEvent.EngineIdName
        assertEquals("Stockfish 19", id.name)
    }

    @Test
    fun parseInfo_ignoresStringMessages() {
        val line = "info string NNUE evaluation using nn-12345.nnue enabled"
        assertNull(UciParser.parseLine(line, PieceColor.WHITE))
    }
}
