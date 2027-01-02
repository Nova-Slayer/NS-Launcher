# NS Launcher

**Designed & Built by Nova Slayer**

A fast, ultra-lightweight, battery-conscious **Minecraft: Java Edition** launcher for Android (`arm64-v8a`) — built to stay cool, save storage, and give mobile players real advantages over typical Java launchers.

> ⭐ **If you like NS Launcher, please star our repository on GitHub!**

## Community

- **GitHub:** https://github.com/Nova-Slayer/NS-Launcher
- **Discord:** https://discord.gg/VTU9XYJeqR
- **YouTube:** https://youtube.com/@novaslayeryt

---

## Why NS Launcher? (Unique Advantages)

| Feature | NS Launcher | Typical Mobile Launchers |
| --- | :---: | :---: |
| **Smart Crash Doctor** (offline plain-English fix + 1-tap repair) | ✅ | Raw stack trace only |
| **1-Tap Auto-Tuner** (RAM + Java + Renderer + Power for your phone) | ✅ | Manual guesswork |
| **MC `options.txt` Power Optimizer** (with 1-tap backup & restore) | ✅ | Manual editing |
| **Auto-Cool Launch Guard** (warns at `≥ 39°C` / low battery before launch) | ✅ | None |
| **Mod Health & Duplicate Scanner** (conflicts, duplicates, missing API) | ✅ | Fails at startup |
| **Shareable `NS1:` Setup Codes** (pasteable few-KB configs for Discord/YT) | ✅ | Heavy full ZIPs |
| **Smart Storage Manager** + **Auto-Rotating World Backups** | ✅ | Manual folder cleanup |
| **Live Server Ping Dot (`ms`)** on Quick Servers | ✅ | In-game only |
| **Full Offline Java 8 + 17 + 21** (`1.8` / `1.12.2` – `1.21+`) | ✅ | Often partial |
| **Lean Default Renderers** (GL4ES, MobileGlues, LTW) | ✅ | Bloated OSMesa/VirGL |

---

## Key Features (`v1.5.4`)

### Performance, Battery & Zero-Guesswork Tools (`NS Tools`)
- **Smart Crash Doctor:** Parses the newest crash log locally and diagnoses wrong Java version, `OutOfMemoryError`, missing dependencies (e.g., `fabric-api`), mod conflicts, OpenGL/shader crashes, and low storage — with **1-tap fix buttons**.
- **1-Tap Auto-Tuner:** Reads device RAM, GPU family (Adreno/Mali/Other), MC version, loader, and battery/thermal state to pick safe heap RAM, Java runtime, best renderer, and **System Vulkan (Battery & Thermal)**.
- **Minecraft `options.txt` Optimizer:** Safely tunes render/simulation distance, entity distance, particles, clouds, shadows, smooth lighting, mipmaps, and FPS cap to match **Very Low / Saver / Balanced / Performance** — automatically creating `options.txt.ns_backup` for **1-tap restore**.
- **Auto-Cool Launch Guard:** Checks phone temperature (`≥ 39°C`), battery (`≤ 25%` unplugged), and mod warnings before launch and offers **Cool & Launch** in 1 tap.
- **Mod Health Scanner:** Flags duplicate mod JARs, OptiFine + Sodium conflicts, missing Fabric API, and heavy shaderpacks enabled in Battery Saver mode.
- **Shareable `NS1:` Setup Codes:** Export your instance's lag-free recipe as a tiny pasteable code for **Discord & YouTube**, or import someone's setup (including listed Modrinth FPS mods) in 1 tap.

### Smart Storage & Backups (`More → Storage Manager`)
- **Device Storage Meter & Pre-Launch Guard** (`< 1.5 GB` warn + auto-clean, `< 500 MB` launch protection).
- **1-Tap Safe Clean** (clears temp/download/image caches & old logs while protecting worlds, mods, configs & accounts), **Unused Asset Cleanup**, and **Crash Log Cleaner**.
- **Auto-Rotating World Backups:** 1-tap compressed ZIP backups per world (auto-keeps the latest 2 snapshots so storage never balloons) with safe 1-tap restore.
- **Per-Instance Size View** & **Unused Java Runtime Detection**.

### Lean, Fluid Everyday Experience
- **Zero-FBO Fluid UI (`sensorLandscape`):** Zero-overflow Play Hub, liquid squash/stretch bottom-nav pill, crisp directional tab transitions (`sizeTransform = null`), **Symbol Morph** (`▶↔❚❚`, `Copy↔Check`, `+↔×`), **Morphing Task Pill → Panel**, subtle toggleable **Ambient Gradient Mesh** (obsidian/moss/earth/slate, pauses off-screen), removed offscreen scroll/marquee FBO passes, and **64 MB** image cache cap.
- **Quick Server Join + Live Ping:** Pin up to 12 servers with on-resume online dot and `ms` latency.
- **1-Tap FPS Mods Preset:** Installs **Sodium + Lithium + FerriteCore + EntityCulling** on Fabric/Quilt instances via public Modrinth v2 API.
- **Lean Renderer Lineup:** **GL4ES**, **MobileGlues**, and **LTW (Lightweight)** (removed Krypton Wrapper / NG-GL4ES, saving ~8.9 MB) + **System Vulkan (Battery & Thermal)** default & **Turnip 24.3.4 (Adreno)**.
- **Full Offline Java Coverage (`arm64-v8a`):** **Java 8 (`Internal-8`), Java 17 (`Internal-17`), and Java 21 (`Internal-21`)** bundled offline.
- **Accounts & Platforms:** Local (offline) accounts; **Modrinth** (public API) & **CurseForge** support.

---

## Building with GitHub Actions

1. Optional GitHub Actions secrets:
   - `CURSEFORGE_API_KEY` (configured for official builds)
   - Release signing: `NS_KEYSTORE_BASE64`, `KEY_ALIAS`, `STORE_PASSWORD`, `KEY_PASSWORD`
2. Trigger **Build NS Launcher (arm64-v8a)** on push/tag to build `NSLauncher-1.5.4-arm64-v8a.apk`.

---

<sub>Open-source software licensed under <a href="LICENSE">GNU GPL-3.0</a>. Third-party notices and upstream attribution are kept in <a href="NOTICE">NOTICE</a>.</sub>
