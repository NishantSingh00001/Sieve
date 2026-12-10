package com.nishant.sieve.data

import kotlinx.serialization.Serializable

@Serializable
data class AuditEntry(
    val timestampMillis: Long,
    val source: String, // "INSTAGRAM" | "YOUTUBE"
    val category: String, // "RELEVANCE" | "SCAM"
    val reason: String,
    val score: Double,
    /** Short preview only (first ~80 chars), never the full captured text:
     *  the audit log's job is to let the user understand *why* something
     *  was covered, not to accumulate a full transcript of their feeds. */
    val textPreview: String,
    /** true once the user taps "this was wrong" on this entry. */
    var markedIncorrect: Boolean = false
)
