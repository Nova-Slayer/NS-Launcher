# NS Launcher

A lightweight, OLED-dark **Minecraft: Java Edition** launcher for Android (`arm64-v8a`), built as an unofficial modified derivative of [ZalithLauncher2](https://github.com/ZalithLauncher/ZalithLauncher2) and [PojavLauncher](https://github.com/PojavLauncherTeam/PojavLauncher).

> **Notice:** NS Launcher is NOT affiliated with, endorsed by, or maintained by the ZalithLauncher or PojavLauncher teams. Do not submit NS Launcher bugs or pull requests to upstream repositories.

## What's Different in NS Launcher v1.0.0

- **Minimal Gaming Hub UI (`sensorLandscape`):**
  - Locked true OLED dark **`NSTheme`** (`#000000` canvas, `#0E1116` flat cards, `#1E242D` borders, electric cyan `#22D3EE` accent).
  - Slim 4-tab bottom navigation bar: **Play · Instances · Download · More**.
  - Balanced 2-column **Play Hub** with active instance card, recent instances switcher, quick-setup override sheets (**RAM**, **Renderer**, **Java** with 1-tap *Use Global Default*), and one dominant **PLAY** button.
  - Compact floating task pill + modal sheet for active downloads/installs.
- **Lightweight `arm64-v8a` Build:**
  - `arm64-v8a` target only (unused `armeabi-v7a`, `x86`, `x86_64` runtimes and native libs stripped).
  - **Java 17 & Java 21 bundled offline**; Java 8 & Java 25 excluded from APK assets (~50 MB saved). Versions requiring Java 8 (`≤ 1.16.5`) or Java 25 prompt you cleanly to import that runtime in **Settings → Java Runtime**.
  - English-only packaged resources (`localeFilters = ["en"]`).
  - R8 minification & resource shrinking enabled on Release builds.
  - Disabled upstream update polling, sponsor popups, festival overlays, desktop pet overlay, video/image wallpapers, and Guide tour popups.
- **Full Core Mechanics Preserved:**
  - Pojav/JVM launch engine, all built-in renderers & external renderer plugins.
  - Microsoft (OAuth 2.0 Device Code) & Offline accounts.
  - Public **Modrinth** API built in (no API key needed) + optional **CurseForge** support.
  - Isolated instance/version management, built-in File Manager, Terracotta multiplayer, custom Controls Editor & virtual mouse, logs & crash reports.
  - Package ID: `com.nslauncher.app` (installs cleanly side-by-side with ZalithLauncher2 with isolated storage).

## Building with GitHub Actions

1. Open **Settings → Secrets and variables → Actions** in your repository.
2. Add optional secrets:
   - `OAUTH_CLIENT_ID` — Azure App Registration Client ID (**Personal Microsoft accounts only**, **Allow public client flows = Yes**, Device Code Flow).
   - `CURSEFORGE_API_KEY` — API key from [CurseForge for Studios Console](https://console.curseforge.com/).
   - Optional permanent signing secrets: `NS_KEYSTORE_BASE64`, `KEY_ALIAS`, `STORE_PASSWORD`, `KEY_PASSWORD`. *(If omitted, CI signs Release builds with the auto-generated debug keystore while keeping R8 minification & resource shrinking enabled.)*
3. Trigger the **Build NS Launcher (arm64-v8a)** workflow (runs automatically on push to `main` or manually via **Actions → Run workflow**).
4. Download the compiled `arm64-v8a` APK from workflow artifacts (or GitHub Releases when pushing a `v*` tag).

## Upstream Credits & License

Licensed under the **GNU General Public License v3.0 (GPL-3.0)** — see [LICENSE](LICENSE) and [NOTICE](NOTICE).

- Based on [ZalithLauncher/ZalithLauncher2](https://github.com/ZalithLauncher/ZalithLauncher2) (snapshot commit `cc8a0168b7da31cfef0433baec64cd99388f274f`).
- Core JVM/rendering engine powered by [PojavLauncher](https://github.com/PojavLauncherTeam/PojavLauncher).
