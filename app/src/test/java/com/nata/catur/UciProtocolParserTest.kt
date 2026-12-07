package com.nata.catur

import com.nata.catur.core.engine.UciProtocolParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UciProtocolParserTest {
    @Test fun parsesCentipawnMultiPvLineAndFullPrincipalVariation() {
        val parsed = UciProtocolParser.parseInfo(
            "info depth 14 seldepth 18 multipv 2 score cp 34 nodes 12000 nps 8000 pv e2e4 e7e5 g1f3"
        )
        requireNotNull(parsed)
        assertEquals(2, parsed.rank)
        assertEquals(14, parsed.depth)
        assertEquals("cp 34", parsed.score)
        assertEquals(listOf("e2e4", "e7e5", "g1f3"), parsed.pv)
    }

    @Test fun parsesMateScoresAndDefaultsMissingMultiPvToFirstRank() {
        val parsed = UciProtocolParser.parseInfo("info depth 20 score mate -3 pv d2d4 d7d5")
        requireNotNull(parsed)
        assertEquals(1, parsed.rank)
        assertEquals("mate -3", parsed.score)
    }

    @Test fun ignoresIncompleteOrUnsupportedInfoLines() {
        assertNull(UciProtocolParser.parseInfo("info depth 12 nodes 1000"))
        assertNull(UciProtocolParser.parseInfo("info string NNUE loaded"))
        assertNull(UciProtocolParser.parseInfo("bestmove e2e4"))
        assertNull(UciProtocolParser.parseInfo("info depth 12 multipv 5 score cp 10 pv e2e4"))
    }

    @Test fun rejectsMalformedUciMoveTokensInsidePrincipalVariation() {
        val parsed = UciProtocolParser.parseInfo("info depth 10 score cp 4 pv e2e4 invalid e7e5")
        requireNotNull(parsed)
        assertEquals(listOf("e2e4"), parsed.pv)
    }
}
