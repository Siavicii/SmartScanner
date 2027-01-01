package com.smartscanner.app

import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import kotlin.math.roundToLong

enum class Transport { TCP, TLS, UDP_DNS, UDP }

/** How strong the evidence from a probe is. UDP silence proves nothing. */
enum class Evidence { CONFIRMED, INCONCLUSIVE, FAILED }

data class Combo(
    val protocol: String,
    val port: Int,
    val transport: Transport,
    val host: String,
    val noteFa: String,
    val noteEn: String = ""
) {
    val id: String get() = "$protocol-$port-$transport"
}

data class ScanResult(
    val combo: Combo,
    val ok: Boolean,
    val latencyMs: Long?,
    val detailFa: String,
    val score: Int,
    val detailEn: String = "",
    val evidence: Evidence = if (ok) Evidence.CONFIRMED else Evidence.FAILED
)

object Combos {
    // Indicative probes: public, well-known endpoints only.
    // Order calibrated for restricted (Iran) networks: HTTPS-like paths
    // first, then WireGuard on web/DNS/NTP ports, high UDP ports last.
    val all: List<Combo> = listOf(
        Combo("WStunnel", 443, Transport.TLS, "cp.cloudflare.com", "تونل روی وب‌سوکت/HTTPS؛ معمولاً بهترین مسیر در شبکه محدود", "Tunnel over WebSocket/HTTPS; usually best on restricted networks"),
        Combo("WireGuard", 80, Transport.UDP, "1.1.1.1", "WireGuard روی پورت وب", "WireGuard on the web port"),
        Combo("Stealth", 443, Transport.TLS, "cp.cloudflare.com", "مثل ترافیک HTTPS معمولی", "Looks like normal HTTPS"),
        Combo("Stealth", 123, Transport.TCP, "portquiz.net", "پورت NTP روی TCP", "NTP port over TCP"),
        Combo("Stealth", 8080, Transport.TCP, "portquiz.net", "پورت پروکسی وب", "Web proxy port"),
        Combo("Stealth", 80, Transport.TCP, "portquiz.net", "پورت وب معمولی", "Standard web port"),
        Combo("WireGuard", 123, Transport.UDP, "1.1.1.1", "WireGuard روی پورت NTP", "WireGuard on the NTP port"),
        Combo("WireGuard", 443, Transport.UDP, "1.1.1.1", "سریع‌ترین پروتکل، اگر UDP باز باشد", "Fastest protocol, if UDP is open"),
        Combo("WireGuard", 53, Transport.UDP_DNS, "1.1.1.1", "پورت DNS؛ گاهی از فیلتر رد می‌شود", "DNS port; sometimes passes filters"),
        Combo("OpenVPN", 443, Transport.TCP, "portquiz.net", "TCP روی ۴۴۳؛ کندتر ولی پایدار", "TCP on 443; slower but stable"),
        Combo("IKEv2", 500, Transport.UDP, "1.1.1.1", "پورت استاندارد IKEv2", "Standard IKEv2 port"),
        Combo("IKEv2", 4500, Transport.UDP, "1.1.1.1", "NAT-T برای IKEv2", "NAT-T for IKEv2"),
        Combo("WireGuard", 51820, Transport.UDP, "1.1.1.1", "پورت پیش‌فرض؛ پورت بالای UDP اغلب بسته است", "Default port; high UDP ports are often blocked"),
        Combo("OpenVPN", 1194, Transport.UDP, "1.1.1.1", "پورت پیش‌فرض OpenVPN", "OpenVPN default port")
    )

    /** High UDP ports are commonly blocked on restricted networks. */
    fun isHighUdpPort(combo: Combo): Boolean =
        combo.transport == Transport.UDP && combo.port > 1024
}

object Ranking {
    fun score(ok: Boolean, latencyMs: Long?, transport: Transport): Int {
        if (!ok || latencyMs == null) return 0
        val base = when {
            latencyMs < 80 -> 100
            latencyMs < 150 -> 90
            latencyMs < 300 -> 75
            latencyMs < 600 -> 55
            latencyMs < 1200 -> 35
            else -> 15
        }
        // Only a verified TLS handshake is full evidence. A bare TCP connect
        // can be answered by a middlebox, and a DNS reply only proves the
        // UDP/53 path, so both are capped below TLS.
        return when (transport) {
            Transport.TLS -> base
            Transport.TCP -> minOf(base, 75)
            Transport.UDP_DNS -> minOf(base, 65)
            Transport.UDP -> minOf(base, 55)
        }
    }

    fun rank(results: List<ScanResult>): List<ScanResult> =
        results.sortedWith(compareByDescending<ScanResult> { it.score }
            .thenBy { it.latencyMs ?: Long.MAX_VALUE })
}

object Probe {
    private const val TIMEOUT_MS = 3500
    private const val INCONCLUSIVE = "__inconclusive__"

    fun run(combo: Combo): ScanResult {
        val start = System.nanoTime()
        return try {
            val detail = when (combo.transport) {
                Transport.TCP -> tcp(combo)
                Transport.TLS -> tls(combo)
                Transport.UDP_DNS -> udpDns(combo)
                Transport.UDP -> udp(combo)
            }
            val ms = (System.nanoTime() - start) / 1_000_000
            if (detail.first == INCONCLUSIVE) {
                // UDP silence: not a success. Low fixed score, no fake latency.
                ScanResult(combo, false, null,
                    "سکوت UDP؛ باز بودن پورت ثابت نشد",
                    10, "UDP silence; port openness not proven",
                    Evidence.INCONCLUSIVE)
            } else {
                ScanResult(combo, true, ms, detail.first,
                    Ranking.score(true, ms, combo.transport), detail.second,
                    Evidence.CONFIRMED)
            }
        } catch (e: Exception) {
            ScanResult(combo, false, null, "پاسخی نیامد (${e.javaClass.simpleName})", 0,
                "No reply (${e.javaClass.simpleName})", Evidence.FAILED)
        }
    }

    private fun tcp(combo: Combo): Pair<String,String> {
        val ip = InetAddress.getByName(combo.host)
        Socket().use { s ->
            s.connect(InetSocketAddress(ip, combo.port), TIMEOUT_MS)
        }
        return "اتصال TCP برقرار شد" to "TCP connection succeeded"
    }

    private fun tls(combo: Combo): Pair<String,String> {
        val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
        val ip = InetAddress.getByName(combo.host)
        (factory.createSocket() as SSLSocket).use { s ->
            s.connect(InetSocketAddress(ip, combo.port), TIMEOUT_MS)
            s.soTimeout = TIMEOUT_MS
            s.sslParameters = s.sslParameters.apply {
                serverNames = listOf(SNIHostName(combo.host))
                endpointIdentificationAlgorithm = "HTTPS"
            }
            s.startHandshake()
        }
        return "دست‌دادن TLS با تأیید نام میزبان موفق بود" to "TLS handshake with hostname verification succeeded"
    }

    private fun udpDns(combo: Combo): Pair<String,String> {
        // Minimal DNS A query for example.com; a reply proves UDP/53 passes.
        val query = byteArrayOf(
            0x12, 0x34, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            7, 'e'.code.toByte(), 'x'.code.toByte(), 'a'.code.toByte(), 'm'.code.toByte(),
            'p'.code.toByte(), 'l'.code.toByte(), 'e'.code.toByte(),
            3, 'c'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte(),
            0, 0, 1, 0, 1
        )
        DatagramSocket().use { s ->
            s.soTimeout = TIMEOUT_MS
            val addr = InetAddress.getByName(combo.host)
            s.send(DatagramPacket(query, query.size, addr, combo.port))
            val buf = ByteArray(512)
            val resp = DatagramPacket(buf, buf.size)
            s.receive(resp)
            if (resp.length < 12) throw IllegalStateException("short dns reply")
        }
        return "پاسخ DNS آمد؛ UDP روی ۵۳ باز است" to "DNS reply received; UDP 53 is open"
    }

    private fun udp(combo: Combo): Pair<String,String> {
        // UDP has no handshake and public servers ignore unknown payloads, so
        // silence proves nothing. We only report "no ICMP refusal seen" style
        // inconclusive success if send works and no PortUnreachable arrives.
        DatagramSocket().use { s ->
            s.soTimeout = 1200
            s.connect(InetAddress.getByName(combo.host), combo.port)
            val payload = byteArrayOf(0)
            s.send(DatagramPacket(payload, payload.size))
            try {
                val buf = ByteArray(64)
                s.receive(DatagramPacket(buf, buf.size))
                return "پاسخ UDP آمد" to "UDP reply received"
            } catch (e: java.net.PortUnreachableException) {
                throw e
            } catch (e: java.net.SocketTimeoutException) {
                return INCONCLUSIVE to INCONCLUSIVE
            }
        }
    }
}

data class NetInfo(val ip: String, val isp: String, val country: String)

object NetCheck {
    private fun get(url: String, timeoutMs: Int = 6000): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = timeoutMs
        conn.readTimeout = timeoutMs
        conn.setRequestProperty("User-Agent", "SmartScanner/1.2")
        return try {
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).readText()
        } finally {
            conn.disconnect()
        }
    }

    private fun field(json: String, key: String): String =
        Regex("\"$key\"\\s*:\\s*\"([^\"]*)\"").find(json)?.groupValues?.get(1) ?: ""

    fun netInfo(): NetInfo? {
        // HTTPS only; user-initiated. Two public providers, first success wins.
        runCatching {
            val j = get("https://ipapi.co/json/")
            val ip = field(j, "ip")
            if (ip.isNotEmpty()) return NetInfo(ip, field(j, "org"), field(j, "country_name"))
        }
        runCatching {
            val j = get("https://ipinfo.io/json")
            val ip = field(j, "ip")
            if (ip.isNotEmpty()) return NetInfo(ip, field(j, "org"), field(j, "country"))
        }
        return null
    }

    /** Downloads ~2 MB from Cloudflare and returns Mbps, or null on failure. */
    fun speedMbps(): Double? = runCatching {
        val bytes = 2_000_000
        val conn = URL("https://speed.cloudflare.com/__down?bytes=$bytes")
            .openConnection() as HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 15000
        conn.setRequestProperty("User-Agent", "SmartScanner/1.2")
        try {
            val start = System.nanoTime()
            var read = 0L
            conn.inputStream.use { input ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    read += n
                }
            }
            val secs = (System.nanoTime() - start) / 1e9
            if (secs <= 0 || read == 0L) null
            else ((read * 8.0 / secs) / 1_000_000.0 * 10).roundToLong() / 10.0
        } finally {
            conn.disconnect()
        }
    }.getOrNull()
}

enum class LeakVerdict { OK, WARNING, VPN_OFF, UNKNOWN }

/**
 * Leak self-check, run only when the user taps the button. Compares the
 * public IP country and the system DNS servers against what a working VPN
 * should look like. Pure logic in [evaluate] so it is unit-testable.
 */
object LeakCheck {
    fun isPrivateDns(server: String): Boolean {
        val s = server.trim().removePrefix("/").lowercase()
        if (s.startsWith("192.168.") || s.startsWith("10.") || s == "::1" ||
            s.startsWith("fe80:") || s.startsWith("fd") || s.startsWith("fc")) return true
        val m = Regex("^172\\.(\\d+)\\.").find(s) ?: return false
        return m.groupValues[1].toInt() in 16..31
    }

    fun evaluate(vpnActive: Boolean, ipCountry: String, dnsServers: List<String>): LeakVerdict {
        if (!vpnActive) return LeakVerdict.VPN_OFF
        if (ipCountry.isBlank() && dnsServers.isEmpty()) return LeakVerdict.UNKNOWN
        val c = ipCountry.trim().lowercase()
        if (c == "ir" || c == "iran" || c.contains("iran")) return LeakVerdict.WARNING
        if (dnsServers.any { isPrivateDns(it) }) return LeakVerdict.WARNING
        return LeakVerdict.OK
    }

    /** True if system DNS resolution answers at all. */
    fun dnsResolves(): Boolean = runCatching {
        InetAddress.getAllByName("example.com").isNotEmpty()
    }.getOrDefault(false)
}

/** Baseline internet check: judge nothing if the base connection is down. */
object BaseCheck {
    fun online(): Boolean {
        val dns = runCatching { InetAddress.getByName("cp.cloudflare.com") }.isSuccess
        if (!dns) return false
        return listOf("cp.cloudflare.com", "one.one.one.one").any { host ->
            runCatching {
                val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
                val ip = InetAddress.getByName(host)
                (factory.createSocket() as SSLSocket).use { s ->
                    s.connect(InetSocketAddress(ip, 443), 4000)
                    s.soTimeout = 4000
                    s.sslParameters = s.sslParameters.apply {
                        serverNames = listOf(SNIHostName(host))
                        endpointIdentificationAlgorithm = "HTTPS"
                    }
                    s.startHandshake()
                }
                true
            }.getOrDefault(false)
        }
    }
}
