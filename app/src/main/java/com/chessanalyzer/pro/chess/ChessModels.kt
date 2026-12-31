package com.chessanalyzer.pro.chess

enum class PieceColor {
    WHITE,
    BLACK;

    fun opposite(): PieceColor = if (this == WHITE) BLACK else WHITE

    val fenChar: Char get() = if (this == WHITE) 'w' else 'b'

    companion object {
        fun fromFen(c: Char): PieceColor? = when (c) {
            'w' -> WHITE
            'b' -> BLACK
            else -> null
        }
    }
}

enum class PieceType(val fenChar: Char, val sanLetter: Char, val materialValue: Int) {
    PAWN('p', ' ', 1),
    KNIGHT('n', 'N', 3),
    BISHOP('b', 'B', 3),
    ROOK('r', 'R', 5),
    QUEEN('q', 'Q', 9),
    KING('k', 'K', 0);

    companion object {
        fun fromChar(c: Char): PieceType? = when (c.lowercaseChar()) {
            'p' -> PAWN
            'n' -> KNIGHT
            'b' -> BISHOP
            'r' -> ROOK
            'q' -> QUEEN
            'k' -> KING
            else -> null
        }
    }
}

data class Piece(val color: PieceColor, val type: PieceType) {
    val fenChar: Char
        get() = if (color == PieceColor.WHITE) type.fenChar.uppercaseChar() else type.fenChar

    companion object {
        fun fromFen(c: Char): Piece? {
            val type = PieceType.fromChar(c) ?: return null
            val color = if (c.isUpperCase()) PieceColor.WHITE else PieceColor.BLACK
            return Piece(color, type)
        }
    }
}

/**
 * 0-based square representation where file 0 = 'a' .. 7 = 'h',
 * and rank 0 = '1' .. 7 = '8'.
 */
@JvmInline
value class Square(val index: Int) {
    val file: Int get() = index and 7
    val rank: Int get() = index shr 3

    val isLightSquare: Boolean get() = ((file + rank) and 1) == 1

    fun algebraic(): String = "${('a' + file)}${rank + 1}"

    companion object {
        fun of(file: Int, rank: Int): Square {
            require(file in 0..7 && rank in 0..7) { "Invalid square: ($file, $rank)" }
            return Square((rank shl 3) or file)
        }

        fun fromAlgebraic(str: String): Square? {
            if (str.length != 2) return null
            val f = str[0].lowercaseChar() - 'a'
            val r = str[1] - '1'
            if (f !in 0..7 || r !in 0..7) return null
            return of(f, r)
        }

        fun isValid(file: Int, rank: Int): Boolean = file in 0..7 && rank in 0..7
    }
}

data class CastlingRights(
    val whiteKingSide: Boolean = true,
    val whiteQueenSide: Boolean = true,
    val blackKingSide: Boolean = true,
    val blackQueenSide: Boolean = true
) {
    fun toFen(): String = buildString {
        if (whiteKingSide) append('K')
        if (whiteQueenSide) append('Q')
        if (blackKingSide) append('k')
        if (blackQueenSide) append('q')
        if (isEmpty()) append('-')
    }

    companion object {
        val NONE = CastlingRights(false, false, false, false)

        fun fromFen(str: String): CastlingRights? {
            if (str == "-") return NONE
            if (str.isEmpty()) return null
            var wk = false
            var wq = false
            var bk = false
            var bq = false
            for (c in str) {
                when (c) {
                    'K' -> wk = true
                    'Q' -> wq = true
                    'k' -> bk = true
                    'q' -> bq = true
                    else -> return null
                }
            }
            return CastlingRights(wk, wq, bk, bq)
        }
    }
}

data class ChessMove(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null,
    val isCapture: Boolean = false,
    val isEnPassant: Boolean = false,
    val isCastleKingSide: Boolean = false,
    val isCastleQueenSide: Boolean = false
) {
    fun toUci(): String = buildString {
        append(from.algebraic())
        append(to.algebraic())
        if (promotion != null) append(promotion.fenChar)
    }
}

enum class GameStatus {
    ONGOING,
    CHECK,
    CHECKMATE_WHITE_WINS,
    CHECKMATE_BLACK_WINS,
    STALEMATE,
    DRAW_FIFTY_MOVE,
    DRAW_INSUFFICIENT_MATERIAL,
    DRAW_THREEFOLD_REPETITION;

    val isGameOver: Boolean
        get() = this != ONGOING && this != CHECK
}

data class MoveRecord(
    val move: ChessMove,
    val san: String,
    val uci: String,
    val fenAfter: String,
    val movedBy: PieceColor,
    val fullMoveNumber: Int
)
