package com.nishant.sieve.service

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import com.nishant.sieve.model.FeedItem
import com.nishant.sieve.model.SourceApp
import java.security.MessageDigest

/**
 * Turns a live AccessibilityNodeInfo tree from Instagram or YouTube into a
 * list of [FeedItem]s.
 *
 * IMPORTANT / NOT YET CALIBRATED: Instagram and YouTube do not publish
 * their internal view hierarchies, and both change resource IDs across
 * app versions and A/B tests. The heuristic below (cluster text nodes
 * inside the nearest scrollable ancestor, one cluster per feed item) is a
 * reasonable generic starting point, but it WILL need tuning against the
 * actual versions of the two apps installed on your phone before it
 * reliably finds one-item-per-post boundaries.
 *
 * To calibrate: enable Developer Options > "Layout Bounds", or pull a
 * `uiautomator dump` while a feed is open, and look at the real
 * resource-id / className values Instagram and YouTube use for a single
 * post/reel/short container (they're usually a RecyclerView/ViewPager2
 * child with a stable-ish resource-id even when wording around it
 * changes). Add those IDs to [itemContainerIdHints] below rather than
 * rewriting the traversal logic.
 */
object FeedItemExtractor {

    /** Resource-id suffixes that, when matched, mark a node as "this is one
     *  whole feed item" rather than part of the generic text-clustering
     *  fallback. Empty for now - fill in once calibrated against a real
     *  device per the note above. */
    private val itemContainerIdHints: Map<SourceApp, Set<String>> = mapOf(
        SourceApp.INSTAGRAM to emptySet(),
        SourceApp.YOUTUBE to emptySet()
    )

    private val urlPattern = Regex(
        """(https?://\S+|www\.\S+\.\S+|\S+\.(com|in|net|org|co|io|me|link|xyz)\b\S*)""",
        RegexOption.IGNORE_CASE
    )

    fun extract(root: AccessibilityNodeInfo, source: SourceApp): List<FeedItem> {
        val containers = findItemContainers(root, source)
        return containers.mapNotNull { node -> buildFeedItem(node, source) }
    }

    private fun findItemContainers(
        root: AccessibilityNodeInfo,
        source: SourceApp
    ): List<AccessibilityNodeInfo> {
        val hints = itemContainerIdHints[source].orEmpty()
        val found = mutableListOf<AccessibilityNodeInfo>()

        fun walk(node: AccessibilityNodeInfo?) {
            if (node == null) return
            val resId = node.viewIdResourceName
            val matchesHint = hints.isNotEmpty() && resId != null && hints.any { resId.endsWith(it) }
            if (matchesHint) {
                found += node
                return // don't descend further into a matched item
            }
            for (i in 0 until node.childCount) {
                walk(node.getChild(i))
            }
        }
        walk(root)

        if (found.isNotEmpty()) return found

        // Fallback (no calibrated hints yet): treat each visible direct child
        // of the main feed list as one item. The main list is the scrollable
        // node with the largest on-screen area, so a small horizontal strip
        // (YouTube's filter chips, Instagram's stories tray) is not mistaken
        // for the feed. Crude, but it lets the pipeline run end to end until
        // per-app IDs are calibrated on a real device.
        val scrollable = findMainScrollable(root) ?: return emptyList()
        return (0 until scrollable.childCount)
            .mapNotNull { scrollable.getChild(it) }
            .filter { it.isVisibleToUser }
    }

    private fun findMainScrollable(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var best: AccessibilityNodeInfo? = null
        var bestArea = 0L
        val rect = Rect()

        fun walk(node: AccessibilityNodeInfo?) {
            if (node == null) return
            if (node.isScrollable) {
                node.getBoundsInScreen(rect)
                val area = rect.width().toLong() * rect.height().toLong()
                if (area > bestArea) {
                    best = node
                    bestArea = area
                }
            }
            for (i in 0 until node.childCount) walk(node.getChild(i))
        }
        walk(root)
        return best
    }

    private fun buildFeedItem(node: AccessibilityNodeInfo, source: SourceApp): FeedItem? {
        val textBuilder = StringBuilder()
        collectText(node, textBuilder)
        val text = textBuilder.toString().trim()
        if (text.isEmpty()) return null

        val bounds = Rect()
        node.getBoundsInScreen(bounds)
        if (bounds.isEmpty) return null

        val urls = urlPattern.findAll(text).map { it.value }.toList()
        val dedupeKey = sha256("${source.name}|${bounds.left},${bounds.top}|${text.take(120)}")

        return FeedItem(
            source = source,
            text = text,
            urls = urls,
            screenBounds = Rect(bounds),
            dedupeKey = dedupeKey
        )
    }

    private fun collectText(node: AccessibilityNodeInfo?, into: StringBuilder) {
        if (node == null) return
        node.text?.let { into.append(it).append(' ') }
        node.contentDescription?.let { into.append(it).append(' ') }
        for (i in 0 until node.childCount) {
            collectText(node.getChild(i), into)
        }
    }

    private fun sha256(input: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray())
            .joinToString("") { "%02x".format(it) }
            .take(16)
}
