# NS Launcher — Design Document

**Date:** 2027-01-01  
**Status:** Final Draft — ready for user approval (builder check resolved)  
**Upstream Base:** `ZalithLauncher/ZalithLauncher2` (v2.9.3, GPL-3.0, commit on `main` at clone time)  
**Target Repo:** `https://github.com/Nova-Slayer/NS-Launcher` (public, standalone — never PR back to upstream)

---

## 1. Intent & Why

Remake **ZalithLauncher2** as an open-source, lightweight, easy-to-use Android Minecraft: Java Edition launcher named **NS Launcher** (`com.nslauncher.app`, v1.0.0) that preserves 100% of ZalithLauncher2's gameplay and launching mechanics while replacing its visual identity and navigation shell with a completely different, fast **Minimal Gaming Hub** UI.

## 2. Goals, Non-Goals & Anti-Goals

### Goals
- **Complete feature parity** with ZalithLauncher2 core mechanics:
  - Pojav/JVM launch engine, all renderers (OpenGL/GL4ES, Zink/Vulkan/ANGLE, MobileGlues, NG-GL4ES, etc.), and external renderer plugin support
  - Microsoft (OAuth) & Offline (local) account management
  - In-app Mod, Modpack, Shader, Resource Pack & World downloader (Modrinth + CurseForge)
  - Built-in File Manager & isolated instance/version management
  - Custom controls editor (`LayerController`) & virtual mouse
  - Built-in LAN/multiplayer (`Terracotta`), crash logs, log viewer, version settings & export
- **Completely different, easy-to-use UI — Minimal Gaming Hub (`sensorLandscape`):**
  - Locked true OLED dark **`NSTheme`** (`#000000` canvas, `#0D1117` elevated flat cards, crisp `#1E242D` 1dp borders, single vivid electric-cyan `#22D3EE` accent — light mode, extra palettes, festival overlays, custom image/video backgrounds, heavy animations, and desktop pet `PetLib` are hidden/disabled in v1.0.0)
  - Simple **4-tab slim bottom navigation bar** (`Play`, `Instances`, `Download`, `More`, `52.dp` height) replacing ZL2's permanent top bar + side text rail + draggable `CardGrid` home
  - Balanced 2-column landscape **Play Hub** with one dominant **PLAY** button, active Account chip, active Instance card, recent instances, and quick-toggle pills (RAM, Renderer, Java runtime)
  - Live background task indicator (collapsible compact bottom pill/sheet instead of side overlay drawer)
- **English-only v1.0.0:**
  - Restrict bundled Android resources to English (`en`) via AGP `androidResources { localeFilters += listOf("en") }` (rebrand remaining `values/` strings to **NS Launcher**), shrinking APK size and eliminating leftover Zalith branding in unused locales.
- **Lightweight footprint (`arm64-v8a` + offline JRE 17/21):**
  - Build strictly for **`arm64-v8a`** (strip `armeabi-v7a`, `x86`, `x86_64` bins and LWJGL/JNA natives from packaged assets)
  - Exclude **`jre-8`** (~13.3 MB) and **`jre-25`** (~36.6 MB) from APK assets while keeping **`jre-17`** (~20.7 MB) and **`jre-21`** (~22.8 MB) bundled offline (~43.5 MB compressed combined)
  - Enable R8 minification (`isMinifyEnabled = true`) & resource shrinking (`isShrinkResources = true`) on release builds
  - Set lightweight runtime defaults: desktop pet disabled, festival themes disabled, video/animated wallpaper off by default, simplified transition animations (`snap`/fast fade)
- **Automated Cloud Builds:**
  - Push to public GitHub repo `Nova-Slayer/NS-Launcher`
  - GitHub Actions workflow builds `arm64-v8a` Release (R8 minified) and Debug APKs with NDK & JDK 21, using repository secrets `OAUTH_CLIENT_ID` and `CURSEFORGE_API_KEY` (plus optional signing secrets)

### Non-Goals
- Deleting or rewriting ZL2's Gradle sub-modules (`:PetLib`, `:Guide`, `:Terracotta`, `:CardGrid`, `:ColorPicker`, `:InputMap`, `:LWJGL`, `:LayerController`) in v1.0.0 — kept intact for stability (Approach 1); optional physical removal deferred to v1.1.
- Supporting portrait orientation in the launcher UI in v1.0.0 (deferred — all ZL2 sub-screens assume landscape).
- Supporting non-English locales in v1.0.0.
- Retaining light mode, extra ZL2 palettes, festival overlays, custom image/video wallpapers, or `PetLib` toggles in Settings.
- One-time data/instance importer from an existing ZalithLauncher2 install.
- Supporting `armeabi-v7a`, `x86`, or `x86_64` devices in v1.0.0.
- Bundling Java 8 or Java 25 offline (manual import via Runtime Manager still works).
- Modifying internal Kotlin/Java package name `com.movtery.zalithlauncher` or JNI native symbols (avoids breaking C/NDK `.so` bindings).
- Rewriting `GameActivity` rendering/input internals or `sora-editor` internals.

### Anti-Goals (Failure Conditions)
- Breaking Pojav/JVM launch, renderer selection, renderer plugin loading, account switching, mod/modpack downloading, file manager, or custom controls.
- Crashing on startup or launch when `jre-8` or `jre-25` assets are missing.
- Shipping any ZalithLauncher branding in visible app name, icons, splash screen, package ID, or home/main UI (while **strictly preserving** GPL-3.0 license text, original copyright headers, and third-party credits in About/Licenses).
- Committing API keys, keystores, or passwords to the public GitHub repo.
- Opening any pull request against `ZalithLauncher/ZalithLauncher2`.

## 3. Constraints

- **GPL-3.0 Compliance:** Repository stays public under GPL-3.0. Original copyright headers remain in source files. An **About & Open Source Licenses** entry credits PojavLauncher and ZalithLauncher2 and clearly states NS Launcher is an unofficial modified derivative. Proprietary Zalith legal docs (`fetchLegalDocs` / `LEGAL_DOCS_TOKEN`) remain absent.
- **Local Environment (Termux on Android):** Java 21 + Gradle + Android SDK 36 present, **no Android NDK** installed, ~19 GB free disk. Clone upstream with `--depth 1` into `~/...` scratch workspace (avoid keeping full 1.3 GB git history locally). Full APK compilation runs on **GitHub Actions** (`ubuntu-latest`), not on-device.
- **External Secrets:** `ZalithLauncher2` has no default `OAUTH_CLIENT_ID` or `CURSEFORGE_API_KEY`. The user will supply these via GitHub repository secrets (never hardcoded in git). Offline login + Modrinth work even if secrets are unset.
- **Safe Rebrand & Isolated Storage Boundary *(builder call)*:** Android `applicationId` = `com.nslauncher.app` (release; `.debug` suffix for debug). Internal Kotlin package `com.movtery.zalithlauncher` and `namespace` stay intact so all JNI exports, Hilt codegen, Room schemas, and resources remain rock-solid. External/internal app data directories, `storageProviderAuthorities`, and exported `activity-alias` names/providers are isolated strictly to `com.nslauncher.app` / NS Launcher paths (no sharing with ZalithLauncher2; audit hardcoded Zalith folder strings so side-by-side installs never collide or corrupt data).
- **Git Lineage *(builder call)*:** Fresh squashed root commit created from a `--depth 1` snapshot of `ZalithLauncher/ZalithLauncher2` (records upstream base commit SHA in `README.md` / `NOTICE` for GPL-3.0 transparency). Permanently keeps deleted `jre-8`/`jre-25` and non-`arm64` archives out of git history and avoids shallow-push errors on `Nova-Slayer/NS-Launcher`.

## 4. Approaches Considered

| Approach | Summary | Trade-off | Decision |
| --- | --- | --- | --- |
| **1. Lean Fork + Full UI Shell Overhaul** | Keep ZL2 engine, modules, JNI, and storage intact; replace navigation shell, theme, and primary screens with Minimal Gaming Hub OLED dark UI; strip `jre-8`/`jre-25` & non-`arm64` assets; enable R8 + lightweight defaults; build via GitHub Actions. | Fastest, lowest regression risk, keeps 100% mechanics. Unused code (e.g., `PetLib`/`media3`) relies on R8 & default-off flags rather than physical Gradle deletion. | **Selected** |
| **2. Aggressive Stripped Fork** | Same as #1 plus physically delete `:PetLib`, `:Guide`, festival assets, `media3`, and `sora-editor`/`textmate`. | Extra ~10–20 MB saved and faster CI, but high refactor risk across screens and harder future upstream sync. | Rejected (candidate for v1.1) |
| **3. Fresh Compose App Wrapping ZL2 Engine** | Build new app from scratch and transplant engine services only. | Cleanest long-term, but massive scope rebuilding downloader, file manager, control editor, accounts, plugins from scratch. | Rejected |

## 5. Architecture & Detailed Design (Decisions)

### 5.1 Identity, Packaging & Build Configuration
- `ZalithLauncher/gradle.properties`:
  - `launcher_name=NSLauncher`
  - `launcher_app_name=NS Launcher`
  - `launcher_short_name=NS`
  - `url_home=https://github.com/Nova-Slayer/NS-Launcher`
  - `launcher_version_code=100000`
  - `launcher_version_name=1.0.0`
- `ZalithLauncher/build.gradle.kts`:
  - Set `defaultConfig.applicationId = "com.nslauncher.app"` (remove `.v2` suffix; debug keeps `.debug`).
  - Keep `namespace = "com.movtery.zalithlauncher"` unchanged (JNI/R safety).
  - Default `projectArch` to `"arm64"` when `-Darch` is not specified.
  - Ensure `signingConfigs.releaseBuild` supports GitHub Actions secrets (`NS_KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`, `KEY_ALIAS`), with a clean fallback when building unsigned/CI-signed release-minified APKs for personal testing (so first CI run succeeds even before user configures a release keystore — uses a generated CI debug keystore with `isMinifyEnabled = true` and `isShrinkResources = true` if no release keystore secret is present).
  - Verify `AndroidManifest.xml` authorities/providers (`FileProvider`, `DocumentsProvider`, `activity-alias` labels/names if conflicting with ZL2) use `${applicationId}` or `com.nslauncher.app`.
  - Check `launcher_app_name` and all user-facing strings (`app_name`, splash, error screen, about screen, update checker disabled/repointed to `Nova-Slayer/NS-Launcher`).
- **App Icon & Splash Assets:**
  - Generate crisp, minimalist vector adaptive icon (`ic_launcher`, `ic_launcher_round`, monochrome icon) for **NS Launcher** (geometric `NS` monogram on OLED dark `#0A0E14` with cyan `#22D3EE` accent).

### 5.2 Lightweight Runtime & Asset Trimming
- **Remove bundled `jre-8` and `jre-25` directories** from `ZalithLauncher/src/main/assets/runtimes/` (saving ~49.9 MB compressed; keeping `jre-17` and `jre-21` intact).
- **Remove non-`arm64` runtime archives** during Gradle asset cleanup (`-Darch=arm64`), or prune unused `bin-arm.tar.xz`, `bin-x86.tar.xz`, `bin-x86_64.tar.xz` from `jre-17` & `jre-21` directly in the repo so even the git clone/CI checkout is leaner (keep `universal.tar.xz`, `bin-arm64.tar.xz`, and `version`!).
- **Graceful missing-JRE behavior:**
  - `UnpackJreTask` already checks `assetManager.list(jre.jrePath)` and returns `InstallableItem.State.NOT_EXISTS`.
  - Audit all references to `Jre.JRE_8`, `Jre.JRE_25`, and runtime auto-selection across the codebase: ensure unpack screen ignores `NOT_EXISTS` cleanly, and launching a version requiring Java 8 or Java 25 displays a clear dialog instructing the user to import a Java 8/25 runtime in Runtime Manager instead of crashing or silently failing.
- **First-Run Flow *(builder call)*:** Skip Zalith proprietary legal docs (`fetchLegalDocs` produces empty dir without token) and suppress `:Guide` popup tours so first launch flows cleanly: **Splash → Unpack JRE 17/21 (first time only) → Play Hub**. GPL-3.0 license and unofficial modified-derivative attribution live permanently in **More → About & Open Source Licenses**.
- **In-App Update Checker *(builder call)*:** Disabled cleanly in v1.0.0 (no dead requests to `ZalithLauncher/ZalithLauncher2` releases). Can be repointed to `Nova-Slayer/NS-Launcher` in a follow-up once tagged releases exist.
- **English-Only Resources:** Configure AGP `localeFilters += listOf("en")` and audit `res/values/` for any remaining ZalithLauncher text (plus remove unused non-English `values-*` overrides referencing Zalith branding if needed).
- **R8 & Resource Shrinking:** Keep `isMinifyEnabled = true` and `isShrinkResources = true` on release builds, verify ProGuard rules keep JNI/Pojav/LWJGL/Hilt/Room/MMKV/Navigation3 classes safe.

### 5.3 Minimal Gaming Hub UI Redesign

#### Visual System (`ui/theme/`) — Locked OLED Dark `NSTheme`
- Replace ZL2's multi-palette/light-dark/festival theme behavior with a locked OLED dark **`NSTheme`** (legacy visual customization toggles — light mode, extra ZL2 palettes, festival overlays, custom image/video wallpapers, heavy animations, and `PetLib` desktop pet — are removed/hidden from `Settings` in v1.0.0; underlying `MaterialTheme` tokens stay intact so all sub-screens automatically inherit `NSTheme`):
  - **Background (Canvas):** `#000000` (true OLED black)
  - **Surface / Card:** `#0E1116` (flat, zero elevation shadow, `1dp` border `#1E242D`, `16.dp` corner radius)
  - **Surface Elevated / Pill:** `#161B22`
  - **Primary Accent:** `#22D3EE` (crisp electric cyan) — `onPrimary = #041014`
  - **Secondary / Ready Status:** `#34D399` (emerald — play/installed indicators)
  - **Error / Warning:** `#F87171` / `#FBBF24`
  - **Text Primary / Secondary:** `#F3F4F6` / `#8B949E`
  - Typography: Clean bold headings, tabular numerals for RAM/FPS/download sizes, compact readable body scale.
- Fast minimal transitions (`snap` / short fade in `_Navigation.kt`), zero festival tinting, zero background image/video decoding overhead.

#### Navigation Shell (`ui/screens/main/MainScreen.kt`)
- Keep **`SplashActivity` and `GameActivity` locked to `sensorLandscape`** in v1.0.0 (zero broken ZL2 sub-screens, consistent gaming posture).
- **Replace** ZL2's permanent 40dp `TopBar` + side `TaskMenu` drawer with a sleek **Minimal Gaming Hub shell**:
  - **Slim Bottom Navigation Bar** (`52.dp` height, `#090C10`, top `1dp` border `#1E242D`, 4 evenly spaced icon+label tabs: `Play`, `Instances`, `Download`, `More`). Hidden only while inside full-screen editors/overlays if needed (e.g. Control Editor, File Selector modal, Log Viewer).
  - **Compact Sub-Screen Header:** Shown only on pushed detail screens (`Back` button + title + contextual action icon — hidden on the Play Hub root so the home screen stays ultra-clean).
  - **Floating Task Pill:** When background downloads/installs (`TaskSystem`) are active, show a compact dismissible bottom progress pill above the bottom nav bar; tapping opens a clean modal bottom sheet listing active tasks.
  - **4 Root Tabs:**
    1. **Play** (`NormalNavKey.LauncherMain` — rebuilt `LauncherScreen.kt`)
    2. **Instances** (`NormalNavKey.VersionsManager` — existing full feature screen restyled automatically via `NSTheme`)
    3. **Download** (`NestedNavKey.Download` — existing Modrinth/CurseForge/Version/Modpack/Shader/ResourcePack browser restyled via `NSTheme`)
    4. **More** (new clean hub menu screen `MoreHubScreen.kt` giving one-tap grid cards to: **Accounts**, **Settings**, **File Manager**, **Multiplayer (Terracotta)**, **Controls Editor**, **Logs & Crash Reports**, and **About / Open Source Licenses**).

#### New Play Hub (`LauncherScreen.kt` — `sensorLandscape` 2-Column Layout)
```
+------------------------------------------------------------------------+
|  NS LAUNCHER                                        [ Steve (MS)  v ]  |
+------------------------------------+-----------------------------------+
|  ACTIVE INSTANCE                   |  QUICK SETUP                      |
|  +------------------------------+  |  [ RAM: 4 GB  ] [ Renderer: ... ] |
|  | [Icon] Fabric 1.21.4         |  |  [ Java: J21  ]                   |
|  |        Last played today     |  |                                   |
|  |  [Settings] [Folder] [Exp.]  |  |  +-----------------------------+  |
|  +------------------------------+  |  |                             |  |
|                                    |  |          ▶   PLAY           |  |
|  RECENT INSTANCES                  |  |                             |  |
|  [ Vanilla 1.21 ] [ Modpack A ]    |  +-----------------------------+  |
+------------------------------------+-----------------------------------+
|      ( Play )       ( Instances )       ( Download )       ( More )    |
+------------------------------------------------------------------------+
```
- **Quick-Setup Pill Behavior *(builder call)*:** `RAM`, `Renderer`, and `Java runtime` pills display the **effective value** for the active instance. Tapping opens a compact picker sheet that edits the **active instance override** with a 1-tap **"Use Global Default"** toggle (clearly showing whether the current value is inherited from global or overridden).
- **All existing launch checks preserved:** Account check, missing Java runtime check (clear prompt to import Java 8/25 in Runtime Manager when a selected version requires an unbundled JRE), version verification, `LaunchGame` invocation, and `TaskSystem` progress indicator inside the PLAY button.

### 5.4 GitHub Repository & CI Workflow (`Nova-Slayer/NS-Launcher`)
- Create **public** repo `Nova-Slayer/NS-Launcher` via `gh repo create`.
- Initialize clean git remote pointing ONLY to `Nova-Slayer/NS-Launcher` (remove upstream remote or rename strictly so no push/PR accidentally targets `ZalithLauncher/ZalithLauncher2`).
- Configure `.github/workflows/build.yml`:
  - Triggers: `push` to `main`, `workflow_dispatch` (with `variant` input: `Release` / `Debug`), and optional tag push (`v*`) to publish a GitHub Release automatically.
  - Steps: checkout (`submodules: recursive`), JDK 21 (Temurin), Gradle cache, install NDK (`27.0.12077973` / match upstream `build.yml` + `25.2.9519653` if needed by AGP), decode optional keystore from `NS_KEYSTORE_BASE64`, pass `OAUTH_CLIENT_ID`, `CURSEFORGE_API_KEY`, `STORE_PASSWORD`, `KEY_PASSWORD`, build `./gradlew ZalithLauncher:assemble<Variant> -Darch=arm64`, upload APK (and R8 mapping on Release) as artifact!
  - Note: Remove `push_ci.yml` 5-arch matrix so CI only builds `arm64-v8a` (much faster CI, minimal GitHub minutes).
- **Secrets to add by user on GitHub (`Settings -> Secrets and variables -> Actions`):**
  - `OAUTH_CLIENT_ID` (Microsoft Azure App Client ID for Microsoft login)
  - `CURSEFORGE_API_KEY` (CurseForge API key for CurseForge downloads)
  - Optional: `NS_KEYSTORE_BASE64`, `KEY_ALIAS`, `STORE_PASSWORD`, `KEY_PASSWORD` (for permanent release signing; otherwise CI signs with a temporary keystore or debug key so builds still install & update consistently only once permanent keystore is added — document clearly in README!)
- **README.md & LICENSE:**
  - Clean English README for **NS Launcher** with features, Minimal Gaming Hub overview, build/secret instructions, credits to PojavLauncher & ZalithLauncher2, and unmodified GPL-3.0 `LICENSE`.

## 6. Left to the Builder
- Exact spacing, icon vector paths (`Icons.Rounded.*` or lightweight vector drawables), and subtle pressed-state animations in Minimal Gaming Hub.
- Exact `NSTheme` secondary/container shades derived from the `#000000` / `#0E1116` / `#22D3EE` tokens.
- Exact upstream `ndkVersion` reconciliation between `build.gradle.kts` (`25.2.9519653`) and `build.yml` (`27.0.12077973`) — match what builds cleanly in GitHub Actions.
- Whether non-`arm64` `.tar.xz` files inside `jre-17`/`jre-21` are deleted in git (smaller clone) or only filtered at Gradle merge time (prefer deleting unused arch bins only after confirming `build.gradle.kts` asset manifest script doesn't require them, or letting Gradle filter cleanly).
- Exact ProGuard/R8 keep rules if CI release build flags any missing rule.
