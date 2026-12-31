# Changelog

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
