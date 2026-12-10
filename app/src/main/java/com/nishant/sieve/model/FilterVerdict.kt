package com.nishant.sieve.model

enum class FilterCategory { RELEVANCE, SCAM }

/**
 * The outcome of running a [FeedItem] through the filter pipeline.
 *
 * Scam-category verdicts are never silent: per the project brief, a false
 * negative here is real harm (a scam gets through) but a false positive is
 * trivial (user taps "show anyway"), so this app always surfaces *why* a
 * scam-flagged item was covered rather than quietly dropping it.
 */
data class FilterVerdict(
    val shouldCover: Boolean,
    val category: FilterCategory,
    /** Short human-readable reason shown on the overlay, e.g.
     *  "Looks like a paid-internship scam pattern" or
     *  "Low match with your interests". */
    val reason: String,
    /** 0.0-1.0 confidence, used only for the audit log and for tuning the
     *  strictness sliders; never shown to the user as a raw number. */
    val score: Double
)
