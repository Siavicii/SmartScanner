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
    fun parse(text: String): WgConfigInfo {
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
        require(addresses.isNotEmpty()) { "Interface Address missing" }
        require(peers.isNotEmpty()) { "No [Peer] section" }
        val peerInfos = peers.map { p ->
            val pub = p["publickey"] ?: ""
            require(isValidKey(pub)) { "Peer PublicKey missing or invalid" }
            val endpoint = p["endpoint"] ?: ""
            require(endpoint.contains(':')) { "Peer Endpoint missing" }
            WgPeerInfo(
                publicKey = pub,
                endpoint = endpoint,
                allowedIps = splitList(p["allowedips"] ?: "0.0.0.0/0, ::/0"),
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
}
