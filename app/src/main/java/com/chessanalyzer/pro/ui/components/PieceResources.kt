package com.chessanalyzer.pro.ui.components

import androidx.annotation.DrawableRes
import com.chessanalyzer.pro.R
import com.chessanalyzer.pro.chess.Piece
import com.chessanalyzer.pro.chess.PieceColor
import com.chessanalyzer.pro.chess.PieceType

@DrawableRes
fun pieceDrawableRes(piece: Piece): Int = when (piece.color) {
    PieceColor.WHITE -> when (piece.type) {
        PieceType.KING -> R.drawable.ic_piece_wk
        PieceType.QUEEN -> R.drawable.ic_piece_wq
        PieceType.ROOK -> R.drawable.ic_piece_wr
        PieceType.BISHOP -> R.drawable.ic_piece_wb
        PieceType.KNIGHT -> R.drawable.ic_piece_wn
        PieceType.PAWN -> R.drawable.ic_piece_wp
    }
    PieceColor.BLACK -> when (piece.type) {
        PieceType.KING -> R.drawable.ic_piece_bk
        PieceType.QUEEN -> R.drawable.ic_piece_bq
        PieceType.ROOK -> R.drawable.ic_piece_br
        PieceType.BISHOP -> R.drawable.ic_piece_bb
        PieceType.KNIGHT -> R.drawable.ic_piece_bn
        PieceType.PAWN -> R.drawable.ic_piece_bp
    }
}
