package com.smartscanner.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveTest {
    private val now = 1_800_000_000_000L

    @Test fun noHistoryKeepsFreshScore() {
        val a = AdaptiveEngine.adjust(70, null, now)
        assertEquals(70, a.score); assertEquals(Reason.NO_HISTORY, a.reason)
    }

    @Test fun repeatedSuccessRaisesScore() {
        var e = HistoryEntry("loc:x")
        repeat(6) { e = e.record(true, 90, now) }
        val a = AdaptiveEngine.adjust(60, e, now)
        assertTrue(a.score > 60)
    }

    @Test fun repeatedFailureLowersScore() {
        var e = HistoryEntry("loc:x")
        repeat(6) { e = e.record(false, 0, now) }
        val a = AdaptiveEngine.adjust(80, e, now)
        assertTrue(a.score < 80)
        assertEquals(Reason.HISTORY_WEAK, a.reason)
    }

    @Test fun oldHistoryDecays() {
        var e = HistoryEntry("loc:x")
        repeat(6) { e = e.record(true, 95, now - 120L * 86_400_000L) }
        val a = AdaptiveEngine.adjust(50, e, now)
        assertTrue(a.score <= 55)
    }

    @Test fun predictBestNeedsHistory() {
        assertNull(AdaptiveEngine.predictBest(listOf(HistoryEntry("a")), now))
        var good = HistoryEntry("loc:good"); repeat(4) { good = good.record(true, 90, now) }
        var bad = HistoryEntry("loc:bad"); repeat(4) { bad = bad.record(false, 0, now) }
        assertEquals("loc:good", AdaptiveEngine.predictBest(listOf(bad, good), now)?.key)
    }

    @Test fun serializationRoundTrip() {
        var e = HistoryEntry("combo:Stealth-443-TLS"); e = e.record(true, 88, now)
        val back = AdaptiveEngine.deserialize(AdaptiveEngine.serialize(listOf(e)))
        assertEquals(1, back["combo:Stealth-443-TLS"]?.attempts)
        assertEquals(1, back["combo:Stealth-443-TLS"]?.successes)
    }

    @Test fun bilingualStringsAndDigits() {
        assertEquals("۱۲۳", Strings(true).num(123))
        assertEquals("123", Strings(false).num(123))
        assertTrue(Strings(true).guideSteps.size == 4)
        assertTrue(Strings(false).guideSteps.size == 4)
        assertTrue(Locations.all.all { it.countryEn.isNotEmpty() && it.noteEn.isNotEmpty() })
        assertTrue(Combos.all.all { it.noteEn.isNotEmpty() })
    }
}
