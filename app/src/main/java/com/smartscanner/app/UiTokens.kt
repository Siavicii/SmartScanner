package com.smartscanner.app

/** Material 3 design tokens: type scale (Persian-adjusted), 4dp spacing grid, touch target, contrast-checked colours. */
object UiTokens {
    // M3 type scale, Persian-adjusted (sp)
    const val HEADLINE = 22f; const val TITLE = 17f; const val TITLE_S = 15f
    const val BODY = 14f; const val BODY_S = 13f; const val LABEL = 12f
    // 4dp grid (dp)
    const val MARGIN = 16; const val CARD_PAD = 16; const val GAP = 12
    const val GAP_S = 8; const val RADIUS = 20; const val TOUCH = 48
    // Contrast on black: white 21:1, secondary #B8B8BE ~10:1, lime ~15:1
    const val SECONDARY = 0xFFB8B8BE.toInt()
}
