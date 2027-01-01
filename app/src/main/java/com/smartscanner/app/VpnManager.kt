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
        get() = runCatching { backend.getState(tunnel) == Tunnel.State.UP }.getOrDefault(false)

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
    /** Blocking; call from a background thread. */
    fun connect() {
        val text = loadConfig() ?: throw IllegalStateException("No config saved")
        val parsed = Config.parse(ByteArrayInputStream(text.toByteArray(Charsets.UTF_8)))
        val (included, excluded) = WgConfig.splitApps(splitMode, splitApps)
        val iface = parsed.`interface`
        val builder = Interface.Builder()
            .setKeyPair(iface.keyPair)
            .addAddresses(iface.addresses)
            .addDnsServers(iface.dnsServers)
            .addDnsSearchDomains(iface.dnsSearchDomains)
        iface.listenPort.ifPresent { builder.setListenPort(it) }
        iface.mtu.ifPresent { builder.setMtu(it) }
        if (included.isNotEmpty()) builder.includeApplications(included)
        if (excluded.isNotEmpty()) builder.excludeApplications(excluded)
        val configBuilder = Config.Builder().setInterface(builder.build())
        parsed.peers.forEach { configBuilder.addPeer(it) }
        backend.setState(tunnel, Tunnel.State.UP, configBuilder.build())
    }

    /** Blocking; call from a background thread. */
    fun disconnect() {
        backend.setState(tunnel, Tunnel.State.DOWN, null)
    }

    /** (rxBytes, txBytes) or null if unavailable. */
    fun statistics(): Pair<Long, Long>? = runCatching {
        val stats = backend.getStatistics(tunnel)
        stats.totalRx() to stats.totalTx()
    }.getOrNull()

    private companion object {
        const val KEY_ALIAS = "smartscanner_wg_config"
        const val PREF_IV = "wg_iv"
        const val PREF_CONFIG = "wg_config_enc"
        const val PREF_SPLIT_MODE = "split_mode"
        const val PREF_SPLIT_APPS = "split_apps"
    }
}
