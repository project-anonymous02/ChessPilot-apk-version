package com.nata.catur.core.analysis

data class EngineCandidate(
    val rank: Int,
    val from: String,
    val to: String,
    val uci: String,
    val san: String,
    val categoryPercent: Int,
    val evaluation: String,
    val depth: Int,
    val isLegal: Boolean
)

/** Percentages are UI lane names mapped to exact MultiPV ranks, never engine probabilities. */
object CandidateCategories {
    private val values = mapOf(1 to 100, 2 to 86, 3 to 67, 4 to 45)
    fun categoryForRank(rank: Int): Int? = values[rank]
    fun mapRanks(ranked: List<EngineCandidate>): List<EngineCandidate> = ranked.mapNotNull { item ->
        categoryForRank(item.rank)?.let { item.copy(categoryPercent = it) }
    }.sortedBy { it.rank }
}
