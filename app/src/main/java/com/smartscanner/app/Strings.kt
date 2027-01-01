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
    val tabVpn get() = "VPN"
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
    val locationsByLikelihood get() = if (fa) "لوکیشن‌ها بر اساس شواهد واقعی" else "Locations by real evidence"
    val locationsNote get() = if (fa) "هر لوکیشن با دو مقصد مستقل و چهار دست‌دادن واقعی TLS تست شد؛ درصد ساختگی نداریم، فقط تعداد موفقیت و تأخیر. سرور واقعی Windscribe مستقیم تست نمی‌شود، پس این شواهد مسیر است نه تضمین اتصال."
        else "Each location was tested with two independent endpoints and four real TLS handshakes; no fake percentages, only successes and latency. Real Windscribe servers are not tested directly, so this is path evidence, not a guarantee."
    fun gradeText(g: EvidenceGrade): String = when (g) {
        EvidenceGrade.STRONG -> if (fa) "شواهد قوی" else "Strong evidence"
        EvidenceGrade.MEDIUM -> if (fa) "شواهد متوسط" else "Medium evidence"
        EvidenceGrade.WEAK -> if (fa) "شواهد ضعیف" else "Weak evidence"
        EvidenceGrade.UNKNOWN -> if (fa) "نامشخص" else "Unknown"
    }
    fun probeCount(ok: Int, total: Int) = if (fa) "${num(ok)} از ${num(total)} تست موفق" else "$ok/$total probes OK"
    val scanSummaryTitle get() = if (fa) "خلاصه اسکن" else "Scan summary"
    fun scanSummary(confirmed: Int, failed: Int, unknown: Int, locOk: Int, locTotal: Int) =
        if (fa) "پروتکل‌ها: ${num(confirmed)} تأییدشده، ${num(failed)} ناموفق، ${num(unknown)} نامشخص. لوکیشن‌ها: ${num(locOk)} از ${num(locTotal)} حداقل دو تست موفق داشتند."
        else "Protocols: $confirmed confirmed, $failed failed, $unknown inconclusive. Locations: $locOk of $locTotal had at least two successful probes."
    val scanVpnWarning get() = if (fa) "⚠️ VPN روشن است؛ اسکن از داخل VPN انجام می‌شود و نتیجه لوکیشن برای شبکه واقعی تو معتبر نیست. VPN را خاموش کن و دوباره اسکن بگیر."
        else "⚠️ A VPN is on; the scan runs through it and location results are not valid for your real network. Turn the VPN off and scan again."
    val scanBaseDown get() = if (fa) "❌ اینترنت پایه پاسخ نداد (DNS یا HTTPS)، پس اسکن را متوقف کردم و لوکیشنی پیشنهاد نمی‌دهم. اتصال را بررسی کن، VPN را خاموش کن و دوباره بزن."
        else "❌ Base internet did not answer (DNS or HTTPS), so the scan stopped and no location is suggested. Check the connection, turn the VPN off and retry."
    val vpnPermissionDenied get() = if (fa) "اجازه VPN داده نشد؛ بدون آن اتصال ممکن نیست. دوباره «وصل شو» را بزن و اجازه را تأیید کن."
        else "VPN permission was denied; connecting is impossible without it. Tap Connect again and allow it."
    val vpnNoConfigMsg get() = if (fa) "هنوز کانفیگی ذخیره نشده؛ اول کانفیگ رسمی WireGuard را پایین همین صفحه وارد و ذخیره کن، بعد وصل شو."
        else "No config saved yet; import and save the official WireGuard config below first, then connect."
    val vpnOvpnUseCard get() = if (fa) "روش OpenVPN TCP انتخاب شده؛ اتصالش از کارت OpenVPN پایین همین صفحه است: کانفیگ را ذخیره کن و دکمه تست مسیر پورت ۴۴۳ را بزن."
        else "OpenVPN TCP is selected; connect from the OpenVPN card below: save the config and tap the port 443 path test."
    fun vpnVerdictText(v: HandshakeVerdict): String = when (v) {
        HandshakeVerdict.NO_HANDSHAKE -> vpnNoHandshake
        HandshakeVerdict.NO_TRAFFIC -> if (fa) "❌ هندشیک آمد ولی دانلودی نیامد؛ تونل را بستم. سرور یا مسیر ترافیک را رد می‌کند؛ پورت یا لوکیشن دیگری را امتحان کن." else "❌ Handshake arrived but no download followed; tunnel closed. Try another port or location."
        HandshakeVerdict.HTTPS_FAILED -> if (fa) "❌ هندشیک و ترافیک آمد ولی HTTPS از داخل تونل رد نشد؛ تونل را بستم. DNS یا مسیر سرور مشکل دارد؛ لوکیشن دیگری را امتحان کن." else "❌ Handshake and traffic arrived but HTTPS through the tunnel failed; tunnel closed. Try another location."
        HandshakeVerdict.STALE_HANDSHAKE, HandshakeVerdict.DROPPED -> if (fa) "❌ اتصال وسط کار افتاد؛ تونل را بستم. دوباره تلاش کن یا پورت/لوکیشن را عوض کن." else "❌ The connection dropped; tunnel closed. Retry or change port/location."
        HandshakeVerdict.CONNECTED -> vpnConnected
    }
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
        "دسترسی‌ها: اینترنت و وضعیت شبکه برای اسکن؛ اجرای پیش‌زمینه و نوتیفیکیشن برای VPN هنگام اتصال. بدون مخاطب، فایل، موقعیت، میکروفون یا دوربین. کانفیگ WireGuard و کلید خصوصی فقط رمزنگاری‌شده با Android Keystore روی گوشی می‌ماند و هرگز ارسال یا لاگ نمی‌شود.",
        "یادگیری هوشمند کاملاً روی گوشی است: سابقه اسکن‌ها فقط در حافظه خود برنامه ذخیره می‌شود، هیچ‌جا ارسال نمی‌شود و هر وقت بخواهی از تب اسکن پاکش می‌کنی. پشتیبان‌گیری ابری هم خاموش است.",
        "بدون ردیاب، تبلیغ یا آنالیتیکس؛ هیچ اطلاعاتی جمع‌آوری یا آپلود نمی‌شود.",
        "فقط با زدن «شروع اسکن» یا «تست نشت» به مقصدهای عمومی وصل می‌شود: Cloudflare (مسیر و سرعت)، ipapi.co/ipinfo.io (آی‌پی و ارائه‌دهنده) و میرورهای عمومی اوبونتو در کشورها (تخمین لوکیشن). این سرویس‌ها مثل هر وب‌سایتی آی‌پی تو را می‌بینند.",
        "همه اتصال‌های وب HTTPS هستند و ترافیک رمزنگاری‌نشده بسته است.",
        "برنامه مستقل است و وابستگی رسمی به Windscribe ندارد."
    ) else listOf(
        "Permissions: Internet and network state for scanning; foreground service and notifications for the VPN while connected. No contacts, files, location, microphone or camera. The WireGuard config and private key stay on the phone encrypted with Android Keystore, never sent or logged.",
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

    // ---- Real WireGuard VPN (official config import) ----
    val vpnTitle get() = if (fa) "اتصال واقعی VPN با WireGuard" else "Real VPN connection with WireGuard"
    val vpnIntro get() = if (fa) "کانفیگ WireGuard را از صفحه رسمی Windscribe بگیر و اینجا وارد کن تا همین برنامه وصل شود. لاگین داخل برنامه نیست و کلید خصوصی فقط رمزنگاری‌شده روی گوشی می‌ماند. توجه: ساخت کانفیگ در Windscribe مخصوص حساب‌های پولی (Pro یا Build-a-Plan) است؛ کانفیگ استاندارد هر ارائه‌دهنده دیگری هم کار می‌کند."
        else "Get a WireGuard config from the official Windscribe page and import it here to connect from this app. No in-app login; the private key stays encrypted on this phone only. Note: Windscribe config generation is a paid feature (Pro or Build-a-Plan); a standard config from any other provider works too."
    val vpnSteps: List<String> get() = if (fa) listOf(
        "دکمه پایین را بزن و در سایت رسمی Windscribe وارد حسابت شو.",
        "در لیست کانفیگ سایت لوکیشن‌ها با اسم شهرند، بدون برچسب کشور: اول «Dubai - Khalifa»، نشد «Istanbul - Lygos»، بعد اروپا (مثل هلند/آلمان/فرانسه). اول پورت ۴۴۳ را بساز، نشد ۸۰، بعد ۵۳ و بعد ۱۲۳؛ پورت ۶۵۱۴۲ را نساز، روی شبکه محدود معمولاً بسته است. هر کانفیگ را جدا نگه دار.",
        "فایل کانفیگ را اینجا انتخاب کن یا متنش را بچسبان و ذخیره کن.",
        "«وصل شو» را بزن و اجازه VPN اندروید را تأیید کن."
    ) else listOf(
        "Tap the button below and sign in on the official Windscribe site.",
        "Locations in the site config list use city names with no country label: try “Dubai - Khalifa” first, then “Istanbul - Lygos”, then Europe (e.g. Netherlands/Germany/France). Generate port 443 first, then 80, then 53, then 123; avoid port 65142, usually blocked on restricted networks. Keep each config.",
        "Choose the config file here, or paste its text and save.",
        "Tap Connect and approve Android's VPN permission."
    )
    val vpnGetConfig get() = if (fa) "گرفتن کانفیگ از صفحه رسمی Windscribe" else "Get config from official Windscribe page"
    val vpnPasteHint get() = if (fa) "متن کانفیگ WireGuard را اینجا بچسبان…" else "Paste the WireGuard config text here…"
    val vpnSaveConfig get() = if (fa) "ذخیره کانفیگ" else "Save config"
    val vpnPickFile get() = if (fa) "انتخاب فایل کانفیگ" else "Choose config file"
    val vpnDeleteConfig get() = if (fa) "حذف کانفیگ ذخیره‌شده" else "Delete saved config"
    val vpnSaved get() = if (fa) "کانفیگ ذخیره شد (رمزنگاری‌شده روی گوشی)." else "Config saved (encrypted on this phone)."
    val vpnDeleted get() = if (fa) "کانفیگ حذف شد." else "Config deleted."
    fun vpnInvalid(reason: String) = if (fa) "کانفیگ معتبر نیست: $reason" else "Invalid config: $reason"
    val vpnNoConfig get() = if (fa) "هنوز کانفیگی وارد نشده است." else "No config imported yet."
    fun vpnEndpoint(endpoint: String) = if (fa) "سرور کانفیگ: $endpoint" else "Config server: $endpoint"
    fun vpnBestCompare(bestCountry: String, matches: Boolean) = when {
        matches && fa -> "✅ سرور کانفیگ با بهترین لوکیشن اسکن ($bestCountry) یکی است."
        matches -> "✅ Config server matches the best scan location ($bestCountry)."
        fa -> "پیشنهاد اسکن: $bestCountry؛ اگر کانفیگت کشور دیگری است، برای همان کشور کانفیگ بگیر."
        else -> "Scan suggests $bestCountry; if your config is another country, generate one for it."
    }
    val vpnConnect get() = if (fa) "وصل شو" else "Connect"
    val vpnDisconnect get() = if (fa) "قطع کن" else "Disconnect"
    val vpnConnected get() = if (fa) "🟢 VPN وصل است" else "🟢 VPN connected"
    val vpnDisconnected get() = if (fa) "⚪ VPN قطع است" else "⚪ VPN disconnected"
    val vpnConnecting get() = if (fa) "در حال اتصال…" else "Connecting…"
    fun vpnFailed(reason: String) = if (fa) "اتصال نشد: $reason" else "Connection failed: $reason"
    fun vpnStats(rx: String, tx: String) = if (fa) "دریافت: $rx • ارسال: $tx" else "Download: $rx • Upload: $tx"
    val vpnRefreshStats get() = if (fa) "به‌روزرسانی آمار" else "Refresh stats"

    val splitTitle get() = if (fa) "Split Tunnelling (انتخاب برنامه‌ها)" else "Split tunnelling (per-app)"
    val splitIntro get() = if (fa) "مشخص کن کدام برنامه‌ها از VPN رد شوند. تغییر بعد از قطع و وصل دوباره اعمال می‌شود."
        else "Choose which apps go through the VPN. Changes apply after reconnecting."
    val splitAll get() = if (fa) "همه برنامه‌ها" else "All apps"
    val splitOnly get() = if (fa) "فقط انتخاب‌شده‌ها" else "Only selected"
    val splitExcept get() = if (fa) "همه به‌جز انتخاب‌شده‌ها" else "All except selected"
    fun splitCount(n: Int) = if (fa) "${num(n)} برنامه انتخاب شده" else "$n apps selected"

    // ---- Anti-Censorship checklist + final recommendation (v3.1.0) ----
    val acTitle get() = if (fa) "🛡 بررسی Anti-Censorship" else "🛡 Anti-Censorship check"
    val acHonest get() = if (fa) "این برنامه نمی‌تواند تنظیمات داخل Windscribe را بخواند؛ خودت بررسی کن و اینجا مشخص کن تا پیشنهاد بر اساسش باشد. انتخابت فقط روی گوشی ذخیره می‌شود."
        else "This app cannot read settings inside Windscribe; check it yourself and mark it here so the recommendation uses it. Your choice is stored only on this phone."
    val acQuestion get() = if (fa) "در Windscribe گزینه Circumvent Censorship روشن است؟" else "Is Circumvent Censorship on in Windscribe?"
    val acOn get() = if (fa) "روشن است" else "It is on"
    val acOff get() = if (fa) "خاموش است" else "It is off"
    val acUnknown get() = if (fa) "نمی‌دانم" else "Not sure"
    val acHowTo get() = if (fa) "مسیر روشن‌کردن: در برنامه رسمی Windscribe به Preferences ← Connection برو و Circumvent Censorship را روشن کن. بعد پروتکل را دستی بگذار: اول Stealth پورت ۴۴۳، نشد WStunnel پورت ۴۴۳ و چند سرور را امتحان کن."
        else "How to turn it on: in the official Windscribe app go to Preferences → Connection and enable Circumvent Censorship. Then set the protocol manually: Stealth port 443 first, then WStunnel port 443, and try a few servers."
    val acOpenWindscribe get() = if (fa) "باز کردن برنامه Windscribe" else "Open the Windscribe app"
    val acModeLabel get() = if (fa) "حالت Anti-Censorship" else "Anti-Censorship mode"
    fun acModeText(m: AcMode): String = when (m) {
        AcMode.STEALTH_443 -> if (fa) "Circumvent Censorship روشن + Stealth ۴۴۳" else "Circumvent Censorship on + Stealth 443"
        AcMode.WSTUNNEL_443 -> if (fa) "Circumvent Censorship روشن + WStunnel ۴۴۳" else "Circumvent Censorship on + WStunnel 443"
        AcMode.AMNEZIA_IRAN -> if (fa) "WireGuard + AmneziaWG (پیش‌تنظیم ایران)" else "WireGuard + AmneziaWG (Iran preset)"
        AcMode.LARGE_TLS_SNI -> if (fa) "Large TLS یا SNI سفارشی + Stealth/WStunnel ۴۴۳" else "Large TLS or custom SNI + Stealth/WStunnel 443"
        AcMode.TURN_ON_AND_TRY -> if (fa) "Circumvent Censorship را روشن کن و ترتیب تلاش را برو" else "Turn Circumvent Censorship on and work the try-order"
    }
    fun confidenceText(c: Confidence): String = when (c) {
        Confidence.HIGH -> if (fa) "اطمینان: بالا" else "Confidence: high"
        Confidence.MEDIUM -> if (fa) "اطمینان: متوسط" else "Confidence: medium"
        Confidence.LOW -> if (fa) "اطمینان: کم" else "Confidence: low"
        Confidence.NONE -> if (fa) "اطمینان: هیچ مسیر تأییدشده‌ای نیست" else "Confidence: no confirmed path"
    }
    val tryOrderTitle get() = if (fa) "ترتیب تلاش اگر وصل نشد" else "Try-order if it does not connect"
    val inconclusiveBadge get() = if (fa) "نامشخص" else "Inconclusive"
    val noConfirmedTitle get() = if (fa) "مسیر تأییدشده‌ای پیدا نشد" else "No confirmed path found"

    // ---- WireGuard verified connect (v3.1.0) ----
    val vpnVerifying get() = if (fa) "در حال اتصال و بررسی هندشیک واقعی… (تا ۱۵ ثانیه)" else "Connecting and verifying a real handshake… (up to 15s)"
    val vpnNoHandshake get() = if (fa) "❌ وصل نشد: در ۱۵ ثانیه هندشیک WireGuard نیامد، پس تونل را بستم تا اینترنتت قطع نماند. علت محتمل: UDP روی این شبکه بسته است، پورت اشتباه است، یا کانفیگ/حساب معتبر نیست. با پورت دیگر تلاش کن یا مسیر Stealth/WStunnel/اکستنشن را برو."
        else "❌ Not connected: no WireGuard handshake within 15 seconds, so the tunnel was closed instead of black-holing your traffic. Likely cause: UDP is blocked on this network, the port is wrong, or the config/account is invalid. Try another port, or use the Stealth/WStunnel/extension path."
    fun vpnTryPort(port: Int) = if (fa) "تلاش با پورت ${num(port)}" else "Try port $port"
    val vpnFallbackPath get() = if (fa) "مسیر جایگزین: Stealth/WStunnel/اکستنشن (راهنما)" else "Fallback: Stealth/WStunnel/extension (Guide)"
    fun vpnErrorText(raw: String): String = when {
        raw.contains("split-empty") -> if (fa) "در حالت «فقط انتخاب‌شده‌ها» هیچ برنامه‌ای انتخاب نشده؛ اول برنامه انتخاب کن یا حالت را «همه برنامه‌ها» بگذار."
            else "“Only selected” mode has no apps selected; pick apps first or switch to “All apps”."
        raw.contains("endpoint-dns") -> if (fa) "نام سرور کانفیگ حل نشد (DNS/فیلتر). اینترنت را بررسی کن، Private DNS را خاموش کن و دوباره تلاش کن."
            else "The config server name did not resolve (DNS/filtering). Check the connection, turn Private DNS off and retry."
        raw.contains("PrivateKey") -> if (fa) "کانفیگ نامعتبر است: PrivateKey نیست یا خراب است. فایل کانفیگ رسمی را دوباره بگیر؛ حساب رایگان Windscribe کانفیگ نمی‌سازد (Pro یا Build-a-Plan لازم است)."
            else "Invalid config: PrivateKey missing or broken. Download the official config again; free Windscribe accounts cannot generate configs (Pro or Build-a-Plan required)."
        raw.contains("PublicKey") || raw.contains("Endpoint") || raw.contains("AllowedIPs") ->
            if (fa) "کانفیگ نامعتبر است: بخش Peer کامل نیست ($raw). فایل رسمی را بدون ویرایش وارد کن."
            else "Invalid config: the Peer section is incomplete ($raw). Import the official file unedited."
        raw.contains("No config") -> if (fa) "هنوز کانفیگی ذخیره نشده؛ اول کانفیگ رسمی را وارد کن. حساب رایگان Windscribe کانفیگ نمی‌سازد."
            else "No config saved yet; import the official config first. Free Windscribe accounts cannot generate configs."
        raw.contains("permission", true) || raw.contains("not authorized", true) -> vpnPermissionDenied
        raw.isBlank() -> if (fa) "اتصال نشد و علت مشخصی برنگشت؛ VPN دیگری روشن نباشد، اینترنت را بررسی کن و دوباره تلاش کن. اگر باز نشد، روش OpenVPN TCP را امتحان کن." else "Connection failed with no clear reason; make sure no other VPN is on, check the connection and retry, or try OpenVPN TCP."
        else -> if (fa) "اتصال نشد: $raw — قدم بعدی: پورت ۴۴۳/۸۰/۵۳، لوکیشن دیگر، یا روش OpenVPN TCP." else "Connection failed: $raw — next step: port 443/80/53, another location, or OpenVPN TCP."
    }

    fun vpnHighPortWarning(port: Int) = if (fa) "⚠️ پورت کانفیگ ${num(port)} است؛ پورت‌های بالای UDP (مثل ۶۵۱۴۲) روی شبکه‌های محدود معمولاً بسته‌اند. از سایت رسمی اول برای «Dubai - Khalifa»، نشد «Istanbul - Lygos»، بعد اروپا کانفیگ با پورت ۴۴۳ بساز، نشد ۸۰، بعد ۵۳ و بعد ۱۲۳."
        else "⚠️ Config port is $port; high UDP ports (like 65142) are usually blocked on restricted networks. Generate a config for “Dubai - Khalifa” first, then “Istanbul - Lygos”, then Europe, on port 443, then 80, then 53, then 123."
    fun vpnHandshakeAge(seconds: Long) = if (fa) "آخرین هندشیک: ${num(seconds)} ثانیه پیش" else "Last handshake: ${seconds}s ago"
    val vpnNoHandshakeYet get() = if (fa) "هنوز هندشیکی انجام نشده؛ اتصال واقعی نیست." else "No handshake yet; not really connected."
    val vpnZeroDownload get() = if (fa) "⚠️ دانلود صفر مانده؛ هندشیک/ترافیک واقعی نیست. پورت ۴۴۳ یا ۵۳ و کشور نزدیک را امتحان کن، یا مسیر Stealth/WStunnel/اکستنشن را برو."
        else "⚠️ Download is still zero; no real handshake/traffic. Try port 443 or 53 with a near country, or the Stealth/WStunnel/extension path."

    val wgLocationsTitle get() = if (fa) "چه لوکیشن‌هایی در لیست کانفیگ حسابت هست؟" else "Which locations are in your config list?"
    val wgLocationsNote get() = if (fa) "فقط همان‌ها را علامت بزن تا پیشنهاد کانفیگ WireGuard از بینشان باشد. در سایت اسمشان «Dubai - Khalifa» و «Istanbul - Lygos» است (اسم شهر، بدون برچسب کشور)؛ اول دبی، بعد استانبول، بعد اروپا."
        else "Mark only those, so the WireGuard config suggestion comes from them. On the site they are named “Dubai - Khalifa” and “Istanbul - Lygos” (city names, no country label); Dubai first, then Istanbul, then Europe."
    fun wgSuggestedConfig(country: String) = if (fa) "پیشنهاد کانفیگ WireGuard: $country با پورت ۴۴۳، نشد ۸۰، نشد ۵۳، نشد ۱۲۳ (۶۵۱۴۲ نه)"
        else "Suggested WireGuard config: $country on port 443, then 80, then 53, then 123 (not 65142)"

    // ---- v3.2.0 methods ----
    val methodTitle get() = if (fa) "روش اتصال" else "Connection method"
    val methodAwg get() = "AmneziaWG"
    val methodWg get() = "WireGuard"
    val methodOvpn get() = "OpenVPN TCP"
    val methodAwgNote get() = if (fa) "پیشنهاد اول: همان کانفیگ WireGuard خودت + بسته‌های الکی قبل از هندشیک تا شکل شروع اتصال قایم شود. پارامترهای S/H را دست نمی‌زنیم چون باید با سرور یکی باشند و سرور Windscribe معمولی است."
        else "First try: your own WireGuard config + junk packets before the handshake to blur the connection start. S/H params are left untouched because they must match the server and Windscribe's server is plain WireGuard."
    val methodWgNote get() = if (fa) "WireGuard معمولی با همان کانفیگ رسمی." else "Plain WireGuard with the same official config."
    val ovpnTitle get() = if (fa) "OpenVPN TCP با کانفیگ رسمی" else "OpenVPN TCP with official config"
    val ovpnIntro get() = if (fa) "کانفیگ OpenVPN را از صفحه رسمی Windscribe بگیر و اینجا بچسبان. برنامه آن را به TCP روی پورت انتخابی تبدیل و مسیر سرور را واقعاً تست می‌کند؛ بعد برای اتصال به برنامه OpenVPN for Android تحویل می‌دهد (موتور OpenVPN اندروید GPL است و داخل این برنامه نمی‌آید). اگر آن برنامه نصب نباشد، دکمه نصبش را می‌بینی."
        else "Get the OpenVPN config from Windscribe's official page and paste it here. The app rewrites it to TCP on the chosen port, really probes the server path, then hands it to OpenVPN for Android to connect (the Android OpenVPN engine is GPL and is not bundled here). If that app is missing you get an install button."
    val ovpnPasteHint get() = if (fa) "متن کانفیگ OpenVPN (.ovpn) را اینجا بچسبان…" else "Paste the OpenVPN (.ovpn) config text here…"
    val ovpnSave get() = if (fa) "ذخیره کانفیگ OpenVPN" else "Save OpenVPN config"
    val ovpnSaved get() = if (fa) "کانفیگ OpenVPN ذخیره شد (رمزنگاری‌شده روی گوشی)." else "OpenVPN config saved (encrypted on this phone)."
    val ovpnDelete get() = if (fa) "حذف کانفیگ OpenVPN" else "Delete OpenVPN config"
    fun ovpnServer(host: String, port: Int) = if (fa) "سرور OpenVPN: $host پورت ${num(port)}" else "OpenVPN server: $host port $port"
    fun ovpnConnectPort(port: Int) = if (fa) "تست مسیر و اتصال TCP پورت ${num(port)}" else "Probe path & connect TCP port $port"
    val ovpnProbing get() = if (fa) "در حال تست واقعی مسیر TCP تا سرور…" else "Really probing the TCP path to the server…"
    fun ovpnProbeOk(port: Int) = if (fa) "✅ مسیر TCP پورت ${num(port)} تا سرور باز است؛ کانفیگ را به OpenVPN for Android تحویل دادم، آنجا Connect را بزن و نتیجه را ببین."
        else "✅ TCP port $port reaches the server; config handed to OpenVPN for Android — tap Connect there and watch the result."
    fun ovpnProbeFail(port: Int) = if (fa) "❌ مسیر TCP پورت ${num(port)} تا سرور جواب نداد؛ پورت بعدی را امتحان کن (۴۴۳، بعد ۱۲۳، بعد ۸۰۸۰) یا سرور دیگری بگیر."
        else "❌ TCP port $port did not reach the server; try the next port (443, then 123, then 8080) or another server."
    val ovpnNeedApp get() = if (fa) "برنامه OpenVPN for Android نصب نیست؛ اول نصبش کن، بعد دوباره دکمه اتصال را بزن."
        else "OpenVPN for Android is not installed; install it first, then tap connect again."
    val ovpnInstall get() = if (fa) "نصب OpenVPN for Android" else "Install OpenVPN for Android"
    val ovpnGetConfig get() = if (fa) "گرفتن کانفیگ OpenVPN از صفحه رسمی" else "Get OpenVPN config from official page"
    val ovpnInvalid get() = if (fa) "کانفیگ OpenVPN معتبر نیست؛ فایل رسمی .ovpn را بدون ویرایش بچسبان (باید remote و <ca> داشته باشد)."
        else "Invalid OpenVPN config; paste the official .ovpn file unedited (needs remote and <ca>)."
}
