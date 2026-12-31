package com.chessanalyzer.pro.chess

/**
 * Complete, immutable representation of a chess position with full legal move generation,
 * castling, en passant (including horizontal pin legality), promotions, FEN parsing/export,
 * check/checkmate/stalemate detection, and insufficient material checks.
 */
class ChessPosition private constructor(
    private val board: Array<Piece?>,
    val sideToMove: PieceColor,
    val castling: CastlingRights,
    val enPassantSquare: Square?,
    val halfMoveClock: Int,
    val fullMoveNumber: Int
) {
    fun pieceAt(square: Square): Piece? = board[square.index]

    fun pieceAt(file: Int, rank: Int): Piece? =
        if (Square.isValid(file, rank)) board[(rank shl 3) or file] else null

    fun findKing(color: PieceColor): Square? {
        for (i in 0 until 64) {
            val p = board[i]
            if (p != null && p.color == color && p.type == PieceType.KING) {
                return Square(i)
            }
        }
        return null
    }

    fun isInCheck(color: PieceColor = sideToMove): Boolean {
        val kingSq = findKing(color) ?: return false
        return isSquareAttacked(kingSq, color.opposite())
    }

    fun isSquareAttacked(target: Square, byColor: PieceColor): Boolean {
        val tf = target.file
        val tr = target.rank

        // Pawn attacks
        val pawnSourceRank = if (byColor == PieceColor.WHITE) tr - 1 else tr + 1
        if (pawnSourceRank in 0..7) {
            for (df in intArrayOf(-1, 1)) {
                val pf = tf + df
                if (pf in 0..7) {
                    val p = pieceAt(pf, pawnSourceRank)
                    if (p != null && p.color == byColor && p.type == PieceType.PAWN) return true
                }
            }
        }

        // Knight attacks
        for (d in KNIGHT_DELTAS) {
            val nf = tf + d[0]
            val nr = tr + d[1]
            if (Square.isValid(nf, nr)) {
                val p = pieceAt(nf, nr)
                if (p != null && p.color == byColor && p.type == PieceType.KNIGHT) return true
            }
        }

        // King attacks
        for (df in -1..1) {
            for (dr in -1..1) {
                if (df == 0 && dr == 0) continue
                val kf = tf + df
                val kr = tr + dr
                if (Square.isValid(kf, kr)) {
                    val p = pieceAt(kf, kr)
                    if (p != null && p.color == byColor && p.type == PieceType.KING) return true
                }
            }
        }

        // Diagonal sliders (Bishop / Queen)
        for (d in BISHOP_DIRS) {
            var f = tf + d[0]
            var r = tr + d[1]
            while (Square.isValid(f, r)) {
                val p = pieceAt(f, r)
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                f += d[0]
                r += d[1]
            }
        }

        // Orthogonal sliders (Rook / Queen)
        for (d in ROOK_DIRS) {
            var f = tf + d[0]
            var r = tr + d[1]
            while (Square.isValid(f, r)) {
                val p = pieceAt(f, r)
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                f += d[0]
                r += d[1]
            }
        }

        return false
    }

    fun generateLegalMoves(): List<ChessMove> {
        val result = ArrayList<ChessMove>(40)
        for (idx in 0 until 64) {
            val piece = board[idx] ?: continue
            if (piece.color != sideToMove) continue
            val from = Square(idx)
            when (piece.type) {
                PieceType.PAWN -> generatePawnMoves(from, piece.color, result)
                PieceType.KNIGHT -> generateJumpMoves(from, piece.color, KNIGHT_DELTAS, result)
                PieceType.BISHOP -> generateSliderMoves(from, piece.color, BISHOP_DIRS, result)
                PieceType.ROOK -> generateSliderMoves(from, piece.color, ROOK_DIRS, result)
                PieceType.QUEEN -> {
                    generateSliderMoves(from, piece.color, BISHOP_DIRS, result)
                    generateSliderMoves(from, piece.color, ROOK_DIRS, result)
                }
                PieceType.KING -> generateKingMoves(from, piece.color, result)
            }
        }
        return result
    }

    fun legalMovesFrom(from: Square): List<ChessMove> {
        val piece = pieceAt(from) ?: return emptyList()
        if (piece.color != sideToMove) return emptyList()
        return generateLegalMoves().filter { it.from == from }
    }

    private fun generatePawnMoves(from: Square, color: PieceColor, out: MutableList<ChessMove>) {
        val f = from.file
        val r = from.rank
        val dir = if (color == PieceColor.WHITE) 1 else -1
        val startRank = if (color == PieceColor.WHITE) 1 else 6
        val promoRank = if (color == PieceColor.WHITE) 7 else 0

        val nextR = r + dir
        if (nextR !in 0..7) return

        // Single push
        if (pieceAt(f, nextR) == null) {
            addPawnMoveIfLegal(from, Square.of(f, nextR), nextR == promoRank, false, false, out)
            // Double push
            if (r == startRank) {
                val doubleR = r + dir * 2
                if (pieceAt(f, doubleR) == null) {
                    addPawnMoveIfLegal(from, Square.of(f, doubleR), false, false, false, out)
                }
            }
        }

        // Captures (including en passant)
        for (df in intArrayOf(-1, 1)) {
            val cf = f + df
            if (cf !in 0..7) continue
            val targetSq = Square.of(cf, nextR)
            val targetPiece = pieceAt(targetSq)
            if (targetPiece != null && targetPiece.color != color) {
                addPawnMoveIfLegal(from, targetSq, nextR == promoRank, true, false, out)
            } else if (enPassantSquare != null && targetSq == enPassantSquare) {
                addPawnMoveIfLegal(from, targetSq, false, true, true, out)
            }
        }
    }

    private fun addPawnMoveIfLegal(
        from: Square,
        to: Square,
        isPromotion: Boolean,
        isCapture: Boolean,
        isEnPassant: Boolean,
        out: MutableList<ChessMove>
    ) {
        if (isPromotion) {
            for (promo in PROMOTION_TYPES) {
                val candidate = ChessMove(from, to, promo, isCapture, isEnPassant)
                if (isMoveLegal(candidate)) out.add(candidate)
            }
        } else {
            val candidate = ChessMove(from, to, null, isCapture, isEnPassant)
            if (isMoveLegal(candidate)) out.add(candidate)
        }
    }

    private fun generateJumpMoves(
        from: Square,
        color: PieceColor,
        deltas: Array<IntArray>,
        out: MutableList<ChessMove>
    ) {
        val f = from.file
        val r = from.rank
        for (d in deltas) {
            val nf = f + d[0]
            val nr = r + d[1]
            if (!Square.isValid(nf, nr)) continue
            val target = pieceAt(nf, nr)
            if (target == null || target.color != color) {
                val move = ChessMove(from, Square.of(nf, nr), isCapture = target != null)
                if (isMoveLegal(move)) out.add(move)
            }
        }
    }

    private fun generateSliderMoves(
        from: Square,
        color: PieceColor,
        dirs: Array<IntArray>,
        out: MutableList<ChessMove>
    ) {
        val f0 = from.file
        val r0 = from.rank
        for (d in dirs) {
            var f = f0 + d[0]
            var r = r0 + d[1]
            while (Square.isValid(f, r)) {
                val target = pieceAt(f, r)
                if (target == null) {
                    val move = ChessMove(from, Square.of(f, r), isCapture = false)
                    if (isMoveLegal(move)) out.add(move)
                } else {
                    if (target.color != color) {
                        val move = ChessMove(from, Square.of(f, r), isCapture = true)
                        if (isMoveLegal(move)) out.add(move)
                    }
                    break
                }
                f += d[0]
                r += d[1]
            }
        }
    }

    private fun generateKingMoves(from: Square, color: PieceColor, out: MutableList<ChessMove>) {
        val f0 = from.file
        val r0 = from.rank
        for (df in -1..1) {
            for (dr in -1..1) {
                if (df == 0 && dr == 0) continue
                val nf = f0 + df
                val nr = r0 + dr
                if (!Square.isValid(nf, nr)) continue
                val target = pieceAt(nf, nr)
                if (target == null || target.color != color) {
                    val move = ChessMove(from, Square.of(nf, nr), isCapture = target != null)
                    if (isMoveLegal(move)) out.add(move)
                }
            }
        }

        // Castling
        val opponent = color.opposite()
        val homeRank = if (color == PieceColor.WHITE) 0 else 7
        if (f0 == 4 && r0 == homeRank && !isSquareAttacked(from, opponent)) {
            val canKingSide = if (color == PieceColor.WHITE) castling.whiteKingSide else castling.blackKingSide
            if (canKingSide) {
                val f1 = Square.of(5, homeRank)
                val g1 = Square.of(6, homeRank)
                val h1 = Square.of(7, homeRank)
                val rook = pieceAt(h1)
                if (rook != null && rook.color == color && rook.type == PieceType.ROOK &&
                    pieceAt(f1) == null && pieceAt(g1) == null &&
                    !isSquareAttacked(f1, opponent) && !isSquareAttacked(g1, opponent)
                ) {
                    out.add(ChessMove(from, g1, isCastleKingSide = true))
                }
            }

            val canQueenSide = if (color == PieceColor.WHITE) castling.whiteQueenSide else castling.blackQueenSide
            if (canQueenSide) {
                val d1 = Square.of(3, homeRank)
                val c1 = Square.of(2, homeRank)
                val b1 = Square.of(1, homeRank)
                val a1 = Square.of(0, homeRank)
                val rook = pieceAt(a1)
                if (rook != null && rook.color == color && rook.type == PieceType.ROOK &&
                    pieceAt(d1) == null && pieceAt(c1) == null && pieceAt(b1) == null &&
                    !isSquareAttacked(d1, opponent) && !isSquareAttacked(c1, opponent)
                ) {
                    out.add(ChessMove(from, c1, isCastleQueenSide = true))
                }
            }
        }
    }

    private fun isMoveLegal(move: ChessMove): Boolean {
        val next = makeMoveUnchecked(move)
        return !next.isInCheck(sideToMove)
    }

    /**
     * Applies a legal move and returns the resulting immutable position.
     * Throws IllegalArgumentException if the move is not legal.
     */
    fun applyMove(move: ChessMove): ChessPosition {
        val matching = generateLegalMoves().firstOrNull {
            it.from == move.from && it.to == move.to && it.promotion == move.promotion
        } ?: throw IllegalArgumentException("Illegal move: ${move.toUci()} in FEN ${toFen()}")
        return makeMoveUnchecked(matching)
    }

    fun applyUci(uci: String): ChessPosition? {
        val move = parseUci(uci) ?: return null
        return makeMoveUnchecked(move)
    }

    fun parseUci(uci: String): ChessMove? {
        val clean = uci.trim().lowercase()
        if (clean.length !in 4..5) return null
        val from = Square.fromAlgebraic(clean.substring(0, 2)) ?: return null
        val to = Square.fromAlgebraic(clean.substring(2, 4)) ?: return null
        val promo = if (clean.length == 5) {
            PieceType.fromChar(clean[4])?.takeIf { it in PROMOTION_TYPES } ?: return null
        } else {
            null
        }
        return generateLegalMoves().firstOrNull {
            it.from == from && it.to == to && it.promotion == promo
        }
    }

    internal fun makeMoveUnchecked(move: ChessMove): ChessPosition {
        val newBoard = board.copyOf()
        val movingPiece = newBoard[move.from.index]
            ?: error("No piece on origin square ${move.from.algebraic()}")
        val capturedPiece = newBoard[move.to.index]

        newBoard[move.from.index] = null

        if (move.isEnPassant) {
            val capturedPawnRank = if (movingPiece.color == PieceColor.WHITE) move.to.rank - 1 else move.to.rank + 1
            newBoard[Square.of(move.to.file, capturedPawnRank).index] = null
        }

        val placedPiece = if (move.promotion != null) {
            Piece(movingPiece.color, move.promotion)
        } else {
            movingPiece
        }
        newBoard[move.to.index] = placedPiece

        if (move.isCastleKingSide) {
            val r = move.from.rank
            val rook = newBoard[Square.of(7, r).index]
            newBoard[Square.of(7, r).index] = null
            newBoard[Square.of(5, r).index] = rook
        } else if (move.isCastleQueenSide) {
            val r = move.from.rank
            val rook = newBoard[Square.of(0, r).index]
            newBoard[Square.of(0, r).index] = null
            newBoard[Square.of(3, r).index] = rook
        }

        // Update castling rights when king or rooks move, or rooks are captured on home squares
        var wk = castling.whiteKingSide
        var wq = castling.whiteQueenSide
        var bk = castling.blackKingSide
        var bq = castling.blackQueenSide

        if (movingPiece.type == PieceType.KING) {
            if (movingPiece.color == PieceColor.WHITE) {
                wk = false; wq = false
            } else {
                bk = false; bq = false
            }
        }
        when (move.from.index) {
            0 -> wq = false   // a1
            7 -> wk = false   // h1
            56 -> bq = false  // a8
            63 -> bk = false  // h8
        }
        when (move.to.index) {
            0 -> wq = false
            7 -> wk = false
            56 -> bq = false
            63 -> bk = false
        }

        // En passant target square only set on a pawn double-push
        val newEp = if (movingPiece.type == PieceType.PAWN && kotlin.math.abs(move.to.rank - move.from.rank) == 2) {
            Square.of(move.from.file, (move.from.rank + move.to.rank) / 2)
        } else {
            null
        }

        val isReset = movingPiece.type == PieceType.PAWN || capturedPiece != null || move.isEnPassant
        val newHalfMove = if (isReset) 0 else halfMoveClock + 1
        val newFullMove = if (sideToMove == PieceColor.BLACK) fullMoveNumber + 1 else fullMoveNumber

        return ChessPosition(
            board = newBoard,
            sideToMove = sideToMove.opposite(),
            castling = CastlingRights(wk, wq, bk, bq),
            enPassantSquare = newEp,
            halfMoveClock = newHalfMove,
            fullMoveNumber = newFullMove
        )
    }

    fun isInsufficientMaterial(): Boolean {
        val whitePieces = mutableListOf<Pair<Square, PieceType>>()
        val blackPieces = mutableListOf<Pair<Square, PieceType>>()

        for (i in 0 until 64) {
            val p = board[i] ?: continue
            if (p.type == PieceType.KING) continue
            if (p.type == PieceType.PAWN || p.type == PieceType.ROOK || p.type == PieceType.QUEEN) {
                return false
            }
            if (p.color == PieceColor.WHITE) whitePieces.add(Square(i) to p.type)
            else blackPieces.add(Square(i) to p.type)
        }

        if (whitePieces.isEmpty() && blackPieces.isEmpty()) return true
        if (whitePieces.size == 1 && blackPieces.isEmpty()) return true
        if (blackPieces.size == 1 && whitePieces.isEmpty()) return true
        if (whitePieces.size == 1 && blackPieces.size == 1 &&
            whitePieces[0].second == PieceType.BISHOP && blackPieces[0].second == PieceType.BISHOP &&
            whitePieces[0].first.isLightSquare == blackPieces[0].first.isLightSquare
        ) {
            return true
        }
        return false
    }

    fun evaluateStatus(repetitionCount: Int = 1): GameStatus {
        val legalMoves = generateLegalMoves()
        val inCheck = isInCheck(sideToMove)

        if (legalMoves.isEmpty()) {
            return if (inCheck) {
                if (sideToMove == PieceColor.WHITE) GameStatus.CHECKMATE_BLACK_WINS
                else GameStatus.CHECKMATE_WHITE_WINS
            } else {
                GameStatus.STALEMATE
            }
        }
        if (halfMoveClock >= 100) return GameStatus.DRAW_FIFTY_MOVE
        if (repetitionCount >= 3) return GameStatus.DRAW_THREEFOLD_REPETITION
        if (isInsufficientMaterial()) return GameStatus.DRAW_INSUFFICIENT_MATERIAL
        return if (inCheck) GameStatus.CHECK else GameStatus.ONGOING
    }

    /**
     * Key used for threefold repetition tracking (board placement + side + castling + ep square).
     */
    fun positionKey(): String {
        val fen = toFen()
        val parts = fen.split(' ')
        return "${parts[0]} ${parts[1]} ${parts[2]} ${parts[3]}"
    }

    fun toFen(): String = buildString {
        for (rank in 7 downTo 0) {
            var empty = 0
            for (file in 0..7) {
                val p = pieceAt(file, rank)
                if (p == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        append(empty)
                        empty = 0
                    }
                    append(p.fenChar)
                }
            }
            if (empty > 0) append(empty)
            if (rank > 0) append('/')
        }
        append(' ')
        append(sideToMove.fenChar)
        append(' ')
        append(castling.toFen())
        append(' ')
        append(enPassantSquare?.algebraic() ?: "-")
        append(' ')
        append(halfMoveClock)
        append(' ')
        append(fullMoveNumber)
    }

    companion object {
        const val STARTING_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

        private val KNIGHT_DELTAS = arrayOf(
            intArrayOf(-2, -1), intArrayOf(-2, 1),
            intArrayOf(-1, -2), intArrayOf(-1, 2),
            intArrayOf(1, -2), intArrayOf(1, 2),
            intArrayOf(2, -1), intArrayOf(2, 1)
        )
        private val BISHOP_DIRS = arrayOf(
            intArrayOf(-1, -1), intArrayOf(-1, 1),
            intArrayOf(1, -1), intArrayOf(1, 1)
        )
        private val ROOK_DIRS = arrayOf(
            intArrayOf(-1, 0), intArrayOf(1, 0),
            intArrayOf(0, -1), intArrayOf(0, 1)
        )
        val PROMOTION_TYPES = arrayOf(
            PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT
        )

        fun initial(): ChessPosition = fromFen(STARTING_FEN)
            ?: error("Invalid starting FEN constant")

        fun fromFen(fen: String): ChessPosition? {
            val parts = fen.trim().split(Regex("\\s+"))
            if (parts.size < 4) return null

            val ranks = parts[0].split('/')
            if (ranks.size != 8) return null

            val board = arrayOfNulls<Piece>(64)
            for (rIdx in 0..7) {
                val rank = 7 - rIdx
                val row = ranks[rIdx]
                var file = 0
                for (c in row) {
                    if (c.isDigit()) {
                        val emptyCount = c - '0'
                        if (emptyCount !in 1..8) return null
                        file += emptyCount
                    } else {
                        val piece = Piece.fromFen(c) ?: return null
                        if (file > 7) return null
                        board[(rank shl 3) or file] = piece
                        file++
                    }
                }
                if (file != 8) return null
            }

            if (parts[1].length != 1) return null
            val sideToMove = PieceColor.fromFen(parts[1][0]) ?: return null
            val castling = CastlingRights.fromFen(parts[2]) ?: return null
            val ep = if (parts[3] == "-") null else Square.fromAlgebraic(parts[3]) ?: return null
            val halfMove = parts.getOrNull(4)?.toIntOrNull()?.takeIf { it >= 0 } ?: 0
            val fullMove = parts.getOrNull(5)?.toIntOrNull()?.takeIf { it >= 1 } ?: 1

            val pos = ChessPosition(board, sideToMove, castling, ep, halfMove, fullMove)
            // Validate both kings exist
            if (pos.findKing(PieceColor.WHITE) == null || pos.findKing(PieceColor.BLACK) == null) {
                return null
            }
            return pos
        }
    }
}
