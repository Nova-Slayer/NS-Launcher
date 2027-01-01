# NS Launcher

**Designed & Built by Nova Slayer**

A lightweight, battery-conscious **Minecraft: Java Edition** launcher for Android (`arm64-v8a`), licensed under **GPL-3.0**.

> NS Launcher is an unofficial modified derivative of [ZalithLauncher2](https://github.com/ZalithLauncher/ZalithLauncher2) and [PojavLauncher](https://github.com/PojavLauncherTeam/PojavLauncher). It is not affiliated with or endorsed by upstream teams.

## Highlights (v1.3.0)

- **Ultra-Lean Renderer Lineup (~89.5 MB bloat stripped):**
  - Default renderers trimmed strictly to **Krypton Wrapper (NG-GL4ES)**, **GL4ES**, **MobileGlues**, and **LTW (Lightweight, LGPL-3.0)** — Vulkan Zink, VirGL, Freedreno, and Panfrost removed (along with `kopper-zink-release.aar`, `libOSMesa_*.so`, `libvirgl_test_server.so`, and non-arm64 Terracotta libs).
- **Battery-First Vulkan Drivers:**
  - Defaults to **System Vulkan (Battery & Thermal)** (stock vendor Adreno/Mali/Tensor driver — zero extra size, optimal clock-gating & thermals) alongside bundled **Turnip 24.3.4 (Adreno)** and external FCL driver plugin support.
- **Fluid Gliding UI & Lower Footprint:**
  - Spring-sliding bottom nav indicator pill, directional gliding tab transitions, and push/pop slide-glide animations (GPU-only `translationX`/`scale`/`alpha`, zero blur or idle CPU drain).
  - Coil disk cache capped at **64 MB** (down from 512 MB) and memory cache at **16 MB**.
- **Smart Storage System (`More → Storage Manager`):**
  - Live device free-space meter, low-storage warnings (`< 1.5 GB` warn, `< 500 MB` pre-launch guard), and launcher breakdown (Instances, Mods & Worlds, Java Runtimes, Caches, Logs).
  - **1-Tap Safe Clean** (clears temp/download/image caches & old logs while protecting worlds, mods, configs & accounts), **Unused Asset Cleanup** (`GameAssetCleaner`), and **Crash Log Cleaner**.
  - Auto-clean toggles (on low storage or on startup), per-instance size view with `Folder` + `Logs` actions, and unused Java runtime detection.
- **Play Hub Upgrades:**
  - **Live Device Monitor Strip**: battery %, temperature °C, free RAM, and free storage (resumed-only polling for zero background drain), plus smart Power Mode switch suggestion when warm or low battery.
  - **Quick Server Join**: pin favorite servers directly on the Play Hub for 1-tap launch.
  - **1-Tap FPS Mods Preset**: installs **Sodium + Lithium + FerriteCore + EntityCulling** on Fabric/Quilt instances via public Modrinth v2 API.
- **Matte Obsidian & Chalk UI (`sensorLandscape`):**
  - Calm, zero-neon dark theme (`#09090B` obsidian canvas, `#17171A` matte cards, `#2A2A30` hairline borders, `#F4F4F5` chalk primary button) with safe cutout/gesture-bar insets.
  - Slim 48dp bottom navigation bar (**Play · Instances · Download · More**), 2-column scrollable **Play Hub**, adaptive **More Hub**, and compact **Back + Home** header on all sub-screens.
- **Battery & Thermal Tuning (Power Profiles):**
  - Switch **Battery Saver** (75% res, sustained perf, capped refresh, low-heat G1GC), **Balanced** *(default — 85% res, sustained perf, capped refresh, smooth G1GC)*, or **Performance** (100% res, high refresh) right from the **Play Hub**.
- **Full Offline Java Coverage (`arm64-v8a`):**
  - **Java 8 (`Internal-8`), Java 17 (`Internal-17`), and Java 21 (`Internal-21`) bundled offline** — Minecraft `1.12.2` and older through `1.21+` run out of the box! *(Java 25 can be imported manually if needed.)*
- **Lean App Module (`NSLauncher/`):**
  - Main app module renamed from `ZalithLauncher/` to `NSLauncher/`.
  - Local (offline) accounts only; **Modrinth** (public API) + **CurseForge** (key stored via GitHub Actions Secrets).
  - R8 minification & resource shrinking enabled on Release builds.

## Building with GitHub Actions

1. Optional secret under **Settings → Secrets and variables → Actions**:
   - `CURSEFORGE_API_KEY` (already configured for official builds)
   - Optional release signing secrets: `NS_KEYSTORE_BASE64`, `KEY_ALIAS`, `STORE_PASSWORD`, `KEY_PASSWORD`
2. Workflow **Build NS Launcher (arm64-v8a)** runs on push to `main` (or manually via **Actions → Run workflow**) and outputs `NSLauncher-1.3.0-arm64-v8a.apk`.

## License & Attribution

Licensed under **GNU General Public License v3.0 (GPL-3.0)** — see [LICENSE](LICENSE) and [NOTICE](NOTICE).
Upstream base: `ZalithLauncher/ZalithLauncher2` (`cc8a0168b7da31cfef0433baec64cd99388f274f`) and `PojavLauncherTeam/PojavLauncher`.
