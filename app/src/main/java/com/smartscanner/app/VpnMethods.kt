package com.smartscanner.app

enum class VpnMethod { WIREGUARD, AMNEZIAWG, OPENVPN_TCP }

/**
 * AmneziaWG obfuscation that is safe against a plain WireGuard server
 * (e.g. Windscribe's config-generator servers): only the client-side junk
 * packets Jc/Jmin/Jmax. S1-S4 padding and H1-H4 magic headers must match
 * the server, so we never invent them; if the user's own config already
 * carries them (a real AmneziaWG server), they are preserved untouched.
 */
object AwgConfig {
    const val JUNK_COUNT = 8
    const val JUNK_MIN = 40
    const val JUNK_MAX = 300

    fun withJunkPackets(rawText: String): String {
        val text = rawText.removePrefix("﻿")
        if (Regex("(?im)^\\s*Jc\\s*=").containsMatchIn(text)) return text
        val lines = text.lines().toMutableList()
        val idx = lines.indexOfFirst { it.trim().equals("[Interface]", ignoreCase = true) }
        require(idx >= 0) { "Interface section missing" }
        lines.addAll(idx + 1, listOf(
            "Jc = $JUNK_COUNT", "Jmin = $JUNK_MIN", "Jmax = $JUNK_MAX"))
        return lines.joinToString("\n")
    }

    fun hasServerSideParams(rawText: String): Boolean =
        Regex("(?im)^\\s*(S[1-4]|H[1-4])\\s*=").containsMatchIn(rawText)
}

data class OvpnInfo(val host: String, val port: Int, val proto: String)

/** Pure OpenVPN (.ovpn) parsing/rewriting; no Android, no network. */
object OvpnConfig {
    fun parse(rawText: String): OvpnInfo {
        val text = rawText.removePrefix("﻿")
        var host: String? = null
        var port = 1194
        var proto = "udp"
        for (raw in text.lineSequence()) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#") || line.startsWith(";") ||
                line.startsWith("<")) continue
            val parts = line.split(Regex("\\s+"))
            when (parts[0].lowercase()) {
                "remote" -> if (parts.size >= 2) {
                    host = parts[1]
                    parts.getOrNull(2)?.toIntOrNull()?.let { port = it }
                    parts.getOrNull(3)?.let { proto = it.lowercase() }
                }
                "proto" -> parts.getOrNull(1)?.let { proto = it.lowercase() }
                "port" -> parts.getOrNull(1)?.toIntOrNull()?.let { port = it }
            }
        }
        val h = host ?: throw IllegalArgumentException("ovpn-remote-missing")
        require(text.contains("<ca>") || Regex("(?im)^\\s*ca\\s+").containsMatchIn(text)) {
            "ovpn-ca-missing"
        }
        return OvpnInfo(h, port, proto)
    }

    /** Force TCP transport on the chosen port (443/123/8080). */
    fun toTcp(rawText: String, tcpPort: Int): String {
        require(tcpPort in setOf(443, 123, 8080, 80)) { "ovpn-port" }
        val info = parse(rawText)
        val out = mutableListOf<String>()
        var inBlock = false
        var protoWritten = false
        for (raw in rawText.removePrefix("﻿").lines()) {
            val line = raw.trim()
            if (line.startsWith("<") && !line.startsWith("</")) inBlock = true
            if (line.startsWith("</")) { inBlock = false; out.add(raw); continue }
            if (inBlock) { out.add(raw); continue }
            val parts = line.split(Regex("\\s+"))
            when (parts[0].lowercase()) {
                "proto" -> { out.add("proto tcp-client"); protoWritten = true }
                "remote" -> out.add("remote ${info.host} $tcpPort tcp-client")
                "port" -> { /* folded into remote */ }
                "explicit-exit-notify" -> { /* UDP-only */ }
                else -> out.add(raw)
            }
        }
        if (!protoWritten) out.add(0, "proto tcp-client")
        return out.joinToString("\n")
    }
}
