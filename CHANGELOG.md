# Changelog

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
