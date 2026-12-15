package com.nishant.sieve.filter

import android.graphics.Rect
import com.nishant.sieve.model.FeedItem
import com.nishant.sieve.model.SourceApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScamHeuristicsTest {

    private fun item(text: String, urls: List<String> = emptyList()) =
        FeedItem(SourceApp.INSTAGRAM, text, urls, Rect(), "k")

    @Test
    fun fakeInternshipWithPressureIsCovered() {
        val v = ScamHeuristics.evaluate(item("Paid internship! DM now for details"))
        assertTrue(v.shouldCover)
        assertTrue(v.reason.contains("fake-internship"))
    }

    @Test
    fun unrealisticReturnsAreCovered() {
        assertTrue(ScamHeuristics.evaluate(item("Double your money with guaranteed returns")).shouldCover)
    }

    @Test
    fun benignPostIsNotCovered() {
        val v = ScamHeuristics.evaluate(item("Great sunset hike today with friends"))
        assertFalse(v.shouldCover)
        assertEquals(0.0, v.score, 0.0)
    }

    @Test
    fun linkThatDoesNotMatchNamedBrandIsCovered() {
        val v = ScamHeuristics.evaluate(
            item("Log in to your Instagram account to verify", listOf("http://insta-verify.xyz/login"))
        )
        assertTrue(v.shouldCover)
        assertTrue(v.reason.contains("instagram"))
    }

    @Test
    fun genuineBrandLinkIsNotCovered() {
        val v = ScamHeuristics.evaluate(
            item("Log in to your Instagram account to verify", listOf("https://www.instagram.com/accounts/login"))
        )
        assertFalse(v.shouldCover)
    }

    @Test
    fun shortenerAloneStaysBelowDefaultThreshold() {
        assertFalse(ScamHeuristics.evaluate(item("check this out", listOf("https://bit.ly/abc"))).shouldCover)
    }

    @Test
    fun strictnessMovesTheThreshold() {
        val weak = item("Act fast on this deal!") // urgency only, score 0.2
        assertFalse(ScamHeuristics.evaluate(weak, strictness = 0.0).shouldCover)
        assertTrue(ScamHeuristics.evaluate(weak, strictness = 1.0).shouldCover)
    }

    @Test
    fun malformedUrlFailsClosedWithoutThrowing() {
        val v = ScamHeuristics.evaluate(item("hello there", listOf("ht!tp://%%")))
        assertFalse(v.shouldCover)
    }

    @Test
    fun telegramIncomeGroupIsCovered() {
        assertTrue(ScamHeuristics.evaluate(item("Join our Telegram group for daily income tips")).shouldCover)
    }

    @Test
    fun feeForOfferLetterIsCovered() {
        assertTrue(ScamHeuristics.evaluate(item("Pay a small fee to confirm your internship offer letter")).shouldCover)
    }

    @Test
    fun likeVideosTaskScamIsCovered() {
        assertTrue(ScamHeuristics.evaluate(item("Like videos and earn money daily")).shouldCover)
    }

    @Test
    fun earnedInOrdinaryProseIsNotCovered() {
        assertFalse(ScamHeuristics.evaluate(item("I like videos about chess and earned a medal")).shouldCover)
    }

    @Test
    fun ordinaryClubInviteIsNotCovered() {
        assertFalse(ScamHeuristics.evaluate(item("Join our chess club meetup this Sunday")).shouldCover)
    }
}
