package com.smartscanner.app

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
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
 * Smart Scanner v1.1 — modern Material 3 look with native Views (keeps the
 * manual SDK build working), Persian RTL, Vazirmatn, light/dark aware.
 * Design lenses: ui-ux-pro-max, mobile-app-designer, persian-rtl,
 * accessibility (48dp targets, text+badge not colour alone, contrast).
 */
class MainActivity : Activity() {
    private val executor = Executors.newFixedThreadPool(8)
    private lateinit var content: LinearLayout
    private lateinit var tabBar: LinearLayout
    private var tab = 0

    private val dark: Boolean
        get() = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    // Material 3 tonal palette (teal seed, matches launcher icon)
    private val bg get() = if (dark) 0xFF0B1417.toInt() else 0xFFF4F8F8.toInt()
    private val surface get() = if (dark) 0xFF152227.toInt() else 0xFFFFFFFF.toInt()
    private val surfaceVar get() = if (dark) 0xFF1E3138.toInt() else 0xFFE2EFEF.toInt()
    private val onSurface get() = if (dark) 0xFFE6F0F0.toInt() else 0xFF12262B.toInt()
    private val onSurfaceVar get() = if (dark) 0xFFB9CCCE.toInt() else 0xFF42595E.toInt()
    private val primary get() = if (dark) 0xFF2DD4BF.toInt() else 0xFF0A6E78.toInt()
    private val onPrimary get() = if (dark) 0xFF04211D.toInt() else 0xFFFFFFFF.toInt()
    private val primaryContainer get() = if (dark) 0xFF0B3B3F.toInt() else 0xFFC9ECEC.toInt()
    private val good get() = if (dark) 0xFF4ADE80.toInt() else 0xFF15803D.toInt()
    private val warn get() = if (dark) 0xFFFACC15.toInt() else 0xFFA16207.toInt()
    private val bad get() = if (dark) 0xFFF87171.toInt() else 0xFFB91C1C.toInt()

    private lateinit var fontRegular: Typeface
    private lateinit var fontBold: Typeface

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        fontRegular = runCatching { Typeface.createFromAsset(assets, "fonts/vazirmatn_regular.ttf") }.getOrDefault(Typeface.DEFAULT)
        fontBold = runCatching { Typeface.createFromAsset(assets, "fonts/vazirmatn_bold.ttf") }.getOrDefault(Typeface.DEFAULT_BOLD)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(bg)
        }
        root.addView(hero())
        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
            isFillViewport = true
        }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(20))
        }
        scroll.addView(content)
        root.addView(scroll)
        tabBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(surface)
            setPadding(dp(12), dp(8), dp(12), dp(12))
            elevation = dp(8).toFloat()
        }
        root.addView(tabBar)
        setContentView(root)
        buildTabs()
        showScan()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun fa(n: Any): String = n.toString().map { c ->
        if (c in '0'..'9') "۰۱۲۳۴۵۶۷۸۹"[c - '0'] else c
    }.joinToString("")

    private fun rounded(color: Int, radius: Int = 20, stroke: Int? = null): GradientDrawable =
        GradientDrawable().apply {
            setColor(color); cornerRadius = dp(radius).toFloat()
            if (stroke != null) setStroke(dp(1), stroke)
        }

    private fun hero(): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF07304A.toInt(), 0xFF0A6E78.toInt())
            ).apply { cornerRadii = floatArrayOf(0f, 0f, 0f, 0f, dp(28).toFloat(), dp(28).toFloat(), dp(28).toFloat(), dp(28).toFloat()) }
            setPadding(dp(20), dp(22), dp(20), dp(22))
        }
        box.addView(ImageView(this).apply {
            setImageResource(R.mipmap.ic_launcher)
            layoutParams = LinearLayout.LayoutParams(dp(56), dp(56))
            contentDescription = "آیکون اسکنر هوشمند"
        })
        val texts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), 0, 0, 0)
        }
        texts.addView(TextView(this).apply {
            text = "اسکنر هوشمند"; textSize = 24f; typeface = fontBold; setTextColor(Color.WHITE)
        })
        texts.addView(TextView(this).apply {
            text = "Smart Scanner • بهترین لوکیشن و پروتکل Windscribe روی اینترنت تو"
            textSize = 13.5f; typeface = fontRegular; setTextColor(0xFFC9ECEC.toInt())
            setLineSpacing(0f, 1.4f)
        })
        box.addView(texts)
        return box
    }

    private fun buildTabs() {
        tabBar.removeAllViews()
        listOf("اسکن", "لوکیشن‌ها", "راهنما", "حریم خصوصی").forEachIndexed { i, label ->
            val selected = i == tab
            tabBar.addView(Button(this).apply {
                text = label; textSize = 14.5f
                typeface = if (selected) fontBold else fontRegular
                isAllCaps = false
                minHeight = dp(48)
                setTextColor(if (selected) onPrimary else onSurfaceVar)
                background = rounded(if (selected) primary else surfaceVar, 16)
                layoutParams = LinearLayout.LayoutParams(0, dp(50), 1f).apply {
                    setMargins(dp(3), 0, dp(3), 0)
                }
                contentDescription = label
                setOnClickListener {
                    tab = i; buildTabs()
                    when (i) { 0 -> showScan(); 1 -> showLocationsIntro(); 2 -> showGuide(); else -> showPrivacy() }
                }
            })
        }
    }

    private fun heading(s: String) = TextView(this).apply {
        text = s; textSize = 19f; typeface = fontBold; setTextColor(onSurface)
        setPadding(0, dp(16), 0, dp(6))
    }

    private fun body(s: String, size: Float = 15f, color: Int = onSurfaceVar) = TextView(this).apply {
        text = s; textSize = size; typeface = fontRegular; setTextColor(color)
        setLineSpacing(0f, 1.55f); setPadding(0, dp(3), 0, dp(3))
    }

    private fun cardBox(containerColor: Int = surface): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(containerColor, 22, if (dark) 0xFF26393F.toInt() else 0xFFD8E6E6.toInt())
        setPadding(dp(16), dp(14), dp(16), dp(14))
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(5), 0, dp(5)) }
        elevation = dp(1).toFloat()
    }

    private fun badge(text: String, color: Int): TextView = TextView(this).apply {
        this.text = text; textSize = 12.5f; typeface = fontBold
        setTextColor(if (dark) 0xFF0B1417.toInt() else Color.WHITE)
        background = rounded(color, 12)
        setPadding(dp(10), dp(4), dp(10), dp(4))
        gravity = Gravity.CENTER
    }

    private fun scoreBar(score: Int, color: Int): View {
        val track = FrameLayout(this).apply {
            background = rounded(surfaceVar, 8)
            layoutParams = LinearLayout.LayoutParams(-1, dp(8)).apply { setMargins(0, dp(8), 0, dp(2)) }
            contentDescription = "امتیاز ${fa(score)} از ۱۰۰"
        }
        track.addView(View(this).apply {
            background = rounded(color, 8)
            layoutParams = FrameLayout.LayoutParams(
                (resources.displayMetrics.widthPixels * 0.82 * score / 100).toInt().coerceAtLeast(dp(8)), dp(8)
            ).apply { gravity = Gravity.START }
        })
        return track
    }

    private fun row(vararg views: View): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        views.forEach { addView(it) }
    }

    private fun spacer(weight: Float = 1f) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(0, 1, weight)
    }

    private fun networkTypeFa(): String {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return "شبکه‌ای وصل نیست"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN روشن است ⚠️"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "وای‌فای"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "اینترنت موبایل"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "اترنت"
            else -> "شبکه دیگر"
        }
    }

    // ---------- Scan ----------
    private lateinit var scanButton: Button
    private lateinit var progressBar: ProgressBar
    private lateinit var progressLabel: TextView
    private var lastLocations: List<LocationResult> = emptyList()
    private var lastBest: ScanResult? = null

    private fun showScan() {
        content.removeAllViews()
        val netCard = cardBox(primaryContainer)
        netCard.addView(row(
            body("شبکه فعلی", 14f, onSurfaceVar),
            spacer(),
            badge(networkTypeFa(), primary)
        ))
        netCard.addView(body("نتیجه روی هر اینترنت فرق دارد؛ برای ایرانسل، همراه اول و وای‌فای جدا اسکن کن. قبل از اسکن VPN را خاموش کن."))
        content.addView(netCard)

        scanButton = Button(this).apply {
            text = "شروع اسکن هوشمند"; textSize = 17f; typeface = fontBold; isAllCaps = false
            setTextColor(onPrimary); background = rounded(primary, 20)
            minHeight = dp(56)
            layoutParams = LinearLayout.LayoutParams(-1, dp(58)).apply { setMargins(0, dp(12), 0, dp(6)) }
            setOnClickListener { runScan() }
        }
        content.addView(scanButton)
        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; progress = 0; visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(-1, dp(10)).apply { setMargins(0, dp(8), 0, dp(2)) }
        }
        content.addView(progressBar)
        progressLabel = body("", 13.5f)
        content.addView(progressLabel)
        if (lastLocations.isNotEmpty()) renderResultsInto(content)
    }

    private fun runScan() {
        scanButton.isEnabled = false
        scanButton.text = "در حال اسکن…"
        progressBar.visibility = View.VISIBLE
        progressBar.progress = 0
        while (content.childCount > 4) content.removeViewAt(content.childCount - 1)
        val total = Combos.all.size + Locations.all.size
        val done = AtomicInteger(0)
        fun tick(label: String) {
            val d = done.incrementAndGet()
            runOnUiThread {
                progressBar.progress = d * 100 / total
                progressLabel.text = "$label — ${fa(d)} از ${fa(total)}"
            }
        }
        executor.execute {
            val comboFutures = Combos.all.map { c ->
                executor.submit<ScanResult> { Probe.run(c).also { tick("تست پروتکل ${c.protocol}") } }
            }
            val infoFuture = executor.submit<NetInfo?> { NetCheck.netInfo() }
            val speedFuture = executor.submit<Double?> { NetCheck.speedMbps() }
            val results = Ranking.rank(comboFutures.map { it.get() })
            val bestScore = results.firstOrNull { it.ok }?.score ?: 0
            val locFutures = Locations.all.map { loc ->
                executor.submit<LocationResult> {
                    LocationProbe.run(loc, bestScore).also { tick("بررسی لوکیشن ${loc.countryFa}") }
                }
            }
            lastLocations = LocationRanking.rank(locFutures.map { it.get() })
            lastBest = results.firstOrNull { it.ok }
            val info = runCatching { infoFuture.get() }.getOrNull()
            val speed = runCatching { speedFuture.get() }.getOrNull()
            runOnUiThread {
                progressBar.visibility = View.GONE
                progressLabel.text = buildString {
                    if (info != null) append("آی‌پی: ${info.ip}")
                    if (info != null && info.isp.isNotEmpty()) append(" • ${info.isp}")
                    if (speed != null) append(" • سرعت تقریبی ${fa(speed)} مگابیت")
                }
                scanButton.isEnabled = true
                scanButton.text = "اسکن دوباره"
                renderResultsInto(content, results)
            }
        }
    }

    private fun likelihoodColor(l: Int) = when {
        l >= 60 -> good; l >= 40 -> warn; l > 0 -> bad; else -> onSurfaceVar
    }

    private fun renderResultsInto(parent: LinearLayout, results: List<ScanResult>? = null) {
        val bestLoc = lastLocations.firstOrNull { it.reachable }
        val best = lastBest
        if (best != null || bestLoc != null) {
            parent.addView(heading("بهترین ترکیب پیشنهادی"))
            val hero = cardBox(primaryContainer)
            val comboText = buildString {
                if (bestLoc != null) append("${bestLoc.location.flag} ${bestLoc.location.countryFa} — ${bestLoc.location.cityFa}")
                if (best != null) append("\n${best.combo.protocol} • پورت ${fa(best.combo.port)}")
            }
            hero.addView(TextView(this).apply {
                text = comboText; textSize = 20f; typeface = fontBold; setTextColor(onSurface)
                setLineSpacing(0f, 1.5f)
            })
            if (bestLoc != null) {
                hero.addView(row(
                    badge("احتمال اتصال: ${bestLoc.badgeFa} ${fa(bestLoc.likelihood)}٪", likelihoodColor(bestLoc.likelihood)),
                    spacer(),
                    body(bestLoc.latencyMs?.let { "تأخیر ${fa(it)} میلی‌ثانیه" } ?: "", 13.5f)
                ))
            }
            hero.addView(body("همین لوکیشن و پروتکل و پورت را طبق تب «راهنما» در Windscribe تنظیم کن. اگر وصل نشد، گزینه بعدی لیست را امتحان کن."))
            parent.addView(hero)
        }

        if (lastLocations.isNotEmpty()) {
            parent.addView(heading("لوکیشن‌ها بر اساس احتمال اتصال"))
            parent.addView(body("تخمین بر اساس تست مسیر شبکه تو تا مقصدهای نماینده هر کشور + نتیجه پروتکل؛ تضمین اتصال نیست و سرور واقعی Windscribe مستقیم تست نمی‌شود.", 13.5f))
            lastLocations.forEachIndexed { i, r -> parent.addView(locationCard(i + 1, r)) }
        }

        if (results != null) {
            parent.addView(heading("نتیجه پروتکل‌ها و پورت‌ها"))
            results.forEach { r ->
                val card = cardBox()
                card.addView(row(
                    TextView(this).apply {
                        text = "${r.combo.protocol} • ${fa(r.combo.port)}"; textSize = 16.5f
                        typeface = fontBold; setTextColor(onSurface)
                    },
                    spacer(),
                    badge(if (r.ok) "امتیاز ${fa(r.score)}" else "بدون پاسخ", likelihoodColor(r.score))
                ))
                card.addView(scoreBar(r.score, likelihoodColor(r.score)))
                card.addView(body(
                    (r.latencyMs?.let { "تأخیر ${fa(it)} میلی‌ثانیه • " } ?: "") + r.detailFa + "\n" + r.combo.noteFa,
                    13.5f
                ))
                parent.addView(card)
            }
            parent.addView(body("محدودیت صادقانه: اسکن باز بودن مسیر شبکه را نشان می‌دهد، نه تضمین اتصال Windscribe. برای UDP سکوت سرور قطعی نیست."))
        }
    }

    private fun locationCard(rank: Int, r: LocationResult): View {
        val card = cardBox(if (rank == 1 && r.reachable) primaryContainer else surface)
        card.addView(row(
            TextView(this).apply {
                text = "${fa(rank)}. ${r.location.flag} ${r.location.countryFa} — ${r.location.cityFa}"
                textSize = 16.5f; typeface = fontBold; setTextColor(onSurface)
            },
            spacer(),
            badge("${r.badgeFa} ${fa(r.likelihood)}٪", likelihoodColor(r.likelihood))
        ))
        card.addView(scoreBar(r.likelihood, likelihoodColor(r.likelihood)))
        card.addView(body(
            (r.latencyMs?.let { "تأخیر مسیر ${fa(it)} میلی‌ثانیه • " } ?: "پاسخی از مسیر نیامد • ") + r.location.noteFa,
            13.5f
        ))
        return card
    }

    private fun showLocationsIntro() {
        content.removeAllViews()
        content.addView(heading("لوکیشن‌های Windscribe"))
        if (lastLocations.isEmpty()) {
            content.addView(body("اول در تب «اسکن» یک اسکن بگیر تا احتمال اتصال هر لوکیشن روی اینترنت فعلی‌ات مشخص و رتبه‌بندی شود."))
            content.addView(body("لوکیشن‌های بررسی‌شونده: " + Locations.all.joinToString("، ") { "${it.flag} ${it.countryFa}" }))
        } else {
            content.addView(body("رتبه‌بندی بر اساس آخرین اسکن روی شبکه فعلی؛ تخمین است، نه تضمین."))
            lastLocations.forEachIndexed { i, r -> content.addView(locationCard(i + 1, r)) }
        }
    }

    private fun showGuide() {
        content.removeAllViews()
        content.addView(heading("تنظیم Windscribe در اندروید"))
        content.addView(body("اندروید اجازه نمی‌دهد یک برنامه، برنامه دیگر را کنترل کند؛ پس تنظیم نهایی را خودت در Windscribe انجام می‌دهی و این اسکنر بهترین ترکیب را پیدا می‌کند."))
        listOf(
            "۱. VPN را خاموش کن و در تب «اسکن» روی همان اینترنتی که می‌خواهی استفاده کنی اسکن بگیر.",
            "۲. «بهترین ترکیب پیشنهادی» را یادداشت کن: لوکیشن + پروتکل + پورت.",
            "۳. Windscribe را باز کن و وارد حساب خودت شو.",
            "۴. Settings ← Connection؛ گزینه Protocol را روی پروتکل پیشنهادی و Port را روی پورت پیشنهادی بگذار (حالت Automatic را دستی کن).",
            "۵. در صفحه اصلی، همان لوکیشن پیشنهادی را انتخاب کن و Connect را بزن.",
            "۶. اگر وصل نشد، لوکیشن یا پروتکل بعدی لیست را به ترتیب امتحان کن؛ در شبکه‌های محدود Stealth یا WStunnel روی ۴۴۳ معمولاً بهتر است و WireGuard سریع‌تر است اگر UDP باز باشد.",
            "۷. هر وقت اینترنتت عوض شد، دوباره اسکن بگیر."
        ).forEach { step ->
            val card = cardBox(); card.addView(body(step, 15f, onSurface)); content.addView(card)
        }
    }

    private fun showPrivacy() {
        content.removeAllViews()
        content.addView(heading("حریم خصوصی و امنیت"))
        listOf(
            "فقط دو دسترسی: اینترنت و وضعیت شبکه. بدون مخاطب، فایل، موقعیت، میکروفون یا دوربین.",
            "بدون ردیاب، تبلیغ یا آنالیتیکس؛ هیچ اطلاعاتی جمع‌آوری یا آپلود نمی‌شود و نتیجه فقط روی گوشی نمایش داده می‌شود.",
            "فقط با زدن «شروع اسکن» به مقصدهای عمومی وصل می‌شود: Cloudflare (مسیر و سرعت)، ipapi.co/ipinfo.io (آی‌پی و ارائه‌دهنده) و میرورهای عمومی اوبونتو در کشورها (تخمین احتمال اتصال لوکیشن). این سرویس‌ها مثل هر وب‌سایتی آی‌پی تو را می‌بینند.",
            "همه اتصال‌های وب HTTPS هستند و ترافیک رمزنگاری‌نشده بسته است؛ پشتیبان‌گیری ابری خاموش است.",
            "برنامه مستقل است و وابستگی رسمی به Windscribe ندارد."
        ).forEach { item ->
            val card = cardBox(); card.addView(body(item, 15f, onSurface)); content.addView(card)
        }
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }
}
