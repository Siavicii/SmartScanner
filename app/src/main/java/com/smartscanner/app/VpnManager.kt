package com.smartscanner.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import com.wireguard.config.Interface
import java.io.ByteArrayInputStream
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Real WireGuard VPN via the official embeddable tunnel library
 * (com.wireguard.android:tunnel, Apache-2.0, GoBackend).
 *
 * The user imports a standard WireGuard config they generated themselves on
 * the provider's official page. No private API, no login inside this app.
 * The config text (which contains the private key) is stored only on this
 * phone, encrypted with an Android Keystore AES-GCM key, never logged and
 * never sent anywhere.
 */
class VpnManager(context: Context) {
    var method: VpnMethod
        get() = runCatching { VpnMethod.valueOf(prefs.getString(PREF_METHOD, VpnMethod.AMNEZIAWG.name)!!) }
            .getOrDefault(VpnMethod.AMNEZIAWG)
        set(v) = prefs.edit().putString(PREF_METHOD, v.name).apply()
    private val awgBackend by lazy { org.amnezia.awg.backend.GoBackend(appContext, org.amnezia.awg.backend.NoopTunnelActionHandler()) }
    private val awgTunnel = object : org.amnezia.awg.backend.Tunnel {
        override fun getName(): String = "SmartScannerAWG"
        override fun onStateChange(newState: org.amnezia.awg.backend.Tunnel.State) {
            onStateChange?.invoke(newState == org.amnezia.awg.backend.Tunnel.State.UP)
        }
        override fun isIpv4ResolutionPreferred(): Boolean = true
        override fun isMetered(): Boolean = false
    }
    val awgUp: Boolean get() = runCatching {
        awgBackend.getState(awgTunnel) == org.amnezia.awg.backend.Tunnel.State.UP
    }.getOrDefault(false)

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("smartscanner_vpn", Context.MODE_PRIVATE)
    private val backend by lazy { GoBackend(appContext) }

    @Volatile var onStateChange: ((Boolean) -> Unit)? = null

    private val tunnel = object : Tunnel {
        override fun getName(): String = "SmartScanner"
        override fun onStateChange(newState: Tunnel.State) {
            onStateChange?.invoke(newState == Tunnel.State.UP)
        }
    }

    val isUp: Boolean
        get() = awgUp || runCatching { backend.getState(tunnel) == Tunnel.State.UP }.getOrDefault(false)

    // ---------- encrypted config storage (Android Keystore) ----------
    private fun keystoreKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return gen.generateKey()
    }

    fun saveConfig(configText: String) {
        // Validate first; throws with a key-free reason if invalid.
        WgConfig.parse(configText)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, keystoreKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(configText.toByteArray(Charsets.UTF_8))
        prefs.edit()
            .putString(PREF_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
            .putString(PREF_CONFIG, Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .apply()
    }

    fun loadConfig(): String? {
        val ivB64 = prefs.getString(PREF_IV, null) ?: return null
        val dataB64 = prefs.getString(PREF_CONFIG, null) ?: return null
        return runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE, keystoreKey(),
                GCMParameterSpec(128, Base64.decode(ivB64, Base64.NO_WRAP))
            )
            String(cipher.doFinal(Base64.decode(dataB64, Base64.NO_WRAP)), Charsets.UTF_8)
        }.getOrNull()
    }

    fun hasConfig(): Boolean = prefs.contains(PREF_CONFIG)

    fun deleteConfig() {
        prefs.edit().remove(PREF_IV).remove(PREF_CONFIG).apply()
    }

    fun configInfo(): WgConfigInfo? = loadConfig()?.let { runCatching { WgConfig.parse(it) }.getOrNull() }

    // ---------- split tunnelling ----------
    var splitMode: SplitMode
        get() = runCatching { SplitMode.valueOf(prefs.getString(PREF_SPLIT_MODE, SplitMode.ALL.name)!!) }
            .getOrDefault(SplitMode.ALL)
        set(v) = prefs.edit().putString(PREF_SPLIT_MODE, v.name).apply()

    var splitApps: Set<String>
        get() = prefs.getStringSet(PREF_SPLIT_APPS, emptySet()) ?: emptySet()
        set(v) = prefs.edit().putStringSet(PREF_SPLIT_APPS, v).apply()

    // ---------- connect / disconnect ----------
    data class ConnectOutcome(
        val verdict: HandshakeVerdict,
        val handshakeEpochMs: Long,
        val rxBytes: Long,
        val txBytes: Long
    )

    /**
     * Blocking; call from a background thread. Brings the tunnel up and then
     * verifies a real WireGuard handshake from backend statistics for up to
     * [timeoutMs]. Without a handshake the tunnel is taken back down (so
     * traffic is not black-holed behind a dead VPN) and NO_HANDSHAKE is
     * returned instead of pretending to be connected.
     */
    fun connectVerified(timeoutMs: Long = 15_000): ConnectOutcome {
        val text = loadConfig() ?: throw IllegalStateException("No config saved")
        val info = WgConfig.parse(text)
        WgConfig.splitError(splitMode, splitApps)?.let {
            throw IllegalStateException(it)
        }
        // Endpoint must resolve before the tunnel replaces DNS; a filtered
        // hostname otherwise fails silently inside GoBackend.
        info.firstPeer?.let { peer ->
            runCatching { java.net.InetAddress.getByName(peer.endpointHost) }
                .getOrElse { throw IllegalStateException("endpoint-dns") }
        }
        if (method == VpnMethod.AMNEZIAWG) return connectAwgVerified(text, timeoutMs)
        val parsed = Config.parse(ByteArrayInputStream(text.toByteArray(Charsets.UTF_8)))
        val (included, excluded) = WgConfig.splitApps(splitMode, splitApps)
        val iface = parsed.`interface`
        val dns: List<java.net.InetAddress> = if (iface.dnsServers.isEmpty())
            listOf(java.net.InetAddress.getByName(WgConfig.effectiveDns(emptyList()).first()))
        else iface.dnsServers.toList()
        val builder = Interface.Builder()
            .setKeyPair(iface.keyPair)
            .addAddresses(iface.addresses)
            .addDnsServers(dns)
            .addDnsSearchDomains(iface.dnsSearchDomains)
        iface.listenPort.ifPresent { builder.setListenPort(it) }
        // Cap MTU: a high MTU handshakes fine then stalls on restricted paths.
        builder.setMtu(WgConfig.effectiveMtu(if (iface.mtu.isPresent) iface.mtu.get() else null))
        when {
            included.isNotEmpty() -> builder.includeApplications(included)
            excluded.isNotEmpty() -> builder.excludeApplications(excluded)
            else -> {
                // Preserve any per-app lists from the imported config itself;
                // rebuilding the Interface must not silently drop them.
                if (iface.includedApplications.isNotEmpty())
                    builder.includeApplications(iface.includedApplications)
                if (iface.excludedApplications.isNotEmpty())
                    builder.excludeApplications(iface.excludedApplications)
            }
        }
        val configBuilder = Config.Builder().setInterface(builder.build())
        parsed.peers.forEach { configBuilder.addPeer(it) }
        backend.setState(tunnel, Tunnel.State.UP, configBuilder.build())

        val deadline = System.currentTimeMillis() + timeoutMs
        var outcome = ConnectOutcome(HandshakeVerdict.NO_HANDSHAKE, 0, 0, 0)
        while (System.currentTimeMillis() < deadline) {
            val stats = runCatching { backend.getStatistics(tunnel) }.getOrNull()
            val peerKey = stats?.peers()?.firstOrNull()
            val peerStats = peerKey?.let { stats.peer(it) }
            val handshake = peerStats?.latestHandshakeEpochMillis ?: 0L
            val rx = stats?.totalRx() ?: 0L
            val tx = stats?.totalTx() ?: 0L
            // Real success: handshake + download > 0 + HTTPS through tunnel.
            // In ONLY_SELECTED split mode this app itself is outside the
            // tunnel, so the HTTPS check would go direct; skip it there.
            val httpsOk: Boolean? = if (handshake > 0 && rx > 0 &&
                splitMode != SplitMode.ONLY_SELECTED) {
                runCatching {
                    val conn = java.net.URL("https://cp.cloudflare.com/generate_204")
                        .openConnection() as java.net.HttpURLConnection
                    conn.connectTimeout = 4000; conn.readTimeout = 4000
                    val code = conn.responseCode
                    conn.disconnect()
                    code in 200..399
                }.getOrDefault(false)
            } else null
            val verdict = TunnelSuccess.evaluate(
                handshake, System.currentTimeMillis(), rx, tx, httpsOk)
            outcome = ConnectOutcome(verdict, handshake, rx, tx)
            if (verdict == HandshakeVerdict.CONNECTED) return outcome
            Thread.sleep(750)
        }
        runCatching { backend.setState(tunnel, Tunnel.State.DOWN, null) }
        return outcome
    }

    private fun connectAwgVerified(text: String, timeoutMs: Long): ConnectOutcome {
        // Textual injection only: junk packets (client-side safe), split
        // tunnelling lists, DNS fallback and MTU cap. S/H params in the
        // user's own config are preserved untouched.
        var awgText = AwgConfig.withJunkPackets(text)
        val (included, excluded) = WgConfig.splitApps(splitMode, splitApps)
        val extra = mutableListOf<String>()
        if (included.isNotEmpty())
            extra.add("IncludedApplications = " + included.joinToString(", "))
        if (excluded.isNotEmpty())
            extra.add("ExcludedApplications = " + excluded.joinToString(", "))
        val info = WgConfig.parse(text)
        if (info.dnsServers.isEmpty())
            extra.add("DNS = " + WgConfig.effectiveDns(emptyList()).first())
        if (extra.isNotEmpty()) {
            val lines = awgText.lines().toMutableList()
            val idx = lines.indexOfFirst { it.trim().equals("[Interface]", true) }
            lines.addAll(idx + 1, extra)
            awgText = lines.joinToString("\n")
        }
        awgText = awgText.replace(Regex("(?im)^\\s*MTU\\s*=.*$"), "MTU = 1280")
        val parsed = org.amnezia.awg.config.Config.parse(
            awgText.byteInputStream(Charsets.UTF_8).bufferedReader())
        awgBackend.setState(awgTunnel, org.amnezia.awg.backend.Tunnel.State.UP, parsed)
        val deadline = System.currentTimeMillis() + timeoutMs
        var outcome = ConnectOutcome(HandshakeVerdict.NO_HANDSHAKE, 0, 0, 0)
        while (System.currentTimeMillis() < deadline) {
            val stats = runCatching { awgBackend.getStatistics(awgTunnel) }.getOrNull()
            val peerKey = stats?.peers()?.firstOrNull()
            val handshake = peerKey?.let { stats.peer(it)?.latestHandshakeEpochMillis } ?: 0L
            val rx = stats?.totalRx() ?: 0L
            val tx = stats?.totalTx() ?: 0L
            val httpsOk: Boolean? = if (handshake > 0 && rx > 0 &&
                splitMode != SplitMode.ONLY_SELECTED) {
                runCatching {
                    val conn = java.net.URL("https://cp.cloudflare.com/generate_204")
                        .openConnection() as java.net.HttpURLConnection
                    conn.connectTimeout = 4000; conn.readTimeout = 4000
                    val code = conn.responseCode
                    conn.disconnect()
                    code in 200..399
                }.getOrDefault(false)
            } else null
            val verdict = TunnelSuccess.evaluate(
                handshake, System.currentTimeMillis(), rx, tx, httpsOk)
            outcome = ConnectOutcome(verdict, handshake, rx, tx)
            if (verdict == HandshakeVerdict.CONNECTED) return outcome
            Thread.sleep(750)
        }
        runCatching { awgBackend.setState(awgTunnel,
            org.amnezia.awg.backend.Tunnel.State.DOWN, null) }
        return outcome
    }

    // ---------- OpenVPN (.ovpn) encrypted storage ----------
    fun saveOvpnConfig(configText: String) {
        OvpnConfig.parse(configText)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, keystoreKey())
        prefs.edit()
            .putString(PREF_OVPN_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .putString(PREF_OVPN, Base64.encodeToString(
                cipher.doFinal(configText.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP))
            .apply()
    }

    fun loadOvpnConfig(): String? {
        val ivB64 = prefs.getString(PREF_OVPN_IV, null) ?: return null
        val dataB64 = prefs.getString(PREF_OVPN, null) ?: return null
        return runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, keystoreKey(),
                GCMParameterSpec(128, Base64.decode(ivB64, Base64.NO_WRAP)))
            String(cipher.doFinal(Base64.decode(dataB64, Base64.NO_WRAP)), Charsets.UTF_8)
        }.getOrNull()
    }

    fun hasOvpnConfig(): Boolean = prefs.contains(PREF_OVPN)
    fun deleteOvpnConfig() { prefs.edit().remove(PREF_OVPN_IV).remove(PREF_OVPN).apply() }
    fun ovpnInfo(): OvpnInfo? = loadOvpnConfig()?.let {
        runCatching { OvpnConfig.parse(it) }.getOrNull() }

    /** Change the saved config's endpoint port and keep it encrypted. */
    fun changeEndpointPort(newPort: Int) {
        val text = loadConfig() ?: throw IllegalStateException("No config saved")
        saveConfig(WgConfig.changeEndpointPort(text, newPort))
    }

    /** Blocking; call from a background thread. */
    fun connect() {
        val outcome = connectVerified()
        if (outcome.verdict != HandshakeVerdict.CONNECTED) {
            throw IllegalStateException("no-handshake")
        }
    }

    /** Blocking; call from a background thread. */
    fun disconnect() {
        runCatching { awgBackend.setState(awgTunnel,
            org.amnezia.awg.backend.Tunnel.State.DOWN, null) }
        runCatching { backend.setState(tunnel, Tunnel.State.DOWN, null) }
    }

    /** Latest handshake epoch ms, or 0 if none/unavailable. */
    fun latestHandshakeEpochMs(): Long {
        if (awgUp) return runCatching {
            val stats = awgBackend.getStatistics(awgTunnel)
            val key = stats.peers().firstOrNull() ?: return@runCatching 0L
            stats.peer(key)?.latestHandshakeEpochMillis ?: 0L
        }.getOrDefault(0L)
        return runCatching {
        val stats = backend.getStatistics(tunnel)
        val key = stats.peers().firstOrNull() ?: return@runCatching 0L
        stats.peer(key)?.latestHandshakeEpochMillis ?: 0L
        }.getOrDefault(0L)
    }

    /** (rxBytes, txBytes) or null if unavailable. */
    fun statistics(): Pair<Long, Long>? {
        if (awgUp) return runCatching {
            val stats = awgBackend.getStatistics(awgTunnel)
            stats.totalRx() to stats.totalTx()
        }.getOrNull()
        return runCatching {
        val stats = backend.getStatistics(tunnel)
        stats.totalRx() to stats.totalTx()
        }.getOrNull()
    }

    private companion object {
        const val KEY_ALIAS = "smartscanner_wg_config"
        const val PREF_IV = "wg_iv"
        const val PREF_CONFIG = "wg_config_enc"
        const val PREF_SPLIT_MODE = "split_mode"
        const val PREF_SPLIT_APPS = "split_apps"
        const val PREF_METHOD = "vpn_method"
        const val PREF_OVPN_IV = "ovpn_iv"
        const val PREF_OVPN = "ovpn_enc"
    }
}
