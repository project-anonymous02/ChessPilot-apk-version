package com.nata.catur

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FenSyntaxTest {
    private val validStart = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
    @Test fun acceptsStandardStartPositionSyntax() { assertTrue(FenSyntax.isSyntacticallyValid(validStart)) }
    @Test fun rejectsMissingRank() { assertFalse(FenSyntax.isSyntacticallyValid("8/8/8/8/8/8/8 w - - 0 1")) }
    @Test fun rejectsInvalidActiveColor() { assertFalse(FenSyntax.isSyntacticallyValid(validStart.replace(" w ", " x "))) }
}
