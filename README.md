# Smart Scanner — اسکنر هوشمند

![Smart Scanner icon](docs/icon-512.png)

**نسخه 3.3.0:** اصلاح ریشه‌ای اسکنر (بررسی اینترنت پایه، هشدار VPN روشن، دو مقصد مستقل و چهار تست واقعی برای هر لوکیشن، بدون درصد ساختگی) و پیام‌های خطای واضح VPN. (3.2.0: انتخاب روش اتصال در تب VPN: AmneziaWG (پیش‌فرض جدید؛ همان کانفیگ رسمی WireGuard + بسته‌های الکی قبل از هندشیک برای قایم‌کردن شکل شروع اتصال، با کتابخانه Apache-2.0 و تأیید واقعی هندشیک/ترافیک/HTTPS)، WireGuard معمولی، و OpenVPN TCP (کانفیگ رسمی .ovpn به TCP پورت ۴۴۳/۱۲۳/۸۰۸۰ تبدیل، مسیر سرور واقعاً تست و برای اتصال به OpenVPN for Android تحویل داده می‌شود؛ موتور OpenVPN اندروید GPL است و داخل برنامه نیست). (3.1.3: اصلاح راهنمای لوکیشن کانفیگ WireGuard طبق بررسی زنده سایت Windscribe: در لیست کانفیگ «Dubai - Khalifa» اول و «Istanbul - Lygos» دوم است (اسم شهر، بدون برچسب کشور)، بعد اروپا؛ پورت ۴۴۳ اول، بعد ۸۰/۵۳/۱۲۳ و هشدار پورت ۶۵۱۴۲. (3.1.0: اصلاح پیشنهاد کشور/پروتکل (سکوت UDP دیگر موفقیت حساب نمی‌شود، درصد بدون مسیر تأییدشده باد نمی‌کند) + بررسی Anti-Censorship با چک‌لیست صادقانه و توصیه حالت (Stealth ۴۴۳، WStunnel ۴۴۳، AmneziaWG ایران، Large TLS/SNI). (3.0.0: اتصال واقعی VPN با WireGuard رسمی داخل برنامه: کانفیگ استانداردی که خودت از صفحه رسمی Windscribe (قابلیت پولی Pro/Build-a-Plan) یا هر ارائه‌دهنده دیگری می‌گیری را وارد کن (فایل یا چسباندن متن)، وصل/قطع با اجازه VPN اندروید، وضعیت و آمار ترافیک، Split Tunnelling با انتخاب برنامه‌ها. کلید خصوصی فقط رمزنگاری‌شده با Android Keystore روی گوشی می‌ماند؛ لاگین با API خصوصی و ریسک بن حساب وجود ندارد. (2.2.0: دست‌دادن واقعی TLS با تأیید نام میزبان برای رتبه‌بندی لوکیشن‌ها؛ کارت «اتصال آسان از مسیر اکستنشن» (افزونه رسمی Windscribe و Stealth/WStunnel روی ۴۴۳ وقتی WireGuard/IKEv2 بسته‌اند، با دکمه صفحه رسمی دانلود؛ بدون لاگین داخل برنامه)؛ راهنمای Kill Switch با دکمه تنظیمات VPN گوشی؛ تست نشت آی‌پی/DNS فقط با زدن دکمه. (2.1.2: فونت‌های وزیرمتن و PNGهای آیکون به ریپو اضافه شدند تا خروجی گیت‌هاب کامل باشد؛ خروجی رسمی مستقیم از گیت‌هاب ساخته می‌شود: GitHub Actions با سکرت‌های امضا (KEYSTORE_BASE64 و…) نسخه امضاشده را می‌سازد، امضایش را بررسی و ریلیز می‌کند؛ بدون سکرت، ساخت نسخه ریلیز خطا می‌دهد و نسخه بدون امضا/دیباگ ساخته نمی‌شود. (2.1.0: رابط به سبک SmartProxy (مشکی + لایمویی)، دوزبانه فارسی/انگلیسی با سوییچ زبان، راهنمای کوتاه ۴ قدمه، آیکون جدید با الهام از SmartProxy و امتیازدهی تطبیقی روی گوشی که از اسکن‌های قبلی یاد می‌گیرد و بهترین لوکیشن/پروتکل را پیش‌بینی و دلیلش را توضیح می‌دهد؛ یادگیری فقط روی گوشی است و داده‌ای ارسال نمی‌شود.)

**v3.3.0:** Scanner root-cause fix (base-internet check, VPN-on warning, two independent endpoints and four real probes per location, no fake percentages) and explicit VPN error messages. (v3.2.0: Connection method selector in the VPN tab: AmneziaWG (new default; same official WireGuard config + junk packets before the handshake to blur the connection start, Apache-2.0 tunnel library, verified handshake/traffic/HTTPS), plain WireGuard, and OpenVPN TCP (official .ovpn rewritten to TCP 443/123/8080, server path really probed, profile handed to OpenVPN for Android to connect; the Android OpenVPN engine is GPL and is not bundled). (v3.1.3: WireGuard config location guidance fixed after live verification on windscribe.com: the generator lists “Dubai - Khalifa” first and “Istanbul - Lygos” second (city names, no country label), then Europe; port 443 first, then 80/53/123, with a warning against 65142. (v3.1.0: Fixed country/protocol recommendations (UDP silence is no longer a success, no inflated percentages without a confirmed path) + Anti-Censorship check with an honest checklist and mode advice (Stealth 443, WStunnel 443, AmneziaWG Iran, Large TLS/SNI). (v3.0.0: Real WireGuard VPN inside the app: import a standard config you generated on the official Windscribe page (paid Pro/Build-a-Plan feature) or any other provider (file or paste), connect/disconnect with Android VPN permission, live status and traffic stats, per-app split tunnelling. The private key stays on the phone encrypted with Android Keystore; no private-API login and no account-ban risk. (v2.2.0: Real TLS handshakes with hostname verification for location ranking; "Easy connect via the extension path" card (official Windscribe browser extension and Stealth/WStunnel on 443 when WireGuard/IKEv2 are blocked, button to the official download page; no in-app login); kill-switch guide with a button to the phone VPN settings; IP/DNS leak test on user tap only. (v2.1.2: Vazirmatn fonts and launcher icon PNGs are now in the repo so the GitHub-built APK is complete; the official APK is built directly on GitHub: GitHub Actions signs it with the repository secrets, verifies the signature and publishes the release; without the secrets the release build fails instead of producing an unsigned/debug APK. (v2.1.0: SmartProxy-style UI (black + lime), bilingual Persian/English with in-app language switch, short 4-step guide, new icon inspired by SmartProxy, and on-device adaptive scoring that learns from previous scans, predicts the best location/protocol and explains why; learning stays on the phone, nothing is uploaded.)

اپ اندروید بومی (Kotlin بومی اندروید) برای پیدا کردن بهترین پروتکل و پورت **Windscribe** روی اینترنت فعلی گوشی، همراه با راهنمای قدم‌به‌قدم تنظیم آن در برنامه Windscribe.

A native Android app (Kotlin بومی اندروید) that probes which Windscribe protocol/port combinations are reachable on your current network, ranks them, and walks you through applying the best one in the Windscribe app.

## امکانات / Features

- اسکن پروتکل‌ها و پورت‌ها: Stealth و WStunnel روی ۴۴۳، WireGuard روی ۴۴۳/۵۳/۵۱۸۲۰، IKEv2 روی ۵۰۰/۴۵۰۰، OpenVPN روی ۴۴۳/۱۱۹۴
- تست واقعی مسیر: اتصال TCP، دست‌دادن TLS با تأیید نام میزبان و کوئری DNS روی UDP/۵۳، با اندازه‌گیری تأخیر و امتیازدهی
- مسیر اتصال اکستنشن: راهنمای افزونه رسمی Windscribe در مرورگر و Stealth/WStunnel روی ۴۴۳ برای وقتی پروتکل‌های معمول بسته‌اند
- راهنمای Kill Switch (Always-on VPN + Block connections without VPN) و تست نشت آی‌پی/DNS بعد از اتصال
- نمایش شبکه فعلی (وای‌فای/موبایل)، آی‌پی عمومی، ارائه‌دهنده اینترنت و سرعت دانلود تقریبی
- راهنمای فارسی تنظیم پروتکل و پورت در Windscribe اندروید
- دوزبانه فارسی/انگلیسی با سوییچ زبان در برنامه (پیش‌فرض فارسی، RTL/LTR درست)
- امتیازدهی تطبیقی روی گوشی: سابقه اسکن‌ها فقط محلی ذخیره می‌شود، بهترین گزینه پیش‌بینی و دلیل پیشنهاد گفته می‌شود؛ قابل پاک کردن در برنامه
- رتبه‌بندی ۱۴ لوکیشن (ترکیه، امارات، هلند، آلمان، فرانسه، سوئیس، اتریش، لهستان، سوئد، انگلستان، کانادا، آمریکا، سنگاپور، ژاپن) با نشان و درصد احتمال اتصال؛ تخمین از تست مسیر تا مقصدهای نماینده هر کشور است، نه تست مستقیم سرور Windscribe و نه تضمین اتصال

- Probes Stealth/WStunnel (443), WireGuard (443/53/51820), IKEv2 (500/4500), OpenVPN (443/1194)
- Real path tests: TCP connect, TLS handshake with hostname verification, UDP/53 DNS query, with latency and scoring
- Extension path guide: official Windscribe browser extension and Stealth/WStunnel on 443 for when the usual protocols are blocked
- Kill-switch guide (Always-on VPN + Block connections without VPN) and post-connect IP/DNS leak test
- Current network, public IP, ISP and approximate download speed
- Step-by-step guide to apply the result in Windscribe for Android
- Bilingual Persian/English with in-app switch (Persian default, correct RTL/LTR)
- On-device adaptive scoring: scan history stored locally only, best option predicted with an explanation; clearable in-app
- 14 locations ranked with a connection-likelihood badge/percentage, estimated from path probes to representative in-country endpoints — not a direct Windscribe server test and not a guarantee

## محدودیت‌های صادقانه / Honest limits

- اندروید اجازه کنترل یک برنامه توسط برنامه دیگر را نمی‌دهد؛ این اپ نمی‌تواند خودش Windscribe را وصل کند. بهترین ترکیب را پیدا می‌کند و تنظیم نهایی دستی است.
- اسکن، باز بودن مسیر شبکه را نشان می‌دهد و تضمین اتصال Windscribe نیست.
- برای UDP، سکوت سرور قطعی نیست؛ امتیاز UDP محدود شده و نتیجه‌اش باید در Windscribe امتحان شود.
- نتیجه اسکن روی هر اینترنت فرق دارد؛ برای ایرانسل، همراه اول و وای‌فای جدا اسکن بگیرید و قبل از اسکن VPN را خاموش کنید.

- Android does not let one app control another, so this app cannot connect Windscribe for you; it finds the best combination and you apply it manually.
- A probe shows network reachability, not a guarantee that Windscribe will connect.
- UDP silence is inconclusive; UDP scores are capped and must be verified in Windscribe.
- Results differ per network; scan separately on each SIM/Wi-Fi, with VPN off.

## حریم خصوصی و دسترسی‌ها / Privacy & permissions

- دسترسی‌ها: `INTERNET` و `ACCESS_NETWORK_STATE` (اسکن)، `FOREGROUND_SERVICE` (اجرای VPN هنگام اتصال) و `POST_NOTIFICATIONS` (نوتیفیکیشن وضعیت VPN در اندروید ۱۳+)؛ سرویس VPN کتابخانه رسمی WireGuard با اجازه خود کاربر فعال می‌شود
- بدون ردیاب، تبلیغ، آنالیتیکس یا جمع‌آوری اطلاعات؛ نتیجه فقط روی گوشی نمایش داده می‌شود
- فقط با زدن «شروع اسکن» به مقصدهای عمومی شناخته‌شده وصل می‌شود: Cloudflare (تست مسیر و سرعت) و ipapi.co / ipinfo.io (آی‌پی و ارائه‌دهنده) — همه HTTPS، ترافیک رمزنگاری‌نشده بسته است
- پشتیبان‌گیری ابری خاموش است؛ فقط سابقه اسکن برای یادگیری روی خود گوشی ذخیره می‌شود و هرگز ارسال نمی‌شود
- این پروژه مستقل است و وابستگی رسمی به Windscribe ندارد

- Permissions: `INTERNET` and `ACCESS_NETWORK_STATE` (scan), `FOREGROUND_SERVICE` (VPN while connected) and `POST_NOTIFICATIONS` (VPN status notification on Android 13+); the official WireGuard library VpnService activates only with user consent
- No trackers, ads, analytics or data collection; results stay on-device
- On user-initiated scan only, it contacts well-known public endpoints: Cloudflare (path/speed) and ipapi.co / ipinfo.io (IP/ISP) — HTTPS only, cleartext disabled
- Cloud backup disabled; only scan history for on-device learning is stored locally and never sent anywhere
- Independent project, not affiliated with Windscribe

## ساخت / Build

نیازمند JDK 17 و Android SDK 35:

```bash
./gradlew testReleaseUnitTest
./gradlew assembleRelease
```

برای امضای نسخه انتشار، فایل `keystore.properties` (خارج از گیت) با کلیدهای `storeFile`، `storePassword`، `keyAlias` و `keyPassword` کنار پروژه بگذارید؛ بدون آن APK بدون امضای انتشار ساخته می‌شود.

Requires JDK 17 and Android SDK 35. For a signed release, place a `keystore.properties` file (git-ignored) with `storeFile`, `storePassword`, `keyAlias`, `keyPassword` next to the project.

## مجوز / License

MIT
