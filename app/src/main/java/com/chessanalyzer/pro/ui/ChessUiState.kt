package com.chessanalyzer.pro.ui

import com.chessanalyzer.pro.chess.ChessGameSnapshot
import com.chessanalyzer.pro.chess.PieceColor
import com.chessanalyzer.pro.chess.Square
import com.chessanalyzer.pro.engine.EngineAnalysis
import com.chessanalyzer.pro.engine.EngineStatus
import com.chessanalyzer.pro.util.AppLanguage

sealed interface MoveFeedback {
    data class Success(val label: String) : MoveFeedback
    data class SuccessBatch(val count: Int) : MoveFeedback
    data class Error(val badMove: String) : MoveFeedback
}

data class PendingPromotion(
    val from: Square,
    val to: Square,
    val color: PieceColor
)

data class ChessUiState(
    val game: ChessGameSnapshot = ChessGameSnapshot.initial(),
    val playerColor: PieceColor = PieceColor.WHITE,
    val isFlipped: Boolean = false,
    val selectedSquare: Square? = null,
    val legalDestinations: Set<Square> = emptySet(),
    val pendingPromotion: PendingPromotion? = null,
    val engineStatus: EngineStatus = EngineStatus.Idle,
    val analysis: EngineAnalysis = EngineAnalysis(),
    val isAnalysisActive: Boolean = false,
    val moveInputText: String = "",
    val moveFeedback: MoveFeedback? = null,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val targetDepth: Int = 16,
    val infiniteAnalysis: Boolean = false,
    val threads: Int = 2,
    val showBestArrow: Boolean = true,
    val autoAnalyze: Boolean = true,
    val showSettingsDialog: Boolean = false,
    val showFenDialog: Boolean = false
) {
    val bestMoveArrow: Pair<Square, Square>?
        get() {
            val uci = analysis.bestMoveUci ?: return null
            if (uci.length < 4) return null
            // Ensure the arrow belongs to the currently displayed position
            if (analysis.fen != game.currentPosition.toFen()) return null
            val from = Square.fromAlgebraic(uci.substring(0, 2)) ?: return null
            val to = Square.fromAlgebraic(uci.substring(2, 4)) ?: return null
            return from to to
        }
}
