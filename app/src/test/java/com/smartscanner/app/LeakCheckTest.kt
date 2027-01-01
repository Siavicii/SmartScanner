package com.smartscanner.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LeakCheckTest {
    @Test fun vpnOffIsReported() {
        assertEquals(LeakVerdict.VPN_OFF, LeakCheck.evaluate(false, "Netherlands", listOf("10.255.255.1")))
    }

    @Test fun iranIpWhileVpnOnWarns() {
        assertEquals(LeakVerdict.WARNING, LeakCheck.evaluate(true, "Iran", listOf("1.1.1.1")))
        assertEquals(LeakVerdict.WARNING, LeakCheck.evaluate(true, "IR", listOf("1.1.1.1")))
    }

    @Test fun localDnsWhileVpnOnWarns() {
        assertEquals(LeakVerdict.WARNING, LeakCheck.evaluate(true, "Netherlands", listOf("192.168.1.1")))
        assertEquals(LeakVerdict.WARNING, LeakCheck.evaluate(true, "Germany", listOf("172.20.0.1")))
    }

    @Test fun foreignIpAndPublicDnsOk() {
        assertEquals(LeakVerdict.OK, LeakCheck.evaluate(true, "Netherlands", listOf("1.1.1.1", "9.9.9.9")))
    }

    @Test fun unknownWhenNothingMeasured() {
        assertEquals(LeakVerdict.UNKNOWN, LeakCheck.evaluate(true, "", emptyList()))
    }

    @Test fun privateDnsDetection() {
        assertTrue(LeakCheck.isPrivateDns("192.168.0.1"))
        assertTrue(LeakCheck.isPrivateDns("10.0.0.2"))
        assertTrue(LeakCheck.isPrivateDns("172.31.255.1"))
        assertFalse(LeakCheck.isPrivateDns("172.32.0.1"))
        assertFalse(LeakCheck.isPrivateDns("8.8.8.8"))
    }

    @Test fun extensionGuideExistsInBothLanguages() {
        assertTrue(Strings(true).extSteps.size >= 3)
        assertTrue(Strings(false).extSteps.size >= 3)
        assertTrue(Strings(true).killSteps.size >= 3)
        assertTrue(Strings(false).killSteps.size >= 3)
    }
}
