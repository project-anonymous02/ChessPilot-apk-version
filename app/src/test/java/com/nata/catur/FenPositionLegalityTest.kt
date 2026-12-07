package com.nata.catur

import com.nata.catur.core.fen.FenValidation
import com.nata.catur.core.fen.FenValidator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FenPositionLegalityTest {
    @Test fun acceptsStandardInitialPosition() { assertTrue(FenValidator.validate("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1") is FenValidation.Valid) }
    @Test fun rejectsAdjacentKings() { assertFalse(FenValidator.validate("8/8/8/8/8/8/4k3/4K3 w - - 0 1") is FenValidation.Valid) }
    @Test fun rejectsPositionWhereSideThatJustMovedLeftItsKingInCheck() { assertFalse(FenValidator.validate("4k3/8/8/8/8/8/8/K3R3 w - - 0 1") is FenValidation.Valid) }
    @Test fun acceptsSideToMoveBeingInCheck() { assertTrue(FenValidator.validate("4k3/8/8/8/8/8/8/K3R3 b - - 0 1") is FenValidation.Valid) }
    @Test fun rejectsCastlingRightWithoutRook() { assertFalse(FenValidator.validate("4k3/8/8/8/8/8/8/4K3 w K - 0 1") is FenValidation.Valid) }
    @Test fun rejectsEnPassantMetadataWithoutDoubleMovedPawn() { assertFalse(FenValidator.validate("4k3/8/8/8/8/8/8/4K3 w - e6 0 1") is FenValidation.Valid) }
    @Test fun acceptsConsistentEnPassantMetadata() { assertTrue(FenValidator.validate("4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 1") is FenValidation.Valid) }
    @Test fun rejectsAdjacentEmptyRunDigitsInFenRank() { assertFalse(FenValidator.validate("44/8/8/8/8/8/8/4K2k w - - 0 1") is FenValidation.Valid) }
}
