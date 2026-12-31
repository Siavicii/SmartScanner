package com.smartscanner.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RankingTest {
    @Test fun failedProbeScoresZero() {
        assertEquals(0, Ranking.score(false, 10, Transport.TLS))
        assertEquals(0, Ranking.score(true, null, Transport.TLS))
    }
    @Test fun fastTlsScoresHighest() {
        assertEquals(100, Ranking.score(true, 50, Transport.TLS))
        assertTrue(Ranking.score(true, 50, Transport.TLS) > Ranking.score(true, 900, Transport.TLS))
    }
    @Test fun udpScoreIsCappedBecauseSilenceIsInconclusive() {
        assertTrue(Ranking.score(true, 10, Transport.UDP) <= 60)
    }
    @Test fun rankPutsBestFirst() {
        val a = ScanResult(Combos.all[0], true, 900, "", 35)
        val b = ScanResult(Combos.all[1], true, 60, "", 100)
        val c = ScanResult(Combos.all[2], false, null, "", 0)
        assertEquals(listOf(b, a, c), Ranking.rank(listOf(a, c, b)))
    }
    @Test fun combosCoverWindscribeProtocols() {
        val protocols = Combos.all.map { it.protocol }.toSet()
        assertTrue(protocols.containsAll(setOf("WireGuard", "IKEv2", "Stealth", "WStunnel", "OpenVPN")))
    }
}
