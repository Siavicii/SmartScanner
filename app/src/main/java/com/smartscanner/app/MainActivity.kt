package com.smartscanner.app

import android.app.Activity
import android.content.Context
import android.graphics.Typeface
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val executor = Executors.newFixedThreadPool(6)
    private lateinit var content: LinearLayout
    private lateinit var status: TextView
    private lateinit var progress: ProgressBar
    private lateinit var scanButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        root.addView(title("اسکنر هوشمند"))
        root.addView(body("Smart Scanner — پیدا کردن بهترین پروتکل و پورت Windscribe روی اینترنت فعلی"))
        val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        tabs.addView(tabButton("اسکن") { showScan() })
        tabs.addView(tabButton("راهنمای Windscribe") { showGuide() })
        tabs.addView(tabButton("حریم خصوصی") { showPrivacy() })
        root.addView(tabs)
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(ScrollView(this).apply { addView(content) })
        setContentView(root)
        showScan()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun title(s: String) = TextView(this).apply {
        text = s; textSize = 26f; typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(8), 0, dp(8))
    }

    private fun heading(s: String) = TextView(this).apply {
        text = s; textSize = 19f; typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(14), 0, dp(6))
    }

    private fun body(s: String) = TextView(this).apply {
        text = s; textSize = 16f; setLineSpacing(0f, 1.35f)
        setPadding(0, dp(4), 0, dp(4))
    }

    private fun card(s: String) = TextView(this).apply {
        text = s; textSize = 16f; setLineSpacing(0f, 1.35f)
        setPadding(dp(12), dp(12), dp(12), dp(12))
        setBackgroundColor(0x1F808080)
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.setMargins(0, dp(5), 0, dp(5))
        layoutParams = lp
    }

    private fun tabButton(s: String, onClick: () -> Unit) = Button(this).apply {
        text = s; textSize = 14f
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        setOnClickListener { onClick() }
    }

    private fun networkTypeFa(): String {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return "شبکه‌ای وصل نیست"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "وای‌فای"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "اینترنت موبایل"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "اترنت"
            else -> "شبکه دیگر"
        }
    }

    private fun showScan() {
        content.removeAllViews()
        content.addView(heading("اسکن پروتکل و پورت"))
        content.addView(body("شبکه فعلی: ${networkTypeFa()}"))
        content.addView(
            body(
                "نتیجه اسکن روی هر اینترنت فرق دارد؛ برای ایرانسل، همراه اول و وای‌فای جدا اسکن کن. " +
                    "قبل از اسکن، VPN را خاموش کن تا نتیجه واقعی شبکه‌ات باشد."
            )
        )
        scanButton = Button(this).apply {
            text = "شروع اسکن"; textSize = 18f
            setOnClickListener { runScan() }
        }
        content.addView(scanButton)
        progress = ProgressBar(this).apply { visibility = View.GONE }
        content.addView(progress)
        status = body("")
        content.addView(status)
    }

    private fun runScan() {
        scanButton.isEnabled = false
        progress.visibility = View.VISIBLE
        status.text = "در حال تست پروتکل‌ها و پورت‌ها…"
        // Remove previous result cards (keep first 6 views: heading..status)
        while (content.childCount > 6) content.removeViewAt(content.childCount - 1)
        executor.execute {
            val futures = Combos.all.map { combo ->
                executor.submit<ScanResult> { Probe.run(combo) }
            }
            val infoFuture = executor.submit<NetInfo?> { NetCheck.netInfo() }
            val speedFuture = executor.submit<Double?> { NetCheck.speedMbps() }
            val results = Ranking.rank(futures.map { it.get() })
            val info = runCatching { infoFuture.get() }.getOrNull()
            val speed = runCatching { speedFuture.get() }.getOrNull()
            runOnUiThread {
                progress.visibility = View.GONE
                scanButton.isEnabled = true
                val sb = StringBuilder()
                if (info != null) {
                    sb.append("آی‌پی عمومی: ${info.ip}\n")
                    if (info.isp.isNotEmpty()) sb.append("ارائه‌دهنده: ${info.isp}\n")
                    if (info.country.isNotEmpty()) sb.append("کشور: ${info.country}\n")
                }
                if (speed != null) sb.append("سرعت دانلود تقریبی: $speed مگابیت بر ثانیه")
                status.text = sb.toString()
                val best = results.firstOrNull { it.ok }
                if (best != null) {
                    content.addView(heading("پیشنهاد اول: ${best.combo.protocol} — پورت ${best.combo.port}"))
                    content.addView(
                        card(
                            "${best.combo.noteFa}\nهمین پروتکل و پورت را طبق تب «راهنمای Windscribe» تنظیم کن."
                        )
                    )
                }
                content.addView(heading("همه نتایج"))
                results.forEach { r ->
                    val latency = r.latencyMs?.let { "تأخیر: $it میلی‌ثانیه — " } ?: ""
                    val score = if (r.ok) "امتیاز ${r.score}" else "بدون پاسخ"
                    content.addView(
                        card("${r.combo.protocol} : ${r.combo.port} — $score\n$latency${r.detailFa}\n${r.combo.noteFa}")
                    )
                }
                content.addView(
                    body(
                        "محدودیت صادقانه: این اسکن باز بودن مسیر شبکه را نشان می‌دهد، نه تضمین اتصال Windscribe. " +
                            "برای UDP سکوت سرور قطعی نیست. اگر پیشنهاد اول وصل نشد، گزینه بعدی را امتحان کن."
                    )
                )
            }
        }
    }

    private fun showGuide() {
        content.removeAllViews()
        content.addView(heading("تنظیم Windscribe در اندروید"))
        content.addView(
            body(
                "اندروید اجازه نمی‌دهد یک برنامه، برنامه دیگر را کنترل کند؛ پس این اسکنر نمی‌تواند خودش Windscribe را وصل کند. " +
                    "کارش پیدا کردن بهترین ترکیب است و تنظیم نهایی را خودت در Windscribe انجام می‌دهی."
            )
        )
        listOf(
            "۱. اول VPN را خاموش کن و در تب «اسکن» روی همان اینترنتی که می‌خواهی استفاده کنی اسکن بگیر؛ نتیجه ایرانسل با همراه اول و وای‌فای فرق دارد.",
            "۲. پروتکل و پورت «پیشنهاد اول» را یادداشت کن؛ مثلاً Stealth با پورت ۴۴۳.",
            "۳. برنامه Windscribe را باز کن و وارد حساب خودت شو.",
            "۴. به Settings (تنظیمات) برو، بعد بخش Connection (اتصال).",
            "۵. گزینه Protocol را روی همان پروتکل پیشنهادی بگذار؛ اگر حالت Automatic است، آن را به حالت دستی تغییر بده.",
            "۶. گزینه Port را روی همان پورت پیشنهادی بگذار.",
            "۷. برگرد به صفحه اصلی Windscribe، یک سرور انتخاب کن و Connect را بزن.",
            "۸. اگر وصل نشد، به اسکن برگرد و گزینه دوم و سوم را به همان ترتیب امتحان کن؛ در شبکه‌های محدود معمولاً Stealth یا WStunnel روی ۴۴۳ بهتر جواب می‌دهد و WireGuard سریع‌تر است اگر UDP باز باشد.",
            "۹. هر وقت اینترنتت عوض شد (سیم‌کارت یا وای‌فای دیگر)، دوباره اسکن بگیر؛ تنظیم قبلی ممکن است روی اینترنت جدید کار نکند."
        ).forEach { content.addView(card(it)) }
    }

    private fun showPrivacy() {
        content.removeAllViews()
        content.addView(heading("حریم خصوصی و امنیت"))
        listOf(
            "این برنامه فقط دو دسترسی دارد: اینترنت و وضعیت شبکه. هیچ دسترسی به مخاطب، فایل، موقعیت، میکروفون یا دوربین ندارد.",
            "هیچ ردیاب، تبلیغ یا آمارگیری (آنالیتیکس) ندارد و هیچ اطلاعاتی از گوشی تو جمع‌آوری یا آپلود نمی‌شود.",
            "فقط وقتی خودت «شروع اسکن» را می‌زنی، برنامه به چند مقصد عمومی و شناخته‌شده وصل می‌شود: Cloudflare برای تست مسیر و سرعت، و ipapi.co یا ipinfo.io برای نشان دادن آی‌پی عمومی و ارائه‌دهنده اینترنتت. این سرویس‌ها مثل هر وب‌سایتی آی‌پی تو را می‌بینند.",
            "همه اتصال‌ها HTTPS هستند و ترافیک رمزنگاری‌نشده در برنامه بسته است.",
            "نتیجه اسکن فقط روی گوشی خودت نمایش داده می‌شود و ذخیره یا ارسال نمی‌شود؛ پشتیبان‌گیری ابری برنامه هم خاموش است.",
            "این برنامه مستقل است و وابستگی رسمی به Windscribe ندارد؛ نام Windscribe فقط برای راهنمای تنظیم استفاده شده است."
        ).forEach { content.addView(card(it)) }
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }
}
