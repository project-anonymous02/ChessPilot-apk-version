package com.nata.catur

import com.nata.catur.core.analysis.CandidateCategories
import com.nata.catur.core.analysis.EngineCandidate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CandidateCategoriesTest {
    @Test fun fixedLabelsMapToMultiPvRankWithoutProbabilitySemantics() {
        assertEquals(100, CandidateCategories.categoryForRank(1))
        assertEquals(86, CandidateCategories.categoryForRank(2))
        assertEquals(67, CandidateCategories.categoryForRank(3))
        assertEquals(45, CandidateCategories.categoryForRank(4))
        assertNull(CandidateCategories.categoryForRank(5))
    }
    @Test fun missingRankDoesNotShiftOtherCategories() {
        val rankFour = EngineCandidate(4, "a2", "a4", "a2a4", "a4", 0, "cp 10", 12, true)
        assertEquals(45, CandidateCategories.mapRanks(listOf(rankFour)).single().categoryPercent)
    }
}
