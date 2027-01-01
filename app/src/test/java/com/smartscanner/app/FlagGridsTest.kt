package com.smartscanner.app

import org.junit.Assert.*
import org.junit.Test

class FlagGridsTest {
    @Test fun allLocationsHaveFlags() {
        Locations.all.forEach { loc ->
            assertTrue(loc.code.isNotEmpty())
            val g = FlagGrids.build(loc.code)
            assertNotNull("flag for ${loc.code}", g)
            assertEquals(FlagGrids.ROWS, g!!.size)
            assertEquals(FlagGrids.COLS, g[0].size)
        }
    }
    @Test fun uaeFlagColours() {
        val g = FlagGrids.build("AE")!!
        assertEquals(0xFFFF3B30.toInt(), g[0][0])   // red hoist band
        assertEquals(0xFF169B62.toInt(), g[0][10])  // green top
        assertEquals(0xFFF5F5F5.toInt(), g[5][10])  // white middle
        assertEquals(0xFF2E2E32.toInt(), g[10][10]) // black bottom
    }
    @Test fun unknownCodeIsNull() { assertNull(FlagGrids.build("XX")) }
}
