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
    /** Second independent endpoint; one host alone never decides. */
    val probeHost2: String = "",
    /** Rough distance prior from Iran: 0 = near, 3 = far. Small weight only. */
    val distanceTier: Int,
    val noteFa: String,
    val countryEn: String = "",
    val cityEn: String = "",
    val noteEn: String = "",
    /** ISO country code for the dot-matrix flag. */
    val code: String = ""
)

enum class EvidenceGrade { STRONG, MEDIUM, WEAK, UNKNOWN }

data class LocationResult(
    val location: ServerLocation,
    val reachable: Boolean,
    val latencyMs: Long?,
    /** 0..100 likelihood estimate. */
    val likelihood: Int,
    /** Successful verified handshakes out of [probeAttempts]. */
    val probeSuccesses: Int = if (reachable) 1 else 0,
    val probeAttempts: Int = 1,
    val hostsOk: Int = 0
) {
    /** Evidence grade from real successes only; never a fake percentage. */
    val grade: EvidenceGrade get() = when {
        probeSuccesses >= 3 && hostsOk >= 2 -> EvidenceGrade.STRONG
        probeSuccesses >= 2 -> EvidenceGrade.MEDIUM
        probeSuccesses == 1 -> EvidenceGrade.WEAK
        else -> EvidenceGrade.UNKNOWN
    }
    val badgeFa: String get() = LocationRanking.badge(likelihood)
    val badgeEn: String get() = LocationRanking.badgeEn(likelihood)
}

object Locations {
    val all: List<ServerLocation> = listOf(
        ServerLocation("ترکیه", "استانبول", "🇹🇷", "tr.archive.ubuntu.com", "ftp.tr.debian.org", 0, "نزدیک‌ترین لوکیشن؛ معمولاً کمترین تأخیر از ایران", "Türkiye", "Istanbul", "Nearest location; usually lowest latency from Iran", "TR"),
        ServerLocation("امارات", "دبی", "🇦🇪", "ae.archive.ubuntu.com", "ftp.ae.debian.org", 0, "نزدیک و سریع، ولی گاهی شلوغ", "UAE", "Dubai", "Near and fast, but sometimes crowded", "AE"),
        ServerLocation("هلند", "آمستردام", "🇳🇱", "nl.archive.ubuntu.com", "ftp.nl.debian.org", 1, "یکی از پایدارترین لوکیشن‌های اروپایی", "Netherlands", "Amsterdam", "One of the most stable European locations", "NL"),
        ServerLocation("آلمان", "فرانکفورت", "🇩🇪", "de.archive.ubuntu.com", "ftp.de.debian.org", 1, "سرورهای زیاد و مسیرهای متنوع", "Germany", "Frankfurt", "Many servers and diverse routes", "DE"),
        ServerLocation("فرانسه", "پاریس", "🇫🇷", "fr.archive.ubuntu.com", "ftp.fr.debian.org", 1, "مسیر اروپایی خوب", "France", "Paris", "Good European route", "FR"),
        ServerLocation("سوئیس", "زوریخ", "🇨🇭", "ch.archive.ubuntu.com", "ftp.ch.debian.org", 1, "پایدار، گاهی کندتر", "Switzerland", "Zurich", "Stable, sometimes slower", "CH"),
        ServerLocation("اتریش", "وین", "🇦🇹", "at.archive.ubuntu.com", "ftp.at.debian.org", 1, "اروپای مرکزی، تأخیر مناسب", "Austria", "Vienna", "Central Europe, decent latency", "AT"),
        ServerLocation("لهستان", "ورشو", "🇵🇱", "pl.archive.ubuntu.com", "ftp.pl.debian.org", 1, "گاهی از مسیرهای دیگر رد می‌شود", "Poland", "Warsaw", "Sometimes passes where others do not", "PL"),
        ServerLocation("سوئد", "استکهلم", "🇸🇪", "se.archive.ubuntu.com", "ftp.se.debian.org", 2, "شمال اروپا، تأخیر بیشتر", "Sweden", "Stockholm", "Northern Europe, higher latency", "SE"),
        ServerLocation("انگلستان", "لندن", "🇬🇧", "gb.archive.ubuntu.com", "ftp.uk.debian.org", 2, "مسیر خوب ولی دورتر", "United Kingdom", "London", "Good route but farther", "GB"),
        ServerLocation("کانادا", "تورنتو", "🇨🇦", "ca.archive.ubuntu.com", "ftp.ca.debian.org", 3, "دور؛ فقط وقتی اروپا جواب نداد", "Canada", "Toronto", "Far; only if Europe fails", "CA"),
        ServerLocation("آمریکا شرق", "نیویورک", "🇺🇸", "us.archive.ubuntu.com", "ftp.us.debian.org", 3, "دور و پرتأخیر از ایران", "USA East", "New York", "Far and high-latency from Iran", "US"),
        ServerLocation("سنگاپور", "سنگاپور", "🇸🇬", "sg.archive.ubuntu.com", "ftp.sg.debian.org", 2, "آسیا؛ گاهی مسیر جایگزین خوبی است", "Singapore", "Singapore", "Asia; sometimes a good alternative route", "SG"),
        ServerLocation("ژاپن", "توکیو", "🇯🇵", "jp.archive.ubuntu.com", "ftp.jp.debian.org", 3, "دور؛ گزینه آخر", "Japan", "Tokyo", "Far; last resort", "JP")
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
     * Conservative likelihood. A location is only as good as (a) its own
     * verified TLS handshakes and (b) a *confirmed* protocol path.
     * [bestConfirmedProtocolScore] must be 0 when no protocol probe was
     * confirmed (e.g. only UDP silence), which caps every location low
     * instead of inventing a high percentage.
     */
    fun likelihood(
        reachable: Boolean,
        latencyMs: Long?,
        distanceTier: Int,
        bestConfirmedProtocolScore: Int,
        probeSuccesses: Int = 1,
        probeAttempts: Int = 1
    ): Int {
        if (!reachable || latencyMs == null || probeSuccesses <= 0) return 0
        val latencyScore = when {
            latencyMs < 60 -> 95
            latencyMs < 110 -> 85
            latencyMs < 180 -> 72
            latencyMs < 280 -> 58
            latencyMs < 450 -> 42
            latencyMs < 800 -> 28
            else -> 14
        }
        val successRatio = probeSuccesses.toDouble() / probeAttempts.coerceAtLeast(1)
        val reliability = when {
            successRatio >= 0.99 -> 1.0
            successRatio >= 0.6 -> 0.85
            else -> 0.6
        }
        val distancePenalty = distanceTier * 5
        var combined = ((latencyScore * 0.6 + bestConfirmedProtocolScore * 0.4)
            * reliability).toInt() - distancePenalty
        // No confirmed protocol path: never present a location as likely.
        if (bestConfirmedProtocolScore <= 0) combined = minOf(combined, 35)
        // Slow path: cap, however near it is.
        if (latencyMs >= 450) combined = minOf(combined, 50)
        return combined.coerceIn(0, 90)
    }

    fun rank(results: List<LocationResult>): List<LocationResult> =
        results.sortedWith(
            compareByDescending<LocationResult> { it.probeSuccesses }
                .thenByDescending { it.hostsOk }
                .thenBy { it.latencyMs ?: Long.MAX_VALUE }
        )
}

object LocationProbe {
    private const val TIMEOUT_MS = 3000
    const val ATTEMPTS = 4

    /**
     * Two independent endpoints per location, two verified TLS handshakes
     * each (SNI + hostname verification). A location counts as reachable
     * only with at least two real successes; one lucky reply is WEAK and
     * is never recommended. DNS is resolved untimed per host.
     */
    fun run(location: ServerLocation, bestConfirmedProtocolScore: Int): LocationResult {
        val times = mutableListOf<Long>()
        var hostsOk = 0
        val hosts = listOf(location.probeHost, location.probeHost2).filter { it.isNotEmpty() }
        for (host in hosts) {
            val ip = runCatching { java.net.InetAddress.getByName(host) }.getOrNull() ?: continue
            var hostOk = false
            repeat(2) {
                val start = System.nanoTime()
                runCatching {
                    val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
                    (factory.createSocket() as SSLSocket).use { s ->
                        s.connect(InetSocketAddress(ip, 443), TIMEOUT_MS)
                        s.soTimeout = TIMEOUT_MS
                        s.sslParameters = s.sslParameters.apply {
                            serverNames = listOf(SNIHostName(host))
                            endpointIdentificationAlgorithm = "HTTPS"
                        }
                        s.startHandshake()
                    }
                    times.add((System.nanoTime() - start) / 1_000_000)
                    hostOk = true
                }
            }
            if (hostOk) hostsOk++
        }
        val median = if (times.isEmpty()) null else times.sorted()[times.size / 2]
        val reachable = times.size >= 2
        return LocationResult(
            location = location,
            reachable = reachable,
            latencyMs = median,
            likelihood = if (reachable) LocationRanking.likelihood(
                true, median, location.distanceTier,
                bestConfirmedProtocolScore, times.size, ATTEMPTS) else 0,
            probeSuccesses = times.size,
            probeAttempts = ATTEMPTS,
            hostsOk = hostsOk
        )
    }
}
