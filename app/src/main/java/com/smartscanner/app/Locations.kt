package com.smartscanner.app

import java.net.InetSocketAddress
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

/**
 * Location likelihood estimation.
 *
 * Honest limits: this app has no Windscribe account access and cannot query
 * Windscribe's real servers. Each location is estimated by probing a public,
 * representative endpoint in/near that country (Ubuntu country archive
 * mirrors) with a real TLS handshake on 443 including SNI and hostname
 * verification, combining handshake success + latency with the best
 * protocol result from the protocol scan. It is an احتمال اتصال (likelihood
 * estimate), never a guarantee.
 */
data class ServerLocation(
    val countryFa: String,
    val cityFa: String,
    val flag: String,
    val probeHost: String,
    /** Rough distance prior from Iran: 0 = near, 3 = far. Small weight only. */
    val distanceTier: Int,
    val noteFa: String,
    val countryEn: String = "",
    val cityEn: String = "",
    val noteEn: String = "",
    /** ISO country code for the dot-matrix flag. */
    val code: String = ""
)

data class LocationResult(
    val location: ServerLocation,
    val reachable: Boolean,
    val latencyMs: Long?,
    /** 0..100 likelihood estimate. */
    val likelihood: Int
) {
    val badgeFa: String get() = LocationRanking.badge(likelihood)
    val badgeEn: String get() = LocationRanking.badgeEn(likelihood)
}

object Locations {
    val all: List<ServerLocation> = listOf(
        ServerLocation("ترکیه", "استانبول", "🇹🇷", "tr.archive.ubuntu.com", 0, "نزدیک‌ترین لوکیشن؛ معمولاً کمترین تأخیر از ایران", "Türkiye", "Istanbul", "Nearest location; usually lowest latency from Iran", "TR"),
        ServerLocation("امارات", "دبی", "🇦🇪", "ae.archive.ubuntu.com", 0, "نزدیک و سریع، ولی گاهی شلوغ", "UAE", "Dubai", "Near and fast, but sometimes crowded", "AE"),
        ServerLocation("هلند", "آمستردام", "🇳🇱", "nl.archive.ubuntu.com", 1, "یکی از پایدارترین لوکیشن‌های اروپایی", "Netherlands", "Amsterdam", "One of the most stable European locations", "NL"),
        ServerLocation("آلمان", "فرانکفورت", "🇩🇪", "de.archive.ubuntu.com", 1, "سرورهای زیاد و مسیرهای متنوع", "Germany", "Frankfurt", "Many servers and diverse routes", "DE"),
        ServerLocation("فرانسه", "پاریس", "🇫🇷", "fr.archive.ubuntu.com", 1, "مسیر اروپایی خوب", "France", "Paris", "Good European route", "FR"),
        ServerLocation("سوئیس", "زوریخ", "🇨🇭", "ch.archive.ubuntu.com", 1, "پایدار، گاهی کندتر", "Switzerland", "Zurich", "Stable, sometimes slower", "CH"),
        ServerLocation("اتریش", "وین", "🇦🇹", "at.archive.ubuntu.com", 1, "اروپای مرکزی، تأخیر مناسب", "Austria", "Vienna", "Central Europe, decent latency", "AT"),
        ServerLocation("لهستان", "ورشو", "🇵🇱", "pl.archive.ubuntu.com", 1, "گاهی از مسیرهای دیگر رد می‌شود", "Poland", "Warsaw", "Sometimes passes where others do not", "PL"),
        ServerLocation("سوئد", "استکهلم", "🇸🇪", "se.archive.ubuntu.com", 2, "شمال اروپا، تأخیر بیشتر", "Sweden", "Stockholm", "Northern Europe, higher latency", "SE"),
        ServerLocation("انگلستان", "لندن", "🇬🇧", "gb.archive.ubuntu.com", 2, "مسیر خوب ولی دورتر", "United Kingdom", "London", "Good route but farther", "GB"),
        ServerLocation("کانادا", "تورنتو", "🇨🇦", "ca.archive.ubuntu.com", 3, "دور؛ فقط وقتی اروپا جواب نداد", "Canada", "Toronto", "Far; only if Europe fails", "CA"),
        ServerLocation("آمریکا شرق", "نیویورک", "🇺🇸", "us.archive.ubuntu.com", 3, "دور و پرتأخیر از ایران", "USA East", "New York", "Far and high-latency from Iran", "US"),
        ServerLocation("سنگاپور", "سنگاپور", "🇸🇬", "sg.archive.ubuntu.com", 2, "آسیا؛ گاهی مسیر جایگزین خوبی است", "Singapore", "Singapore", "Asia; sometimes a good alternative route", "SG"),
        ServerLocation("ژاپن", "توکیو", "🇯🇵", "jp.archive.ubuntu.com", 3, "دور؛ گزینه آخر", "Japan", "Tokyo", "Far; last resort", "JP")
    )
}

object LocationRanking {
    fun badgeEn(likelihood: Int): String = when {
        likelihood >= 80 -> "Very likely"
        likelihood >= 60 -> "Likely"
        likelihood >= 40 -> "Medium"
        likelihood > 0 -> "Weak"
        else -> "No reply"
    }

    fun badge(likelihood: Int): String = when {
        likelihood >= 80 -> "خیلی محتمل"
        likelihood >= 60 -> "محتمل"
        likelihood >= 40 -> "متوسط"
        likelihood > 0 -> "ضعیف"
        else -> "بدون پاسخ"
    }

    /**
     * @param bestProtocolScore 0..100 from the protocol scan; a location can
     * only be as good as the protocol path that carries it.
     */
    fun likelihood(reachable: Boolean, latencyMs: Long?, distanceTier: Int, bestProtocolScore: Int): Int {
        if (!reachable || latencyMs == null) return 0
        val latencyScore = when {
            latencyMs < 60 -> 100
            latencyMs < 110 -> 90
            latencyMs < 180 -> 78
            latencyMs < 280 -> 62
            latencyMs < 450 -> 45
            latencyMs < 800 -> 30
            else -> 15
        }
        val distancePenalty = distanceTier * 4
        val combined = (latencyScore * 0.65 + bestProtocolScore * 0.35).toInt() - distancePenalty
        return combined.coerceIn(5, 98)
    }

    fun rank(results: List<LocationResult>): List<LocationResult> =
        results.sortedWith(
            compareByDescending<LocationResult> { it.likelihood }
                .thenBy { it.latencyMs ?: Long.MAX_VALUE }
        )
}

object LocationProbe {
    private const val TIMEOUT_MS = 3000

    /**
     * Two full TLS handshakes to port 443 with SNI + hostname verification
     * (endpoint identification "HTTPS"); keeps the faster successful one.
     * A location counts as reachable only if the verified handshake succeeds,
     * so a middlebox answering TCP but breaking TLS no longer scores.
     */
    fun run(location: ServerLocation, bestProtocolScore: Int): LocationResult {
        var best: Long? = null
        repeat(2) {
            val start = System.nanoTime()
            runCatching {
                val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
                (factory.createSocket() as SSLSocket).use { s ->
                    s.connect(InetSocketAddress(location.probeHost, 443), TIMEOUT_MS)
                    s.soTimeout = TIMEOUT_MS
                    s.sslParameters = s.sslParameters.apply {
                        serverNames = listOf(SNIHostName(location.probeHost))
                        endpointIdentificationAlgorithm = "HTTPS"
                    }
                    s.startHandshake()
                }
                val ms = (System.nanoTime() - start) / 1_000_000
                if (best == null || ms < best!!) best = ms
            }
        }
        val reachable = best != null
        return LocationResult(
            location = location,
            reachable = reachable,
            latencyMs = best,
            likelihood = LocationRanking.likelihood(reachable, best, location.distanceTier, bestProtocolScore)
        )
    }
}
