package com.nishant.sieve.data

import kotlinx.serialization.Serializable

/**
 * The user's own, explicit description of what they want to see. Built from
 * what they type, not inferred from scroll/watch behavior - per the brief,
 * relevance should learn from explicit signals, not silent surveillance of
 * the user's own usage.
 */
@Serializable
data class InterestProfile(
    /** Free-text topics/keywords the user wants more of, e.g. "chess",
     *  "woodworking", "f1 racing". */
    val interestedTags: List<String> = emptyList(),
    /** Topics the user explicitly wants filtered out, e.g. "clickbait
     *  drama", "crypto trading". */
    val notInterestedTags: List<String> = emptyList(),
    /** 0.0 (barely filters) to 1.0 (aggressive) for the relevance filter. */
    val relevanceStrictness: Double = 0.5,
    /** Same scale, but for the scam filter; kept separate per the brief. */
    val scamStrictness: Double = 0.5,
    /** Words/phrases learned from "show anyway" / "hide this" feedback on
     *  individual items, weighted lightly against the explicit tags above. */
    val learnedPositiveTerms: Map<String, Double> = emptyMap(),
    val learnedNegativeTerms: Map<String, Double> = emptyMap()
)
