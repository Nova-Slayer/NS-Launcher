# NS Launcher v1.0.0 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build and publish **NS Launcher v1.0.0** (`com.nslauncher.app`) as a lightweight, English-only, `arm64-v8a` OLED-dark remake of `ZalithLauncher/ZalithLauncher2` with a brand-new **Minimal Gaming Hub** UI, offline bundled Java 17/21, full core mechanic parity, and automated GitHub Actions APK builds on `Nova-Slayer/NS-Launcher`.

**Architecture:** Lean fork (Approach 1) from a `--depth 1` snapshot of `ZalithLauncher/ZalithLauncher2`, pushed as a fresh squashed root commit to a new public repo `Nova-Slayer/NS-Launcher`. Keep internal package `com.movtery.zalithlauncher`, JNI/NDK native bridges, and all Gradle sub-modules intact for stability while switching `applicationId`, authorities, visible branding, and isolated storage to `com.nslauncher.app`, locking `NSTheme` to OLED dark (`sensorLandscape`), replacing the main navigation shell + Play Hub + More hub, trimming `jre-8`/`jre-25` & non-`arm64` runtime archives, and building `arm64-v8a` APKs in GitHub Actions.

**Tech Stack:** Kotlin, Jetpack Compose, Material 3, Navigation 3, Hilt, Room + SQLCipher, MMKV, Gradle Kotlin DSL, Android NDK (`27.0.12077973` / `25.2.9519653`), GitHub Actions (`ubuntu-latest`, Temurin JDK 21).

**Spec:** [ns-launcher-design.md](file:///data/user/0/ai.antigem/files/home/.gemini/antigravity-cli/brain/cc5669b9-880d-4e96-bbf3-7281bc4bed04/ns-launcher-design.md)

## Global Constraints

- **App identity:** `launcher_name=NSLauncher`, `launcher_app_name=NS Launcher`, `launcher_short_name=NS`, `url_home=https://github.com/Nova-Slayer/NS-Launcher`, `applicationId=com.nslauncher.app` (debug: `.debug`), `versionName=1.0.0`, `versionCode=100000`.
- **JNI & module stability:** Keep `namespace = "com.movtery.zalithlauncher"`, internal Kotlin package `com.movtery.zalithlauncher`, and all sub-modules (`:LWJGL`, `:LayerController`, `:ColorPicker`, `:CardGrid`, `:Terracotta`, `:InputMap`, `:Guide`, `:PetLib`) intact.
- **Target ABI & JREs:** `arm64-v8a` only; bundle `jre-17` and `jre-21` offline (`universal.tar.xz`, `bin-arm64.tar.xz`, `version`); exclude `jre-8`, `jre-25`, and non-`arm64` archives.
- **UI & theme lock:** `sensorLandscape` only on `SplashActivity` and `GameActivity`; locked OLED dark `NSTheme` (`#000000` canvas, `#0E1116` card, `#1E242D` 1dp border, `#161B22` pill, `#22D3EE` primary cyan, `#041014` onPrimary, `#34D399` emerald ready, `#F87171` error, `#FBBF24` warning, `#F3F4F6` primary text, `#8B949E` secondary text); hide light mode, extra palettes, festivals, custom image/video wallpapers, heavy animations, and `PetLib`.
- **Localization:** English-only (`localeFilters += listOf("en")`); zero visible `ZalithLauncher` / `ZL2` branding outside GPL-3.0 headers, `LICENSE`, `NOTICE`, and **More → About & Open Source Licenses**.
- **Security & git hygiene:** Never commit secrets, API keys, or keystores; never push or open PRs to `ZalithLauncher/ZalithLauncher2`; public GPL-3.0 repo at `Nova-Slayer/NS-Launcher`.
- **Modrinth & optional API keys:** Modrinth uses the public API with zero key; `OAUTH_CLIENT_ID` (Microsoft Device Code Flow) and `CURSEFORGE_API_KEY` are injected solely via GitHub Actions secrets.

## Review Focus

1. **Missing `jre-8` / `jre-25` at launch or unpack:** Selecting/launching an older MC version (`<=1.16.5`, Java 8) or snapshot needing Java 25 must not crash or hang — it must show an explicit dialog directing the user to import that runtime in Runtime Manager.
2. **Unset `OAUTH_CLIENT_ID` or `CURSEFORGE_API_KEY` in CI builds:** Release/Debug builds compiled without secrets must still succeed cleanly; Offline login and Modrinth search/download must work normally, and attempting Microsoft login or CurseForge without a key must fail with a clear message instead of crashing.
3. **Side-by-side install with ZalithLauncher2:** Installing `com.nslauncher.app` alongside `com.movtery.zalithlauncher.v2` must not fail with `INSTALL_FAILED_CONFLICTING_PROVIDER` (check every `provider` `authorities`, `activity-alias` name, and custom permission in `AndroidManifest.xml`).
4. **R8 minification + resource shrinking on Release:** `isMinifyEnabled = true` and `isShrinkResources = true` must not strip Compose Nav3 keys, Hilt bindings, Kotlinx Serialization models, Room entities, JNI callbacks, or bundled `assets/runtimes/` manifests.
5. **Empty state / zero instances or zero accounts on Play Hub:** First launch with no Minecraft version installed and no account added must render clean empty-state prompts on the Play Hub (routing PLAY tap cleanly to Download / Account setup) instead of null-pointer crashes or blank cards.

---

## File Structure Overview

- **Root / Repo:**
  - Create/Update: `LICENSE` (unmodified GPL-3.0), `NOTICE` (upstream base SHA + PojavLauncher & ZalithLauncher2 attribution), `README.md`, `docs/superpowers/specs/2027-01-01-ns-launcher-design.md`, `docs/superpowers/plans/2027-01-01-ns-launcher.md`
  - Modify: `.github/workflows/build.yml` (single `arm64` matrix, optional signing keystore secret, optional `v*` tag release), remove `.github/workflows/push_ci.yml` & `.github/workflows/release_ci.yml` (replace with unified lean workflow)
- **Build & Assets:**
  - Modify: `ZalithLauncher/gradle.properties`, `ZalithLauncher/build.gradle.kts`, `ZalithLauncher/src/main/AndroidManifest.xml`, `ZalithLauncher/proguard-rules.pro` (only if CI flags missing rules)
  - Delete: `ZalithLauncher/src/main/assets/runtimes/jre-8/`, `ZalithLauncher/src/main/assets/runtimes/jre-25/`, and non-`arm64` `bin-*.tar.xz` inside `jre-17/` and `jre-21/`
  - Modify/Create: `ZalithLauncher/src/main/res/drawable/ic_ns_launcher_fg.xml`, `ic_ns_launcher_bg.xml`, `ic_ns_launcher_mono.xml`, `mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml`, `res/values/strings.xml`, `res/values/themes.xml`
- **Runtime Safety & Storage / Settings:**
  - Audit & Modify: `ZalithLauncher/src/main/java/com/movtery/zalithlauncher/path/PathManager.kt` (confirm zero hardcoded `zalith` external paths)
  - Audit & Modify: `.../components/jre/Jre.kt`, `.../components/jre/UnpackJreTask.kt`, and all `JRE_8`/`JRE_25` callers (friendly import dialog when missing)
  - Modify: `.../setting/LauncherSettings.kt` (lightweight locked defaults), `.../ui/screens/content/settings/LauncherSettingsScreen.kt` (hide PetLib, festivals, light/palette, wallpaper/video, heavy animations), update checker disabled cleanly
- **Minimal Gaming Hub UI:**
  - Modify: `.../ui/theme/Color.kt`, `.../ui/theme/Theme.kt`, `.../ui/theme/Type.kt` (locked OLED dark `NSTheme`)
  - Modify: `.../ui/screens/_Navigation.kt` (fast `snap`/short fade transitions)
  - Modify: `.../ui/screens/main/MainScreen.kt` (slim `52.dp` 4-tab OLED bottom nav, compact sub-screen header, floating task pill + modal sheet)
  - Create: `.../ui/screens/content/MoreHubScreen.kt` (Accounts, Settings, File Manager, Multiplayer, Controls Editor, Logs & Crash Reports, About & Open Source Licenses)
  - Create: `.../ui/screens/content/home/QuickSetupSheets.kt` (RAM, Renderer, Java runtime picker sheets with active instance override + "Use Global Default" toggle)
  - Modify: `.../ui/screens/content/LauncherScreen.kt` (2-column `sensorLandscape` Play Hub + empty-state handling + active account chip + PLAY CTA + recent instances)
  - Modify: `.../ui/screens/content/LicenseScreen.kt` or About screen (explicit GPL-3.0 + PojavLauncher + ZalithLauncher2 unofficial-derivative notice)
  - Modify: `.../ui/guide/` / `MainScreen.kt` (suppress `:Guide` popup tours and skip legal docs gate)
- **Verification / Unit Tests:**
  - Create: `ZalithLauncher/src/test/java/com/movtery/zalithlauncher/nslauncher/NsLauncherConfigTest.kt` (unit checks for missing-JRE message helper, quick-setup override resolution, and empty-state PLAY routing helper)

---

### Task 1: Shallow Clone, Fresh Repo Creation & Upstream Snapshot

**Files:**
- Workspace: `/data/user/0/ai.antigem/files/home/.gemini/antigravity-cli/scratch/NS-Launcher`
- Create: `NOTICE`, `docs/superpowers/specs/2027-01-01-ns-launcher-design.md`, `docs/superpowers/plans/2027-01-01-ns-launcher.md`

**Interfaces:**
- Produces: Clean local git repo with fresh root commit (no `ZalithLauncher` remote), public GitHub repo `Nova-Slayer/NS-Launcher`, recorded upstream commit SHA `UPSTREAM_SHA`.

- [ ] **Step 1: Shallow-clone `ZalithLauncher/ZalithLauncher2` (`--depth 1`, submodules checked), record exact commit SHA, check disk usage**

Run:
```bash
WORK=/data/user/0/ai.antigem/files/home/.gemini/antigravity-cli/scratch/NS-Launcher
git clone --depth 1 --no-tags https://github.com/ZalithLauncher/ZalithLauncher2.git "$WORK"
git -C "$WORK" rev-parse HEAD
git -C "$WORK" config -f "$WORK/.gitmodules" --list 2>/dev/null || echo "No submodules"
du -sh "$WORK"
```
Expected: Clone succeeds, prints 40-char `UPSTREAM_SHA`, reports whether submodules exist.

- [ ] **Step 2: Strip non-`arm64` runtime archives and `jre-8`/`jre-25` BEFORE creating root commit**

Verify `ZalithLauncher/src/main/assets/runtimes/` contents, remove `jre-8/`, `jre-25/`, and `bin-arm.tar.xz`, `bin-x86.tar.xz`, `bin-x86_64.tar.xz` inside `jre-17/` and `jre-21/`. Keep `universal.tar.xz`, `bin-arm64.tar.xz`, and `version` in `jre-17/` and `jre-21/`.
Also check `ZalithLauncher/src/main/assets/` for any other non-`arm64` heavy folders (keep `app_runtime/lwjgl` & `runtimes/jna` intact unless clearly safe to prune non-`arm64` dirs — Gradle also filters those at merge time).

Run:
```bash
ls -lh "$WORK/ZalithLauncher/src/main/assets/runtimes/jre-17" "$WORK/ZalithLauncher/src/main/assets/runtimes/jre-21"
du -sh "$WORK/ZalithLauncher/src/main/assets/runtimes"
```
Expected: Only `jre-17`, `jre-21`, and `jna` remain; `jre-17` and `jre-21` contain only `bin-arm64.tar.xz`, `universal.tar.xz`, and `version`.

- [ ] **Step 3: Strip `.git` from upstream clone, initialize fresh git repo, copy spec & plan into `docs/superpowers/`, and write `NOTICE`**

`NOTICE` must document:
- NS Launcher is an unofficial modified derivative of `ZalithLauncher/ZalithLauncher2` (commit `<UPSTREAM_SHA>`) and `PojavLauncherTeam/PojavLauncher`, licensed under GPL-3.0.
- Original copyright notices remain preserved in source files.

- [ ] **Step 4: Create public GitHub repo `Nova-Slayer/NS-Launcher` and push only to `origin`**

Run:
```bash
gh repo create Nova-Slayer/NS-Launcher --public --description "NS Launcher — lightweight OLED dark Minecraft: Java Edition launcher for Android (unofficial fork of ZalithLauncher2)" --source="$WORK" --remote=origin
```
(Wait to push until Task 1 commit is created, verify `git remote -v` shows ONLY `Nova-Slayer/NS-Launcher`!)

---

### Task 2: Rebrand Identity, Isolated Storage, English-Only Build & Icon

**Files:**
- Modify: `ZalithLauncher/gradle.properties`
- Modify: `ZalithLauncher/build.gradle.kts`
- Modify: `ZalithLauncher/src/main/AndroidManifest.xml`
- Modify: `ZalithLauncher/src/main/java/com/movtery/zalithlauncher/path/PathManager.kt` (if any hardcoded Zalith path exists)
- Modify: `ZalithLauncher/src/main/res/values/strings.xml`, `ZalithLauncher/src/main/res/values/themes.xml`
- Create/Modify: adaptive icon drawables (`ic_ns_launcher_fg.xml`, `ic_ns_launcher_bg.xml`, `ic_ns_launcher_mono.xml`, `mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml`)
- Delete unused localized `res/values-*` strings only if they break or leak branding (AGP `localeFilters` strips them from APK automatically — check `build.gradle.kts`!).

**Interfaces:**
- Produces: Clean `applicationId = "com.nslauncher.app"`, `storageProviderAuthorities = "com.nslauncher.app.storage_provider"` (debug: `.debug`), `androidResources { localeFilters += listOf("en") }`, default `projectArch = "arm64"`, optional keystore signing fallback, `NS Launcher` icon & English strings.

- [ ] **Step 1: Audit all occurrences of `zalith`, `ZL2`, `storage_provider`, `authorities`, `activity-alias`, and `movtery` in `AndroidManifest.xml`, `PathManager.kt`, `gradle.properties`, `build.gradle.kts`, and `res/values/strings.xml`**

Run: `grep -rnE "zalith|ZL2|storage_provider|authorities|activity-alias|com\.movtery\.activity" ZalithLauncher/src/main/AndroidManifest.xml ZalithLauncher/src/main/java/com/movtery/zalithlauncher/path/PathManager.kt ZalithLauncher/src/main/res/values/strings.xml`
Document every line that must be changed for side-by-side install safety (Review Focus #3).

- [ ] **Step 2: Update `ZalithLauncher/gradle.properties` and `ZalithLauncher/build.gradle.kts`**
  - `gradle.properties`: `launcher_name=NSLauncher`, `launcher_app_name=NS Launcher`, `launcher_short_name=NS`, `url_home=https://github.com/Nova-Slayer/NS-Launcher`, `launcher_version_code=100000`, `launcher_version_name=1.0.0`.
  - `build.gradle.kts`:
    - `defaultConfig.applicationId = "com.nslauncher.app"` (no `.v2` suffix; debug keeps `applicationIdSuffix = ".debug"`).
    - `defaultConfig.androidResources { localeFilters += listOf("en") }` (verify exact AGP DSL compatibility with ZL2's Gradle version!).
    - Default `projectArch` to `"arm64"` when `-Darch` is omitted.
    - Replace hardcoded `zalith_launcher.jks` release signing config with env-var / optional fallback: if `NS_KEYSTORE_PATH` exists use it with `STORE_PASSWORD`/`KEY_PASSWORD`/`KEY_ALIAS`; otherwise fall back to `debugBuild` signing config while **keeping `isMinifyEnabled = true` and `isShrinkResources = true`** so CI release builds succeed out-of-the-box before the user configures a permanent keystore.
    - Update `resValue` or `manifestPlaceholders` for `storageProviderAuthorities` to `${applicationId}.storage_provider` (unique per buildType!).
    - Make `BuildKeys` safely handle empty/unset `OAUTH_CLIENT_ID` and `CURSEFORGE_API_KEY` (empty string `""` instead of failing Gradle build — Review Focus #2).

- [ ] **Step 3: Update `AndroidManifest.xml`**
  - Update `android:label="${launcher_name}"`, `activity-alias` names (e.g. `com.nslauncher.activity.ImportModpackActivity`, `ImportControlsActivity`, etc.), all `android:authorities` (`${applicationId}.*`), and any `Theme` name references cleanly.
  - Keep `android:screenOrientation="sensorLandscape"` on `SplashActivity` and `GameActivity`.

- [ ] **Step 4: Isolate `PathManager.kt` (if any external folder hardcodes `ZalithLauncher`) and audit `res/values/strings.xml`**
  - Replace all visible `Zalith Launcher` / `ZalithLauncher` / `ZL2` branding in `res/values/strings.xml` with `NS Launcher` / `NS` (except GPL/open-source credit entries).

- [ ] **Step 5: Create minimalist vector adaptive icon for NS Launcher**
  - Clean geometric `NS` monogram in electric cyan `#22D3EE` on `#0A0E14` background, plus monochrome layer for Android 13+ themed icons.

- [ ] **Step 6: Verify no manifest/provider conflicts or leftover visible Zalith strings**

Run:
```bash
python3 -c "import xml.etree.ElementTree as ET; ET.parse('ZalithLauncher/src/main/AndroidManifest.xml'); ET.parse('ZalithLauncher/src/main/res/values/strings.xml'); print('XML OK')"
grep -rn "com\.movtery\.zalithlauncher\.storage_provider\|com\.movtery\.activity" ZalithLauncher/src/main/AndroidManifest.xml || echo "No conflicting providers/aliases"
grep -rn "Zalith" ZalithLauncher/src/main/res/values/strings.xml
```
Expected: `XML OK`, no conflicting providers/aliases, and any remaining `Zalith` hits appear strictly in credit/license strings.

- [ ] **Step 7: Commit Task 2**

---

### Task 3: Missing-JRE Safety, API Key Guards, Update Checker Disable & Lightweight Defaults

**Files:**
- Inspect & Modify: `ZalithLauncher/src/main/java/com/movtery/zalithlauncher/components/jre/Jre.kt`, `UnpackJreTask.kt`, and callers referencing `JRE_8`/`JRE_25` or launch JRE checks
- Create: `ZalithLauncher/src/main/java/com/movtery/zalithlauncher/nslauncher/NsRuntimeHelper.kt`
- Inspect & Modify: update checker code (`utils/update/` or wherever `ZalithLauncher/ZalithLauncher2` releases URL is polled)
- Inspect & Modify: Microsoft OAuth & CurseForge guards (Review Focus #2)
- Modify: `ZalithLauncher/src/main/java/com/movtery/zalithlauncher/setting/LauncherSettings.kt` (locked lightweight defaults)
- Test: `ZalithLauncher/src/test/java/com/movtery/zalithlauncher/nslauncher/NsLauncherConfigTest.kt`

**Interfaces:**
- Produces:
  - `NsRuntimeHelper.missingJreGuidance(majorVersion: Int, availableRuntimes: List<Int>): String?` — returns clear user-facing import message when `majorVersion` (e.g., `8` or `25`) is not installed, `null` when present.
  - `NsRuntimeHelper.isApiKeyConfigured(key: String?): Boolean` — returns `false` for null/blank/`"DUMMY"`.
  - Clean `UpdateChecker` no-op in v1.0.0.
  - Default `LauncherSettings` with PetLib off, festivals off, custom background off, minimal animations.

- [ ] **Step 1: Search the repo for `JRE_8`, `JRE_25`, `ZalithLauncher/ZalithLauncher2`, `OAUTH_CLIENT_ID`, `CURSEFORGE_API`, and `PetLib` / `Festival` / `Guide` entry points**

Run targeted `grep -rn` across `ZalithLauncher/src/main/java` and record exact call sites.

- [ ] **Step 2: Write `NsLauncherConfigTest.kt` (unit test) verifying Review Focus #1, #2, and quick-setup/empty-state helpers**
  - Tests:
    - `missingJreGuidance_returnsMessageForUnbundledJava8WhenAbsent()`
    - `missingJreGuidance_returnsNullWhenJava17Present()`
    - `missingJreGuidance_returnsMessageForJava25WhenAbsent()`
    - `isApiKeyConfigured_rejectsBlankAndDummy()`
    - `isApiKeyConfigured_acceptsValidKey()`

- [ ] **Step 3: Implement `NsRuntimeHelper.kt` and wire missing-JRE / missing-API-key checks**
  - In launch/unpack flow: skip `NOT_EXISTS` JREs cleanly; when a selected MC version requires Java `majorVersion` not installed locally, show a clear dialog instructing the user to import Java `majorVersion` in Runtime Manager (no crash, no silent hang).
  - In Microsoft login / CurseForge browser: if `!NsRuntimeHelper.isApiKeyConfigured(...)`, emit a crisp localized error message explaining the key isn't configured in this build (while Offline login and Modrinth remain 100% functional).

- [ ] **Step 4: Disable automatic upstream update checker in v1.0.0 & suppress `:Guide` popup tours**
  - Ensure no background HTTP call hits `ZalithLauncher/ZalithLauncher2` releases on startup.
  - Ensure `sendStartGuideOnce` (or guide overlay triggers) is a clean no-op so fresh installs land directly on Play Hub after JRE 17/21 unpack.

- [ ] **Step 5: Lock lightweight defaults in `LauncherSettings.kt`**
  - Default dark mode = ON (OLED), festival themes = OFF, desktop pet = OFF, custom background = empty/off, navigation animations = minimal/off.

- [ ] **Step 6: Commit Task 3**

---

### Task 4: Locked OLED Dark `NSTheme` & Fast Navigation Transitions

**Files:**
- Modify: `ZalithLauncher/src/main/java/com/movtery/zalithlauncher/ui/theme/Color.kt` (or add `NsPalette.kt`)
- Modify: `ZalithLauncher/src/main/java/com/movtery/zalithlauncher/ui/theme/Theme.kt`
- Modify: `ZalithLauncher/src/main/java/com/movtery/zalithlauncher/ui/theme/Type.kt`
- Modify: `ZalithLauncher/src/main/java/com/movtery/zalithlauncher/ui/screens/_Navigation.kt`
- Modify: `ZalithLauncher/src/main/java/com/movtery/zalithlauncher/ui/screens/content/settings/LauncherSettingsScreen.kt` (hide removed visual toggles: light mode, palettes, festivals, wallpaper/video, desktop pet, heavy animations)

**Interfaces:**
- Produces: Locked OLED dark `ZalithLauncherTheme` (backing `NSTheme` tokens) automatically applied across every screen/dialog in the app; fast `snap` / 120ms fade transitions in `_Navigation.kt`.

- [ ] **Step 1: Define exact `NSTheme` OLED dark color scheme tokens**
  - `background = #000000`, `surface = #0E1116`, `surfaceContainerLowest = #000000`, `surfaceContainerLow = #090C10`, `surfaceContainer = #0E1116`, `surfaceContainerHigh = #161B22`, `surfaceContainerHighest = #1E242D`, `outline = #1E242D`, `outlineVariant = #2B3442`, `primary = #22D3EE`, `onPrimary = #041014`, `primaryContainer = #0B3A44`, `onPrimaryContainer = #A5F3FC`, `secondary = #34D399`, `onSecondary = #042117`, `error = #F87171`, `onSurface = #F3F4F6`, `onSurfaceVariant = #8B949E`.
- [ ] **Step 2: Lock `Theme.kt` to `NSTheme` OLED dark**
  - Remove dynamic wallpaper opacity blending, festival masking/tinting, light-mode switching, and heavy custom overscroll if distracting; keep `MaterialTheme` typography & shapes crisp (`16.dp` card radius, `12.dp` pill/button radius).
- [ ] **Step 3: Simplify `_Navigation.kt` transitions**
  - Replace heavy sliding/swap animations with fast 100–140ms fade or `snap()`.
- [ ] **Step 4: Hide removed visual customization controls in `LauncherSettingsScreen.kt`**
  - Keep all functional launcher settings (storage path, logs, garbage collection/runtime, language locked to EN note, controls, etc.), hide PetLib, festival themes, custom background/video, light mode, extra palettes, and animation intensity toggles cleanly without deleting underlying preference definitions (avoids breaking unrelated reads).
- [ ] **Step 5: Commit Task 4**

---

### Task 5: Minimal Gaming Hub Shell (`MainScreen`), `MoreHubScreen`, New `LauncherScreen` & Quick-Setup Sheets

**Files:**
- Modify: `ZalithLauncher/src/main/java/com/movtery/zalithlauncher/ui/screens/main/MainScreen.kt`
- Modify: `ZalithLauncher/src/main/java/com/movtery/zalithlauncher/ui/screens/NormalNavKey.kt` (add `MoreHub` key if cleanest, keeping existing Nav3 serialization annotations!)
- Modify: `ZalithLauncher/src/main/java/com/movtery/zalithlauncher/ui/screens/_Navigation.kt` / `NavStateHost` / `entryProvider` in `MainScreen.kt` (register `MoreHubScreen`)
- Create: `ZalithLauncher/src/main/java/com/movtery/zalithlauncher/ui/screens/content/MoreHubScreen.kt`
- Create: `ZalithLauncher/src/main/java/com/movtery/zalithlauncher/ui/screens/content/home/QuickSetupSheets.kt`
- Create: `ZalithLauncher/src/main/java/com/movtery/zalithlauncher/nslauncher/NsPlayHubState.kt` (pure logic helper for effective RAM/Renderer/Java override resolution & empty-state Play action — testable on JVM!)
- Modify: `ZalithLauncher/src/main/java/com/movtery/zalithlauncher/ui/screens/content/LauncherScreen.kt`
- Modify: `ZalithLauncher/src/main/java/com/movtery/zalithlauncher/ui/screens/content/LicenseScreen.kt` (add clear **NS Launcher — unofficial modified derivative** header & GPL-3.0 + PojavLauncher + ZalithLauncher2 credits)
- Test: extend `NsLauncherConfigTest.kt` with `NsPlayHubState` unit tests (Review Focus #5)

**Interfaces:**
- Consumes: `VersionsManager`, `AccountsManager`, `TaskSystem`, `LauncherSettings`, `Renderers`, `RuntimesManager`, `NsRuntimeHelper`.
- Produces:
  - `NsPlayHubState.resolvePlayAction(hasAccount: Boolean, hasVersion: Boolean, missingJreMajor: Int?): PlayAction` (`NeedsAccount | NeedsInstance | MissingJre(major) | Launch`)
  - `NsPlayHubState.resolveEffectiveValue<T>(overrideValue: T?, globalDefault: T): EffectiveValue<T>` (`value: T, isOverridden: Boolean`)
  - 4-tab `52.dp` bottom nav bar (`Play`, `Instances`, `Download`, `More`), floating task progress pill + modal sheet, 2-column `sensorLandscape` Play Hub, `MoreHubScreen` linking Accounts, Settings, File Manager, Multiplayer (`Terracotta`), Controls Editor, Logs & Crash Reports, About & Open Source Licenses.

- [ ] **Step 1: Inspect `MainScreen.kt` full entryProvider + `LauncherScreen.kt` launch trigger + `Version` / `VersionConfig` fields**
  - Verify exact field names for per-instance RAM, renderer, and Java runtime overrides on `VersionConfig` and global defaults on `AllSettings` / `LauncherSettings`.
  - Verify exact `EventViewModel.Event` triggers for opening File Manager, Control Editor, and Game launch.

- [ ] **Step 2: Write `NsPlayHubState` unit tests in `NsLauncherConfigTest.kt`**
  - Cover Review Focus #5: zero accounts, zero instances, missing JRE, ready-to-launch, overridden vs global default RAM/Renderer/Java.

- [ ] **Step 3: Implement `NsPlayHubState.kt`**

- [ ] **Step 4: Implement `QuickSetupSheets.kt`**
  - 3 compact OLED modal bottom sheets:
    - `RamPickerSheet`: active instance override slider/preset chips (`2 GB`, `3 GB`, `4 GB`, `6 GB`, `8 GB`, custom slider bounded by device free/total RAM) + **"Use Global Default"** toggle.
    - `RendererPickerSheet`: list all registered `Renderers` (including installed external renderer plugins) + **"Use Global Default"** toggle.
    - `JavaRuntimePickerSheet`: list installed `RuntimesManager.getRuntimes()` + note for unbundled Java 8/25 import + **"Use Global Default"** toggle.

- [ ] **Step 5: Implement `MoreHubScreen.kt`**
  - Clean 2- or 3-column flat OLED card grid (`1dp` `#1E242D` border, cyan icon accents, crisp labels + 1-line subtitles):
    1. **Accounts** (Microsoft & Offline)
    2. **Settings** (Launcher, Game, Java, Renderer, Controls)
    3. **File Manager** (`EventViewModel.Event.OpenFileManager`)
    4. **Multiplayer** (`NormalNavKey.Multiplayer` / Terracotta)
    5. **Controls Editor** (opens ZL2 control layout manager/editor)
    6. **Logs & Crash Reports** (opens log viewer / crash log browser)
    7. **About & Licenses** (`LicenseScreen` with GPL-3.0 + NS Launcher unofficial derivative notice)

- [ ] **Step 6: Rebuild `LauncherScreen.kt` as 2-column `sensorLandscape` Minimal Gaming Hub**
  - Header row: `NS LAUNCHER` geometric wordmark left, clickable Account Chip right (opens Accounts screen / switcher).
  - Left column: **Active Instance Card** (icon, name, MC version + loader badge, quick icon buttons for Version Settings / Folder / Export, tap card to switch/open Instances) + **Recent Instances** row (up to 3 quick-switch chips/cards).
  - Right column: **Quick Setup** chips (`RAM`, `Renderer`, `Java`) showing effective value + subtle cyan dot if overridden, and full-width dominant cyan **PLAY** button (handles `NeedsAccount`, `NeedsInstance`, `MissingJre`, and `Launch` with live progress indicator when launching).
  - Zero `PetModelView`, zero `CardGrid`, zero `Guide` nodes, zero festival decorations!

- [ ] **Step 7: Rebuild `MainScreen.kt` navigation shell**
  - Remove permanent 40dp `TopBar` and side `TaskMenu` drawer.
  - Add slim `52.dp` `#090C10` bottom navigation bar (`Play · Instances · Download · More`) with top `1dp` `#1E242D` border and cyan active highlight (hidden only when inside full-screen modal screens like `FileSelector` or `LogView` or `WebScreen`).
  - Add compact `40.dp` sub-screen header ONLY when NOT on a root tab (`Back` + screen title).
  - Add floating bottom **Task Pill** above the nav bar when `TaskSystem` has active tasks; tapping opens a clean `ModalBottomSheet` showing progress & cancel controls.

- [ ] **Step 8: Update `LicenseScreen.kt` (or About screen)**
  - Prominently show: `NS Launcher v1.0.0 — Unofficial modified derivative of ZalithLauncher2 (GPL-3.0)`, linking `https://github.com/Nova-Slayer/NS-Launcher`, `ZalithLauncher/ZalithLauncher2`, and `PojavLauncherTeam/PojavLauncher`, keeping all upstream third-party license rows intact.

- [ ] **Step 9: Commit Task 5**

---

### Task 6: GitHub Actions CI (`arm64-v8a`), README & Live Build Verification

**Files:**
- Modify: `.github/workflows/build.yml`
- Delete: `.github/workflows/push_ci.yml`, `.github/workflows/release_ci.yml`
- Modify: `README.md` (clean English README for NS Launcher with Minimal Gaming Hub overview, `arm64-v8a` + JRE 17/21 info, how to add `OAUTH_CLIENT_ID` & `CURSEFORGE_API_KEY`, credits, GPL-3.0 notice)

**Interfaces:**
- Produces: Working CI pipeline on `Nova-Slayer/NS-Launcher` building `arm64-v8a` Release (R8 minified + shrunk) and Debug APKs, verified passing end-to-end via `gh run watch`.

- [ ] **Step 1: Replace `.github/workflows/build.yml` with lean `arm64-v8a` workflow**
  - Triggers: `push` to `main`, `push` tags `v*`, `workflow_dispatch` (choice input `variant`: `Release` / `Debug`, default `Release`).
  - Steps: checkout, Temurin JDK 21, Gradle setup, install Android NDK matching `build.gradle.kts` (`25.2.9519653` or check ZL2's `27.0.12077973`), optionally decode `NS_KEYSTORE_BASE64` -> `release.jks`, run `./gradlew :ZalithLauncher:testDebugUnitTest :ZalithLauncher:assemble<Variant> -Darch=arm64`, upload APK + R8 `mapping.txt` artifacts, and on `v*` tags publish GitHub Release using `softprops/action-gh-release` (with `permissions: contents: write`).
  - Verify `OAUTH_CLIENT_ID`, `CURSEFORGE_API_KEY`, `STORE_PASSWORD`, `KEY_PASSWORD`, `KEY_ALIAS`, `NS_KEYSTORE_BASE64` are read cleanly from GitHub Actions secrets with zero failure when unset.

- [ ] **Step 2: Write clean English `README.md` and confirm GPL-3.0 `LICENSE` is unmodified**

- [ ] **Step 3: Audit `git status`, `git remote -v`, secret scan, and push to `Nova-Slayer/NS-Launcher` (`main`)**

Run:
```bash
git remote -v
grep -rnE "gho_|ghp_|AIza|BEGIN .*PRIVATE KEY" . --exclude-dir=.git || echo "No secrets found"
git push -u origin main
```
Expected: Origin is strictly `https://github.com/Nova-Slayer/NS-Launcher.git`, zero secrets found, push succeeds cleanly.

- [ ] **Step 4: Monitor GitHub Actions build until green (`gh run watch`), download/inspect APK metadata & size**
  - If any Gradle compilation error, missing AGP DSL symbol, missing import, or R8 ProGuard issue occurs: diagnose exact CI log via `gh run view --log-failed`, fix cleanly, commit, push, and re-verify until both unit tests and `assembleRelease -Darch=arm64` pass green!
  - Verify final APK size (target: compact ~90–130 MB with bundled JRE 17/21 `arm64-v8a`) and confirm artifact download link on GitHub Actions!

---

## Self-Review Check

- **Spec coverage:** Identity (`com.nslauncher.app`, v1.0.0) → Task 2; JRE 17/21 only & non-`arm64` pruning → Tasks 1 & 3; Missing-JRE & missing-key handling → Task 3; Update checker disabled & `:Guide` / legal docs skipped → Task 3; Locked OLED dark `NSTheme`, hidden legacy visual toggles, fast transitions → Task 4; `sensorLandscape` `52.dp` bottom nav, floating task pill, 2-column Play Hub, Quick-Setup override sheets, `MoreHubScreen`, GPL-3.0 About/Licenses → Task 5; Isolated storage & side-by-side install safety → Task 2; English-only `localeFilters` → Task 2; Fresh squashed root commit + GitHub Actions CI + README → Tasks 1 & 6.
- **Step clarity:** Every task names concrete files, exact colors/values/IDs, concrete checks, and CI build verification.
- **Review Focus coverage:** Missing JRE (#1) → Task 3 tests + dialog; Unset API keys (#2) → Task 2 BuildKeys + Task 3 tests/guards; Side-by-side install (#3) → Task 2 manifest audit; R8/shrink safety (#4) → Task 6 Release build on CI; Empty Play Hub state (#5) → Task 5 `NsPlayHubState` tests + empty-state cards.
- **Proportion:** Concise task plan, zero pasted implementation transcripts.
