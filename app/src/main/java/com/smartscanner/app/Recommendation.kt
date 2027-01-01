package com.smartscanner.app

/**
 * Final recommendation + Anti-Censorship advice.
 *
 * Honest limits: this app cannot read settings inside the official
 * Windscribe app, so the Anti-Censorship state is what the user tells us
 * in the checklist (stored locally). The recommendation only ever names a
 * country/protocol that a probe actually confirmed; when nothing was
 * confirmed it says so and gives the anti-censorship try-order instead of
 * inventing a high-percentage country.
 */
enum class AcState { ON, OFF, UNKNOWN }

enum class AcMode {
    /** Circumvent Censorship on + Stealth 443 (official first choice). */
    STEALTH_443,
    /** Circumvent Censorship on + WStunnel 443. */
    WSTUNNEL_443,
    /** WireGuard with the AmneziaWG Iran preset (UDP path confirmed). */
    AMNEZIA_IRAN,
    /** TLS looks interfered with: Large TLS / custom SNI tweaks. */
    LARGE_TLS_SNI,
    /** Nothing confirmed: turn Circumvent Censorship on and work the list. */
    TURN_ON_AND_TRY
}

enum class Confidence { HIGH, MEDIUM, LOW, NONE }

data class Recommendation(
    val location: LocationResult?,
    val protocol: String,
    val port: Int,
    val mode: AcMode,
    val confidence: Confidence,
    val reasonFa: String,
    val reasonEn: String,
    /** Ordered fallbacks: change one thing at a time. */
    val tryOrderFa: List<String>,
    val tryOrderEn: List<String>
)

object RecommendationEngine {

    private fun find(results: List<ScanResult>, protocol: String, port: Int) =
        results.firstOrNull { it.combo.protocol == protocol && it.combo.port == port }

    fun recommend(
        results: List<ScanResult>,
        locations: List<LocationResult>,
        acState: AcState
    ): Recommendation {
        // Quick Find: neighbours/Europe first. A far location (e.g. USA)
        // only wins if no nearer reachable location is close in likelihood.
        val reachable = locations.filter { it.reachable && it.likelihood > 0 }
        val bestLoc = reachable.firstOrNull { it.location.distanceTier <= 1 }
            ?.takeIf { near ->
                val top = reachable.first()
                top.location.distanceTier <= 1 || near.likelihood >= top.likelihood - 15
            } ?: reachable.firstOrNull()
        val stealth = find(results, "Stealth", 443)
        val wstunnel = find(results, "WStunnel", 443)
        val openVpnTcp = find(results, "OpenVPN", 443)
        val wgDns = find(results, "WireGuard", 53)
        val tlsConfirmed = stealth?.evidence == Evidence.CONFIRMED ||
            wstunnel?.evidence == Evidence.CONFIRMED
        val tcpOnly = !tlsConfirmed && openVpnTcp?.evidence == Evidence.CONFIRMED
        val udpDnsConfirmed = wgDns?.evidence == Evidence.CONFIRMED
        val anyInconclusiveUdp = results.any { it.evidence == Evidence.INCONCLUSIVE }
        val acNoteFa = when (acState) {
            AcState.ON -> " Circumvent Censorship را روشن نگه دار."
            AcState.OFF -> " اول Circumvent Censorship را روشن کن (Preferences ← Connection)."
            AcState.UNKNOWN -> " اول بررسی کن Circumvent Censorship روشن باشد (Preferences ← Connection)."
        }
        val acNoteEn = when (acState) {
            AcState.ON -> " Keep Circumvent Censorship on."
            AcState.OFF -> " First turn Circumvent Censorship on (Preferences → Connection)."
            AcState.UNKNOWN -> " First check Circumvent Censorship is on (Preferences → Connection)."
        }
        val orderFa = listOf(
            "۱) WStunnel روی ۴۴۳ با همین لوکیشن",
            "۲) نشد: فقط پروتکل را عوض کن — Stealth روی ۴۴۳",
            "۳) نشد: فقط لوکیشن را عوض کن — کشور نزدیک بعدی، همان پروتکل",
            "۴) نشد: WireGuard روی ۸۰/۱۲۳/۴۴۳/۵۳ با AmneziaWG (پیش‌تنظیم ایران)؛ پورت بالای UDP را امتحان نکن",
            "هر بار فقط یک چیز را عوض کن تا بفهمی کدام تغییر جواب داد."
        )
        val orderEn = listOf(
            "1) WStunnel on 443 with this location",
            "2) Failed: change only the protocol — Stealth on 443",
            "3) Failed: change only the location — next near country, same protocol",
            "4) Failed: WireGuard on 80/123/443/53 with AmneziaWG (Iran preset); skip high UDP ports",
            "Change one thing at a time so you know what worked."
        )

        return when {
            tlsConfirmed && bestLoc != null -> Recommendation(
                location = bestLoc,
                protocol = "Stealth", port = 443,
                mode = AcMode.STEALTH_443,
                confidence = if (bestLoc.likelihood >= 60) Confidence.HIGH else Confidence.MEDIUM,
                reasonFa = "دست‌دادن TLS روی ۴۴۳ همین حالا تأیید شد و مسیر این کشور هم پاسخ داد؛ طبق راهنمای رسمی Windscribe برای ایران اول Stealth ۴۴۳.$acNoteFa",
                reasonEn = "A TLS handshake on 443 was just confirmed and this country's path answered; per Windscribe's official Iran guidance, Stealth 443 first.$acNoteEn",
                tryOrderFa = orderFa, tryOrderEn = orderEn
            )
            tlsConfirmed -> Recommendation(
                location = null,
                protocol = "Stealth", port = 443,
                mode = AcMode.STEALTH_443,
                confidence = Confidence.MEDIUM,
                reasonFa = "مسیر TLS روی ۴۴۳ تأیید شد ولی هیچ کشوری پاسخ قطعی نداد؛ Stealth ۴۴۳ را با چند لوکیشن نزدیک (ترکیه، امارات، هلند) یکی‌یکی امتحان کن.$acNoteFa",
                reasonEn = "The TLS path on 443 is confirmed but no country answered reliably; try Stealth 443 with a few near locations (Türkiye, UAE, Netherlands) one by one.$acNoteEn",
                tryOrderFa = orderFa, tryOrderEn = orderEn
            )
            tcpOnly -> Recommendation(
                location = bestLoc,
                protocol = "Stealth", port = 443,
                mode = AcMode.LARGE_TLS_SNI,
                confidence = Confidence.LOW,
                reasonFa = "TCP روی ۴۴۳ وصل شد ولی دست‌دادن TLS کامل نشد؛ نشانه احتمالی دخالت DPI است. Circumvent Censorship را روشن کن و در Anti-Censorship گزینه Large TLS یا SNI سفارشی را امتحان کن، بعد Stealth و WStunnel روی ۴۴۳.$acNoteFa",
                reasonEn = "TCP on 443 connected but the TLS handshake did not complete; possible DPI interference. Turn Circumvent Censorship on and try Large TLS or a custom SNI in Anti-Censorship, then Stealth and WStunnel on 443.$acNoteEn",
                tryOrderFa = orderFa, tryOrderEn = orderEn
            )
            udpDnsConfirmed -> Recommendation(
                location = bestLoc,
                protocol = "WireGuard", port = 53,
                mode = AcMode.AMNEZIA_IRAN,
                confidence = Confidence.MEDIUM,
                reasonFa = "پاسخ DNS روی UDP/۵۳ آمد، یعنی مسیر UDP باز است؛ WireGuard سریع‌تر است. در Anti-Censorship پیش‌تنظیم AmneziaWG ایران را بگذار تا شناسایی سخت‌تر شود.$acNoteFa",
                reasonEn = "A DNS reply on UDP/53 proves the UDP path is open; WireGuard is faster. Set the AmneziaWG Iran preset in Anti-Censorship to make detection harder.$acNoteEn",
                tryOrderFa = orderFa, tryOrderEn = orderEn
            )
            anyInconclusiveUdp || bestLoc != null -> Recommendation(
                location = null,
                protocol = "Stealth", port = 443,
                mode = AcMode.TURN_ON_AND_TRY,
                confidence = Confidence.LOW,
                reasonFa = "هیچ مسیر پروتکلی قطعی تأیید نشد (سکوت UDP دلیل باز بودن نیست)، پس کشوری با درصد بالا پیشنهاد نمی‌دهم. Circumvent Censorship را روشن کن و ترتیب تلاش پایین را یکی‌یکی برو.$acNoteFa",
                reasonEn = "No protocol path was actually confirmed (UDP silence proves nothing), so no country is suggested with a high percentage. Turn Circumvent Censorship on and work the try-order below one step at a time.$acNoteEn",
                tryOrderFa = orderFa, tryOrderEn = orderEn
            )
            else -> Recommendation(
                location = null,
                protocol = "Stealth", port = 443,
                mode = AcMode.TURN_ON_AND_TRY,
                confidence = Confidence.NONE,
                reasonFa = "هیچ پروبی پاسخ نداد؛ یا اینترنت قطع است یا شبکه به‌شدت محدود. VPN را خاموش کن، اینترنت را بررسی کن و دوباره اسکن بگیر؛ بعد Circumvent Censorship را روشن کن و ترتیب تلاش را برو.",
                reasonEn = "No probe answered; either the connection is down or the network is heavily restricted. Turn the VPN off, check the connection, scan again, then turn Circumvent Censorship on and work the try-order.",
                tryOrderFa = orderFa, tryOrderEn = orderEn
            )
        }
    }
}
