package com.smartscanner.app
import org.junit.Assert.*
import org.junit.Test
class UiTokensTest {
    @Test fun typeScaleIsOrderedAndModest() {
        assertTrue(UiTokens.HEADLINE > UiTokens.TITLE)
        assertTrue(UiTokens.TITLE > UiTokens.BODY)
        assertTrue(UiTokens.BODY >= 14f); assertTrue(UiTokens.LABEL >= 12f)
        assertTrue(UiTokens.BODY <= 16f) // no blown-up body text
    }
    @Test fun spacingOn4dpGridAndTouchTarget() {
        listOf(UiTokens.MARGIN, UiTokens.CARD_PAD, UiTokens.GAP, UiTokens.GAP_S, UiTokens.RADIUS)
            .forEach { assertEquals(0, it % 4) }
        assertTrue(UiTokens.TOUCH >= 48)
    }
    @Test fun guideStepsHaveNoEmbeddedNumbers() {
        // numbers render as separate views; embedded "1)" breaks RTL bidi
        Strings(true).guideSteps.forEach { assertFalse(it.first().isDigit()) }
        Strings(false).guideSteps.forEach { assertFalse(it.first().isDigit()) }
        assertEquals(4, Strings(true).guideSteps.size)
    }
    @Test fun secondaryContrastOnBlack() {
        fun lum(c: Int): Double {
            fun f(v: Int): Double { val x = v / 255.0
                return if (x <= 0.03928) x / 12.92 else Math.pow((x + 0.055) / 1.055, 2.4) }
            return 0.2126 * f(c shr 16 and 255) + 0.7152 * f(c shr 8 and 255) + 0.0722 * f(c and 255)
        }
        val ratio = (lum(UiTokens.SECONDARY) + 0.05) / 0.05
        assertTrue("contrast $ratio", ratio >= 7.0) // WCAG AAA for body text
    }
}
