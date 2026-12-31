package com.smartscanner.app

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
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
    private val executor = Executors.newFixedThreadPool(8)
    private lateinit var content: LinearLayout
    private lateinit var tabBar: LinearLayout
    private var tab = 0
    private lateinit var s: Strings
    private var lastLocations: List<LocationResult> = emptyList()
    private var lastResults: List<ScanResult> = emptyList()
    private var lastBest: ScanResult? = null
    private var lastReasons: Map<String, Adjusted> = emptyMap()
    private var scanCount = 0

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
            setBackgroundColor(surface)
            setPadding(dp(UiTokens.GAP_S), dp(UiTokens.GAP_S), dp(UiTokens.GAP_S), dp(UiTokens.GAP_S))
            layoutParams = LinearLayout.LayoutParams(-1, -2)
        }
        root.addView(tabBar)
        setContentView(root)
        root.requestApplyInsets()
        buildTabs()
        showTab()
    }

    private fun showTab() = when (tab) {
        0 -> showScan(); 1 -> showLocationsIntro(); 2 -> showGuide(); else -> showPrivacy()
    }

    private fun header(): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(UiTokens.MARGIN), dp(UiTokens.GAP), dp(UiTokens.MARGIN), dp(UiTokens.GAP_S))
        }
        box.addView(ImageView(this).apply {
            setImageResource(R.mipmap.ic_launcher)
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        })
        val texts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            setPadding(dp(UiTokens.GAP), 0, dp(UiTokens.GAP), 0)
        }
        texts.addView(text(s.appTitle, UiTokens.TITLE, onSurface, bold = true, singleLine = true))
        texts.addView(text(s.appSubtitle, UiTokens.BODY_S, secondary, singleLine = true))
        box.addView(texts)
        box.addView(Button(this).apply {
            text = s.langButton; textSize = UiTokens.BODY; typeface = fontBold; isAllCaps = false
            setTextColor(lime); background = ripple(surfaceHi, 24, outline)
            minWidth = dp(UiTokens.TOUCH); minHeight = dp(UiTokens.TOUCH)
            layoutParams = LinearLayout.LayoutParams(dp(52), dp(UiTokens.TOUCH))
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
        listOf(s.tabScan, s.tabLocations, s.tabGuide, s.tabPrivacy).forEachIndexed { i, label ->
            val selected = i == tab
            tabBar.addView(Button(this).apply {
                text = label; textSize = UiTokens.BODY_S
                typeface = if (selected) fontBold else fontRegular
                isAllCaps = false; minHeight = dp(UiTokens.TOUCH)
                setPadding(dp(4), 0, dp(4), 0)
                maxLines = 1
                setTextColor(if (selected) Color.BLACK else secondary)
                background = ripple(if (selected) lime else Color.TRANSPARENT, 24)
                layoutParams = LinearLayout.LayoutParams(0, dp(UiTokens.TOUCH), 1f)
                    .apply { setMargins(dp(2), 0, dp(2), 0) }
                contentDescription = label
                isSelected = selected
                setOnClickListener { if (tab != i) { tab = i; buildTabs(); showTab() } }
            })
        }
    }

    // ---------- M3 text helpers ----------
    private fun text(t: String, size: Float, color: Int, bold: Boolean = false,
                     singleLine: Boolean = false, lineMult: Float = 1.45f) = TextView(this).apply {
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

    // ---------- Scan ----------
    private lateinit var scanButton: Button
    private lateinit var progressBar: ProgressBar
    private lateinit var progressLabel: TextView

    private fun showScan() {
        content.removeAllViews()
        val netCard = card()
        netCard.addView(row(
            text(s.currentNetwork, UiTokens.BODY_S, secondary, bold = true),
            spacer(), badge(networkType(), lime)
        ))
        netCard.addView(gap(4))
        netCard.addView(body(s.networkHint, UiTokens.BODY_S))
        content.addView(netCard)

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
                text = s.clearHistory; textSize = UiTokens.BODY_S; typeface = fontRegular; isAllCaps = false
                setTextColor(secondary); background = ripple(Color.TRANSPARENT, 24, outline)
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
            setTextColor(Color.BLACK); background = ripple(lime, 28)
            minHeight = dp(56)
            layoutParams = LinearLayout.LayoutParams(-1, dp(56))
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
        if (lastLocations.isNotEmpty()) renderResultsInto(content)
    }

    private fun runScan() {
        scanButton.isEnabled = false
        scanButton.text = s.scanning
        progressBar.visibility = View.VISIBLE
        progressBar.progress = 0
        while (content.childCount > 5) content.removeViewAt(content.childCount - 1)
        val total = Combos.all.size + Locations.all.size
        val done = AtomicInteger(0)
        fun tick(label: String) {
            val d = done.incrementAndGet()
            runOnUiThread {
                progressBar.progress = d * 100 / total
                progressLabel.text = "$label — ${s.progress(d, total)}"
            }
        }
        executor.execute {
            val now = System.currentTimeMillis()
            val history = loadHistory()
            val comboFutures = Combos.all.map { c ->
                executor.submit<ScanResult> { Probe.run(c).also { tick(s.testingProtocol(c.protocol)) } }
            }
            val infoFuture = executor.submit<NetInfo?> { NetCheck.netInfo() }
            val speedFuture = executor.submit<Double?> { NetCheck.speedMbps() }
            val rawResults = comboFutures.map { it.get() }
            val reasons = mutableMapOf<String, Adjusted>()
            val results = Ranking.rank(rawResults.map { r ->
                val adj = AdaptiveEngine.adjust(r.score, history["combo:${r.combo.id}"], now)
                reasons["combo:${r.combo.id}"] = adj
                r.copy(score = adj.score)
            })
            val bestScore = results.firstOrNull { it.ok }?.score ?: 0
            val locFutures = Locations.all.map { loc ->
                executor.submit<LocationResult> {
                    LocationProbe.run(loc, bestScore).also { tick(s.checkingLocation(countryName(loc))) }
                }
            }
            val rawLocations = locFutures.map { it.get() }
            lastLocations = LocationRanking.rank(rawLocations.map { r ->
                val adj = AdaptiveEngine.adjust(r.likelihood, history["loc:${r.location.probeHost}"], now)
                reasons["loc:${r.location.probeHost}"] = adj
                r.copy(likelihood = if (r.reachable) adj.score else 0)
            })
            lastResults = results
            lastBest = results.firstOrNull { it.ok }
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
        }
    }

    private fun likelihoodColor(l: Int) = when {
        l >= 60 -> lime; l >= 40 -> warn; l > 0 -> bad; else -> secondary
    }

    private fun renderResultsInto(parent: LinearLayout) {
        val bestLoc = lastLocations.firstOrNull { it.reachable }
        val best = lastBest
        if (best != null || bestLoc != null) {
            parent.addView(heading(s.bestCombo))
            val hero = card(limeContainer)
            if (bestLoc != null) hero.addView(text(
                "${bestLoc.location.flag} ${countryName(bestLoc.location)} — ${cityName(bestLoc.location)}",
                UiTokens.HEADLINE, onSurface, bold = true))
            if (best != null) hero.addView(text(
                "${best.combo.protocol} • ${s.portLabel(best.combo.port)}",
                UiTokens.TITLE_S, lime, bold = true))
            hero.addView(gap(UiTokens.GAP_S))
            if (bestLoc != null) {
                hero.addView(row(
                    badge(s.likelihoodBadge(if (s.fa) bestLoc.badgeFa else bestLoc.badgeEn, bestLoc.likelihood),
                        likelihoodColor(bestLoc.likelihood)),
                    spacer(),
                    body(bestLoc.latencyMs?.let { s.latency(it) } ?: "", UiTokens.BODY_S)
                ))
                lastReasons["loc:${bestLoc.location.probeHost}"]?.let {
                    hero.addView(gap(4))
                    hero.addView(body("🤖 " + s.reasonText(it.reason, it.historyAttempts), UiTokens.BODY_S))
                }
            }
            hero.addView(gap(4))
            hero.addView(body(s.bestComboHint, UiTokens.BODY_S))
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
                    badge(if (r.ok) s.scoreBadge(r.score) else s.noReply, likelihoodColor(r.score))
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
            badge("${if (s.fa) r.badgeFa else r.badgeEn} ${s.num(r.likelihood)}${if (s.fa) "٪" else "%"}",
                likelihoodColor(r.likelihood))
        ))
        c.addView(scoreBar(r.likelihood, likelihoodColor(r.likelihood)))
        c.addView(body(
            (r.latencyMs?.let { "${s.pathLatency(it)} • " } ?: "${s.noPathReply} • ") + locNote(r.location),
            UiTokens.BODY_S))
        return c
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

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }
}
