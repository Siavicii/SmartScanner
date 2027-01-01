# Changelog

## 2.2.0
- Location probes are now real TLS handshakes with SNI + hostname verification (endpoint identification) to each country's representative endpoint; a location only scores when the verified handshake succeeds, and handshake latency feeds the likelihood ranking. Protocol TLS probes verify the hostname too
- New "Easy connect via the extension path" guide card: why the official Windscribe browser extension (HTTPS proxy path on 443) and Stealth/WStunnel on 443 still work when WireGuard/IKEv2 are blocked, step-by-step for Chrome/Edge/Firefox plus the official app, button to the official Windscribe download page. No login, no private API, no VPN connection inside this app
- Kill-switch guide: Always-on VPN + Block connections without VPN, step-by-step, with a button opening the phone's official VPN settings
- Leak test (user-tap only): public IP/country/ISP + current phone DNS servers + DNS resolution, with a clear warning if the IP still shows Iran or DNS stayed on the local/ISP network
- 33 unit tests (7 new leak-check/guide tests); still only INTERNET + ACCESS_NETWORK_STATE, backup off, same signing key, updates over v2.1.2

## 2.1.2
- Vazirmatn fonts (Regular/Bold) and launcher icon PNGs (all densities) are now committed to the repository, so the GitHub-built APK includes the Persian font and full icon set — identical to the locally built APK
- Built, signature-verified and released directly on GitHub; same signing key, updates over v2.1.1

## 2.1.1
- Release signing wired to GitHub Actions secrets (KEYSTORE_BASE64 decoded in CI, KEYSTORE_PASSWORD/KEY_ALIAS/KEY_PASSWORD via env); the official APK is now built, signature-verified and released directly on GitHub, only the latest release kept
- Fail-closed: packaging a release build without signing credentials now fails with a clear error instead of silently producing an unsigned/debug-signed APK; unit tests/lint are unaffected
- Same signing key as previous versions, so it updates over v2.1.0

## 2.1.0
- Dot-matrix flag exactly like SmartProxy: 21x11 dots show the predicted/best location's country flag with a 3D cloth-wave animation, lime radar pulse while scanning, dim grid when idle, status letter tiles (e.g. UAE / SCAN / READY) under the matrix
- Tab transitions fade/slide like SmartProxy
- Launcher icon redesigned and re-proportioned: smaller centred radar on lime, no extra bottom line, inside adaptive safe zone; adaptive + round + monochrome + PNG all densities, verified inside the APK
- UI fixes from on-device screenshots: header subtitle no longer truncated, chips no longer truncated ("10 protocols"), Clear-history button now clearly tappable (filled, outlined, lime), tighter line spacing
- 26 unit tests (3 new flag-grid tests); still only INTERNET + ACCESS_NETWORK_STATE, backup off

## 2.0.0
- Fixed launcher icon showing the default Android robot: v1.3.0 adaptive-icon vectors contained invalid arc path data for circles, so the icon failed to inflate; new lime/black radar icon with valid two-arc circles, adaptive + round + monochrome + PNG all densities, verified inside the APK
- Fixed app not working: header no longer loads the adaptive icon in-app (dedicated header vector), scan runs on separate probe pool with error handling so the button never stays stuck
- UI rebuilt in the SmartProxy style from the reference screenshot: lime square logo + English title + circular language button, dot-matrix header, dark cards radius 20, white pill scan button, pill chips, two stat cards, floating pill bottom navigation with vector icons and white selected pill
- 23 unit tests (2 new icon-regression tests); still only INTERNET + ACCESS_NETWORK_STATE, backup off

## 1.3.0
- Material 3 UI redesign after on-device review of v1.2.0: proper type scale, 4dp spacing grid, proportionate cards/badges/buttons, standard bottom navigation bar, ripple feedback, 48dp touch targets, higher-contrast secondary text
- Fixed header clipped by the status bar (edge-to-edge window insets, Android 15)
- Fixed RTL guide: step numbers are separate circular badges, mixed Persian/English text isolated (no bidi reordering)
- New symmetric launcher icon: lime shield + radar on black, inside the adaptive safe zone, monochrome + round + all densities
- App name is now "Smart Scanner" in English in the header and launcher, in both languages
- 21 unit tests (4 new design-token/RTL/contrast tests); still only INTERNET + ACCESS_NETWORK_STATE, backup off

## 1.2.0
- SmartProxy-style UI: pure black background, lime #C6FF00 accent, dark cards, pill bottom nav and lime pill scan button
- New launcher icon inspired by SmartProxy (black shield + radar nodes on lime), adaptive + monochrome + all densities
- Bilingual Persian/English with in-app language switch (Persian default, RTL/LTR)
- Short, clear 4-step Windscribe guide (was 7 steps)
- On-device adaptive scoring: learns from previous scans stored only on the phone (Bayesian smoothing + recency decay), predicts the best location/protocol before scanning and explains each recommendation; history can be cleared in-app; no external API, nothing uploaded
- 17 unit tests; still only INTERNET + ACCESS_NETWORK_STATE, backup off

## 1.1.0
- Modern Material 3 UI: hero header, bottom tabs, tonal cards, determinate scan progress, score bars and badges, Vazirmatn font, Persian digits
- Location likelihood ranking for 14 Windscribe locations with best location+protocol+port recommendation
- Original adaptive launcher icon (shield + radar scan), all densities + monochrome themed icon
- 10 unit tests

## 1.0.0
- Initial protocol/port scanner with Windscribe setup guide
