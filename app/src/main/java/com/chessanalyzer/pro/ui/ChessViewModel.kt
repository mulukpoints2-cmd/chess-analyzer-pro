package com.chessanalyzer.pro.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.chessanalyzer.pro.chess.ChessGameSnapshot
import com.chessanalyzer.pro.chess.ChessMove
import com.chessanalyzer.pro.chess.PieceColor
import com.chessanalyzer.pro.chess.PieceType
import com.chessanalyzer.pro.chess.SanNotation
import com.chessanalyzer.pro.chess.Square
import com.chessanalyzer.pro.engine.EngineStatus
import com.chessanalyzer.pro.engine.StockfishEngine
import com.chessanalyzer.pro.util.AppLanguage
import com.chessanalyzer.pro.util.AppPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ChessViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AppPreferences(application)
    private val engine = StockfishEngine(application)

    private val _uiState = MutableStateFlow(
        ChessUiState(
            language = prefs.language,
            targetDepth = prefs.targetDepth,
            infiniteAnalysis = prefs.infiniteAnalysis,
            threads = prefs.threads,
            showBestArrow = prefs.showBestArrow,
            autoAnalyze = prefs.autoAnalyze,
            isAnalysisActive = prefs.autoAnalyze
        )
    )
    val uiState: StateFlow<ChessUiState> = _uiState.asStateFlow()

    init {
        engine.updateThreads(prefs.threads)

        viewModelScope.launch {
            engine.status.collect { status ->
                _uiState.update { state ->
                    state.copy(engineStatus = status)
                }
            }
        }

        viewModelScope.launch {
            engine.analysis.collect { analysis ->
                _uiState.update { state ->
                    state.copy(analysis = analysis)
                }
            }
        }

        if (prefs.autoAnalyze) {
            startAnalysis()
        }
    }

    fun selectPlayerColor(color: PieceColor) {
        _uiState.update { state ->
            state.copy(
                playerColor = color,
                isFlipped = color == PieceColor.BLACK
            )
        }
    }

    fun flipBoard() {
        _uiState.update { it.copy(isFlipped = !it.isFlipped) }
    }

    fun onSquareTap(square: Square) {
        val state = _uiState.value
        val pos = state.game.currentPosition
        if (state.statusIsGameOver()) return

        val currentSelected = state.selectedSquare
        if (currentSelected != null) {
            if (currentSelected == square) {
                clearSelection()
                return
            }

            if (square in state.legalDestinations) {
                attemptBoardMove(currentSelected, square)
                return
            }
        }

        val tappedPiece = pos.pieceAt(square)
        if (tappedPiece != null && tappedPiece.color == pos.sideToMove) {
            val moves = pos.legalMovesFrom(square)
            _uiState.update {
                it.copy(
                    selectedSquare = square,
                    legalDestinations = moves.map { m -> m.to }.toSet(),
                    moveFeedback = null
                )
            }
        } else {
            clearSelection()
        }
    }

    fun onDragMove(from: Square, to: Square) {
        val state = _uiState.value
        if (state.statusIsGameOver()) return
        attemptBoardMove(from, to)
    }

    private fun attemptBoardMove(from: Square, to: Square) {
        val pos = _uiState.value.game.currentPosition
        val matching = pos.legalMovesFrom(from).filter { it.to == to }
        if (matching.isEmpty()) {
            clearSelection()
            return
        }

        if (matching.any { it.promotion != null }) {
            _uiState.update {
                it.copy(
                    pendingPromotion = PendingPromotion(from, to, pos.sideToMove),
                    selectedSquare = null,
                    legalDestinations = emptySet()
                )
            }
            return
        }

        commitMove(matching.first())
    }

    fun onPromotionSelected(pieceType: PieceType) {
        val pending = _uiState.value.pendingPromotion ?: return
        val pos = _uiState.value.game.currentPosition
        val move = pos.legalMovesFrom(pending.from)
            .firstOrNull { it.to == pending.to && it.promotion == pieceType }
        _uiState.update { it.copy(pendingPromotion = null) }
        if (move != null) {
            commitMove(move)
        }
    }

    fun dismissPromotion() {
        _uiState.update { it.copy(pendingPromotion = null) }
    }

    private fun commitMove(move: ChessMove, showFeedback: Boolean = false) {
        val state = _uiState.value
        val san = SanNotation.toSan(state.game.currentPosition, move)
        val nextGame = state.game.makeMove(move)
        _uiState.update {
            it.copy(
                game = nextGame,
                selectedSquare = null,
                legalDestinations = emptySet(),
                pendingPromotion = null,
                moveFeedback = if (showFeedback) MoveFeedback.Success(san) else null
            )
        }
        onPositionChanged(nextGame)
    }

    fun onMoveInputChange(value: String) {
        _uiState.update { it.copy(moveInputText = value, moveFeedback = null) }
    }

    fun submitManualMove() {
        val raw = _uiState.value.moveInputText.trim()
        if (raw.isEmpty()) return

        val tokens = SanNotation.tokenizeMoveSequence(raw)
        if (tokens.isEmpty()) {
            _uiState.update { it.copy(moveFeedback = MoveFeedback.Error(raw)) }
            return
        }

        var workingGame = _uiState.value.game
        var lastSan = ""
        var appliedCount = 0

        for (token in tokens) {
            val move = SanNotation.parseMove(workingGame.currentPosition, token)
            if (move == null) {
                if (appliedCount > 0) {
                    _uiState.update {
                        it.copy(
                            game = workingGame,
                            selectedSquare = null,
                            legalDestinations = emptySet(),
                            moveFeedback = MoveFeedback.Error(token)
                        )
                    }
                    onPositionChanged(workingGame)
                } else {
                    _uiState.update {
                        it.copy(moveFeedback = MoveFeedback.Error(token))
                    }
                }
                return
            }
            lastSan = SanNotation.toSan(workingGame.currentPosition, move)
            workingGame = workingGame.makeMove(move)
            appliedCount++
        }

        val feedback = if (appliedCount == 1) {
            MoveFeedback.Success(lastSan)
        } else {
            MoveFeedback.SuccessBatch(appliedCount)
        }

        _uiState.update {
            it.copy(
                game = workingGame,
                selectedSquare = null,
                legalDestinations = emptySet(),
                moveInputText = "",
                moveFeedback = feedback
            )
        }
        onPositionChanged(workingGame)
    }

    fun undo() {
        val state = _uiState.value
        if (!state.game.canUndo) return
        val nextGame = state.game.undo()
        _uiState.update {
            it.copy(
                game = nextGame,
                selectedSquare = null,
                legalDestinations = emptySet(),
                pendingPromotion = null,
                moveFeedback = null
            )
        }
        onPositionChanged(nextGame)
    }

    fun reset() {
        val fresh = ChessGameSnapshot.initial()
        _uiState.update {
            it.copy(
                game = fresh,
                selectedSquare = null,
                legalDestinations = emptySet(),
                pendingPromotion = null,
                moveInputText = "",
                moveFeedback = null
            )
        }
        onPositionChanged(fresh)
    }

    fun jumpToPly(ply: Int) {
        val nextGame = _uiState.value.game.jumpToPly(ply)
        if (nextGame == _uiState.value.game) return
        _uiState.update {
            it.copy(
                game = nextGame,
                selectedSquare = null,
                legalDestinations = emptySet(),
                pendingPromotion = null,
                moveFeedback = null
            )
        }
        onPositionChanged(nextGame)
    }

    fun toggleAnalyze() {
        if (_uiState.value.isAnalysisActive) {
            stopAnalysis()
        } else {
            startAnalysis()
        }
    }

    fun startAnalysis() {
        val state = _uiState.value
        _uiState.update { it.copy(isAnalysisActive = true) }
        if (state.game.status.isGameOver) {
            engine.stopAnalysis()
            return
        }
        engine.analyzePosition(
            position = state.game.currentPosition,
            targetDepth = state.targetDepth,
            infinite = state.infiniteAnalysis
        )
    }

    fun stopAnalysis() {
        _uiState.update { it.copy(isAnalysisActive = false) }
        engine.stopAnalysis()
    }

    fun onAppBackgrounded() {
        if (_uiState.value.engineStatus == EngineStatus.Analyzing) {
            engine.stopAnalysis()
        }
    }

    fun onAppForegrounded() {
        if (_uiState.value.isAnalysisActive && !_uiState.value.game.status.isGameOver) {
            startAnalysis()
        }
    }

    fun loadFen(fen: String): Boolean {
        val loaded = ChessGameSnapshot.fromFen(fen) ?: return false
        _uiState.update {
            it.copy(
                game = loaded,
                selectedSquare = null,
                legalDestinations = emptySet(),
                pendingPromotion = null,
                moveFeedback = null
            )
        }
        onPositionChanged(loaded)
        return true
    }

    fun toggleLanguage() {
        val next = if (_uiState.value.language == AppLanguage.ENGLISH) {
            AppLanguage.ARABIC
        } else {
            AppLanguage.ENGLISH
        }
        setLanguage(next)
    }

    fun setLanguage(language: AppLanguage) {
        prefs.language = language
        _uiState.update { it.copy(language = language) }
    }

    fun setTargetDepth(depth: Int) {
        val clamped = depth.coerceIn(8, 24)
        prefs.targetDepth = clamped
        _uiState.update { it.copy(targetDepth = clamped) }
        if (_uiState.value.isAnalysisActive) {
            startAnalysis()
        }
    }

    fun setInfiniteAnalysis(infinite: Boolean) {
        prefs.infiniteAnalysis = infinite
        _uiState.update { it.copy(infiniteAnalysis = infinite) }
        if (_uiState.value.isAnalysisActive) {
            startAnalysis()
        }
    }

    fun setThreads(threads: Int) {
        val clamped = threads.coerceIn(1, 4)
        prefs.threads = clamped
        _uiState.update { it.copy(threads = clamped) }
        engine.updateThreads(clamped)
    }

    fun setShowBestArrow(show: Boolean) {
        prefs.showBestArrow = show
        _uiState.update { it.copy(showBestArrow = show) }
    }

    fun setAutoAnalyze(auto: Boolean) {
        prefs.autoAnalyze = auto
        _uiState.update { it.copy(autoAnalyze = auto) }
    }

    fun showSettings(show: Boolean) {
        _uiState.update { it.copy(showSettingsDialog = show) }
    }

    fun showFenDialog(show: Boolean) {
        _uiState.update { it.copy(showFenDialog = show) }
    }

    private fun clearSelection() {
        _uiState.update { it.copy(selectedSquare = null, legalDestinations = emptySet()) }
    }

    private fun onPositionChanged(nextGame: ChessGameSnapshot) {
        if (nextGame.status.isGameOver) {
            engine.stopAnalysis()
            return
        }
        val state = _uiState.value
        if (state.isAnalysisActive || state.autoAnalyze) {
            _uiState.update { it.copy(isAnalysisActive = true) }
            engine.analyzePosition(
                position = nextGame.currentPosition,
                targetDepth = state.targetDepth,
                infinite = state.infiniteAnalysis
            )
        }
    }

    private fun ChessUiState.statusIsGameOver(): Boolean = game.status.isGameOver

    override fun onCleared() {
        super.onCleared()
        engine.shutdown()
    }
}
