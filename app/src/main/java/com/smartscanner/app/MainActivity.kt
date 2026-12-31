package com.smartscanner.app

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.view.Gravity
import android.view.View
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
 * Smart Scanner v1.2 — UI in the SmartProxy style (pure black background,
 * lime #C6FF00 accent, dark #0A0A0A cards with #1F1F1F stroke, pill bottom
 * nav, lime pill primary button), bilingual fa/en with RTL/LTR switch,
 * short 4-step guide, and on-device adaptive scoring that learns from past
 * scans stored only on the phone.
 * Design lenses: ui-ux-pro-max, mobile-app-designer, persian-rtl,
 * accessibility (48dp targets, text+badge not colour alone, contrast),
 * owasp-security (2 permissions, HTTPS only, no tracking, backup off).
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

    // SmartProxy palette
    private val bg = Color.BLACK
    private val card = 0xFF0A0A0A.toInt()
    private val cardStroke = 0xFF1F1F1F.toInt()
    private val tile = 0xFF111111.toInt()
    private val lime = 0xFFC6FF00.toInt()
    private val limeDimBg = 0xFF1B2300.toInt()
    private val white = Color.WHITE
    private val gray = 0xFF8E8E93.toInt()
    private val gray2 = 0xFF9A9AA0.toInt()
    private val good = lime
    private val warn = 0xFFFFB300.toInt()
    private val bad = 0xFFFF5252.toInt()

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

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = if (s.fa) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            setBackgroundColor(bg)
        }
        root.addView(header())
        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
            isFillViewport = true
        }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(20))
        }
        scroll.addView(content)
        root.addView(scroll)
        // Pill bottom nav like SmartProxy (bg_bottom_nav: #0C0C0C, r34)
        val navWrap = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(14), dp(6), dp(14), dp(14))
            setBackgroundColor(bg)
        }
        tabBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = rounded(0xFF0C0C0C.toInt(), 34, 0xFF202020.toInt())
            setPadding(dp(6), dp(6), dp(6), dp(6))
            layoutParams = LinearLayout.LayoutParams(-1, -2)
        }
        navWrap.addView(tabBar)
        root.addView(navWrap)
        setContentView(root)
        buildTabs()
        when (tab) { 0 -> showScan(); 1 -> showLocationsIntro(); 2 -> showGuide(); else -> showPrivacy() }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radius: Int = 18, stroke: Int? = null): GradientDrawable =
        GradientDrawable().apply {
            setColor(color); cornerRadius = dp(radius).toFloat()
            if (stroke != null) setStroke(dp(1), stroke)
        }

    private fun header(): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(16), dp(18), dp(16), dp(8))
        }
        box.addView(ImageView(this).apply {
            setImageResource(R.mipmap.ic_launcher)
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
            contentDescription = s.appTitle
        })
        val texts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, dp(12), 0)
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }
        texts.addView(TextView(this).apply {
            text = s.appTitle; textSize = 21f; typeface = fontBold; setTextColor(white)
        })
        texts.addView(TextView(this).apply {
            text = s.appSubtitle; textSize = 12.5f; typeface = fontRegular; setTextColor(gray)
            setLineSpacing(0f, 1.35f)
        })
        box.addView(texts)
        // Language circle button, like SmartProxy's EN button
        box.addView(Button(this).apply {
            text = s.langButton; textSize = 13f; typeface = fontBold; isAllCaps = false
            setTextColor(lime); background = rounded(tile, 24, cardStroke)
            minWidth = dp(48); minHeight = dp(48)
            layoutParams = LinearLayout.LayoutParams(dp(52), dp(48))
            contentDescription = if (s.fa) "Switch to English" else "تغییر به فارسی"
            setOnClickListener {
                val newFa = !s.fa
                prefs.edit().putString("lang", if (newFa) "fa" else "en").apply()
                s = Strings(newFa)
                buildUi()
            }
        })
        return box
    }

    private fun buildTabs() {
        tabBar.removeAllViews()
        listOf(s.tabScan, s.tabLocations, s.tabGuide, s.tabPrivacy).forEachIndexed { i, label ->
            val selected = i == tab
            tabBar.addView(Button(this).apply {
                text = label; textSize = 13.5f
                typeface = if (selected) fontBold else fontRegular
                isAllCaps = false; minHeight = dp(48)
                setTextColor(if (selected) Color.BLACK else gray2)
                background = rounded(if (selected) lime else Color.TRANSPARENT, 28)
                layoutParams = LinearLayout.LayoutParams(0, dp(48), 1f).apply { setMargins(dp(2), 0, dp(2), 0) }
                contentDescription = label
                setOnClickListener {
                    tab = i; buildTabs()
                    when (i) { 0 -> showScan(); 1 -> showLocationsIntro(); 2 -> showGuide(); else -> showPrivacy() }
                }
            })
        }
    }

    private fun heading(t: String) = TextView(this).apply {
        text = t; textSize = 19f; typeface = fontBold; setTextColor(white)
        setPadding(0, dp(16), 0, dp(6))
    }

    private fun body(t: String, size: Float = 14.5f, color: Int = gray) = TextView(this).apply {
        text = t; textSize = size; typeface = fontRegular; setTextColor(color)
        setLineSpacing(0f, 1.55f); setPadding(0, dp(3), 0, dp(3))
    }

    private fun cardBox(containerColor: Int = card): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(containerColor, 18, cardStroke)
        setPadding(dp(16), dp(14), dp(16), dp(14))
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(5), 0, dp(5)) }
    }

    private fun badge(t: String, color: Int): TextView = TextView(this).apply {
        text = t; textSize = 12.5f; typeface = fontBold
        setTextColor(Color.BLACK)
        background = rounded(color, 20)
        setPadding(dp(10), dp(4), dp(10), dp(4))
        gravity = Gravity.CENTER
    }

    private fun scoreBar(score: Int, color: Int): View {
        val track = FrameLayout(this).apply {
            background = rounded(tile, 8, cardStroke)
            layoutParams = LinearLayout.LayoutParams(-1, dp(8)).apply { setMargins(0, dp(8), 0, dp(2)) }
            contentDescription = s.scoreOf(score)
        }
        track.addView(View(this).apply {
            background = rounded(color, 8)
            layoutParams = FrameLayout.LayoutParams(
                (resources.displayMetrics.widthPixels * 0.80 * score / 100).toInt().coerceAtLeast(dp(8)), dp(8)
            ).apply { gravity = Gravity.START }
        })
        return track
    }

    private fun row(vararg views: View): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        views.forEach { addView(it) }
    }

    private fun spacer() = View(this).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) }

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

    // ---------- history (on-device only) ----------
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
        val netCard = cardBox()
        netCard.addView(row(body(s.currentNetwork, 13f, gray), spacer(), badge(networkType(), lime)))
        netCard.addView(body(s.networkHint))
        content.addView(netCard)

        // AI card: prediction from on-device history
        val history = loadHistory()
        val aiCard = cardBox(limeDimBg)
        aiCard.addView(TextView(this).apply {
            text = s.aiTitle; textSize = 16f; typeface = fontBold; setTextColor(lime)
        })
        val predictedLoc = AdaptiveEngine.predictBest(
            history.values.filter { it.key.startsWith("loc:") }, System.currentTimeMillis())
        val predictedCombo = AdaptiveEngine.predictBest(
            history.values.filter { it.key.startsWith("combo:") }, System.currentTimeMillis())
        if (scanCount == 0 || (predictedLoc == null && predictedCombo == null)) {
            aiCard.addView(body(s.aiNoHistory, 14f, white))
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
            if (parts.isNotEmpty()) aiCard.addView(body(s.aiPredicted(parts.joinToString("  +  ")), 15f, white))
            aiCard.addView(body(s.aiLearned(scanCount), 13.5f, gray2))
            aiCard.addView(Button(this).apply {
                text = s.clearHistory; textSize = 13f; typeface = fontRegular; isAllCaps = false
                setTextColor(gray2); background = rounded(Color.TRANSPARENT, 20, cardStroke)
                minHeight = dp(48)
                layoutParams = LinearLayout.LayoutParams(-2, dp(48)).apply { setMargins(0, dp(8), 0, 0) }
                setOnClickListener {
                    prefs.edit().remove("history").putInt("scan_count", 0).apply()
                    scanCount = 0; lastReasons = emptyMap()
                    showScan()
                }
            })
        }
        content.addView(aiCard)

        scanButton = Button(this).apply {
            text = if (lastLocations.isEmpty()) s.startScan else s.scanAgain
            textSize = 17f; typeface = fontBold; isAllCaps = false
            setTextColor(Color.BLACK); background = rounded(lime, 32)
            minHeight = dp(56)
            layoutParams = LinearLayout.LayoutParams(-1, dp(58)).apply { setMargins(0, dp(12), 0, dp(6)) }
            setOnClickListener { runScan() }
        }
        content.addView(scanButton)
        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; progress = 0; visibility = View.GONE
            progressTintList = android.content.res.ColorStateList.valueOf(lime)
            layoutParams = LinearLayout.LayoutParams(-1, dp(10)).apply { setMargins(0, dp(8), 0, dp(2)) }
        }
        content.addView(progressBar)
        progressLabel = body("", 13.5f)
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
            // Adaptive blend: fresh probe + learned history for this protocol path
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
            // Learn: record this scan locally (never sent anywhere)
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
        l >= 60 -> good; l >= 40 -> warn; l > 0 -> bad; else -> gray
    }

    private fun renderResultsInto(parent: LinearLayout) {
        val bestLoc = lastLocations.firstOrNull { it.reachable }
        val best = lastBest
        if (best != null || bestLoc != null) {
            parent.addView(heading(s.bestCombo))
            val hero = cardBox(limeDimBg)
            val comboText = buildString {
                if (bestLoc != null) append("${bestLoc.location.flag} ${countryName(bestLoc.location)} — ${cityName(bestLoc.location)}")
                if (best != null) append("\n${best.combo.protocol} • ${s.portLabel(best.combo.port)}")
            }
            hero.addView(TextView(this).apply {
                text = comboText; textSize = 20f; typeface = fontBold; setTextColor(white)
                setLineSpacing(0f, 1.5f)
            })
            if (bestLoc != null) {
                hero.addView(row(
                    badge(s.likelihoodBadge(if (s.fa) bestLoc.badgeFa else bestLoc.badgeEn, bestLoc.likelihood),
                        likelihoodColor(bestLoc.likelihood)),
                    spacer(),
                    body(bestLoc.latencyMs?.let { s.latency(it) } ?: "", 13.5f)
                ))
                lastReasons["loc:${bestLoc.location.probeHost}"]?.let {
                    hero.addView(body("🤖 " + s.reasonText(it.reason, it.historyAttempts), 13.5f, gray2))
                }
            }
            hero.addView(body(s.bestComboHint))
            parent.addView(hero)
        }

        if (lastLocations.isNotEmpty()) {
            parent.addView(heading(s.locationsByLikelihood))
            parent.addView(body(s.locationsNote, 13f))
            lastLocations.forEachIndexed { i, r -> parent.addView(locationCard(i + 1, r)) }
        }

        if (lastResults.isNotEmpty()) {
            parent.addView(heading(s.protocolResults))
            lastResults.forEach { r ->
                val card = cardBox()
                card.addView(row(
                    TextView(this).apply {
                        text = "${r.combo.protocol} • ${s.num(r.combo.port)}"; textSize = 16.5f
                        typeface = fontBold; setTextColor(white)
                    },
                    spacer(),
                    badge(if (r.ok) s.scoreBadge(r.score) else s.noReply, likelihoodColor(r.score))
                ))
                card.addView(scoreBar(r.score, likelihoodColor(r.score)))
                val detail = if (s.fa) r.detailFa else r.detailEn.ifEmpty { r.detailFa }
                val note = if (s.fa) r.combo.noteFa else r.combo.noteEn.ifEmpty { r.combo.noteFa }
                card.addView(body(
                    (r.latencyMs?.let { "${s.latency(it)} • " } ?: "") + detail + "\n" + note, 13.5f))
                parent.addView(card)
            }
            parent.addView(body(s.honestLimit))
        }
    }

    private fun locationCard(rank: Int, r: LocationResult): View {
        val card = cardBox(if (rank == 1 && r.reachable) limeDimBg else card)
        card.addView(row(
            TextView(this).apply {
                text = "${s.num(rank)}. ${r.location.flag} ${countryName(r.location)} — ${cityName(r.location)}"
                textSize = 16.5f; typeface = fontBold; setTextColor(white)
            },
            spacer(),
            badge("${if (s.fa) r.badgeFa else r.badgeEn} ${s.num(r.likelihood)}${if (s.fa) "٪" else "%"}",
                likelihoodColor(r.likelihood))
        ))
        card.addView(scoreBar(r.likelihood, likelihoodColor(r.likelihood)))
        card.addView(body(
            (r.latencyMs?.let { "${s.pathLatency(it)} • " } ?: "${s.noPathReply} • ") + locNote(r.location), 13.5f))
        return card
    }

    private fun showLocationsIntro() {
        content.removeAllViews()
        content.addView(heading(s.locationsTitle))
        if (lastLocations.isEmpty()) {
            content.addView(body(s.locationsIntro))
            content.addView(body(s.locationsChecked +
                Locations.all.joinToString(if (s.fa) "، " else ", ") { "${it.flag} ${countryName(it)}" }))
        } else {
            content.addView(body(s.locationsRankedNote))
            lastLocations.forEachIndexed { i, r -> content.addView(locationCard(i + 1, r)) }
        }
    }

    private fun showGuide() {
        content.removeAllViews()
        content.addView(heading(s.guideTitle))
        s.guideSteps.forEach { step ->
            val card = cardBox(); card.addView(body(step, 15.5f, white)); content.addView(card)
        }
        content.addView(body(s.guideNote))
    }

    private fun showPrivacy() {
        content.removeAllViews()
        content.addView(heading(s.privacyTitle))
        s.privacyItems.forEach { item ->
            val card = cardBox(); card.addView(body(item, 15f, white)); content.addView(card)
        }
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }
}
