package com.nata.catur.core.analysis

data class EngineCandidate(
    val from: String,
    val to: String,
    val uci: String,
    val san: String,
    val categoryPercent: Int,
    val evaluation: String,
    val depth: Int,
    val isLegal: Boolean
)

/** Percentages are UI lane names mapped to MultiPV rank; they are never engine probabilities. */
object CandidateCategories {
    private val values = listOf(100, 86, 67, 45)
    fun categoryForRank(rank: Int): Int? = values.getOrNull(rank - 1)
    fun mapRanks(ranked: List<EngineCandidate>): List<EngineCandidate> = ranked.take(4).mapIndexedNotNull { index, item ->
        categoryForRank(index + 1)?.let { item.copy(categoryPercent = it) }
    }
}
