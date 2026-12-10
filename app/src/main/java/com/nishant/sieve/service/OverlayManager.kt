package com.nishant.sieve.service

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Rect
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.nishant.sieve.model.FilterCategory

/**
 * Draws (and removes) the cover views placed over feed items the filters
 * flagged, using TYPE_ACCESSIBILITY_OVERLAY windows - the window type an
 * AccessibilityService is allowed to add without needing the separate
 * "draw over other apps" system permission grant flow.
 *
 * One overlay view per currently-covered item, keyed by the item's
 * dedupeKey, so a later accessibility tick can remove exactly the right one
 * (e.g. once the user scrolls past it, or taps "show anyway").
 */
class OverlayManager(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val activeOverlays = mutableMapOf<String, android.view.View>()

    fun showCover(
        key: String,
        bounds: Rect,
        category: FilterCategory,
        reason: String,
        onRevealTapped: () -> Unit
    ) {
        if (activeOverlays.containsKey(key)) return // already covered

        val label = TextView(context).apply {
            text = when (category) {
                FilterCategory.SCAM -> "⚠ Possibly a scam: $reason"
                FilterCategory.RELEVANCE -> "Filtered (not your interests): $reason"
            }
            setTextColor(Color.WHITE)
            textSize = 13f
            setPadding(24, 16, 24, 8)
        }
        val revealButton = Button(context).apply {
            text = "Show anyway"
            setOnClickListener {
                onRevealTapped()
                hideCover(key)
            }
        }
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(
                if (category == FilterCategory.SCAM) Color.parseColor("#CC8B0000")
                else Color.parseColor("#CC333333")
            )
            addView(label)
            addView(revealButton)
        }

        val params = WindowManager.LayoutParams(
            bounds.width(),
            bounds.height(),
            bounds.left,
            bounds.top,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }

        windowManager.addView(container, params)
        activeOverlays[key] = container
    }

    fun hideCover(key: String) {
        activeOverlays.remove(key)?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
    }

    /** Remove every overlay whose key is not in [stillPresentKeys] - called
     *  each accessibility tick so covers for items that scrolled off screen
     *  (or were never re-detected) don't linger forever. */
    fun pruneStale(stillPresentKeys: Set<String>) {
        val stale = activeOverlays.keys.filter { it !in stillPresentKeys }
        stale.forEach { hideCover(it) }
    }

    fun clearAll() {
        activeOverlays.keys.toList().forEach { hideCover(it) }
    }
}
