package com.smartscanner.app
import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** Regression: v1.3.0 launcher icon fell back to the default Android robot
 *  because circle paths like "a3,3 1,0 1,0 0.01,0" are invalid arc data and
 *  the adaptive-icon vector failed to inflate. Circles must be two arcs. */
class IconVectorTest {
    private fun res(name: String): String {
        val candidates = listOf(
            File("app/src/main/res/drawable/$name"),
            File("src/main/res/drawable/$name"),
            File("../app/src/main/res/drawable/$name")
        )
        return candidates.firstOrNull { it.exists() }?.readText() ?: ""
    }
    @Test fun noInvalidArcCircleHack() {
        listOf("ic_launcher_foreground.xml", "ic_launcher_monochrome.xml", "ic_header.xml")
            .forEach { name ->
                val xml = res(name)
                if (xml.isNotEmpty()) {
                    assertFalse("$name has invalid arc", xml.contains("1,0 1,0"))
                    assertFalse("$name has 0.01 arc hack", xml.contains("0.01,0"))
                }
            }
    }
    @Test fun headerDoesNotLoadAdaptiveIcon() {
        val main = listOf(
            File("app/src/main/java/com/smartscanner/app/MainActivity.kt"),
            File("src/main/java/com/smartscanner/app/MainActivity.kt")
        ).firstOrNull { it.exists() }?.readText() ?: ""
        if (main.isNotEmpty()) assertFalse(main.contains("R.mipmap.ic_launcher"))
    }
}
