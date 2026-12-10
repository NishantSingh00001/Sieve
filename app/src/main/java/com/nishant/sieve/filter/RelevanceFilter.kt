package com.nishant.sieve.filter

import com.nishant.sieve.data.InterestProfile
import com.nishant.sieve.model.FeedItem
import com.nishant.sieve.model.FilterCategory
import com.nishant.sieve.model.FilterVerdict
import kotlin.math.max

/**
 * V1 relevance scoring: a plain keyword/bag-of-words match against the
 * user's explicit interest tags (plus lightly-weighted learned terms from
 * feedback), not a neural model. This matches the MVP scope in the brief:
 * ship the explicit-feedback loop first, add an embedding/ML model later
 * without changing the [FilterVerdict] contract.
 */
object RelevanceFilter {

    fun evaluate(item: FeedItem, profile: InterestProfile): FilterVerdict {
        val tokens = tokenize(item.text)
        if (tokens.isEmpty()) {
            // No extractable text (e.g. a pure-image item with no caption)
            // -> never block on relevance grounds; we have nothing to go on.
            return FilterVerdict(false, FilterCategory.RELEVANCE, "No text to evaluate", 0.0)
        }

        var positive = 0.0
        var negative = 0.0
        val matchedPositive = mutableListOf<String>()
        val matchedNegative = mutableListOf<String>()

        for (tag in profile.interestedTags) {
            if (containsPhrase(tokens, tag)) {
                positive += 1.0
                matchedPositive += tag
            }
        }
        for (tag in profile.notInterestedTags) {
            if (containsPhrase(tokens, tag)) {
                negative += 1.0
                matchedNegative += tag
            }
        }
        for ((term, weight) in profile.learnedPositiveTerms) {
            if (tokens.contains(term)) positive += weight
        }
        for ((term, weight) in profile.learnedNegativeTerms) {
            if (tokens.contains(term)) negative += weight
        }

        // No signal either way: don't filter. The relevance filter should
        // only act when it has actual evidence, not by default-blocking
        // anything unfamiliar.
        if (positive == 0.0 && negative == 0.0) {
            return FilterVerdict(false, FilterCategory.RELEVANCE, "No matching interest signal", 0.0)
        }

        val net = negative - positive
        val denom = max(positive + negative, 1.0)
        val score = (net / denom).coerceIn(-1.0, 1.0) // -1 = clearly wanted, +1 = clearly unwanted

        val normalizedScore = ((score + 1.0) / 2.0) // 0..1 for storage/audit
        val shouldCover = score > (1.0 - 2.0 * profile.relevanceStrictness)

        val reason = when {
            matchedNegative.isNotEmpty() -> "Matches topics you marked not interested in: ${matchedNegative.joinToString()}"
            matchedPositive.isNotEmpty() -> "Matches your interests: ${matchedPositive.joinToString()}"
            else -> "Learned-term match"
        }

        return FilterVerdict(shouldCover, FilterCategory.RELEVANCE, reason, normalizedScore)
    }

    private fun tokenize(text: String): Set<String> =
        text.lowercase()
            .split(Regex("[^a-z0-9#]+"))
            .filter { it.length > 2 }
            .toSet()

    private fun containsPhrase(tokens: Set<String>, phrase: String): Boolean {
        val phraseTokens = tokenize(phrase)
        if (phraseTokens.isEmpty()) return false
        return phraseTokens.all { tokens.contains(it) }
    }
}
