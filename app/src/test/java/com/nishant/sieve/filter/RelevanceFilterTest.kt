package com.nishant.sieve.filter

import android.graphics.Rect
import com.nishant.sieve.data.InterestProfile
import com.nishant.sieve.model.FeedItem
import com.nishant.sieve.model.SourceApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RelevanceFilterTest {

    private fun item(text: String) = FeedItem(SourceApp.YOUTUBE, text, emptyList(), Rect(), "k")

    @Test
    fun emptyTextNeverBlocks() {
        val v = RelevanceFilter.evaluate(item(""), InterestProfile(notInterestedTags = listOf("crypto")))
        assertFalse(v.shouldCover)
        assertEquals("No text to evaluate", v.reason)
    }

    @Test
    fun noSignalDoesNotBlock() {
        val v = RelevanceFilter.evaluate(item("random cooking video"), InterestProfile(interestedTags = listOf("chess")))
        assertFalse(v.shouldCover)
    }

    @Test
    fun notInterestedTopicIsCovered() {
        val v = RelevanceFilter.evaluate(
            item("Best crypto trading signals"),
            InterestProfile(notInterestedTags = listOf("crypto trading"))
        )
        assertTrue(v.shouldCover)
        assertTrue(v.reason.startsWith("Matches topics you marked not interested in"))
    }

    @Test
    fun interestingTopicIsKept() {
        val v = RelevanceFilter.evaluate(item("chess opening tips"), InterestProfile(interestedTags = listOf("chess")))
        assertFalse(v.shouldCover)
    }

    @Test
    fun evenSignalsAreNotCoveredAtDefaultStrictness() {
        val p = InterestProfile(interestedTags = listOf("chess"), notInterestedTags = listOf("crypto"))
        assertFalse(RelevanceFilter.evaluate(item("chess crypto"), p).shouldCover)
    }

    @Test
    fun strictnessZeroNeverCoversAndOneCoversEvenSignals() {
        val base = InterestProfile(interestedTags = listOf("chess"), notInterestedTags = listOf("crypto"))
        assertFalse(RelevanceFilter.evaluate(item("crypto"), base.copy(relevanceStrictness = 0.0)).shouldCover)
        assertTrue(RelevanceFilter.evaluate(item("chess crypto"), base.copy(relevanceStrictness = 1.0)).shouldCover)
    }

    @Test
    fun learnedNegativeTermCovers() {
        val v = RelevanceFilter.evaluate(
            item("celebrity drama"),
            InterestProfile(learnedNegativeTerms = mapOf("drama" to 0.6))
        )
        assertTrue(v.shouldCover)
        assertEquals("Learned-term match", v.reason)
    }
}
