package com.nata.catur.core.fen

import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.Piece
import com.github.bhlangonijr.chesslib.Square

sealed interface FenValidation {
    data class Valid(val canonicalFen: String) : FenValidation
    data class Invalid(val reason: String) : FenValidation
}

/** Strict syntax plus independent board-parser validation; no FEN reaches UCI before this gate. */
object FenValidator {
    fun validate(fen: String): FenValidation {
        if (!FenSyntax.isSyntacticallyValid(fen)) return FenValidation.Invalid("FEN syntax or board invariants are invalid")
        return try {
            val board = Board()
            board.loadFromFen(fen.trim())
            if (board.getPiece(Square.A1) == Piece.WHITE_PAWN || board.getPiece(Square.H1) == Piece.WHITE_PAWN ||
                board.getPiece(Square.A8) == Piece.BLACK_PAWN || board.getPiece(Square.H8) == Piece.BLACK_PAWN) {
                return FenValidation.Invalid("A pawn cannot occupy the first or eighth rank")
            }
            FenValidation.Valid(board.getFen())
        } catch (e: Exception) {
            FenValidation.Invalid(e.message ?: "Chess position parser rejected FEN")
        }
    }
}
