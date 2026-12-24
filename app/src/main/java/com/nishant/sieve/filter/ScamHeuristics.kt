package com.nishant.sieve.filter

import com.nishant.sieve.model.FeedItem
import com.nishant.sieve.model.FilterCategory
import com.nishant.sieve.model.FilterVerdict
import java.net.URI

/**
 * Local, explainable, rules-first scam/phishing/fake-opportunity detector.
 *
 * Deliberately NOT an ML model for v1 (per the MVP scope): regex/keyword
 * rules are fast, run with zero model weights to ship, and are easy for the
 * user to audit and extend themselves in this one file. A learned
 * classifier can be layered on top later without changing this contract.
 *
 * This NEVER fetches, resolves, or follows any URL it finds. It only
 * pattern-matches on the literal text, which is the whole point: a scam
 * link should never be given the chance to execute or redirect.
 */
object ScamHeuristics {

    // --- Fake internship / "job" scam patterns -----------------------------
    private val fakeOpportunityPhrases = listOf(
        Regex("""paid\s+internship.{0,40}(dm|message|whatsapp)""", RegexOption.IGNORE_CASE),
        Regex("""earn\s+(up\s+to\s+)?[₹$€]\s?\d+[,\d]*\s*(per|/)\s*(day|week|hour)""", RegexOption.IGNORE_CASE),
        Regex("""work\s+from\s+home.{0,30}no\s+experience.{0,30}(earn|salary|income)""", RegexOption.IGNORE_CASE),
        Regex("""registration\s+fee|security\s+deposit.{0,20}(job|internship|training)""", RegexOption.IGNORE_CASE),
        Regex("""limited\s+seats.{0,30}(internship|course|batch)""", RegexOption.IGNORE_CASE),
        Regex("""guaranteed\s+(job|placement|selection)""", RegexOption.IGNORE_CASE),
        Regex("""certificate\s+\+\s+stipend|stipend\s+up\s*to""", RegexOption.IGNORE_CASE),
        Regex("""join\s+(our\s+)?(telegram|whatsapp)\s+(group|channel)""", RegexOption.IGNORE_CASE),
        Regex("""pay\s+(a\s+)?(small\s+)?(fee|amount).{0,30}(job|internship|offer\s+letter)""", RegexOption.IGNORE_CASE),
        Regex("""offer\s+letter.{0,30}(fee|payment)""", RegexOption.IGNORE_CASE),
        Regex("""(like|rate|review)\s+(youtube\s+)?(videos?|products?).{0,30}(earn|paid|income)\b""", RegexOption.IGNORE_CASE)
    )

    // --- Urgency / pressure language (common to most scam categories) -----
    private val urgencyPhrases = listOf(
        Regex("""only\s+\d+\s+(spots?|seats?|slots?)\s+left""", RegexOption.IGNORE_CASE),
        Regex("""offer\s+ends\s+(today|tonight|in\s+\d+\s+hours?)""", RegexOption.IGNORE_CASE),
        Regex("""dm\s+(me\s+)?(now|asap|immediately)\s+for\s+details""", RegexOption.IGNORE_CASE),
        Regex("""act\s+fast|hurry\s+up.{0,20}(offer|deal)""", RegexOption.IGNORE_CASE)
    )

    // --- Financial / crypto scam patterns ----------------------------------
    private val financialScamPhrases = listOf(
        Regex("""double\s+your\s+(money|investment|crypto)""", RegexOption.IGNORE_CASE),
        Regex("""guaranteed\s+(returns?|profit)""", RegexOption.IGNORE_CASE),
        Regex("""invest\s+[₹$€]\s?\d+.{0,20}get\s+[₹$€]\s?\d+""", RegexOption.IGNORE_CASE),
        Regex("""binary\s+trading|forex\s+signal(s)?\s+group""", RegexOption.IGNORE_CASE)
    )

    // --- Link/domain red flags ---------------------------------------------
    // Shorteners aren't scams by themselves, but combined with any phrase
    // list above they meaningfully raise the score, since they hide the
    // real destination.
    private val suspiciousShorteners = setOf(
        "bit.ly", "tinyurl.com", "t.co", "cutt.ly", "is.gd", "rb.gy", "shorturl.at"
    )

    // Known-brand impersonation: a link whose visible text claims a brand
    // but whose actual host doesn't match it.
    private val impersonableBrands = mapOf(
        "instagram" to setOf("instagram.com"),
        "youtube" to setOf("youtube.com", "youtu.be"),
        "google" to setOf("google.com", "accounts.google.com"),
        "microsoft" to setOf("microsoft.com", "office.com"),
        "amazon" to setOf("amazon.com", "amazon.in")
    )

    /**
     * @param strictness 0.0 (only cover near-certain scams) to 1.0 (cover
     *   on the faintest signal). Defaults to a middle-ground threshold of
     *   0.35 when the caller has no profile handy (e.g. unit tests).
     */
    fun evaluate(item: FeedItem, strictness: Double = 0.5): FilterVerdict {
        val text = item.text
        var score = 0.0
        val reasons = mutableListOf<String>()

        fun hits(patterns: List<Regex>, weight: Double, label: String) {
            val count = patterns.count { it.containsMatchIn(text) }
            if (count > 0) {
                score += weight * count
                reasons += label
            }
        }

        hits(fakeOpportunityPhrases, weight = 0.4, label = "fake-internship/job pattern")
        hits(urgencyPhrases, weight = 0.2, label = "urgency/pressure language")
        hits(financialScamPhrases, weight = 0.45, label = "unrealistic-returns pattern")

        for (url in item.urls) {
            val host = hostOf(url) ?: continue
            if (suspiciousShorteners.contains(host)) {
                score += 0.15
                reasons += "shortened/obscured link"
            }
            val claimedBrand = impersonableBrands.keys.firstOrNull { brand ->
                text.contains(brand, ignoreCase = true)
            }
            if (claimedBrand != null) {
                val allowedHosts = impersonableBrands.getValue(claimedBrand)
                if (allowedHosts.none { host == it || host.endsWith(".$it") }) {
                    score += 0.5
                    reasons += "link doesn't match the \"$claimedBrand\" it names"
                }
            }
        }

        score = score.coerceIn(0.0, 1.0)

        // Threshold slides from 0.55 (strictness=0) down to 0.15
        // (strictness=1), and sits intentionally lower than the relevance
        // filter's at the same strictness: the brief asks for a
        // flagging-for-review bias here, since a false positive just means
        // the user taps "show anyway" once, but a false negative lets a
        // scam through.
        val threshold = 0.55 - (0.4 * strictness.coerceIn(0.0, 1.0))
        val shouldCover = score >= threshold

        return FilterVerdict(
            shouldCover = shouldCover,
            category = FilterCategory.SCAM,
            reason = if (reasons.isEmpty()) "No scam pattern matched" else reasons.distinct().joinToString(", "),
            score = score
        )
    }

    private fun hostOf(raw: String): String? = try {
        val normalized = if (raw.contains("://")) raw else "http://$raw"
        URI(normalized).host?.lowercase()?.removePrefix("www.")
    } catch (_: Exception) {
        null
    }
}
