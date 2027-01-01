package com.smartscanner.app

/** All UI text, Persian (default, RTL) and English (LTR). */
class Strings(val fa: Boolean) {
    fun num(n: Any): String =
        if (!fa) n.toString()
        else n.toString().map { c -> if (c in '0'..'9') "۰۱۲۳۴۵۶۷۸۹"[c - '0'] else c }.joinToString("")

    val appTitle get() = "Smart Scanner"
    val appSubtitle get() = if (fa) "بهترین لوکیشن و پروتکل \u2066Windscribe\u2069" else "Best Windscribe location & protocol"
    val langButton get() = if (fa) "EN" else "فا"
    val tabScan get() = if (fa) "اسکن" else "Scan"
    val tabLocations get() = if (fa) "لوکیشن‌ها" else "Locations"
    val tabGuide get() = if (fa) "راهنما" else "Guide"
    val tabPrivacy get() = if (fa) "حریم خصوصی" else "Privacy"

    val currentNetwork get() = if (fa) "شبکه فعلی" else "Current network"
    val networkHint get() = if (fa) "نتیجه روی هر اینترنت فرق دارد؛ برای هر سیم‌کارت و وای‌فای جدا اسکن کن. قبل از اسکن VPN را خاموش کن."
        else "Results differ per network; scan separately on each SIM and Wi-Fi. Turn your VPN off before scanning."
    val netNone get() = if (fa) "شبکه‌ای وصل نیست" else "No network"
    val netVpn get() = if (fa) "VPN روشن است ⚠️" else "VPN is on ⚠️"
    val netWifi get() = if (fa) "وای‌فای" else "Wi-Fi"
    val netCellular get() = if (fa) "اینترنت موبایل" else "Mobile data"
    val netEthernet get() = if (fa) "اترنت" else "Ethernet"
    val netOther get() = if (fa) "شبکه دیگر" else "Other network"

    val startScan get() = if (fa) "شروع اسکن هوشمند" else "Start smart scan"
    val scanning get() = if (fa) "در حال اسکن…" else "Scanning…"
    val scanAgain get() = if (fa) "اسکن دوباره" else "Scan again"
    val scanError get() = if (fa) "اسکن کامل نشد؛ اینترنت را بررسی کن و دوباره بزن." else "Scan did not finish; check your connection and try again."
    fun testingProtocol(p: String) = if (fa) "تست پروتکل $p" else "Testing $p"
    fun checkingLocation(c: String) = if (fa) "بررسی لوکیشن $c" else "Checking $c"
    fun progress(done: Int, total: Int) = "${num(done)} / ${num(total)}"
    fun ipLine(ip: String) = if (fa) "آی‌پی: $ip" else "IP: $ip"
    fun speedLine(mbps: Double) = if (fa) "سرعت تقریبی ${num(mbps)} مگابیت" else "Approx. speed ${num(mbps)} Mbps"

    val aiTitle get() = if (fa) "🤖 پیشنهاد هوشمند روی گوشی" else "🤖 On-device smart pick"
    fun aiLearned(n: Int) = if (fa) "از ${num(n)} اسکن قبلی روی همین گوشی یاد گرفته؛ هیچ داده‌ای ارسال نمی‌شود."
        else "Learned from ${num(n)} previous scans on this phone; nothing is sent anywhere."
    val aiNoHistory get() = if (fa) "هنوز سابقه‌ای نیست؛ بعد از چند اسکن، بهترین گزینه را از روی تجربه قبلی همین گوشی پیش‌بینی می‌کند."
        else "No history yet; after a few scans it predicts the best option from this phone's own experience."
    fun aiPredicted(label: String) = if (fa) "پیش‌بینی قبل از اسکن: $label" else "Predicted before scanning: $label"
    val clearHistory get() = if (fa) "پاک کردن سابقه یادگیری" else "Clear learning history"
    val historyCleared get() = if (fa) "سابقه پاک شد." else "History cleared."

    fun reasonText(r: Reason, attempts: Int): String = when (r) {
        Reason.HISTORY_STRONG -> if (fa) "در ${num(attempts)} اسکن قبلی روی این شبکه معمولاً جواب داده، پس رتبه‌اش بالا رفت."
            else "It usually answered in ${num(attempts)} previous scans on this network, so it ranks higher."
        Reason.HISTORY_WEAK -> if (fa) "در اسکن‌های قبلی روی این شبکه زیاد بی‌پاسخ بوده، پس رتبه‌اش پایین آمد."
            else "It often failed in previous scans on this network, so it ranks lower."
        Reason.FRESH_FAST -> if (fa) "همین حالا سریع پاسخ داد." else "It just answered quickly."
        Reason.FRESH_ONLY -> if (fa) "بر اساس تست همین لحظه." else "Based on the live test just now."
        Reason.NO_HISTORY -> if (fa) "سابقه قبلی ندارد؛ بر اساس تست همین لحظه." else "No history yet; based on the live test."
    }

    val bestCombo get() = if (fa) "بهترین ترکیب پیشنهادی" else "Best recommended combination"
    fun portLabel(p: Int) = if (fa) "پورت ${num(p)}" else "Port ${num(p)}"
    fun likelihoodBadge(badge: String, pct: Int) =
        if (fa) "احتمال اتصال: $badge ${num(pct)}٪" else "Connection likelihood: $badge ${num(pct)}%"
    fun latency(ms: Long) = if (fa) "تأخیر ${num(ms)} میلی‌ثانیه" else "Latency ${num(ms)} ms"
    fun pathLatency(ms: Long) = if (fa) "تأخیر مسیر ${num(ms)} میلی‌ثانیه" else "Path latency ${num(ms)} ms"
    val noPathReply get() = if (fa) "پاسخی از مسیر نیامد" else "No reply from this path"
    val bestComboHint get() = if (fa) "همین لوکیشن، پروتکل و پورت را طبق تب «راهنما» در Windscribe تنظیم کن. اگر وصل نشد، گزینه بعدی لیست را امتحان کن."
        else "Set this location, protocol and port in Windscribe as shown in the Guide tab. If it fails, try the next option in the list."
    val locationsByLikelihood get() = if (fa) "لوکیشن‌ها بر اساس احتمال اتصال" else "Locations by connection likelihood"
    val locationsNote get() = if (fa) "تخمین بر اساس دست‌دادن واقعی TLS با تأیید نام میزبان تا مقصد نماینده هر کشور + نتیجه پروتکل + سابقه اسکن‌های قبلی روی گوشی؛ تضمین اتصال نیست و سرور واقعی Windscribe مستقیم تست نمی‌شود."
        else "Estimated from real TLS handshakes with hostname verification to a representative endpoint per country + protocol results + past scans on this phone; not a guarantee, and real Windscribe servers are not tested directly."
    val protocolResults get() = if (fa) "نتیجه پروتکل‌ها و پورت‌ها" else "Protocol & port results"
    fun scoreBadge(s: Int) = if (fa) "امتیاز ${num(s)}" else "Score ${num(s)}"
    val noReply get() = if (fa) "بدون پاسخ" else "No reply"
    fun scoreOf(s: Int) = if (fa) "امتیاز ${num(s)} از ۱۰۰" else "Score ${num(s)} of 100"
    val honestLimit get() = if (fa) "محدودیت صادقانه: اسکن باز بودن مسیر شبکه را نشان می‌دهد، نه تضمین اتصال Windscribe. برای UDP سکوت سرور قطعی نیست."
        else "Honest limit: a scan shows network reachability, not a guarantee Windscribe will connect. UDP silence is inconclusive."

    val locationsTitle get() = if (fa) "لوکیشن‌های Windscribe" else "Windscribe locations"
    val locationsIntro get() = if (fa) "اول در تب «اسکن» یک اسکن بگیر تا احتمال اتصال هر لوکیشن روی اینترنت فعلی‌ات مشخص و رتبه‌بندی شود."
        else "Run a scan in the Scan tab first so each location's likelihood on your current network is measured and ranked."
    val locationsChecked get() = if (fa) "لوکیشن‌های بررسی‌شونده: " else "Locations checked: "
    val locationsRankedNote get() = if (fa) "رتبه‌بندی بر اساس آخرین اسکن روی شبکه فعلی؛ تخمین است، نه تضمین."
        else "Ranked from the latest scan on this network; an estimate, not a guarantee."

    val guideTitle get() = if (fa) "تنظیم Windscribe در ۴ قدم" else "Set up Windscribe in 4 steps"
    val guideSteps: List<String> get() = if (fa) listOf(
        "VPN را خاموش کن و اینجا «شروع اسکن هوشمند» را بزن.",
        "«بهترین ترکیب پیشنهادی» را ببین: لوکیشن، پروتکل و پورت.",
        "در \u2066Windscribe\u2069 به \u2066Settings \u2190 Connection\u2069 برو؛ پروتکل و پورت را همان مقادیر بگذار.",
        "همان لوکیشن را انتخاب کن و \u2066Connect\u2069 بزن. نشد؟ گزینه بعدی لیست را امتحان کن."
    ) else listOf(
        "Turn your VPN off and tap “Start smart scan” here.",
        "Note the “Best recommended combination”: location + protocol + port.",
        "In Windscribe: Settings → Connection; set that protocol and port.",
        "Pick that location and tap Connect. Failed? Try the next option in the list."
    )
    val guideNote get() = if (fa) "نکته: در شبکه‌های محدود Stealth یا WStunnel روی ۴۴۳ معمولاً بهتر است؛ WireGuard سریع‌تر است اگر UDP باز باشد. هر وقت اینترنتت عوض شد دوباره اسکن کن. اندروید اجازه نمی‌دهد این برنامه Windscribe را خودش وصل کند؛ تنظیم نهایی دستی است."
        else "Tip: on restricted networks Stealth or WStunnel on 443 usually works best; WireGuard is faster if UDP is open. Re-scan whenever your network changes. Android does not let this app connect Windscribe for you; the final setup is manual."

    val privacyTitle get() = if (fa) "حریم خصوصی و امنیت" else "Privacy & security"
    val privacyItems: List<String> get() = if (fa) listOf(
        "فقط دو دسترسی: اینترنت و وضعیت شبکه. بدون مخاطب، فایل، موقعیت، میکروفون یا دوربین.",
        "یادگیری هوشمند کاملاً روی گوشی است: سابقه اسکن‌ها فقط در حافظه خود برنامه ذخیره می‌شود، هیچ‌جا ارسال نمی‌شود و هر وقت بخواهی از تب اسکن پاکش می‌کنی. پشتیبان‌گیری ابری هم خاموش است.",
        "بدون ردیاب، تبلیغ یا آنالیتیکس؛ هیچ اطلاعاتی جمع‌آوری یا آپلود نمی‌شود.",
        "فقط با زدن «شروع اسکن» یا «تست نشت» به مقصدهای عمومی وصل می‌شود: Cloudflare (مسیر و سرعت)، ipapi.co/ipinfo.io (آی‌پی و ارائه‌دهنده) و میرورهای عمومی اوبونتو در کشورها (تخمین لوکیشن). این سرویس‌ها مثل هر وب‌سایتی آی‌پی تو را می‌بینند.",
        "همه اتصال‌های وب HTTPS هستند و ترافیک رمزنگاری‌نشده بسته است.",
        "برنامه مستقل است و وابستگی رسمی به Windscribe ندارد."
    ) else listOf(
        "Only two permissions: Internet and network state. No contacts, files, location, microphone or camera.",
        "Smart learning is fully on-device: scan history is stored only inside the app, never sent anywhere, and you can clear it anytime from the Scan tab. Cloud backup is off too.",
        "No trackers, ads or analytics; nothing is collected or uploaded.",
        "Only when you tap “Start smart scan” or “Leak test” does it contact public endpoints: Cloudflare (path & speed), ipapi.co/ipinfo.io (IP & ISP) and public Ubuntu mirrors per country (location estimate). Like any website, they see your IP.",
        "All web connections are HTTPS; cleartext traffic is disabled.",
        "Independent app, not affiliated with Windscribe."
    )

    // ---- Extension path (official Windscribe browser extension / Stealth 443) ----
    val extTitle get() = if (fa) "🌐 اتصال آسان از مسیر اکستنشن" else "🌐 Easy connect via the extension path"
    val extWhy get() = if (fa) "افزونه رسمی Windscribe در مرورگر، ترافیک را مثل یک اتصال HTTPS معمولی روی پورت ۴۴۳ می‌فرستد. برای همین وقتی WireGuard و IKEv2 روی شبکه‌ات بسته‌اند، مسیر اکستنشن و حالت‌های Stealth/WStunnel روی ۴۴۳ در برنامه رسمی معمولاً هنوز کار می‌کنند. اتصال از خود افزونه/برنامه رسمی Windscribe انجام می‌شود؛ این برنامه لاگین نمی‌کند و خودش VPN وصل نمی‌کند."
        else "The official Windscribe browser extension sends traffic like a normal HTTPS connection on port 443. That is why, when WireGuard and IKEv2 are blocked on your network, the extension path and the official app's Stealth/WStunnel modes on 443 usually still work. Connecting happens in the official Windscribe extension/app itself; this app never logs in and does not connect a VPN."
    val extSteps: List<String> get() = if (fa) listOf(
        "در کامپیوتر، افزونه رسمی Windscribe را از صفحه دانلود رسمی برای Chrome، Edge یا Firefox نصب کن.",
        "داخل خود افزونه با حساب Windscribe خودت وارد شو و لوکیشنی را که اسکن پیشنهاد داده انتخاب کن.",
        "دکمه اتصال افزونه را بزن؛ فقط ترافیک همان مرورگر از این مسیر می‌رود.",
        "در گوشی: در برنامه رسمی Windscribe پروتکل را Stealth یا WStunnel و پورت را ۴۴۳ بگذار و وصل شو؛ این همان مسیر HTTPS است و کل گوشی را پوشش می‌دهد."
    ) else listOf(
        "On a computer, install the official Windscribe extension for Chrome, Edge or Firefox from the official download page.",
        "Sign in inside the extension itself with your own Windscribe account and pick the location the scan suggested.",
        "Tap the extension's connect button; only that browser's traffic uses this path.",
        "On the phone: in the official Windscribe app set the protocol to Stealth or WStunnel on port 443 and connect; that is the same HTTPS path and covers the whole phone."
    )
    val extButton get() = if (fa) "باز کردن صفحه رسمی دانلود Windscribe" else "Open official Windscribe download page"
    val extNote get() = if (fa) "نکته: افزونه فقط مرورگر را پوشش می‌دهد، نه بقیه برنامه‌ها را. برای کل گوشی از برنامه رسمی با Stealth/WStunnel روی ۴۴۳ استفاده کن."
        else "Note: the extension covers the browser only, not other apps. For the whole phone use the official app with Stealth/WStunnel on 443."

    // ---- Kill switch guide ----
    val killTitle get() = if (fa) "🛡 جلوگیری از نشت هنگام قطع VPN (Kill Switch)" else "🛡 Stop leaks if the VPN drops (kill switch)"
    val killSteps: List<String> get() = if (fa) listOf(
        "تنظیمات VPN گوشی را با دکمه پایین باز کن.",
        "کنار Windscribe روی چرخ‌دنده بزن.",
        "«Always-on VPN» را روشن کن تا VPN همیشه وصل بماند.",
        "«Block connections without VPN» را هم روشن کن؛ اگر VPN قطع شود، اینترنت تا وصل‌شدن دوباره بسته می‌ماند و آی‌پی واقعی‌ات لو نمی‌رود."
    ) else listOf(
        "Open the phone's VPN settings with the button below.",
        "Tap the gear next to Windscribe.",
        "Turn on “Always-on VPN” so the VPN stays connected.",
        "Also turn on “Block connections without VPN”; if the VPN drops, traffic stays blocked until it reconnects, so your real IP never leaks."
    )
    val killButton get() = if (fa) "باز کردن تنظیمات VPN گوشی" else "Open phone VPN settings"
    val killNote get() = if (fa) "اگر این دو گزینه خاکستری‌اند، اول یک بار با برنامه رسمی Windscribe وصل شو و بعد برگرد اینجا."
        else "If those options are greyed out, connect once with the official Windscribe app first, then come back."

    // ---- Leak test ----
    val leakTitle get() = if (fa) "🔎 تست نشت بعد از اتصال" else "🔎 Leak test after connecting"
    val leakIntro get() = if (fa) "بعد از وصل‌شدن VPN، این دکمه آی‌پی عمومی و سرورهای DNS فعلی گوشی را بررسی می‌کند و اگر نشانه نشت باشد هشدار می‌دهد. فقط با زدن دکمه اجرا می‌شود."
        else "After connecting your VPN, this checks the phone's public IP and current DNS servers and warns if anything looks like a leak. It runs only when you tap the button."
    val leakButton get() = if (fa) "تست نشت را اجرا کن" else "Run leak test"
    val leakRunning get() = if (fa) "در حال بررسی…" else "Checking…"
    fun leakIp(ip: String, country: String, isp: String) =
        if (fa) "آی‌پی عمومی: $ip" + (if (country.isNotEmpty()) " • کشور: $country" else "") + (if (isp.isNotEmpty()) " • $isp" else "")
        else "Public IP: $ip" + (if (country.isNotEmpty()) " • Country: $country" else "") + (if (isp.isNotEmpty()) " • $isp" else "")
    fun leakDns(servers: String, resolves: Boolean) =
        if (fa) "DNS فعلی گوشی: ${servers.ifEmpty { "نامشخص" }}" + if (resolves) " • پاسخ‌گویی DNS سالم است" else " • DNS پاسخ نداد"
        else "Current phone DNS: ${servers.ifEmpty { "unknown" }}" + if (resolves) " • DNS resolution works" else " • DNS did not answer"
    fun leakVerdict(v: LeakVerdict) = when (v) {
        LeakVerdict.OK -> if (fa) "✅ نشانه‌ای از نشت دیده نشد؛ آی‌پی و DNS با VPN سازگارند." else "✅ No leak signs; IP and DNS look consistent with the VPN."
        LeakVerdict.WARNING -> if (fa) "⚠️ هشدار نشت: آی‌پی هنوز ایران نشان می‌دهد یا DNS روی شبکه محلی/ارائه‌دهنده مانده است. اتصال VPN و گزینه Block connections without VPN را بررسی کن."
            else "⚠️ Leak warning: the IP still shows Iran, or DNS stayed on your local/ISP network. Check the VPN connection and “Block connections without VPN”."
        LeakVerdict.VPN_OFF -> if (fa) "ℹ️ الان VPN روی گوشی فعال نیست؛ اول وصل شو، بعد تست نشت بگیر." else "ℹ️ No VPN is active on the phone right now; connect first, then run the leak test."
        LeakVerdict.UNKNOWN -> if (fa) "ℹ️ نتیجه قطعی نشد؛ اینترنت را بررسی کن و دوباره بزن." else "ℹ️ Inconclusive; check your connection and try again."
    }
}
