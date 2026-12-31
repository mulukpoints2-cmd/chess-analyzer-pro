package com.chessanalyzer.pro

import com.chessanalyzer.pro.chess.ChessGameSnapshot
import com.chessanalyzer.pro.chess.GameStatus
import com.chessanalyzer.pro.chess.SanNotation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessGameTest {

    @Test
    fun undoRedoReset_andBranching() {
        var game = ChessGameSnapshot.initial()
        assertFalse(game.canUndo)

        game = game.makeMove(SanNotation.parseMove(game.currentPosition, "e4")!!)
        game = game.makeMove(SanNotation.parseMove(game.currentPosition, "e5")!!)
        game = game.makeMove(SanNotation.parseMove(game.currentPosition, "Nf3")!!)
        assertEquals(3, game.currentPly)
        assertTrue(game.canUndo)

        game = game.undo()
        assertEquals(2, game.currentPly)
        assertEquals("e5", game.moves[game.currentPly - 1].san)

        // Branch with Bc4 instead of Nf3
        game = game.makeMove(SanNotation.parseMove(game.currentPosition, "Bc4")!!)
        assertEquals(3, game.moves.size)
        assertEquals("Bc4", game.moves.last().san)

        game = game.reset()
        assertEquals(0, game.currentPly)
        assertTrue(game.moves.isEmpty())
    }

    @Test
    fun threefoldRepetition_detected() {
        var game = ChessGameSnapshot.initial()
        val sequence = listOf("Nf3", "Nf6", "Ng1", "Ng8", "Nf3", "Nf6", "Ng1", "Ng8")
        for (san in sequence) {
            game = game.makeMove(SanNotation.parseMove(game.currentPosition, san)!!)
        }
        assertEquals(GameStatus.DRAW_THREEFOLD_REPETITION, game.status)
    }

    @Test
    fun stalemate_and_insufficientMaterial_detected() {
        val stalemate = ChessGameSnapshot.fromFen("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1")!!
        assertEquals(GameStatus.STALEMATE, stalemate.status)

        val kk = ChessGameSnapshot.fromFen("4k3/8/8/8/8/8/8/4K3 w - - 0 1")!!
        assertEquals(GameStatus.DRAW_INSUFFICIENT_MATERIAL, kk.status)

        val kbk = ChessGameSnapshot.fromFen("4k3/8/8/8/8/8/3B4/4K3 w - - 0 1")!!
        assertEquals(GameStatus.DRAW_INSUFFICIENT_MATERIAL, kbk.status)
    }
}
