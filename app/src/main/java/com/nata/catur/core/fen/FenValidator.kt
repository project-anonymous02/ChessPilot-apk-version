package com.nata.catur.core.fen

import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.Piece
import com.github.bhlangonijr.chesslib.Square

sealed interface FenValidation {
    data class Valid(val canonicalFen: String) : FenValidation
    data class Invalid(val reason: String) : FenValidation
}

object FenValidator {
    fun validate(fen: String): FenValidation {
        val normalized = fen.trim()
        if (!FenSyntax.isSyntacticallyValid(normalized)) return FenValidation.Invalid("FEN syntax or board invariants are invalid")
        FenSyntax.positionLegalityError(normalized)?.let { return FenValidation.Invalid(it) }
        return try {
            val board = Board()
            board.loadFromFen(normalized)
            val backRanks = (listOf(Square.A1, Square.B1, Square.C1, Square.D1, Square.E1, Square.F1, Square.G1, Square.H1) + listOf(Square.A8, Square.B8, Square.C8, Square.D8, Square.E8, Square.F8, Square.G8, Square.H8))
            if (backRanks.any { board.getPiece(it) == Piece.WHITE_PAWN || board.getPiece(it) == Piece.BLACK_PAWN }) return FenValidation.Invalid("A pawn cannot occupy rank one or eight")
            FenValidation.Valid(board.getFen())
        } catch (e: Exception) {
            FenValidation.Invalid(e.message ?: "Chess position parser rejected FEN")
        }
    }
}
