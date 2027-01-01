package com.smartscanner.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationRankingTest {
    @Test fun unreachableScoresZero() {
        assertEquals(0, LocationRanking.likelihood(false, 50, 0, 100))
        assertEquals("بدون پاسخ", LocationRanking.badge(0))
    }

    @Test fun nearFastLocationBeatsFarSlowOne() {
        val near = LocationRanking.likelihood(true, 70, 0, 90)
        val far = LocationRanking.likelihood(true, 600, 3, 90)
        assertTrue(near > far)
        assertTrue(near >= 80)
    }

    @Test fun weakProtocolPathCapsLikelihood() {
        val strong = LocationRanking.likelihood(true, 80, 1, 100)
        val weak = LocationRanking.likelihood(true, 80, 1, 0)
        assertTrue(strong > weak)
    }

    @Test fun rankPutsMostEvidenceFirstNotDistance() {
        val a = LocationResult(Locations.all[0], true, 50, 90, 2, 4, 1)
        val b = LocationResult(Locations.all[1], true, 200, 40, 4, 4, 2)
        val c = LocationResult(Locations.all[2], false, null, 0, 0, 4, 0)
        assertEquals(listOf(b, a, c), LocationRanking.rank(listOf(a, c, b)))
    }

    @Test fun gradeNeedsRealSuccesses() {
        assertEquals(EvidenceGrade.UNKNOWN,
            LocationResult(Locations.all[0], false, null, 0, 0, 4, 0).grade)
        assertEquals(EvidenceGrade.WEAK,
            LocationResult(Locations.all[0], false, 50, 0, 1, 4, 1).grade)
        assertEquals(EvidenceGrade.STRONG,
            LocationResult(Locations.all[0], true, 50, 80, 4, 4, 2).grade)
    }

    @Test fun everyLocationHasTwoProbeHosts() {
        assertTrue(Locations.all.all { it.probeHost.isNotEmpty() && it.probeHost2.isNotEmpty() })
    }

    @Test fun locationsCoverExpectedCountries() {
        val hosts = Locations.all.map { it.probeHost }.toSet()
        assertTrue(hosts.containsAll(setOf(
            "nl.archive.ubuntu.com", "de.archive.ubuntu.com", "gb.archive.ubuntu.com",
            "tr.archive.ubuntu.com", "ae.archive.ubuntu.com", "ca.archive.ubuntu.com"
        )))
        assertTrue(Locations.all.size >= 12)
    }
}
