package com.nishant.sieve.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.nishant.sieve.data.AuditEntry
import com.nishant.sieve.data.AuditLogStore
import com.nishant.sieve.data.InterestProfileStore
import com.nishant.sieve.filter.RelevanceFilter
import com.nishant.sieve.filter.ScamHeuristics
import com.nishant.sieve.model.FeedItem
import com.nishant.sieve.model.FilterCategory
import com.nishant.sieve.model.SourceApp

/**
 * The whole pipeline lives here: new accessibility event -> extract items
 * from the current window -> score each one -> cover the ones that fail
 * either filter -> log the decision locally.
 *
 * Scoped by accessibility_service_config.xml to ONLY receive events from
 * com.instagram.android and com.google.android.youtube. It is not possible
 * for this service to see or act on any other app.
 */
class SieveAccessibilityService : AccessibilityService() {

    private lateinit var overlayManager: OverlayManager
    private lateinit var profileStore: InterestProfileStore
    private lateinit var auditLogStore: AuditLogStore

    override fun onServiceConnected() {
        super.onServiceConnected()
        overlayManager = OverlayManager(this)
        profileStore = InterestProfileStore(this)
        auditLogStore = AuditLogStore(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val packageName = event?.packageName?.toString() ?: return
        val source = when (packageName) {
            "com.instagram.android" -> SourceApp.INSTAGRAM
            "com.google.android.youtube" -> SourceApp.YOUTUBE
            else -> return
        }

        val root = rootInActiveWindow ?: return
        val profile = profileStore.load()

        val items: List<FeedItem> = try {
            FeedItemExtractor.extract(root, source)
        } catch (_: Exception) {
            // Never let a malformed/unexpected node tree crash the host
            // app's UI thread via this service.
            emptyList()
        }

        val presentKeys = mutableSetOf<String>()

        for (item in items) {
            presentKeys += item.dedupeKey

            // Scam check first: it's the higher-stakes category and should
            // win if both filters would otherwise disagree.
            val scamVerdict = ScamHeuristics.evaluate(item, profile.scamStrictness)

            if (scamVerdict.shouldCover) {
                cover(item, FilterCategory.SCAM, scamVerdict.reason, scamVerdict.score, source)
                continue
            }

            val relevanceVerdict = RelevanceFilter.evaluate(item, profile)
            if (relevanceVerdict.shouldCover) {
                cover(item, FilterCategory.RELEVANCE, relevanceVerdict.reason, relevanceVerdict.score, source)
            }
        }

        overlayManager.pruneStale(presentKeys)
    }

    private fun cover(
        item: FeedItem,
        category: FilterCategory,
        reason: String,
        score: Double,
        source: SourceApp
    ) {
        overlayManager.showCover(
            key = item.dedupeKey,
            bounds = item.screenBounds,
            category = category,
            reason = reason,
            onRevealTapped = {
                auditLogStore.append(
                    AuditEntry(
                        timestampMillis = System.currentTimeMillis(),
                        source = source.name,
                        category = category.name,
                        reason = "$reason (user tapped show-anyway)",
                        score = score,
                        textPreview = item.text.take(80),
                        markedIncorrect = true
                    )
                )
            }
        )
        auditLogStore.append(
            AuditEntry(
                timestampMillis = System.currentTimeMillis(),
                source = source.name,
                category = category.name,
                reason = reason,
                score = score,
                textPreview = item.text.take(80)
            )
        )
    }

    override fun onInterrupt() {
        overlayManager.clearAll()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::overlayManager.isInitialized) overlayManager.clearAll()
    }
}
