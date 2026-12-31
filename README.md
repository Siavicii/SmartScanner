# Smart Scanner — اسکنر هوشمند

![Smart Scanner icon](docs/icon-512.png)

**نسخه 1.1.0:** رابط مدرن متریال ۳ با فونت وزیرمتن، رتبه‌بندی لوکیشن‌های Windscribe بر اساس «احتمال اتصال» روی اینترنت فعلی، بهترین ترکیب پیشنهادی (لوکیشن + پروتکل + پورت) و آیکون اختصاصی سپر و رادار اسکن.

**v1.1.0:** modern Material 3 UI with Vazirmatn, Windscribe locations ranked by connection likelihood on your current network, a best-combination recommendation (location + protocol + port), and a dedicated shield-and-radar launcher icon.

اپ اندروید بومی (Kotlin بومی اندروید) برای پیدا کردن بهترین پروتکل و پورت **Windscribe** روی اینترنت فعلی گوشی، همراه با راهنمای قدم‌به‌قدم تنظیم آن در برنامه Windscribe.

A native Android app (Kotlin بومی اندروید) that probes which Windscribe protocol/port combinations are reachable on your current network, ranks them, and walks you through applying the best one in the Windscribe app.

## امکانات / Features

- اسکن پروتکل‌ها و پورت‌ها: Stealth و WStunnel روی ۴۴۳، WireGuard روی ۴۴۳/۵۳/۵۱۸۲۰، IKEv2 روی ۵۰۰/۴۵۰۰، OpenVPN روی ۴۴۳/۱۱۹۴
- تست واقعی مسیر: اتصال TCP، دست‌دادن TLS و کوئری DNS روی UDP/۵۳، با اندازه‌گیری تأخیر و امتیازدهی
- نمایش شبکه فعلی (وای‌فای/موبایل)، آی‌پی عمومی، ارائه‌دهنده اینترنت و سرعت دانلود تقریبی
- راهنمای فارسی تنظیم پروتکل و پورت در Windscribe اندروید
- رابط فارسی راست‌چین، تم روشن/تیره
- رتبه‌بندی ۱۴ لوکیشن (ترکیه، امارات، هلند، آلمان، فرانسه، سوئیس، اتریش، لهستان، سوئد، انگلستان، کانادا، آمریکا، سنگاپور، ژاپن) با نشان و درصد احتمال اتصال؛ تخمین از تست مسیر تا مقصدهای نماینده هر کشور است، نه تست مستقیم سرور Windscribe و نه تضمین اتصال

- Probes Stealth/WStunnel (443), WireGuard (443/53/51820), IKEv2 (500/4500), OpenVPN (443/1194)
- Real path tests: TCP connect, TLS handshake, UDP/53 DNS query, with latency and scoring
- Current network, public IP, ISP and approximate download speed
- Step-by-step guide to apply the result in Windscribe for Android
- Persian RTL UI, light/dark theme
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

- فقط دو دسترسی: `INTERNET` و `ACCESS_NETWORK_STATE`
- بدون ردیاب، تبلیغ، آنالیتیکس یا جمع‌آوری اطلاعات؛ نتیجه فقط روی گوشی نمایش داده می‌شود
- فقط با زدن «شروع اسکن» به مقصدهای عمومی شناخته‌شده وصل می‌شود: Cloudflare (تست مسیر و سرعت) و ipapi.co / ipinfo.io (آی‌پی و ارائه‌دهنده) — همه HTTPS، ترافیک رمزنگاری‌نشده بسته است
- پشتیبان‌گیری ابری خاموش است و داده‌ای ذخیره نمی‌شود
- این پروژه مستقل است و وابستگی رسمی به Windscribe ندارد

- Only two permissions: `INTERNET`, `ACCESS_NETWORK_STATE`
- No trackers, ads, analytics or data collection; results stay on-device
- On user-initiated scan only, it contacts well-known public endpoints: Cloudflare (path/speed) and ipapi.co / ipinfo.io (IP/ISP) — HTTPS only, cleartext disabled
- Cloud backup disabled; nothing is stored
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
