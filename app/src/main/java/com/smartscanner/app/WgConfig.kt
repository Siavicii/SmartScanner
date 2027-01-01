package com.smartscanner.app

import java.util.Base64

enum class SplitMode { ALL, ONLY_SELECTED, EXCEPT_SELECTED }

data class WgPeerInfo(
    val publicKey: String,
    val endpoint: String,
    val allowedIps: List<String>,
    val persistentKeepalive: Int?
) {
    val endpointHost: String get() = endpoint.substringBeforeLast(':').trim('[', ']')
    val endpointPort: Int? get() = endpoint.substringAfterLast(':', "").toIntOrNull()
}

data class WgConfigInfo(
    val privateKey: String,
    val addresses: List<String>,
    val dnsServers: List<String>,
    val mtu: Int?,
    val peers: List<WgPeerInfo>
) {
    val firstPeer: WgPeerInfo? get() = peers.firstOrNull()
}

/**
 * Pure WireGuard config parsing/validation (no Android, no network).
 * The private key is only validated for shape here; it is never logged,
 * sent anywhere, or shown back in the UI.
 */
object WgConfig {
    fun isValidKey(key: String): Boolean = runCatching {
        key.length == 44 && Base64.getDecoder().decode(key).size == 32
    }.getOrDefault(false)

    /** @throws IllegalArgumentException with a short, key-free reason. */
    fun parse(rawText: String): WgConfigInfo {
        // Downloaded configs often start with a UTF-8 BOM; without stripping
        // it the first [Interface] header is missed and parsing fails.
        val text = rawText.removePrefix("\uFEFF")
        var section = ""
        var privateKey = ""
        var addresses = listOf<String>()
        var dns = listOf<String>()
        var mtu: Int? = null
        val peers = mutableListOf<MutableMap<String, String>>()
        var currentPeer: MutableMap<String, String>? = null

        for (raw in text.lineSequence()) {
            val line = raw.substringBefore('#').trim()
            if (line.isEmpty()) continue
            if (line.startsWith("[") && line.endsWith("]")) {
                section = line.trim('[', ']').lowercase()
                if (section == "peer") {
                    currentPeer = mutableMapOf()
                    peers.add(currentPeer)
                }
                continue
            }
            val eq = line.indexOf('=')
            if (eq <= 0) continue
            val key = line.substring(0, eq).trim().lowercase()
            val value = line.substring(eq + 1).trim()
            when (section) {
                "interface" -> when (key) {
                    "privatekey" -> privateKey = value
                    "address" -> addresses = splitList(value)
                    "dns" -> dns = splitList(value)
                    "mtu" -> mtu = value.toIntOrNull()
                }
                "peer" -> currentPeer?.put(key, value)
            }
        }

        require(isValidKey(privateKey)) { "PrivateKey missing or invalid" }
        require(addresses.isNotEmpty() && addresses.all { it.contains('/') }) {
            "Interface Address missing or invalid"
        }
        require(peers.isNotEmpty()) { "No [Peer] section" }
        val peerInfos = peers.map { p ->
            val pub = p["publickey"] ?: ""
            require(isValidKey(pub)) { "Peer PublicKey missing or invalid" }
            val endpoint = p["endpoint"] ?: ""
            require(endpoint.contains(':')) { "Peer Endpoint missing" }
            val port = endpoint.substringAfterLast(':').toIntOrNull()
            require(port != null && port in 1..65535) { "Peer Endpoint port invalid" }
            p["presharedkey"]?.let {
                require(isValidKey(it)) { "PresharedKey invalid" }
            }
            val allowed = splitList(p["allowedips"] ?: "0.0.0.0/0, ::/0")
            require(allowed.isNotEmpty() && allowed.all { it.contains('/') }) {
                "AllowedIPs missing or invalid"
            }
            WgPeerInfo(
                publicKey = pub,
                endpoint = endpoint,
                allowedIps = allowed,
                persistentKeepalive = p["persistentkeepalive"]?.toIntOrNull()
            )
        }
        return WgConfigInfo(privateKey, addresses, dns, mtu, peerInfos)
    }

    private fun splitList(v: String): List<String> =
        v.split(',').map { it.trim() }.filter { it.isNotEmpty() }

    /**
     * Split-tunnelling decision as pure data:
     * returns (includedApplications, excludedApplications) for the interface.
     * Exactly one of them is non-empty, or both empty for full tunnel.
     */
    fun splitApps(mode: SplitMode, selected: Set<String>): Pair<Set<String>, Set<String>> =
        when (mode) {
            SplitMode.ALL -> emptySet<String>() to emptySet()
            SplitMode.ONLY_SELECTED -> selected to emptySet()
            SplitMode.EXCEPT_SELECTED -> emptySet<String>() to selected
        }

    /** Guess a country code from a Windscribe-style endpoint host, e.g. nl-ams... -> NL. */
    fun endpointCountryCode(host: String): String? {
        val first = host.lowercase().substringBefore('.').substringBefore('-')
        return if (first.length == 2 && first.all { it.isLetter() }) first.uppercase() else null
    }

    /** DNS to actually use: a config without DNS connects but nothing resolves. */
    fun effectiveDns(dns: List<String>): List<String> =
        dns.filter { it.isNotBlank() }.ifEmpty { listOf("1.1.1.1") }

    /** MTU to actually use: cap at 1280 so restricted paths do not stall. */
    fun effectiveMtu(mtu: Int?): Int = minOf(mtu ?: 1280, 1280).coerceAtLeast(576)

    /** Rewrite the first peer endpoint port (same server, other WG port). */
    fun changeEndpointPort(text: String, newPort: Int): String {
        require(newPort in 1..65535) { "port invalid" }
        var done = false
        return text.removePrefix("\uFEFF").lineSequence().joinToString("\n") { raw ->
            val line = raw.trim()
            if (!done && line.lowercase().startsWith("endpoint")) {
                val value = line.substringAfter('=').trim()
                val host = value.substringBeforeLast(':')
                done = true
                "Endpoint = $host:$newPort"
            } else raw
        }
    }

    /** @return error key or null. ONLY_SELECTED with no apps must not
     *  silently become a full tunnel. */
    fun splitError(mode: SplitMode, selected: Set<String>): String? =
        if (mode == SplitMode.ONLY_SELECTED && selected.isEmpty())
            "split-empty" else null
}

enum class HandshakeVerdict { CONNECTED, NO_HANDSHAKE, STALE_HANDSHAKE, NO_TRAFFIC, HTTPS_FAILED, DROPPED }

/** Pure verdict from WireGuard statistics: a tunnel is only "connected"
 *  when a recent handshake exists. setState(UP) alone proves nothing. */
object HandshakeCheck {
    fun evaluate(
        latestHandshakeEpochMs: Long,
        nowMs: Long,
        rxBytes: Long,
        txBytes: Long
    ): HandshakeVerdict = when {
        latestHandshakeEpochMs <= 0L -> HandshakeVerdict.NO_HANDSHAKE
        nowMs - latestHandshakeEpochMs > 180_000L && rxBytes == 0L ->
            HandshakeVerdict.STALE_HANDSHAKE
        else -> HandshakeVerdict.CONNECTED
    }
}

/** Real success = recent handshake + download > 0 + HTTPS through tunnel. */
object TunnelSuccess {
    fun evaluate(
        handshakeEpochMs: Long, nowMs: Long,
        rxBytes: Long, txBytes: Long, httpsOk: Boolean?
    ): HandshakeVerdict {
        val base = HandshakeCheck.evaluate(handshakeEpochMs, nowMs, rxBytes, txBytes)
        if (base != HandshakeVerdict.CONNECTED) return base
        if (rxBytes <= 0L) return HandshakeVerdict.NO_TRAFFIC
        if (httpsOk == false) return HandshakeVerdict.HTTPS_FAILED
        return HandshakeVerdict.CONNECTED
    }

    /** Was connected, now handshake stale and no download: dropped. */
    fun dropped(handshakeEpochMs: Long, nowMs: Long, rxBytes: Long): Boolean =
        handshakeEpochMs > 0 && nowMs - handshakeEpochMs > 180_000L && rxBytes == 0L
}
