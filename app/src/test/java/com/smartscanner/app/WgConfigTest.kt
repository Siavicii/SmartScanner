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
}
