package com.smartscanner.app

import org.junit.Assert.*
import org.junit.Test

class VpnMethodsTest {
    private val wg = """
        [Interface]
        PrivateKey = aAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=
        Address = 10.0.0.2/32
        [Peer]
        PublicKey = bAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=
        Endpoint = dxb-304-wg.example.com:443
        AllowedIPs = 0.0.0.0/0
    """.trimIndent()

    @Test fun junkInjectedOnce() {
        val out = AwgConfig.withJunkPackets(wg)
        assertTrue(out.contains("Jc = 8"))
        assertTrue(out.contains("Jmin = 40"))
        assertTrue(out.contains("Jmax = 300"))
        assertEquals(out, AwgConfig.withJunkPackets(out))
        assertFalse(AwgConfig.hasServerSideParams(out))
    }

    @Test fun serverSideParamsPreserved() {
        val awg = wg.replace("[Interface]", "[Interface]\nS1 = 52\nH1 = 123456")
        assertTrue(AwgConfig.hasServerSideParams(awg))
        assertTrue(AwgConfig.withJunkPackets(awg).contains("S1 = 52"))
    }

    private val ovpn = """
        client
        dev tun
        proto udp
        remote fra-123.example.com 1194
        explicit-exit-notify 1
        <ca>
        CERT
        </ca>
    """.trimIndent()

    @Test fun ovpnParseAndTcp() {
        val info = OvpnConfig.parse(ovpn)
        assertEquals("fra-123.example.com", info.host)
        assertEquals(1194, info.port)
        val tcp = OvpnConfig.toTcp(ovpn, 443)
        assertTrue(tcp.contains("proto tcp-client"))
        assertTrue(tcp.contains("remote fra-123.example.com 443 tcp-client"))
        assertFalse(tcp.contains("explicit-exit-notify"))
        assertTrue(tcp.contains("CERT"))
    }

    @Test fun ovpnRejectsBad() {
        assertThrows(IllegalArgumentException::class.java) { OvpnConfig.parse("client\n") }
        assertThrows(IllegalArgumentException::class.java) { OvpnConfig.toTcp(ovpn, 9999) }
    }
}
