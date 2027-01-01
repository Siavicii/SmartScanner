package com.smartscanner.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.Base64

class WgConfigTest {
    private fun key(seed: Int): String =
        Base64.getEncoder().encodeToString(ByteArray(32) { (it + seed).toByte() })

    private fun sample(endpoint: String = "nl-ams.windscribe.example:443") = """
        [Interface]
        PrivateKey = ${key(1)}
        Address = 10.20.30.40/32, fd00::1/128
        DNS = 10.255.255.1
        MTU = 1280

        [Peer]
        PublicKey = ${key(2)}
        PresharedKey = ${key(3)}
        AllowedIPs = 0.0.0.0/0, ::/0
        Endpoint = $endpoint
        PersistentKeepalive = 25
    """.trimIndent()

    @Test fun parsesWindscribeStyleConfig() {
        val info = WgConfig.parse(sample())
        assertEquals(2, info.addresses.size)
        assertEquals(listOf("10.255.255.1"), info.dnsServers)
        assertEquals(1280, info.mtu)
        assertEquals(1, info.peers.size)
        assertEquals("nl-ams.windscribe.example", info.firstPeer!!.endpointHost)
        assertEquals(443, info.firstPeer!!.endpointPort)
        assertEquals(25, info.firstPeer!!.persistentKeepalive)
    }

    @Test fun rejectsMissingPrivateKey() {
        try {
            WgConfig.parse(sample().replace(Regex("PrivateKey = .*"), ""))
            fail("expected rejection")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("PrivateKey"))
        }
    }

    @Test fun rejectsBadPeerKeyAndMissingEndpoint() {
        try {
            WgConfig.parse(sample().replace(key(2), "not-a-key"))
            fail("expected rejection")
        } catch (e: IllegalArgumentException) { /* ok */ }
        try {
            WgConfig.parse(sample(endpoint = "no-port"))
            fail("expected rejection")
        } catch (e: IllegalArgumentException) { /* ok */ }
    }

    @Test fun splitModesAreExclusive() {
        val apps = setOf("a.b", "c.d")
        assertEquals(emptySet<String>() to emptySet<String>(), WgConfig.splitApps(SplitMode.ALL, apps))
        assertEquals(apps to emptySet<String>(), WgConfig.splitApps(SplitMode.ONLY_SELECTED, apps))
        assertEquals(emptySet<String>() to apps, WgConfig.splitApps(SplitMode.EXCEPT_SELECTED, apps))
    }

    @Test fun endpointCountryGuess() {
        assertEquals("NL", WgConfig.endpointCountryCode("nl-ams.example.com"))
        assertEquals("AE", WgConfig.endpointCountryCode("ae-dxb.example.com"))
        assertEquals(null, WgConfig.endpointCountryCode("server1.example.com"))
    }

    @Test fun vpnGuideExistsInBothLanguages() {
        assertTrue(Strings(true).vpnSteps.size >= 3)
        assertTrue(Strings(false).vpnSteps.size >= 3)
    }

    @Test fun configGuideNamesDubaiThenIstanbul() {
        // Verified live on windscribe.com: city names, no country label.
        for (s in listOf(Strings(true), Strings(false))) {
            val steps = s.vpnSteps.joinToString(" ")
            assertTrue(steps.contains("Dubai - Khalifa"))
            assertTrue(steps.contains("Istanbul - Lygos"))
            assertTrue(steps.indexOf("Dubai - Khalifa") < steps.indexOf("Istanbul - Lygos"))
            assertTrue(steps.contains("65142") || steps.contains("۶۵۱۴۲"))
            assertTrue(s.wgLocationsNote.contains("Dubai - Khalifa"))
            assertTrue(s.vpnHighPortWarning(65142).contains("Dubai - Khalifa"))
            assertTrue(s.wgSuggestedConfig("Dubai - Khalifa").contains("123") ||
                s.wgSuggestedConfig("Dubai - Khalifa").contains("۱۲۳"))
        }
    }

    @Test fun parsesConfigWithBomAndCrlf() {
        val info = WgConfig.parse("\uFEFF" + sample().replace("\n", "\r\n"))
        assertEquals(443, info.firstPeer!!.endpointPort)
    }

    @Test fun rejectsBadEndpointPortAndAllowedIps() {
        try { WgConfig.parse(sample(endpoint = "host.example:99999")); fail("port") }
        catch (e: IllegalArgumentException) { /* ok */ }
        try {
            WgConfig.parse(sample().replace("0.0.0.0/0, ::/0", "not-an-ip"))
            fail("allowedips")
        } catch (e: IllegalArgumentException) { /* ok */ }
    }

    @Test fun effectiveDnsAndMtu() {
        assertEquals(listOf("1.1.1.1"), WgConfig.effectiveDns(emptyList()))
        assertEquals(listOf("10.255.255.1"), WgConfig.effectiveDns(listOf("10.255.255.1")))
        assertEquals(1280, WgConfig.effectiveMtu(null))
        assertEquals(1280, WgConfig.effectiveMtu(1420))
        assertEquals(1200, WgConfig.effectiveMtu(1200))
    }

    @Test fun changeEndpointPortKeepsConfigValid() {
        val changed = WgConfig.changeEndpointPort(sample(), 53)
        assertEquals(53, WgConfig.parse(changed).firstPeer!!.endpointPort)
        assertEquals("nl-ams.windscribe.example",
            WgConfig.parse(changed).firstPeer!!.endpointHost)
    }

    @Test fun splitOnlySelectedEmptyIsError() {
        assertEquals("split-empty", WgConfig.splitError(SplitMode.ONLY_SELECTED, emptySet()))
        assertEquals(null, WgConfig.splitError(SplitMode.ALL, emptySet()))
        assertEquals(null, WgConfig.splitError(SplitMode.ONLY_SELECTED, setOf("a.b")))
    }

    @Test fun handshakeVerdict() {
        val now = 1_000_000_000L
        assertEquals(HandshakeVerdict.NO_HANDSHAKE,
            HandshakeCheck.evaluate(0, now, 0, 500))
        assertEquals(HandshakeVerdict.CONNECTED,
            HandshakeCheck.evaluate(now - 5_000, now, 1000, 500))
        assertEquals(HandshakeVerdict.STALE_HANDSHAKE,
            HandshakeCheck.evaluate(now - 600_000, now, 0, 500))
    }
}
