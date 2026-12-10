package com.nishant.sieve.model

import android.graphics.Rect

/** Which app a detected item came from. */
enum class SourceApp { INSTAGRAM, YOUTUBE }

/**
 * A single feed entry (a post, reel, or video) extracted from the live
 * accessibility node tree of Instagram or YouTube. This never leaves the
 * process: it exists only long enough to be scored and, if needed, have an
 * overlay drawn over its [screenBounds].
 */
data class FeedItem(
    val source: SourceApp,
    /** All visible text found inside this item's node subtree: caption,
     *  username, hashtags, button labels, etc. Concatenated and lightly
     *  normalized; not stored anywhere, just scored in memory. */
    val text: String,
    /** Any link-shaped strings found in [text] (raw, not yet validated). */
    val urls: List<String>,
    /** Where this item currently sits on screen, so the overlay can be
     *  positioned over exactly it and nothing else. */
    val screenBounds: Rect,
    /** A loose stable-ish key (hash of text + bounds quadrant) used only to
     *  avoid re-flagging the exact same visible item every accessibility
     *  tick; not persisted. */
    val dedupeKey: String
)
