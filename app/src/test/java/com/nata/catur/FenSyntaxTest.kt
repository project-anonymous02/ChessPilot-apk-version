package com.nata.catur

import com.nata.catur.core.fen.FenSyntax
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FenSyntaxTest {
    private val validStart = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
    @Test fun acceptsStandardStartPositionSyntax() { assertTrue(FenSyntax.isSyntacticallyValid(validStart)) }
    @Test fun rejectsMissingRank() { assertFalse(FenSyntax.isSyntacticallyValid("8/8/8/8/8/8/8 w - - 0 1")) }
    @Test fun rejectsInvalidActiveColor() { assertFalse(FenSyntax.isSyntacticallyValid(validStart.replace(" w ", " x "))) }
    @Test fun rejectsRankOverflow() { assertFalse(FenSyntax.isSyntacticallyValid("9/8/8/8/8/8/8/4K2k w - - 0 1")) }
}
