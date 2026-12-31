package com.chessanalyzer.pro.chess

/**
 * Formats and parses Standard Algebraic Notation (SAN) and UCI move strings,
 * including disambiguation, castling, en passant, promotion, check (+), and mate (#).
 */
object SanNotation {

    fun toSan(position: ChessPosition, move: ChessMove): String {
        val legalMoves = position.generateLegalMoves()
        val matched = legalMoves.firstOrNull {
            it.from == move.from && it.to == move.to && it.promotion == move.promotion
        } ?: move

        val piece = position.pieceAt(matched.from) ?: return matched.toUci()
        val sb = StringBuilder()

        when {
            matched.isCastleKingSide -> sb.append("O-O")
            matched.isCastleQueenSide -> sb.append("O-O-O")
            piece.type == PieceType.PAWN -> {
                if (matched.isCapture) {
                    sb.append('a' + matched.from.file)
                    sb.append('x')
                }
                sb.append(matched.to.algebraic())
                if (matched.promotion != null) {
                    sb.append('=')
                    sb.append(matched.promotion.sanLetter)
                }
            }
            else -> {
                sb.append(piece.type.sanLetter)
                val ambiguous = legalMoves.filter { other ->
                    other.from != matched.from &&
                        other.to == matched.to &&
                        position.pieceAt(other.from)?.type == piece.type
                }
                if (ambiguous.isNotEmpty()) {
                    val sameFile = ambiguous.any { it.from.file == matched.from.file }
                    val sameRank = ambiguous.any { it.from.rank == matched.from.rank }
                    if (!sameFile) {
                        sb.append('a' + matched.from.file)
                    } else if (!sameRank) {
                        sb.append(matched.from.rank + 1)
                    } else {
                        sb.append(matched.from.algebraic())
                    }
                }
                if (matched.isCapture) sb.append('x')
                sb.append(matched.to.algebraic())
            }
        }

        val after = position.makeMoveUnchecked(matched)
        if (after.isInCheck(after.sideToMove)) {
            if (after.generateLegalMoves().isEmpty()) {
                sb.append('#')
            } else {
                sb.append('+')
            }
        }

        return sb.toString()
    }

    /**
     * Converts a UCI PV line (e.g., ["e2e4", "e7e5", "g1f3"]) into readable SAN moves.
     */
    fun uciLineToSan(startPosition: ChessPosition, uciMoves: List<String>, maxMoves: Int = 8): List<String> {
        val result = ArrayList<String>(minOf(uciMoves.size, maxMoves))
        var pos = startPosition
        for (uci in uciMoves.take(maxMoves)) {
            val move = pos.parseUci(uci) ?: break
            result.add(toSan(pos, move))
            pos = pos.makeMoveUnchecked(move)
        }
        return result
    }

    /**
     * Parses a single move in SAN (e.g., "Nf3", "O-O", "exd5", "e8=Q+")
     * or UCI (e.g., "e2e4", "e2-e4", "e7e8q").
     */
    fun parseMove(position: ChessPosition, rawInput: String): ChessMove? {
        val cleaned = rawInput.trim()
            .replace("e.p.", "", ignoreCase = true)
            .replace("0", "O")
            .trimEnd('+', '#', '!', '?')
            .trim()
        if (cleaned.isEmpty()) return null

        val legalMoves = position.generateLegalMoves()

        // Castling (accept O-O, o-o, 0-0, O-O-O, etc.)
        val castleNormalized = cleaned.uppercase().replace('−', '-')
        if (castleNormalized == "O-O") {
            return legalMoves.firstOrNull { it.isCastleKingSide }
        }
        if (castleNormalized == "O-O-O") {
            return legalMoves.firstOrNull { it.isCastleQueenSide }
        }

        // Direct UCI format (e.g. e2e4, e2-e4, e7e8q)
        val uciCandidate = rawInput.trim().lowercase()
            .replace("-", "")
            .trimEnd('+', '#', '!', '?')
        if (uciCandidate.length in 4..5 &&
            uciCandidate[0] in 'a'..'h' && uciCandidate[1] in '1'..'8' &&
            uciCandidate[2] in 'a'..'h' && uciCandidate[3] in '1'..'8'
        ) {
            position.parseUci(uciCandidate)?.let { return it }
        }

        // SAN format parsing
        var text = cleaned.replace("×", "x").replace(":", "x")
        var promotion: PieceType? = null

        val eqIdx = text.indexOf('=')
        if (eqIdx != -1) {
            val promoPart = text.substring(eqIdx + 1)
            if (promoPart.length != 1) return null
            promotion = PieceType.fromChar(promoPart[0])?.takeIf { it in ChessPosition.PROMOTION_TYPES }
                ?: return null
            text = text.substring(0, eqIdx)
        } else if (text.length >= 3 && text.last() in "QRBNqrbn" && text[text.length - 2] in '1'..'8') {
            // Handle "e8Q" or "axb8q" without '='
            val maybePromo = PieceType.fromChar(text.last())
            val maybeRank = text[text.length - 2]
            if (maybePromo in ChessPosition.PROMOTION_TYPES && (maybeRank == '8' || maybeRank == '1')) {
                promotion = maybePromo
                text = text.substring(0, text.length - 1)
            }
        }

        if (text.length < 2) return null

        val pieceType: PieceType
        if (text[0] in "KQRBN") {
            pieceType = PieceType.fromChar(text[0]) ?: return null
            text = text.substring(1)
        } else {
            pieceType = PieceType.PAWN
        }

        val isExplicitCapture = text.contains('x')
        text = text.replace("x", "")
        if (text.length < 2) return null

        val destStr = text.substring(text.length - 2)
        val dest = Square.fromAlgebraic(destStr) ?: return null
        val disambig = text.substring(0, text.length - 2)

        var fromFile: Int? = null
        var fromRank: Int? = null
        when (disambig.length) {
            0 -> {}
            1 -> {
                val c = disambig[0]
                when {
                    c.lowercaseChar() in 'a'..'h' -> fromFile = c.lowercaseChar() - 'a'
                    c in '1'..'8' -> fromRank = c - '1'
                    else -> return null
                }
            }
            2 -> {
                val sq = Square.fromAlgebraic(disambig) ?: return null
                fromFile = sq.file
                fromRank = sq.rank
            }
            else -> return null
        }

        val matches = legalMoves.filter { move ->
            val p = position.pieceAt(move.from) ?: return@filter false
            p.type == pieceType &&
                move.to == dest &&
                move.promotion == promotion &&
                (fromFile == null || move.from.file == fromFile) &&
                (fromRank == null || move.from.rank == fromRank) &&
                (!isExplicitCapture || move.isCapture)
        }

        return matches.singleOrNull()
    }

    /**
     * Tokenizes a move sequence string like "1. e4 e5 2. Nf3 Nc6" into individual move tokens.
     */
    fun tokenizeMoveSequence(input: String): List<String> {
        return input
            .replace(Regex("\\{[^}]*\\}"), " ") // Strip comments
            .replace(Regex("\\d+\\.+"), " ")     // Strip move numbers like 1. or 12...
            .trim()
            .split(Regex("\\s+"))
            .filter {
                it.isNotEmpty() &&
                    it != "1-0" && it != "0-1" && it != "1/2-1/2" && it != "*"
            }
    }
}
