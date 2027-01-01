package com.smartscanner.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecommendationTest {
    private fun result(protocol: String, port: Int, evidence: Evidence, score: Int = 80): ScanResult {
        val combo = Combos.all.first { it.protocol == protocol && it.port == port }
        return ScanResult(combo, evidence == Evidence.CONFIRMED,
            if (evidence == Evidence.CONFIRMED) 100 else null, "", score, "", evidence)
    }

    private fun loc(likelihood: Int = 70): LocationResult =
        LocationResult(Locations.all[0], true, 90, likelihood, 3, 3)

    @Test fun tlsConfirmedRecommendsStealth443WithCountry() {
        val rec = RecommendationEngine.recommend(
            listOf(result("Stealth", 443, Evidence.CONFIRMED)),
            listOf(loc()), AcState.ON)
        assertEquals("Stealth", rec.protocol)
        assertEquals(443, rec.port)
        assertEquals(AcMode.STEALTH_443, rec.mode)
        assertEquals(Locations.all[0], rec.location!!.location)
    }

    @Test fun udpSilenceNeverRecommendsCountry() {
        val rec = RecommendationEngine.recommend(
            listOf(result("WireGuard", 443, Evidence.INCONCLUSIVE, 10),
                result("Stealth", 443, Evidence.FAILED, 0)),
            listOf(loc()), AcState.OFF)
        assertNull(rec.location)
        assertEquals(Confidence.LOW, rec.confidence)
        assertEquals(AcMode.TURN_ON_AND_TRY, rec.mode)
    }

    @Test fun nothingAnsweredIsHonestNone() {
        val rec = RecommendationEngine.recommend(
            listOf(result("Stealth", 443, Evidence.FAILED, 0)),
            emptyList(), AcState.UNKNOWN)
        assertNull(rec.location)
        assertEquals(Confidence.NONE, rec.confidence)
    }

    @Test fun tcpOnlySuggestsLargeTlsSni() {
        val rec = RecommendationEngine.recommend(
            listOf(result("Stealth", 443, Evidence.FAILED, 0),
                result("OpenVPN", 443, Evidence.CONFIRMED)),
            listOf(loc()), AcState.ON)
        assertEquals(AcMode.LARGE_TLS_SNI, rec.mode)
        assertEquals(Confidence.LOW, rec.confidence)
    }

    @Test fun udpDnsConfirmedSuggestsAmneziaIran() {
        val rec = RecommendationEngine.recommend(
            listOf(result("Stealth", 443, Evidence.FAILED, 0),
                result("WireGuard", 53, Evidence.CONFIRMED)),
            listOf(loc()), AcState.ON)
        assertEquals("WireGuard", rec.protocol)
        assertEquals(53, rec.port)
        assertEquals(AcMode.AMNEZIA_IRAN, rec.mode)
    }

    @Test fun noConfirmedProtocolCapsLocationLikelihood() {
        val capped = LocationRanking.likelihood(true, 70, 0, 0, 3, 3)
        assertTrue(capped <= 35)
        val confirmed = LocationRanking.likelihood(true, 70, 0, 90, 3, 3)
        assertTrue(confirmed > capped)
    }

    @Test fun oneLuckyHandshakeScoresBelowThree() {
        val lucky = LocationRanking.likelihood(true, 70, 0, 90, 1, 3)
        val solid = LocationRanking.likelihood(true, 70, 0, 90, 3, 3)
        assertTrue(lucky < solid)
    }

    @Test fun tcpAndDnsScoresCappedBelowTls() {
        assertTrue(Ranking.score(true, 10, Transport.TCP) <= 75)
        assertTrue(Ranking.score(true, 10, Transport.UDP_DNS) <= 65)
        assertEquals(100, Ranking.score(true, 10, Transport.TLS))
    }

    @Test fun tunnelSuccessNeedsHandshakeTrafficAndHttps() {
        val now = 1_000_000_000L
        assertEquals(HandshakeVerdict.NO_TRAFFIC,
            TunnelSuccess.evaluate(now - 1000, now, 0, 148, null))
        assertEquals(HandshakeVerdict.HTTPS_FAILED,
            TunnelSuccess.evaluate(now - 1000, now, 5000, 500, false))
        assertEquals(HandshakeVerdict.CONNECTED,
            TunnelSuccess.evaluate(now - 1000, now, 5000, 500, true))
        assertTrue(TunnelSuccess.dropped(now - 600_000, now, 0))
    }

    @Test fun calibratedProbeOrderAndHighUdpWarning() {
        assertEquals("WStunnel", Combos.all[0].protocol)
        assertEquals(443, Combos.all[0].port)
        assertTrue(Combos.isHighUdpPort(
            Combos.all.first { it.protocol == "WireGuard" && it.port == 51820 }))
        assertTrue(!Combos.isHighUdpPort(
            Combos.all.first { it.protocol == "WireGuard" && it.port == 443 }))
    }

    @Test fun nearLocationBeatsFarUsa() {
        val usa = LocationResult(Locations.all.first { it.code == "US" }, true, 200, 75, 3, 3)
        val tr = LocationResult(Locations.all.first { it.code == "TR" }, true, 120, 65, 3, 3)
        val rec = RecommendationEngine.recommend(
            listOf(result("Stealth", 443, Evidence.CONFIRMED)),
            listOf(usa, tr), AcState.ON)
        assertEquals("TR", rec.location!!.location.code)
    }
}
