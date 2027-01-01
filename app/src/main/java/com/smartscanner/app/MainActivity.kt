package com.smartscanner.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.VpnService
import android.widget.CheckBox
import android.widget.EditText
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/**
 * Smart Scanner v1.3 — Material 3 redesign (Google Android design guidance).
 * Why Views, not Compose: the app has zero external dependencies and builds
 * offline/CI without network; adding Compose would need ~30 artifacts and a
 * Gradle download that previously failed in this environment, for no visual
 * gain on a 4-tab utility. The same M3 system is applied in Views:
 *  - Type scale (M3): headlineSmall 24/32, titleLarge 22/28, titleMedium
 *    16/24, bodyLarge 16/24, bodyMedium 14/20, labelLarge 14/20,
 *    labelMedium 12/16 — scaled down one step for Persian (Vazirmatn reads
 *    larger) so a large system font scale no longer blows up the layout.
 *  - 4dp spacing grid, 16dp screen margin, 16dp card padding, 12dp gaps.
 *  - Touch targets >= 48dp, ripple feedback, content descriptions,
 *    colour never alone (badge text + score bar + number).
 *  - Edge-to-edge with window-inset padding (fixes header clipped by the
 *    status bar on Android 15 / targetSdk 35).
 *  - RTL: logical start/end only, guide step numbers are separate views
 *    (no bidi reordering), LTR runs isolated with U+2066/U+2069.
 * Skills: android-compose-architect / jetpack-compose-pro (M3 system),
 * compose-adaptive-layouts (insets, adaptive width), accessibility +
 * accessibility-design-checker (targets, contrast, labels),
 * jetpack-compose-performance (flat view tree, no overdraw layers),
 * persian-rtl, ui-ux-pro-max, mobile-app-designer.
 * Identity kept: SmartProxy black + lime #C6FF00.
 */

class MainActivity : Activity() {
    private val executor = Executors.newFixedThreadPool(4)
    private val probePool = Executors.newFixedThreadPool(12)
    private lateinit var content: LinearLayout
    private lateinit var tabBar: LinearLayout
    private var tab = 0
    private lateinit var s: Strings
    private var lastLocations: List<LocationResult> = emptyList()
    private var lastResults: List<ScanResult> = emptyList()
    private var lastBest: ScanResult? = null
    private var lastRecommendation: Recommendation? = null
    private var lastReasons: Map<String, Adjusted> = emptyMap()
    private var scanCount = 0
    private var dotMatrix: DotMatrixView? = null
    private val vpnManager by lazy { VpnManager(this) }
    private var vpnStatusText: TextView? = null
    private var vpnConnectButton: Button? = null
    private var statusTiles: LinearLayout? = null

    private val bg = Color.BLACK
    private val surface = 0xFF101012.toInt()
    private val surfaceHi = 0xFF17171A.toInt()
    private val outline = 0xFF26262B.toInt()
    private val lime = 0xFFC6FF00.toInt()
    private val limeContainer = 0xFF232B00.toInt()
    private val onSurface = Color.WHITE
    private val secondary = UiTokens.SECONDARY
    private val warn = 0xFFFFB300.toInt()
    private val bad = 0xFFFF6E6E.toInt()

    private lateinit var fontRegular: Typeface
    private lateinit var fontBold: Typeface
    private val prefs get() = getSharedPreferences("smartscanner", Context.MODE_PRIVATE)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        fontRegular = runCatching { Typeface.createFromAsset(assets, "fonts/vazirmatn_regular.ttf") }.getOrDefault(Typeface.DEFAULT)
        fontBold = runCatching { Typeface.createFromAsset(assets, "fonts/vazirmatn_bold.ttf") }.getOrDefault(Typeface.DEFAULT_BOLD)
        s = Strings(prefs.getString("lang", "fa") != "en")
        scanCount = prefs.getInt("scan_count", 0)
        buildUi()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun shape(color: Int, radius: Int = UiTokens.RADIUS, stroke: Int? = null) =
        GradientDrawable().apply {
            setColor(color); cornerRadius = dp(radius).toFloat()
            if (stroke != null) setStroke(dp(1), stroke)
        }

    private fun ripple(color: Int, radius: Int, stroke: Int? = null) =
        RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), shape(color, radius, stroke), shape(Color.WHITE, radius))

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = if (s.fa) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            setBackgroundColor(bg)
        }
        // Edge-to-edge insets: header below status bar, nav above gesture bar
        root.setOnApplyWindowInsetsListener { v, insets ->
            val bars = insets.getInsets(WindowInsets.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        root.addView(header())
        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
            isFillViewport = false
            clipToPadding = false
        }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(UiTokens.MARGIN), dp(UiTokens.GAP_S), dp(UiTokens.MARGIN), dp(24))
        }
        scroll.addView(content)
        root.addView(scroll)
        tabBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = shape(surface, 32, outline)
            setPadding(dp(6), dp(6), dp(6), dp(6))
            layoutParams = LinearLayout.LayoutParams(-1, -2)
                .apply { setMargins(dp(12), dp(4), dp(12), dp(10)) }
        }
        root.addView(tabBar)
        setContentView(root)
        root.requestApplyInsets()
        buildTabs()
        showTab()
    }

    private fun showTab() {
        when (tab) {
            0 -> showScan(); 1 -> showVpn(); 2 -> showLocationsIntro(); 3 -> showGuide(); else -> showPrivacy()
        }
        content.alpha = 0f
        content.translationY = dp(14).toFloat()
        content.animate().alpha(1f).translationY(0f).setDuration(240).start()
    }

    private fun header(): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(UiTokens.MARGIN), dp(UiTokens.GAP), dp(UiTokens.MARGIN), dp(UiTokens.GAP_S))
        }
        box.addView(ImageView(this).apply {
            setImageResource(R.drawable.ic_header)
            layoutParams = LinearLayout.LayoutParams(dp(46), dp(46))
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        })
        val texts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            setPadding(dp(UiTokens.GAP), 0, dp(UiTokens.GAP), 0)
        }
        texts.addView(text(s.appTitle, 22f, onSurface, bold = true, singleLine = true).apply { textDirection = View.TEXT_DIRECTION_LTR })
        texts.addView(text(s.appSubtitle, UiTokens.BODY_S, secondary, singleLine = true))
        box.addView(texts)
        box.addView(Button(this).apply {
            text = s.langButton; textSize = UiTokens.BODY; typeface = fontBold; isAllCaps = false
            setTextColor(onSurface); background = ripple(surfaceHi, 23, outline)
            minWidth = dp(UiTokens.TOUCH); minHeight = dp(UiTokens.TOUCH)
            layoutParams = LinearLayout.LayoutParams(dp(46), dp(46))
            contentDescription = if (s.fa) "Switch to English" else "تغییر به فارسی"
            setOnClickListener {
                val newFa = !s.fa
                prefs.edit().putString("lang", if (newFa) "fa" else "en").apply()
                s = Strings(newFa); buildUi()
            }
        })
        return box
    }

    private fun buildTabs() {
        tabBar.removeAllViews()
        val icons = listOf(R.drawable.ic_nav_scan, R.drawable.ic_nav_vpn, R.drawable.ic_nav_locations, R.drawable.ic_nav_guide, R.drawable.ic_nav_privacy)
        listOf(s.tabScan, s.tabVpn, s.tabLocations, s.tabGuide, s.tabPrivacy).forEachIndexed { i, label ->
            val selected = i == tab
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = ripple(if (selected) Color.WHITE else Color.TRANSPARENT, 28)
                layoutParams = LinearLayout.LayoutParams(0, dp(56), 1f)
                    .apply { setMargins(dp(2), 0, dp(2), 0) }
                contentDescription = label
                isSelected = selected
                isClickable = true; isFocusable = true
                setOnClickListener { if (tab != i) { tab = i; buildTabs(); showTab() } }
            }
            item.addView(ImageView(this).apply {
                setImageResource(icons[i])
                setColorFilter(if (selected) Color.BLACK else secondary)
                layoutParams = LinearLayout.LayoutParams(dp(24), dp(24))
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            })
            item.addView(text(label, 11f, if (selected) Color.BLACK else secondary, bold = selected, singleLine = true)
                .apply { gravity = Gravity.CENTER })
            tabBar.addView(item)
        }
    }

    // ---------- M3 text helpers ----------
    private fun text(t: String, size: Float, color: Int, bold: Boolean = false,
                     singleLine: Boolean = false, lineMult: Float = 1.35f) = TextView(this).apply {
        text = t; textSize = size
        typeface = if (bold) fontBold else fontRegular
        setTextColor(color)
        setLineSpacing(0f, lineMult)
        if (singleLine) { maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END }
        textDirection = View.TEXT_DIRECTION_LOCALE
    }

    private fun heading(t: String) = text(t, UiTokens.TITLE, onSurface, bold = true).apply {
        layoutParams = LinearLayout.LayoutParams(-1, -2)
            .apply { setMargins(0, dp(20), 0, dp(UiTokens.GAP_S)) }
    }

    private fun body(t: String, size: Float = UiTokens.BODY, color: Int = secondary) =
        text(t, size, color)

    private fun card(containerColor: Int = surface): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = shape(containerColor, UiTokens.RADIUS, outline)
        setPadding(dp(UiTokens.CARD_PAD), dp(UiTokens.CARD_PAD), dp(UiTokens.CARD_PAD), dp(UiTokens.CARD_PAD))
        layoutParams = LinearLayout.LayoutParams(-1, -2)
            .apply { setMargins(0, dp(UiTokens.GAP_S / 2), 0, dp(UiTokens.GAP_S / 2)) }
    }

    private fun badge(t: String, color: Int): TextView = text(t, UiTokens.LABEL, Color.BLACK, bold = true, singleLine = true).apply {
        background = shape(color, 12)
        setPadding(dp(10), dp(3), dp(10), dp(3))
        gravity = Gravity.CENTER
    }

    private fun scoreBar(score: Int, color: Int): View {
        val track = FrameLayout(this).apply {
            background = shape(surfaceHi, 4)
            layoutParams = LinearLayout.LayoutParams(-1, dp(6))
                .apply { setMargins(0, dp(UiTokens.GAP_S), 0, dp(UiTokens.GAP_S)) }
            contentDescription = s.scoreOf(score)
        }
        track.post {
            val w = (track.width * score.coerceIn(0, 100) / 100).coerceAtLeast(if (score > 0) dp(6) else 0)
            track.addView(View(this).apply {
                background = shape(color, 4)
                layoutParams = FrameLayout.LayoutParams(w, dp(6)).apply { gravity = Gravity.START }
            })
        }
        return track
    }

    private fun row(vararg views: View): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        views.forEach { addView(it) }
    }

    private fun spacer() = View(this).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) }
    private fun gap(h: Int = UiTokens.GAP_S) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(-1, dp(h))
    }


    /** SmartProxy dot-matrix flag: idle dim, scanning pulse, flag wave. */
    private fun dotMatrixBlock(): View {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        dotMatrix = DotMatrixView(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, -2)
            contentDescription = if (s.fa) "پرچم لوکیشن پیشنهادی" else "Recommended location flag"
        }
        box.addView(dotMatrix)
        statusTiles = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(-1, -2)
                .apply { setMargins(0, dp(2), 0, dp(UiTokens.GAP)) }
        }
        box.addView(statusTiles)
        updateDotMatrix()
        return box
    }

    private fun predictedLocation(): ServerLocation? {
        val history = loadHistory()
        val e = AdaptiveEngine.predictBest(history.values.filter { it.key.startsWith("loc:") },
            System.currentTimeMillis()) ?: return null
        return Locations.all.firstOrNull { "loc:${it.probeHost}" == e.key }
    }

    private fun updateDotMatrix(scanning: Boolean = false) {
        val dm = dotMatrix ?: return
        val bestLoc = lastLocations.firstOrNull { it.reachable }?.location
        val shown = bestLoc ?: predictedLocation()
        when {
            scanning -> dm.setScanning()
            shown != null -> dm.setFlag(shown.code)
            else -> dm.setIdle()
        }
        val label = when {
            scanning -> if (s.fa) "اسکن" else "SCAN"
            shown != null -> shown.code
            else -> if (s.fa) "آماده" else "READY"
        }
        statusTiles?.let { tiles ->
            tiles.removeAllViews()
            label.forEach { ch ->
                tiles.addView(text(ch.toString(), UiTokens.TITLE_S, secondary, bold = true, singleLine = true).apply {
                    background = shape(surface, 10, outline)
                    gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(dp(38), dp(44))
                        .apply { setMargins(dp(3), 0, dp(3), 0) }
                })
            }
        }
    }

    private fun chipsRow(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, -2)
                .apply { setMargins(0, dp(UiTokens.GAP), 0, dp(UiTokens.GAP_S)) }
        }
        listOf(
            if (s.fa) "${s.num(14)} لوکیشن" else "14 locations",
            if (s.fa) "${s.num(10)} پروتکل" else "10 protocols",
            if (s.fa) "هوش روی گوشی" else "On-device AI"
        ).forEach { label ->
            row.addView(text(label, UiTokens.LABEL, lime, bold = true, singleLine = true).apply {
                background = shape(surface, 20, outline)
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(10), dp(8), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                    .apply { setMargins(dp(3), 0, dp(3), 0) }
            })
        }
        return row
    }

    private fun statCards(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, -2)
        }
        fun stat(label: String, value: String, sub: String): View {
            val c = card()
            c.layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                .apply { setMargins(dp(3), dp(4), dp(3), dp(4)) }
            c.addView(text(label, UiTokens.LABEL, secondary, bold = true, singleLine = true))
            c.addView(text(value, 24f, onSurface, bold = true, singleLine = true))
            c.addView(body(sub, UiTokens.BODY_S))
            return c
        }
        val rec = lastRecommendation
        val bestLoc = rec?.location
        row.addView(stat(
            if (s.fa) "بهترین لوکیشن" else "BEST LOCATION",
            bestLoc?.let { "${it.location.flag} ${countryName(it.location)}" } ?: "—",
            bestLoc?.let { "${s.num(it.likelihood)}${if (s.fa) "٪" else "%"}" }
                ?: if (s.fa) "بعد از اسکن" else "after scan"))
        row.addView(stat(
            if (s.fa) "بهترین پروتکل" else "BEST PROTOCOL",
            rec?.protocol ?: "—",
            rec?.let { s.portLabel(it.port) } ?: if (s.fa) "بعد از اسکن" else "after scan"))
        return row
    }

    private fun networkType(): String {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return s.netNone
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> s.netVpn
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> s.netWifi
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> s.netCellular
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> s.netEthernet
            else -> s.netOther
        }
    }

    private fun loadHistory(): MutableMap<String, HistoryEntry> =
        AdaptiveEngine.deserialize(prefs.getString("history", null))

    private fun saveHistory(h: Map<String, HistoryEntry>) {
        prefs.edit().putString("history", AdaptiveEngine.serialize(h.values))
            .putInt("scan_count", scanCount).apply()
    }

    private fun countryName(l: ServerLocation) = if (s.fa) l.countryFa else l.countryEn.ifEmpty { l.countryFa }
    private fun cityName(l: ServerLocation) = if (s.fa) l.cityFa else l.cityEn.ifEmpty { l.cityFa }
    private fun locNote(l: ServerLocation) = if (s.fa) l.noteFa else l.noteEn.ifEmpty { l.noteFa }


    private var acState: AcState
        get() = runCatching { AcState.valueOf(prefs.getString("ac_state", "UNKNOWN")!!) }
            .getOrDefault(AcState.UNKNOWN)
        set(v) { prefs.edit().putString("ac_state", v.name).apply() }

    private fun openWindscribe() {
        val launch = packageManager.getLaunchIntentForPackage("com.windscribe.vpn")
        runCatching {
            if (launch != null) startActivity(launch)
            else startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://windscribe.com/download")))
        }
    }

    /** Anti-Censorship checklist: honest, user-reported, stored locally. */
    private fun antiCensorshipCard(): View {
        val c = card()
        c.addView(text(s.acTitle, UiTokens.TITLE_S, lime, bold = true))
        c.addView(gap(4))
        c.addView(body(s.acHonest, UiTokens.BODY_S))
        c.addView(gap(UiTokens.GAP_S))
        c.addView(body(s.acQuestion, UiTokens.BODY, onSurface))
        c.addView(gap(4))
        val rowBox = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(AcState.ON to s.acOn, AcState.OFF to s.acOff, AcState.UNKNOWN to s.acUnknown)
            .forEach { (state, label) ->
                val selected = acState == state
                rowBox.addView(Button(this).apply {
                    text = label; textSize = UiTokens.LABEL; typeface = fontBold; isAllCaps = false
                    setTextColor(if (selected) Color.BLACK else lime)
                    background = ripple(if (selected) lime else surfaceHi, 24, outline)
                    minHeight = dp(UiTokens.TOUCH)
                    setPadding(dp(6), dp(8), dp(6), dp(8))
                    layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                        .apply { setMargins(dp(3), 0, dp(3), 0) }
                    isSelected = selected
                    setOnClickListener {
                        acState = state
                        if (lastResults.isNotEmpty()) {
                            lastRecommendation = RecommendationEngine.recommend(
                                lastResults, lastLocations, acState)
                        }
                        showTab()
                    }
                })
            }
        c.addView(rowBox)
        if (acState != AcState.ON) {
            c.addView(gap(UiTokens.GAP_S))
            c.addView(body(s.acHowTo, UiTokens.BODY_S))
        }
        c.addView(gap(UiTokens.GAP_S))
        c.addView(actionButton(s.acOpenWindscribe, primary = false) { openWindscribe() })
        return c
    }

    // ---------- Scan ----------
    private lateinit var scanButton: Button
    private lateinit var progressBar: ProgressBar
    private lateinit var progressLabel: TextView

    private fun showScan() {
        content.removeAllViews()
        content.addView(dotMatrixBlock())
        val netCard = card()
        netCard.addView(row(
            text(s.currentNetwork, UiTokens.BODY_S, secondary, bold = true),
            spacer(), badge(networkType(), lime)
        ))
        netCard.addView(gap(4))
        netCard.addView(body(s.networkHint, UiTokens.BODY_S))
        content.addView(netCard)
        content.addView(antiCensorshipCard())

        val history = loadHistory()
        val aiCard = card(limeContainer)
        aiCard.addView(text(s.aiTitle, UiTokens.TITLE_S, lime, bold = true))
        aiCard.addView(gap(4))
        val now = System.currentTimeMillis()
        val predictedLoc = AdaptiveEngine.predictBest(history.values.filter { it.key.startsWith("loc:") }, now)
        val predictedCombo = AdaptiveEngine.predictBest(history.values.filter { it.key.startsWith("combo:") }, now)
        if (scanCount == 0 || (predictedLoc == null && predictedCombo == null)) {
            aiCard.addView(body(s.aiNoHistory, UiTokens.BODY, onSurface))
        } else {
            val parts = mutableListOf<String>()
            predictedLoc?.let { e ->
                Locations.all.firstOrNull { "loc:${it.probeHost}" == e.key }
                    ?.let { parts.add("${it.flag} ${countryName(it)}") }
            }
            predictedCombo?.let { e ->
                Combos.all.firstOrNull { "combo:${it.id}" == e.key }
                    ?.let { parts.add("${it.protocol} • ${s.portLabel(it.port)}") }
            }
            if (parts.isNotEmpty()) aiCard.addView(body(s.aiPredicted(parts.joinToString("  +  ")), UiTokens.BODY, onSurface))
            aiCard.addView(body(s.aiLearned(scanCount), UiTokens.BODY_S))
            aiCard.addView(Button(this).apply {
                text = "🗑  " + s.clearHistory; textSize = UiTokens.BODY_S; typeface = fontBold; isAllCaps = false
                setTextColor(lime); background = ripple(surfaceHi, 24, outline)
                setPadding(dp(16), 0, dp(16), 0)
                minHeight = dp(UiTokens.TOUCH)
                layoutParams = LinearLayout.LayoutParams(-2, dp(UiTokens.TOUCH))
                    .apply { setMargins(0, dp(UiTokens.GAP_S), 0, 0) }
                setOnClickListener {
                    prefs.edit().remove("history").putInt("scan_count", 0).apply()
                    scanCount = 0; lastReasons = emptyMap(); showScan()
                }
            })
        }
        content.addView(aiCard)

        scanButton = Button(this).apply {
            text = if (lastLocations.isEmpty()) s.startScan else s.scanAgain
            textSize = UiTokens.TITLE_S; typeface = fontBold; isAllCaps = false
            setTextColor(Color.BLACK); background = ripple(Color.WHITE, 30)
            minHeight = dp(60)
            layoutParams = LinearLayout.LayoutParams(-1, dp(60))
                .apply { setMargins(0, dp(UiTokens.GAP), 0, dp(UiTokens.GAP_S)) }
            setOnClickListener { runScan() }
        }
        content.addView(scanButton)
        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; progress = 0; visibility = View.GONE
            progressTintList = ColorStateList.valueOf(lime)
            progressBackgroundTintList = ColorStateList.valueOf(surfaceHi)
            layoutParams = LinearLayout.LayoutParams(-1, dp(6))
                .apply { setMargins(0, dp(UiTokens.GAP_S), 0, dp(4)) }
        }
        content.addView(progressBar)
        progressLabel = body("", UiTokens.BODY_S)
        content.addView(progressLabel)
        content.addView(chipsRow())
        content.addView(statCards())
        if (lastLocations.isNotEmpty()) renderResultsInto(content)
    }

    private fun runScan() {
        if (networkType() == s.netNone) {
            progressLabel.text = s.scanError
            return
        }
        updateDotMatrix(scanning = true)
        scanButton.isEnabled = false
        scanButton.text = s.scanning
        progressBar.visibility = View.VISIBLE
        progressBar.progress = 0
        while (content.childCount > 6) content.removeViewAt(content.childCount - 1)
        val total = Combos.all.size + Locations.all.size
        val done = AtomicInteger(0)
        fun tick(label: String) {
            val d = done.incrementAndGet()
            runOnUiThread {
                progressBar.progress = d * 100 / total
                progressLabel.text = "$label — ${s.progress(d, total)}"
            }
        }
        val vpnActive = networkType() == s.netVpn
        executor.execute {
          try {
            if (!BaseCheck.online()) {
                runOnUiThread {
                    updateDotMatrix(); progressBar.visibility = View.GONE
                    progressLabel.text = s.scanBaseDown
                    scanButton.isEnabled = true; scanButton.text = s.scanAgain
                }
                return@execute
            }
            val now = System.currentTimeMillis()
            val history = loadHistory()
            val comboFutures = Combos.all.map { c ->
                probePool.submit<ScanResult> { Probe.run(c).also { tick(s.testingProtocol(c.protocol)) } }
            }
            val infoFuture = probePool.submit<NetInfo?> { NetCheck.netInfo() }
            val speedFuture = probePool.submit<Double?> { NetCheck.speedMbps() }
            val rawResults = comboFutures.map { runCatching { it.get(25, java.util.concurrent.TimeUnit.SECONDS) }.getOrElse { c -> ScanResult(Combos.all[comboFutures.indexOf(it)], false, null, "مهلت اسکن تمام شد", 0, "Scan timed out", Evidence.FAILED) } }
            val reasons = mutableMapOf<String, Adjusted>()
            val results = Ranking.rank(rawResults)
            val bestScore = results.filter { it.evidence == Evidence.CONFIRMED }
                .maxOfOrNull { it.score } ?: 0
            val locFutures = Locations.all.map { loc ->
                probePool.submit<LocationResult> {
                    LocationProbe.run(loc, bestScore).also { tick(s.checkingLocation(countryName(loc))) }
                }
            }
            val rawLocations = locFutures.mapIndexed { i, fut -> runCatching { fut.get(30, java.util.concurrent.TimeUnit.SECONDS) }.getOrElse { LocationResult(Locations.all[i], false, null, 0, 0, LocationProbe.ATTEMPTS, 0) } }
            lastLocations = LocationRanking.rank(rawLocations)
            lastResults = results
            lastRecommendation = RecommendationEngine.recommend(results, lastLocations, acState)
            lastBest = results.firstOrNull {
                it.combo.protocol == lastRecommendation!!.protocol &&
                    it.combo.port == lastRecommendation!!.port
            } ?: results.firstOrNull { it.evidence == Evidence.CONFIRMED }
            lastReasons = reasons
            rawResults.forEach { r ->
                val k = "combo:${r.combo.id}"
                history[k] = (history[k] ?: HistoryEntry(k)).record(r.ok, r.score, now)
            }
            rawLocations.forEach { r ->
                val k = "loc:${r.location.probeHost}"
                history[k] = (history[k] ?: HistoryEntry(k)).record(r.reachable, r.likelihood, now)
            }
            scanCount += 1
            saveHistory(history)
            val info = runCatching { infoFuture.get() }.getOrNull()
            val speed = runCatching { speedFuture.get() }.getOrNull()
            runOnUiThread {
                updateDotMatrix()
                progressBar.visibility = View.GONE
                progressLabel.text = buildString {
                    if (info != null) append(s.ipLine(info.ip))
                    if (info != null && info.isp.isNotEmpty()) append(" • ${info.isp}")
                    if (speed != null) append(" • ${s.speedLine(speed)}")
                }
                scanButton.isEnabled = true
                scanButton.text = s.scanAgain
                renderResultsInto(content)
            }
          } catch (e: Exception) {
            runOnUiThread {
                updateDotMatrix()
                progressBar.visibility = View.GONE
                progressLabel.text = s.scanError
                scanButton.isEnabled = true
                scanButton.text = s.scanAgain
            }
          }
        }
    }

    private fun likelihoodColor(l: Int) = when {
        l >= 60 -> lime; l >= 40 -> warn; l > 0 -> bad; else -> secondary
    }

    private fun renderResultsInto(parent: LinearLayout) {
        if (networkType() == s.netVpn) parent.addView(body(s.scanVpnWarning, UiTokens.BODY_S).apply { setTextColor(warn) })
        if (lastResults.isNotEmpty()) {
            val sum = card()
            sum.addView(body(s.scanSummaryTitle, UiTokens.BODY, onSurface))
            sum.addView(body(s.scanSummary(
                lastResults.count { it.evidence == Evidence.CONFIRMED },
                lastResults.count { it.evidence == Evidence.FAILED },
                lastResults.count { it.evidence == Evidence.INCONCLUSIVE },
                lastLocations.count { it.reachable }, lastLocations.size), UiTokens.BODY_S))
            parent.addView(sum)
        }
        val rec = lastRecommendation
        if (rec != null) {
            parent.addView(heading(s.bestCombo))
            val hero = card(limeContainer)
            if (rec.location != null) {
                hero.addView(text(
                    "${rec.location.location.flag} ${countryName(rec.location.location)} — ${cityName(rec.location.location)}",
                    UiTokens.HEADLINE, onSurface, bold = true))
            } else {
                hero.addView(text(s.noConfirmedTitle, UiTokens.HEADLINE, onSurface, bold = true))
            }
            hero.addView(text("${rec.protocol} • ${s.portLabel(rec.port)}",
                UiTokens.TITLE_S, lime, bold = true))
            hero.addView(gap(UiTokens.GAP_S))
            hero.addView(row(
                badge(s.confidenceText(rec.confidence),
                    when (rec.confidence) {
                        Confidence.HIGH -> lime
                        Confidence.MEDIUM -> warn
                        else -> bad
                    }),
                spacer(),
                rec.location?.let {
                    body("${s.gradeText(it.grade)} • ${s.probeCount(it.probeSuccesses, it.probeAttempts)} • " +
                        (it.latencyMs?.let { ms -> s.latency(ms) } ?: ""), UiTokens.BODY_S)
                } ?: body("", UiTokens.BODY_S)
            ))
            hero.addView(gap(UiTokens.GAP_S))
            hero.addView(body("${s.acModeLabel}: ${s.acModeText(rec.mode)}",
                UiTokens.BODY, onSurface))
            hero.addView(gap(4))
            hero.addView(body(if (s.fa) rec.reasonFa else rec.reasonEn, UiTokens.BODY_S))
            hero.addView(gap(UiTokens.GAP_S))
            hero.addView(body(s.tryOrderTitle, UiTokens.BODY, onSurface))
            (if (s.fa) rec.tryOrderFa else rec.tryOrderEn).forEach { step ->
                hero.addView(body(step, UiTokens.BODY_S))
            }
            hero.addView(gap(UiTokens.GAP_S))
            hero.addView(actionButton(s.acOpenWindscribe, primary = true) { openWindscribe() })
            parent.addView(hero)
        }

        if (lastLocations.isNotEmpty()) {
            parent.addView(heading(s.locationsByLikelihood))
            parent.addView(body(s.locationsNote, UiTokens.BODY_S))
            parent.addView(gap(UiTokens.GAP_S))
            lastLocations.forEachIndexed { i, r -> parent.addView(locationCard(i + 1, r)) }
        }

        if (lastResults.isNotEmpty()) {
            parent.addView(heading(s.protocolResults))
            lastResults.forEach { r ->
                val c = card()
                c.addView(row(
                    text("${r.combo.protocol} • ${s.num(r.combo.port)}", UiTokens.TITLE_S, onSurface, bold = true),
                    spacer(),
                    badge(when (r.evidence) {
                        Evidence.CONFIRMED -> s.scoreBadge(r.score)
                        Evidence.INCONCLUSIVE -> s.inconclusiveBadge
                        Evidence.FAILED -> s.noReply
                    }, likelihoodColor(r.score))
                ))
                c.addView(scoreBar(r.score, likelihoodColor(r.score)))
                val detail = if (s.fa) r.detailFa else r.detailEn.ifEmpty { r.detailFa }
                val note = if (s.fa) r.combo.noteFa else r.combo.noteEn.ifEmpty { r.combo.noteFa }
                c.addView(body((r.latencyMs?.let { "${s.latency(it)} • " } ?: "") + detail, UiTokens.BODY_S))
                c.addView(body(note, UiTokens.BODY_S))
                parent.addView(c)
            }
            parent.addView(gap(UiTokens.GAP_S))
            parent.addView(body(s.honestLimit, UiTokens.BODY_S))
        }
    }

    private fun locationCard(rank: Int, r: LocationResult): View {
        val c = card(if (rank == 1 && r.reachable) limeContainer else surface)
        c.addView(row(
            text("${s.num(rank)}. ${r.location.flag} ${countryName(r.location)} — ${cityName(r.location)}",
                UiTokens.TITLE_S, onSurface, bold = true).apply {
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            },
            badge("${s.gradeText(r.grade)} • ${s.probeCount(r.probeSuccesses, r.probeAttempts)}",
                likelihoodColor(r.likelihood))
        ))
        c.addView(scoreBar(r.likelihood, likelihoodColor(r.likelihood)))
        c.addView(body(
            (r.latencyMs?.let { "${s.pathLatency(it)} • " } ?: "${s.noPathReply} • ") + locNote(r.location),
            UiTokens.BODY_S))
        return c
    }


    // ---------- VPN (real WireGuard connection) ----------
    private fun showVpn() {
        content.removeAllViews()
        content.addView(heading(s.vpnTitle))
        val methodCard = card()
        methodCard.addView(body(s.methodTitle, UiTokens.BODY, onSurface))
        val methodRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(VpnMethod.AMNEZIAWG to s.methodAwg,
               VpnMethod.WIREGUARD to s.methodWg,
               VpnMethod.OPENVPN_TCP to s.methodOvpn).forEach { (m, label) ->
            val selected = vpnManager.method == m
            methodRow.addView(Button(this).apply {
                text = label; textSize = UiTokens.LABEL; typeface = fontBold; isAllCaps = false
                setTextColor(if (selected) Color.BLACK else lime)
                background = ripple(if (selected) lime else surfaceHi, 24, outline)
                minHeight = dp(UiTokens.TOUCH)
                setPadding(dp(4), dp(8), dp(4), dp(8))
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                    .apply { setMargins(dp(3), dp(3), dp(3), dp(3)) }
                isSelected = selected
                setOnClickListener { vpnManager.method = m; showVpn() }
            })
        }
        methodCard.addView(methodRow)
        methodCard.addView(body(when (vpnManager.method) {
            VpnMethod.AMNEZIAWG -> s.methodAwgNote
            VpnMethod.WIREGUARD -> s.methodWgNote
            VpnMethod.OPENVPN_TCP -> s.ovpnIntro
        }, UiTokens.BODY_S))
        content.addView(methodCard)
        val statusCard = card(limeContainer)
        vpnStatusText = text(if (vpnManager.isUp) s.vpnConnected else s.vpnDisconnected,
            UiTokens.TITLE_S, onSurface, bold = true)
        statusCard.addView(vpnStatusText)
        val info = vpnManager.configInfo()
        if (info?.firstPeer != null) {
            statusCard.addView(gap(4))
            statusCard.addView(body(s.vpnEndpoint(info.firstPeer!!.endpoint), UiTokens.BODY_S))
            info.firstPeer!!.endpointPort?.takeIf { it > 1024 }?.let { port ->
                statusCard.addView(body(s.vpnHighPortWarning(port), UiTokens.BODY_S)
                    .apply { setTextColor(warn) })
            }
            if (vpnManager.isUp) {
                val hs = vpnManager.latestHandshakeEpochMs()
                statusCard.addView(body(
                    if (hs > 0) s.vpnHandshakeAge(
                        ((System.currentTimeMillis() - hs) / 1000).coerceAtLeast(0))
                    else s.vpnNoHandshakeYet, UiTokens.BODY_S))
            }
            val bestLoc = lastLocations.firstOrNull { it.reachable }
            if (bestLoc != null) {
                val code = WgConfig.endpointCountryCode(info.firstPeer!!.endpointHost)
                statusCard.addView(body(
                    s.vpnBestCompare(countryName(bestLoc.location), code == bestLoc.location.code),
                    UiTokens.BODY_S))
            }
        } else {
            statusCard.addView(gap(4))
            statusCard.addView(body(s.vpnNoConfig, UiTokens.BODY_S))
        }
        val statsText = body("", UiTokens.BODY_S)
        statusCard.addView(statsText)
        vpnConnectButton = Button(this).apply {
            text = if (vpnManager.isUp) s.vpnDisconnect else s.vpnConnect
            textSize = UiTokens.TITLE_S; typeface = fontBold; isAllCaps = false
            setTextColor(Color.BLACK); background = ripple(Color.WHITE, 30)
            minHeight = dp(60)
            layoutParams = LinearLayout.LayoutParams(-1, dp(60))
                .apply { setMargins(0, dp(UiTokens.GAP), 0, dp(UiTokens.GAP_S)) }
            setOnClickListener { onConnectClicked(statsText) }
        }
        statusCard.addView(vpnConnectButton)
        statusCard.addView(actionButton(s.vpnRefreshStats, primary = false) {
            val st = vpnManager.statistics()
            statsText.text = when {
                st == null -> ""
                vpnManager.isUp && st.first == 0L ->
                    s.vpnStats(formatBytes(st.first), formatBytes(st.second)) +
                        "\n" + s.vpnZeroDownload
                else -> s.vpnStats(formatBytes(st.first), formatBytes(st.second))
            }
        })
        content.addView(statusCard)

        val importCard = card()
        importCard.addView(body(s.vpnIntro, UiTokens.BODY, onSurface))
        s.vpnSteps.forEachIndexed { i, step -> importCard.addView(stepRow(i + 1, step)) }
        importCard.addView(gap(UiTokens.GAP_S))
        importCard.addView(actionButton(s.vpnGetConfig, primary = true) {
            runCatching {
                startActivity(Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://windscribe.com/getconfig/wireguard")))
            }
        })
        importCard.addView(gap(UiTokens.GAP_S))
        importCard.addView(body(s.wgLocationsTitle, UiTokens.BODY, onSurface))
        importCard.addView(body(s.wgLocationsNote, UiTokens.BODY_S))
        val wgCodes = listOf("AE", "TR", "NL", "DE", "FR", "CH", "AT", "PL", "SE", "GB")
        val selectedWg = prefs.getStringSet("wg_locations_v313", wgCodes.toSet()) ?: wgCodes.toSet()
        var rowBox = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        wgCodes.forEachIndexed { i, code ->
            if (i % 4 == 0 && i > 0) {
                importCard.addView(rowBox)
                rowBox = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            }
            val loc = Locations.all.first { it.code == code }
            val selected = code in selectedWg
            rowBox.addView(Button(this).apply {
                text = "${loc.flag} ${countryName(loc)}"
                textSize = UiTokens.LABEL; typeface = fontBold; isAllCaps = false
                setTextColor(if (selected) Color.BLACK else lime)
                background = ripple(if (selected) lime else surfaceHi, 24, outline)
                minHeight = dp(UiTokens.TOUCH)
                setPadding(dp(4), dp(8), dp(4), dp(8))
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                    .apply { setMargins(dp(3), dp(3), dp(3), dp(3)) }
                isSelected = selected
                setOnClickListener {
                    val cur = (prefs.getStringSet("wg_locations_v313", wgCodes.toSet())
                        ?: wgCodes.toSet()).toMutableSet()
                    if (code in cur) cur.remove(code) else cur.add(code)
                    prefs.edit().putStringSet("wg_locations_v313", cur).apply()
                    showVpn()
                }
            })
        }
        importCard.addView(rowBox)
        // Config-list priority verified live on windscribe.com: the generator
        // names them by city only — "Dubai - Khalifa" first, then
        // "Istanbul - Lygos", then Europe.
        val suggestedWg = listOf("AE", "TR").firstOrNull { it in selectedWg }
            ?.let { code -> Locations.all.first { it.code == code } }
            ?: lastLocations.firstOrNull {
                it.reachable && it.location.code in selectedWg
            }?.location
            ?: Locations.all.first { it.code in selectedWg || it.code == "NL" }
        val suggestedName = when (suggestedWg.code) {
            "AE" -> "Dubai - Khalifa"
            "TR" -> "Istanbul - Lygos"
            else -> countryName(suggestedWg)
        }
        importCard.addView(body(s.wgSuggestedConfig(suggestedName),
            UiTokens.BODY, lime))
        importCard.addView(gap(UiTokens.GAP_S))
        val paste = EditText(this).apply {
            hint = s.vpnPasteHint
            setTextColor(onSurface); setHintTextColor(secondary)
            typeface = fontRegular; textSize = UiTokens.BODY_S
            background = shape(surfaceHi, UiTokens.RADIUS, outline)
            setPadding(dp(UiTokens.CARD_PAD), dp(UiTokens.CARD_PAD), dp(UiTokens.CARD_PAD), dp(UiTokens.CARD_PAD))
            minLines = 4; maxLines = 8
            textDirection = View.TEXT_DIRECTION_LTR
            layoutParams = LinearLayout.LayoutParams(-1, -2)
        }
        importCard.addView(paste)
        val importMsg = body("", UiTokens.BODY_S)
        importCard.addView(gap(UiTokens.GAP_S))
        importCard.addView(actionButton(s.vpnSaveConfig, primary = true) {
            runCatching { vpnManager.saveConfig(paste.text.toString()) }
                .onSuccess { paste.setText(""); importMsg.text = s.vpnSaved; showVpn() }
                .onFailure { importMsg.text = s.vpnErrorText(it.message ?: "") }
        })
        importCard.addView(gap(4))
        importCard.addView(actionButton(s.vpnPickFile, primary = false) {
            runCatching {
                startActivityForResult(
                    Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE); type = "*/*"
                    }, REQ_PICK_CONFIG)
            }
        })
        if (vpnManager.hasConfig()) {
            importCard.addView(gap(4))
            importCard.addView(actionButton(s.vpnDeleteConfig, primary = false) {
                vpnManager.deleteConfig(); importMsg.text = s.vpnDeleted; showVpn()
            })
        }
        importCard.addView(importMsg)
        content.addView(importCard)
        content.addView(ovpnCard())

        // Split tunnelling
        content.addView(heading(s.splitTitle))
        val splitCard = card()
        splitCard.addView(body(s.splitIntro, UiTokens.BODY, onSurface))
        splitCard.addView(gap(UiTokens.GAP_S))
        val modeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val modes = listOf(
            SplitMode.ALL to s.splitAll,
            SplitMode.ONLY_SELECTED to s.splitOnly,
            SplitMode.EXCEPT_SELECTED to s.splitExcept
        )
        modes.forEach { (mode, label) ->
            val selected = vpnManager.splitMode == mode
            modeRow.addView(Button(this).apply {
                text = label; textSize = UiTokens.LABEL; typeface = fontBold; isAllCaps = false
                setTextColor(if (selected) Color.BLACK else lime)
                background = ripple(if (selected) lime else surfaceHi, 24, outline)
                minHeight = dp(UiTokens.TOUCH)
                setPadding(dp(6), dp(8), dp(6), dp(8))
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                    .apply { setMargins(dp(3), 0, dp(3), 0) }
                setOnClickListener { vpnManager.splitMode = mode; showVpn() }
            })
        }
        splitCard.addView(modeRow)
        val countText = body(s.splitCount(vpnManager.splitApps.size), UiTokens.BODY_S)
        splitCard.addView(gap(4))
        splitCard.addView(countText)
        if (vpnManager.splitMode != SplitMode.ALL) {
            launcherApps().forEach { (label, pkg) ->
                val rowBox = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    layoutParams = LinearLayout.LayoutParams(-1, -2)
                        .apply { setMargins(0, dp(2), 0, dp(2)) }
                }
                val check = CheckBox(this).apply {
                    isChecked = pkg in vpnManager.splitApps
                    buttonTintList = ColorStateList.valueOf(lime)
                    contentDescription = label
                    layoutParams = LinearLayout.LayoutParams(dp(UiTokens.TOUCH), dp(UiTokens.TOUCH))
                    setOnCheckedChangeListener { _, checked ->
                        val cur = vpnManager.splitApps.toMutableSet()
                        if (checked) cur.add(pkg) else cur.remove(pkg)
                        vpnManager.splitApps = cur
                        countText.text = s.splitCount(cur.size)
                    }
                }
                rowBox.addView(check)
                rowBox.addView(body(label, UiTokens.BODY, onSurface).apply {
                    layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                    setOnClickListener { check.isChecked = !check.isChecked }
                })
                splitCard.addView(rowBox)
            }
        }
        content.addView(splitCard)
    }


    private fun ovpnCard(): View {
        val c = card()
        c.addView(body(s.ovpnTitle, UiTokens.BODY, onSurface))
        c.addView(body(s.ovpnIntro, UiTokens.BODY_S))
        c.addView(gap(UiTokens.GAP_S))
        c.addView(actionButton(s.ovpnGetConfig, primary = false) {
            runCatching { startActivity(Intent(Intent.ACTION_VIEW,
                Uri.parse("https://windscribe.com/getconfig/openvpn"))) }
        })
        vpnManager.ovpnInfo()?.let { c.addView(body(s.ovpnServer(it.host, it.port), UiTokens.BODY_S)) }
        val paste = EditText(this).apply {
            hint = s.ovpnPasteHint
            setTextColor(onSurface); setHintTextColor(secondary)
            typeface = fontRegular; textSize = UiTokens.BODY_S
            background = shape(surfaceHi, UiTokens.RADIUS, outline)
            setPadding(dp(UiTokens.CARD_PAD), dp(UiTokens.CARD_PAD), dp(UiTokens.CARD_PAD), dp(UiTokens.CARD_PAD))
            minLines = 4; maxLines = 8
            textDirection = View.TEXT_DIRECTION_LTR
            layoutParams = LinearLayout.LayoutParams(-1, -2)
        }
        c.addView(gap(UiTokens.GAP_S)); c.addView(paste)
        val msg = body("", UiTokens.BODY_S)
        c.addView(gap(UiTokens.GAP_S))
        c.addView(actionButton(s.ovpnSave, primary = true) {
            runCatching { vpnManager.saveOvpnConfig(paste.text.toString()) }
                .onSuccess { paste.setText(""); msg.text = s.ovpnSaved; showVpn() }
                .onFailure { msg.text = s.ovpnInvalid }
        })
        if (vpnManager.hasOvpnConfig()) {
            listOf(443, 123, 8080).forEach { port ->
                c.addView(gap(4))
                c.addView(actionButton(s.ovpnConnectPort(port), primary = port == 443) {
                    ovpnProbeAndHandOff(port, msg)
                })
            }
            c.addView(gap(4))
            c.addView(actionButton(s.ovpnDelete, primary = false) {
                vpnManager.deleteOvpnConfig(); showVpn()
            })
        }
        c.addView(msg)
        return c
    }

    private fun ovpnProbeAndHandOff(port: Int, msg: TextView) {
        val text = vpnManager.loadOvpnConfig() ?: run { msg.text = s.ovpnInvalid; return }
        val info = runCatching { OvpnConfig.parse(text) }.getOrElse {
            msg.text = s.ovpnInvalid; return }
        msg.text = s.ovpnProbing
        executor.execute {
            val reachable = runCatching {
                java.net.Socket().use { sock ->
                    sock.connect(java.net.InetSocketAddress(info.host, port), 6000)
                    true
                }
            }.getOrDefault(false)
            runOnUiThread {
                if (!reachable) { msg.text = s.ovpnProbeFail(port); return@runOnUiThread }
                val tcpText = runCatching { OvpnConfig.toTcp(text, port) }.getOrElse {
                    msg.text = s.ovpnInvalid; return@runOnUiThread }
                val file = java.io.File(cacheDir, "smartscanner.ovpn")
                runCatching { file.writeText(tcpText) }
                val uri = Uri.parse("content://" + packageName + ".fileprovider/smartscanner.ovpn")
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/x-openvpn-profile")
                    setPackage("de.blinkt.openvpn")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val opened = runCatching { startActivity(intent); true }.getOrDefault(false)
                if (opened) {
                    msg.text = s.ovpnProbeOk(port)
                } else {
                    msg.text = s.ovpnNeedApp
                    runCatching { startActivity(Intent(Intent.ACTION_VIEW,
                        Uri.parse("market://details?id=de.blinkt.openvpn"))) }
                        .onFailure { runCatching { startActivity(Intent(Intent.ACTION_VIEW,
                            Uri.parse("https://f-droid.org/packages/de.blinkt.openvpn/"))) } }
                }
            }
        }
    }

    private fun launcherApps(): List<Pair<String, String>> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return runCatching {
            packageManager.queryIntentActivities(intent, 0)
                .map { it.loadLabel(packageManager).toString() to it.activityInfo.packageName }
                .filter { it.second != packageName }
                .distinctBy { it.second }
                .sortedBy { it.first.lowercase() }
        }.getOrDefault(emptyList())
    }

    private fun formatBytes(bytes: Long): String = when {
        bytes >= 1_000_000_000 -> String.format("%.2f GB", bytes / 1e9)
        bytes >= 1_000_000 -> String.format("%.1f MB", bytes / 1e6)
        bytes >= 1_000 -> String.format("%.1f KB", bytes / 1e3)
        else -> "$bytes B"
    }

    private fun onConnectClicked(statsText: TextView) {
        if (vpnManager.isUp) {
            vpnConnectButton?.isEnabled = false
            executor.execute {
                runCatching { vpnManager.disconnect() }
                runOnUiThread { if (tab == 1) showVpn() }
            }
            return
        }
        if (vpnManager.method == VpnMethod.OPENVPN_TCP) {
            vpnStatusText?.text = s.vpnOvpnUseCard; return
        }
        if (!vpnManager.hasConfig()) { vpnStatusText?.text = s.vpnNoConfigMsg; return }
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            runCatching { requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 7) }
        }
        val prepare = VpnService.prepare(this)
        if (prepare != null) {
            startActivityForResult(prepare, REQ_VPN_PERMISSION)
        } else {
            doConnect(statsText)
        }
    }

    private fun doConnect(statsText: TextView? = null) {
        vpnStatusText?.text = s.vpnVerifying
        vpnConnectButton?.isEnabled = false
        executor.execute {
            val result = runCatching { vpnManager.connectVerified() }
            runOnUiThread {
                if (tab != 1) return@runOnUiThread
                val outcome = result.getOrNull()
                when {
                    outcome?.verdict == HandshakeVerdict.CONNECTED -> showVpn()
                    outcome != null -> {
                        vpnStatusText?.text = s.vpnVerdictText(outcome.verdict)
                        vpnConnectButton?.isEnabled = true
                        showVpnFallbacks()
                    }
                    else -> {
                        vpnStatusText?.text =
                            s.vpnErrorText(result.exceptionOrNull()?.message ?: "")
                        vpnConnectButton?.isEnabled = true
                        showVpnFallbacks()
                    }
                }
            }
        }
    }

    /** After a failed WireGuard attempt: other ports + fallback path. */
    private fun showVpnFallbacks() {
        val cardBox = card()
        listOf(443, 53, 80).forEach { port ->
            cardBox.addView(actionButton(s.vpnTryPort(port), primary = false) {
                runCatching { vpnManager.changeEndpointPort(port) }
                    .onSuccess { doConnect() }
                    .onFailure { vpnStatusText?.text = s.vpnErrorText(it.message ?: "") }
            })
            cardBox.addView(gap(4))
        }
        cardBox.addView(actionButton(s.vpnFallbackPath, primary = true) {
            tab = 3; buildTabs(); showTab()
        })
        content.addView(cardBox)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            REQ_VPN_PERMISSION -> if (resultCode == RESULT_OK) doConnect() else { vpnStatusText?.text = s.vpnPermissionDenied; vpnConnectButton?.isEnabled = true }
            REQ_PICK_CONFIG -> {
                val uri = data?.data ?: return
                executor.execute {
                    val text = runCatching {
                        contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: ""
                    }.getOrDefault("")
                    val saved = runCatching { vpnManager.saveConfig(text) }
                    runOnUiThread {
                        if (tab == 1) showVpn()
                        if (saved.isFailure) vpnStatusText?.text =
                            s.vpnErrorText(saved.exceptionOrNull()?.message ?: "")
                    }
                }
            }
        }
    }

    private fun showLocationsIntro() {
        content.removeAllViews()
        content.addView(heading(s.locationsTitle))
        if (lastLocations.isEmpty()) {
            content.addView(body(s.locationsIntro))
            content.addView(gap(UiTokens.GAP_S))
            content.addView(body(s.locationsChecked +
                Locations.all.joinToString(if (s.fa) "، " else ", ") { "${it.flag} ${countryName(it)}" }))
        } else {
            content.addView(body(s.locationsRankedNote, UiTokens.BODY_S))
            content.addView(gap(UiTokens.GAP_S))
            lastLocations.forEachIndexed { i, r -> content.addView(locationCard(i + 1, r)) }
        }
    }

    private fun showGuide() {
        content.removeAllViews()
        content.addView(heading(s.guideTitle))
        // Step number is a separate circular view: no bidi reordering of "۱)"
        s.guideSteps.forEachIndexed { i, step ->
            val c = card()
            val number = text(s.num(i + 1), UiTokens.BODY, Color.BLACK, bold = true, singleLine = true).apply {
                background = shape(lime, 14)
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(dp(28), dp(28))
                contentDescription = s.num(i + 1)
            }
            val stepText = body(step, UiTokens.BODY, onSurface).apply {
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                setPadding(dp(UiTokens.GAP), 0, dp(UiTokens.GAP), 0)
            }
            c.addView(LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.TOP
                addView(number); addView(stepText)
            })
            content.addView(c)
        }
        content.addView(gap(UiTokens.GAP_S))
        content.addView(body(s.guideNote, UiTokens.BODY_S))
        content.addView(heading(s.acTitle))
        content.addView(antiCensorshipCard())
        lastRecommendation?.let { rec ->
            val c = card(limeContainer)
            c.addView(body(s.tryOrderTitle, UiTokens.BODY, onSurface))
            (if (s.fa) rec.tryOrderFa else rec.tryOrderEn).forEach { step ->
                c.addView(body(step, UiTokens.BODY_S))
            }
            content.addView(c)
        }

        // Extension path: official Windscribe browser extension / Stealth 443
        content.addView(heading(s.extTitle))
        val extCard = card(limeContainer)
        extCard.addView(body(s.extWhy, UiTokens.BODY, onSurface))
        s.extSteps.forEachIndexed { i, step -> extCard.addView(stepRow(i + 1, step)) }
        extCard.addView(gap(UiTokens.GAP_S))
        extCard.addView(actionButton(s.extButton, primary = true) {
            runCatching {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://windscribe.com/download")))
            }
        })
        extCard.addView(gap(4))
        extCard.addView(body(s.extNote, UiTokens.BODY_S))
        content.addView(extCard)

        // Kill switch guide + official VPN settings intent
        content.addView(heading(s.killTitle))
        val killCard = card()
        s.killSteps.forEachIndexed { i, step -> killCard.addView(stepRow(i + 1, step)) }
        killCard.addView(gap(UiTokens.GAP_S))
        killCard.addView(actionButton(s.killButton, primary = false) {
            runCatching { startActivity(Intent(Settings.ACTION_VPN_SETTINGS)) }
                .onFailure {
                    runCatching { startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS)) }
                }
        })
        killCard.addView(gap(4))
        killCard.addView(body(s.killNote, UiTokens.BODY_S))
        content.addView(killCard)

        // Leak test (user-tap only)
        content.addView(heading(s.leakTitle))
        val leakCard = card()
        leakCard.addView(body(s.leakIntro, UiTokens.BODY, onSurface))
        leakCard.addView(gap(UiTokens.GAP_S))
        val leakResult = body("", UiTokens.BODY, onSurface)
        val leakBtn = actionButton(s.leakButton, primary = true) { }
        leakBtn.setOnClickListener { runLeakTest(leakBtn, leakResult) }
        leakCard.addView(leakBtn)
        leakCard.addView(gap(4))
        leakCard.addView(leakResult)
        content.addView(leakCard)
    }

    private fun stepRow(index: Int, step: String): View {
        val number = text(s.num(index), UiTokens.BODY, Color.BLACK, bold = true, singleLine = true).apply {
            background = shape(lime, 14)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(dp(28), dp(28))
            contentDescription = s.num(index)
        }
        val stepText = body(step, UiTokens.BODY, onSurface).apply {
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            setPadding(dp(UiTokens.GAP), 0, dp(UiTokens.GAP), 0)
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
            layoutParams = LinearLayout.LayoutParams(-1, -2)
                .apply { setMargins(0, dp(UiTokens.GAP_S / 2), 0, dp(UiTokens.GAP_S / 2)) }
            addView(number); addView(stepText)
        }
    }

    private fun actionButton(label: String, primary: Boolean, onClick: () -> Unit) = Button(this).apply {
        text = label; textSize = UiTokens.BODY; typeface = fontBold; isAllCaps = false
        setTextColor(if (primary) Color.BLACK else lime)
        background = ripple(if (primary) Color.WHITE else surfaceHi, 28, if (primary) null else outline)
        minHeight = dp(UiTokens.TOUCH)
        setPadding(dp(16), dp(10), dp(16), dp(10))
        layoutParams = LinearLayout.LayoutParams(-1, -2)
        setOnClickListener { onClick() }
    }

    private fun runLeakTest(button: Button, result: TextView) {
        button.isEnabled = false
        button.text = s.leakRunning
        result.text = ""
        executor.execute {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val caps = cm.getNetworkCapabilities(cm.activeNetwork)
            val vpnActive = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
            val dnsServers = runCatching {
                cm.getLinkProperties(cm.activeNetwork)?.dnsServers
                    ?.map { it.hostAddress ?: it.toString() } ?: emptyList()
            }.getOrDefault(emptyList())
            val info = NetCheck.netInfo()
            val resolves = LeakCheck.dnsResolves()
            val verdict = LeakCheck.evaluate(vpnActive, info?.country ?: "", dnsServers)
            runOnUiThread {
                button.isEnabled = true
                button.text = s.leakButton
                result.text = buildString {
                    if (info != null) append(s.leakIp(info.ip, info.country, info.isp)).append("\n")
                    append(s.leakDns(dnsServers.joinToString(", "), resolves)).append("\n")
                    append(s.leakVerdict(verdict))
                }
                result.setTextColor(when (verdict) {
                    LeakVerdict.OK -> lime
                    LeakVerdict.WARNING -> warn
                    else -> onSurface
                })
            }
        }
    }

    private fun showPrivacy() {
        content.removeAllViews()
        content.addView(heading(s.privacyTitle))
        s.privacyItems.forEach { item ->
            val c = card()
            c.addView(body(item, UiTokens.BODY, onSurface))
            content.addView(c)
        }
    }

    private companion object {
        const val REQ_VPN_PERMISSION = 41
        const val REQ_PICK_CONFIG = 42
    }

    override fun onDestroy() {
        executor.shutdownNow(); probePool.shutdownNow()
        super.onDestroy()
    }
}
