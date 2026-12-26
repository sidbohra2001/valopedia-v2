<div align="center">

# 🎯 Valopedia V2

**A standalone, modern Jetpack Compose companion for competitive VALORANT esports.**

*Live matches • Tabular scoreboards • Broadcast & watch-party streams • Full articles • Rankings • Player stats — all directly inside the app with zero external proxy or API keys.*

![Platform](https://img.shields.io/badge/Platform-Android_8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.3.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack_Compose-Material_3-FF4655?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-9.1.0-02303A?style=for-the-badge&logo=gradle&logoColor=white)
![AGP](https://img.shields.io/badge/AGP-9.0.1-4285F4?style=for-the-badge&logo=google&logoColor=white)
![Tests](https://img.shields.io/badge/Unit_Tests-17%2F17_Passing-16A34A?style=for-the-badge)

</div>

---

## ✨ Highlights

- **⚡ 100% Standalone Live Feed** — Connects directly to `https://www.vlr.gg` via a singleton `OkHttpClient` with a thread-safe `CookieJar` (handling `abok=1` cleanly) and Jsoup HTML parsers matched against the live DOM. No dead proxy servers or API keys required.
- **📰 Paginated News & Full In-App Articles** — Browse *all* news titles on the Home screen with **Prev / Page / Next** pagination and read complete scraped articles (headings, paragraphs, quotes, inline images) right inside the app.
- **🎮 Live Matches, Results & Tabular Scoreboards** — Live, Upcoming, and Completed match tabs with date grouping, optional **Spoiler-Free mode**, map veto & half splits, **separate team stats cards**, and a **pinned-player horizontally scrollable scoreboard** (`R`, `ACS`, `K`, `D`, `A`, `+/−`, `KAST`, `ADR`, `HS%`, `FK`, `FD`, `FK±`) with **All Sides / Attack / Defense** filters.
- **📺 Official Broadcasts & Watch Parties** — Direct **Twitch**, **YouTube**, and **Kick** stream links on Match Details with language flags and live/offline badges that launch the native streaming apps.
- **🏆 Events & Team Rosters** — Filter Ongoing, Upcoming, and Completed tournaments. Open any event to inspect participating teams in dedicated cards with logos and one player per row.
- **📊 13-Region Rankings & Favorite Teams** — Track global and regional power rankings with live `owcdn.net` logos, ratings, streaks, earnings, and star any team to pin it to your Home dashboard.
- **📈 Advanced Player Stats** — Filter by region and timespan, search instantaneously, filter by org, and sort across Rating, ACS, K:D, KAST, ADR, HS%, and **Clutch%** with agent pick-rate icons.
- **🧊 Frosted Glass Adaptive UI** — Light mode + true **`#000000` Dark mode**, circular white-backed logo badges across every theme, floating frosted-glass capsule bottom navigation bar on phones, `NavigationRail` + animated **50/50 split-pane detail reveal** on tablets/landscape, dynamic system bar icons, and native highest display refresh rate support (90Hz / 120Hz / 144Hz).
- **📲 Home-Screen Widgets** — Three resizable tactical dark-glass `4×2` widgets (**Live Matches Ticker**, **Favorite Team Pulse**, **Esports News Pulse**) with manual refresh buttons, Spoiler-Free support, automatic in-app sync, and deep links directly into match scoreboards & full articles.
- **💾 Offline-First Room Cache** — Per-endpoint TTL caching (2 min matches, 30 min news, 6 hr events, 12 hr rankings, 1 hr stats) with automatic stale-cache fallback when offline.

---

## 🏗️ Multi-Module Architecture

```text
Valopedia V2/
├── app/                   # App shell, MainActivity, MainViewModel, widgets, adaptive split-pane, release signing
├── core/
│   ├── model/             # Pure Kotlin domain models, URL normalizer, numeric parsing & sorting
│   ├── network/           # Singleton OkHttpClient + CookieJar, VlrService, VlrHtmlParser, VlrDetailParser
│   ├── database/          # Room database (cache_entries + favorite_teams)
│   ├── data/              # Offline-first ValopediaRepository, CacheTtlPolicy, DataStore SettingsStore
│   └── ui/                # ValopediaTheme, frosted-glass components, DetailPane, tabular scoreboard
└── feature/
    ├── home/              # Dashboard, Favorite Teams carousel, featured matches/events, paginated news
    ├── matches/           # Live / Upcoming / Results feed with spoiler-free masking
    ├── events/            # Tournament directory with status filtering
    ├── rankings/          # 13-region rankings & favorite starring
    ├── stats/             # Filterable, sortable player leaderboards with agent icons
    └── settings/          # Appearance, Dynamic Color, Spoiler-Free, live health check, cache controls
```

---

## 🛠️ Tech Stack

| Layer | Technology |
| :--- | :--- |
| Language & UI | Kotlin `2.3.0`, Jetpack Compose (BOM `2026.02.00`), Material 3 |
| Build | Gradle `9.1.0`, AGP `9.0.1` (JDK 25 ready), KSP `2.3.6`, R8 minification |
| Networking & Parsing | OkHttp `4.12.0` (with in-memory `CookieJar`), Jsoup `1.18.3` |
| Persistence | Room `2.8.0`, DataStore Preferences `1.1.4`, Gson `2.11.0` |
| Imaging | Coil `2.7.0` |
| Testing | JUnit `4.13.2`, `kotlinx-coroutines-test` `1.10.1` |

---

## 🚀 Build & Test

> **Requirements:** Android Studio (or JDK 17–25) and Android SDK 36 (`minSdk 26`, `targetSdk 36`).

```bash
# Build debug APK & run unit tests
./gradlew :app:assembleDebug :core:model:testDebugUnitTest :core:network:testDebugUnitTest :core:data:testDebugUnitTest

# Build release APK (automatically signed if keystore.properties is present)
./gradlew :app:assembleRelease
```

### Release Signing (Optional Local Config)
Release builds look for a gitignored `keystore.properties` at the project root:

```properties
storeFile=E:/path/to/valopedia_v2_release.jks
storePassword=your_store_password
keyAlias=valopedia
keyPassword=your_key_password
```

If `keystore.properties` is absent, contributors can still build normally without failing configuration.

---

## 🧪 Unit Test Coverage

**17/17 unit tests passing:**
- `VlrFormattersTest` (5) — URL normalization, HTTPS validation, safe numeric parsing, clutch% sorting, flag extraction
- `VlrHtmlParserTest` (5) — live DOM parsing for News, Events, Matches, Rankings, and `table#st-table` Stats
- `VlrDetailParserTest` (6) — news pagination count, article body extraction, `ovw-row` split scoreboards + Attack/Defense splits, event team logo filtering, roster & agent stats, Twitch/YouTube/Kick stream extraction
- `CacheTtlPolicyTest` (1) — freshness, expiry, zero & future timestamp guards

---

<div align="center">

*Built for fast, clean, distraction-free VALORANT esports tracking.*

</div>
