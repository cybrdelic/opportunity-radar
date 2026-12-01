# Opportunity Radar

Native Android SWE job radar (`com.cybrdelic.opportunity`) paired with a dependency-free Node.js MegaCrawler & Web Terminal and optional Cloudflare Workers KV cloud sync. Built with zero Gradle or third-party Android UI dependencies, featuring AGSL Liquid Glass effects, volumetric backdrop depth, FLIP layout animations, and live market compensation analytics across 1,200+ engineering job boards.

## Screenshots

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/screenshots/radar_feed.png" alt="Opportunity Radar For You Feed" width="280" /><br />
      <b>For You Radar Feed</b><br />
      <sub>Company-interleaved feed with match scores, base/TC estimates &amp; stack tags</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/screenshots/radar_scrolled.png" alt="Diverse Multi-Company Feed" width="280" /><br />
      <b>Distinct Company Stream</b><br />
      <sub>Wave-0 per-company deduplication &amp; verified remote/hybrid classification</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="docs/screenshots/insights_overview.png" alt="Market Insights Overview" width="280" /><br />
      <b>Market Insights Overview</b><br />
      <sub>Live cohort peer base, estimated total comp, median TC &amp; equity share</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/screenshots/insights_comp_curve.png" alt="4-Bucket YoE Comp Curve" width="280" /><br />
      <b>YoE Compensation Curve</b><br />
      <sub>4-bucket (0–2y, 3–5y, 6–8y, 9y+) live cohort compensation breakdown</sub>
    </td>
  </tr>
</table>

## Highlights

- **Pure Android SDK Java UI** — zero Gradle or external UI dependencies; compiled directly via `aapt2`, `javac -source 17`, `d8`, `zipalign`, and `apksigner` (`minSdk 29`, `targetSdk 35`).
- **AGSL Liquid Glass & Global Illumination Backdrop** (`LiquidGlassEffect`, `LiquidGlassLensView`, `GlassSurfaceDrawable`, `GlassDockView`, `RadarBackdropView`) — frosted glass dock, refractive lens surfaces, and atmospheric backdrop rendering.
- **FLIP Choreography & Spring Physics** (`FlipAnimator`, `RadarSpring`, `RadarHaptics`, `Shimmer`) — smooth layout transitions across filter/tab switches, card expansions, and sheet navigation paired with tactile haptics.
- **1,200+ Board MegaCrawler & Web Terminal** (`web/mega-crawler.mjs`, `web/server.mjs`, `web/public/`) — dynamically discovers active ATS boards via SimplifyJobs (`Greenhouse`, `Ashby`, `Lever`) alongside `Amazon`, `Oracle Cloud HCM`, `Workday CXS`, `SmartRecruiters`, `Himalayas`, `Remotive`, `RemoteOK`, `Jobicy`, `Working Nomads`, `WeWorkRemotely`, and `HN Who's Hiring`, indexing over `14,400` SWE roles across `1,600+` companies with full-JD pay, bonus/equity, YoE, and stack extraction.
- **Compensation Intelligence & On-Device Resume Auditor** (`InsightsChartViews`, `ProfileEngine`) — live cohort benchmarks across experience buckets plus deterministic ATS readiness and AI-phrasing checks.

## Project Layout

- `src/com/cybrdelic/opportunity/` — Native Java Android app (`MainActivity`, `ProfileEngine`, `TitleFilter`, `InsightsChartViews`, `FlipAnimator`, `LiquidGlassEffect`, `GlassDockView`, `RadarAlertJobService`, etc.).
- `web/` — Dependency-free Node.js MegaCrawler & HTTP Web Terminal (`server.mjs`, `mega-crawler.mjs`, `start.ps1`, `public/`).
- `web/cloud-sync/` — Optional Cloudflare Workers + KV sync worker (`worker.js`, `wrangler.toml`).
- `res/`, `assets/`, `AndroidManifest.xml` — Android resources and Material icon font.
- `docs/screenshots/` — Device screenshots captured on Android.
- `build.ps1` — Command-line APK build and debug-signing script (`build\opportunity-radar.apk`).

## Quick Start

### 1. Start the Companion Web Terminal & MegaCrawler

Requires Node.js 18+:

```powershell
cd web
.\start.ps1   # or: node server.mjs
```

The server listens on `http://localhost:4321` (local/LAN) and exposes `/api/mega-jobs`. Over USB debugging, forward port `4321` to the device:

```powershell
adb reverse tcp:4321 tcp:4321
```

### 2. Build & Install the Android APK

Prerequisites: Android SDK (`platforms/android-35`, `build-tools/35.0.0`, `platform-tools`) and JDK 17+ under `C:\android-build` (or update paths in `build.ps1`).

```powershell
.\build.ps1
adb install -r build\opportunity-radar.apk
```

### 3. Optional Anywhere Cloud Sync (Cloudflare Workers + KV)

```powershell
cd web\cloud-sync
# Create a KV namespace (`npx wrangler kv namespace create RADAR_SYNC`) and update wrangler.toml
npx wrangler deploy
```
