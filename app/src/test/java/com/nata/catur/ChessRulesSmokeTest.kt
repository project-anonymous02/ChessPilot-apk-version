package com.nata.catur

import com.github.bhlangonijr.chesslib.Board
import org.junit.Assert.assertEquals
import org.junit.Test

class ChessRulesSmokeTest {
    @Test fun standardInitialPositionHasTwentyLegalMoves() {
        val board = Board()
        assertEquals(20, board.legalMoves().size)
    }
}
