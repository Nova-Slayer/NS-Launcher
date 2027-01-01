# NS Launcher

**Designed & Built by Nova Slayer**

A fast, lightweight, battery-conscious **Minecraft: Java Edition** launcher for Android (`arm64-v8a`).

> ⭐ **If you like NS Launcher, please star this repo on GitHub!**

## Community

- **GitHub:** https://github.com/Nova-Slayer/NS-Launcher
- **Discord:** https://discord.gg/VTU9XYJeqR
- **YouTube:** https://youtube.com/@novaslayeryt

## Features (`v1.4.0`)

- **Ultra-Lean & Low-Storage Footprint:**
  - Bundled renderers trimmed to **Krypton Wrapper (NG-GL4ES)**, **GL4ES**, **MobileGlues**, and **LTW (Lightweight)**.
  - **System Vulkan (Battery & Thermal)** default driver alongside **Turnip 24.3.4 (Adreno)** and external driver plugins.
  - **64 MB** image cache cap, zero background festival/video overlays, and pure GPU-only tab glides.
- **Full Offline Java (`arm64-v8a`):**
  - **Java 8 (`Internal-8`), Java 17 (`Internal-17`), and Java 21 (`Internal-21`)** bundled offline — Minecraft `1.8` / `1.12.2` through `1.21+` work out of the box.
- **Smart Storage Manager (`More → Storage Manager`):**
  - Live free-space bar, low-storage warnings & pre-launch guard, 1-Tap Safe Clean (protects worlds, mods & configs), unused asset & crash log cleaners, auto-clean rules, per-instance size view, and unused Java runtime detection.
- **Minimal Matte Obsidian & Chalk UI (`sensorLandscape`):**
  - Zero-overflow Play Hub with live Battery/Temp/RAM/Storage strip, Power Profiles (**Saver / Balanced / Performance**), Quick Server Join favorites, and 1-Tap Fabric/Quilt **FPS Mods** preset (**Sodium + Lithium + FerriteCore + EntityCulling**).
  - Local (offline) accounts; **Modrinth** (public API) & **CurseForge** support.

## Building with GitHub Actions

1. Optional GitHub Actions secrets:
   - `CURSEFORGE_API_KEY` (configured for official builds)
   - Release signing: `NS_KEYSTORE_BASE64`, `KEY_ALIAS`, `STORE_PASSWORD`, `KEY_PASSWORD`
2. Trigger **Build NS Launcher (arm64-v8a)** on push/tag to build `NSLauncher-1.4.0-arm64-v8a.apk`.

---

<sub>Open-source software licensed under <a href="LICENSE">GNU GPL-3.0</a>. Third-party notices and upstream attribution are kept in <a href="NOTICE">NOTICE</a>.</sub>
