package com.nata.catur

import com.nata.catur.core.fen.FenValidation
import com.nata.catur.core.fen.FenValidator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FenPositionLegalityTest {
    @Test fun acceptsStandardInitialPosition() { assertValid("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1") }
    @Test fun rejectsAdjacentKings() { assertFalse(FenValidator.validate("8/8/8/8/8/8/4k3/4K3 w - - 0 1") is FenValidation.Valid) }
    @Test fun rejectsPositionWhereSideThatJustMovedLeftItsKingInCheck() { assertFalse(FenValidator.validate("4k3/8/8/8/8/8/8/K3R3 w - - 0 1") is FenValidation.Valid) }
    @Test fun acceptsSideToMoveBeingInCheck() { assertValid("4k3/8/8/8/8/8/8/K3R3 b - - 0 1") }
    @Test fun rejectsCastlingRightWithoutRook() { assertFalse(FenValidator.validate("4k3/8/8/8/8/8/8/4K3 w K - 0 1") is FenValidation.Valid) }
    @Test fun rejectsEnPassantMetadataWithoutDoubleMovedPawn() { assertFalse(FenValidator.validate("4k3/8/8/8/8/8/8/4K3 w - e6 0 1") is FenValidation.Valid) }
    @Test fun acceptsConsistentEnPassantMetadata() { assertValid("4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 1") }
    @Test fun rejectsAdjacentEmptyRunDigitsInFenRank() { assertFalse(FenValidator.validate("44/8/8/8/8/8/8/4K2k w - - 0 1") is FenValidation.Valid) }

    private fun assertValid(fen: String) {
        val syntax = com.nata.catur.core.fen.FenSyntax.isSyntacticallyValid(fen)
        val legality = com.nata.catur.core.fen.FenSyntax.positionLegalityError(fen)
        val result = FenValidator.validate(fen)
        println("FEN_DIAG fen=$fen syntax=$syntax legality=$legality result=$result")
        assertTrue("Expected valid FEN but received $result", result is FenValidation.Valid)
    }
}
