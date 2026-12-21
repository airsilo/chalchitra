<div align="center">

<img src="./assets/logo.svg" alt="Chalchitra Logo" width="68" height="68" />

# Chalchitra — Windows & Android 14+

**A fast, plug-and-play, 100% offline media player & native Music Mode suite.**

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-7565FF?style=flat-square)](LICENSE)
[![Windows x64](https://img.shields.io/badge/Windows%20x64-v2.1.0%20(libmpv)-00D9E8?style=flat-square)](#windows-desktop-v210)
[![Android 14+](https://img.shields.io/badge/Android%2014%2B-v1.2.1%20(Auto--Hybrid)-34D399?style=flat-square)](#android-14-v121)

Made by [AirSilo](https://airsilo.space) · [Chalchitra Web Page](https://airsilo.space/chalchitra/)

</div>

---

## Overview

**Chalchitra** is an offline-first, zero-telemetry media player engineered by **AirSilo** for both **Windows Desktop** and **Android 14+**. It plays local video, HDR streams, and lossless music out of the box with zero ads, zero analytics, and zero outbound network calls.

| Platform | Version | Core Engine | Source Location |
| :--- | :--- | :--- | :--- |
| **Windows 10/11 (x64)** | `v2.1.0` | PySide6 6.12 (Qt 6) + `libmpv` (`mpv v0.42` / FFmpeg) | [`src/main.py`](src/main.py) |
| **Android 14+ (`API 34+`)** | `v1.2.1` (`versionCode = 23`) | Auto-Hybrid: `Media3 ExoPlayer 1.5.1` + `Jellyfin FFmpeg 1.5.0+1` + `libmpv 1.0.0` | [`../chalchitra-android/`](../chalchitra-android/app/build.gradle.kts) |

---

## Windows Desktop (`v2.1.0`)

### What's Included in Desktop `v2.1.0`
- **AirSilo Dark Theme & High-Resolution Squircle Logo** — Restyled `#101115` / `#1A1C22` dark base with darkened `#0C0D12` top/bottom bars, `#00D9E8` cyan-blue primary & `#7565FF` accents, bundled `Bricolage Grotesque`, `DM Sans`, and `IBM Plex Mono` website fonts, and regenerated high-res `icon.ico` / `icon.png`.
- **Timeline Thumbnail Scrub & Chapters** — Hover the seek bar for live video frame previews + chapter titles (`ThumbnailWorker` via `libmpv` SW render API), with chapter tick marks drawn directly on the seek groove (`PgUp`/`PgDn` & menu).
- **Bottom-Bar Aspect Ratio, Flip/Rotate, Snapshot & Record** — Quick Aspect Ratio selector (`AR: Auto`), Flip/Rotate (`hflip`/`vflip`/`rotate`), Snapshot (`S`), and live `.mkv` stream recording (`R`) right on the bottom control bar.
- **Set Frame as Desktop Wallpaper** — Capture any clean video frame directly as your Windows desktop wallpaper from the menu.
- **Ctrl + Scroll Zoom** — Smoothly zoom in/out (`Ctrl+Wheel`, reset `Ctrl+0`).
- **Translucent Corner OSD Pill & Media Inspector (`Ctrl+I`)** — Floating frosted status pill for instant action feedback plus a detailed stream/codec/HDR inspector dialog.
- **Playlists, Audio Sync & Subtitles** — Docked playlist drawer, Create Playlist builder, persistent saved playlists (`%LOCALAPPDATA%\Chalchitra\playlists`), `.m3u`/`.m3u8` import & export, live `AudioSyncDialog` (`D`, `-30.00s` to `+30.00s`), `QPainter` subtitle preview, external `.srt`/`.ass`/`.vtt` loader, single-instance Explorer launching, and clean right-click cursor reveal/auto-hide in fullscreen.

### Desktop Keyboard Shortcuts

| Key | Action | Key | Action |
| :--- | :--- | :--- | :--- |
| `Space` | Play / pause | `Shift+V` | Subtitle settings |
| `←` / `→` | Seek ∓5 s | `D` | Manual Audio Sync dialog |
| `↑` / `↓` | Seek ±30 s | `J` / `K` / `Shift+J` | Audio delay -0.1s / +0.1s / reset |
| `Shift+↑` / `Shift+↓` | Volume ±5% | `[` / `]` / `\` | Speed down / up / reset 1× |
| `+` / `-` | Volume up / down | `H` | Cycle HDR mode |
| `F` / Double-click | Toggle fullscreen | `L` | Toggle Playlist drawer |
| `Esc` | Exit fullscreen | `N` / `P` | Next / previous in playlist |
| `M` | Mute | `S` / `R` | Frame snapshot / Record `.mkv` |
| `A` / `V` | Cycle audio / subtitle track | `Ctrl+O` / `Ctrl+I` / `Ctrl+Q` | Open media / Inspector / Quit |

### Building Windows Desktop from Source

1. Place `libmpv-2.dll` inside `libs/` (see [libs/README.md](libs/README.md)).
2. Create & activate a virtual environment:
   ```powershell
   python -m venv venv
   .\venv\Scripts\Activate.ps1
   pip install PySide6 python-mpv Pillow pyinstaller
   ```
3. Run locally:
   ```powershell
   python src/main.py
   ```
4. Build standalone bundle & Inno Setup installer (`Chalchitra-Setup-2.1.0.exe` / Portable `.zip`):
   ```powershell
   pyinstaller --clean --noconfirm Chalchitra.spec
   python installer/make_wizard_images.py
   iscc installer/Chalchitra.iss
   ```

---

## Android 14+ (`v1.2.1`)

Android project lives in [`chalchitra-android`](../chalchitra-android/) (`space.airsilo.chalchitra`, Kotlin `2.1.0` + Jetpack Compose `2025.01.00` + Material 3, `minSdk = 34`, `targetSdk = 35`).

### Auto-Hybrid Playback Engine
- **Auto (Plug & Play Default):** Uses **Media3 ExoPlayer 1.5.1** hardware video decoding + **Jellyfin FFmpeg Decoder 1.5.0+1** for AC-3 / E-AC-3 / DTS / TrueHD / Opus audio and smooth 4K60 playback.
- **Automatic / Manual Fallback (`libmpv`):** Falls back to `dev.jdtech.mpv:libmpv:1.0.0` (`libmpv.so` + FFmpeg + `libass` + `dav1d`) with selectable Fast / Balanced / Quality profiles.

### Mobile Video Player & Gestures
- **Hold-to-2× Speed** — Long-press anywhere during playback for instant `2×` speed; release to return to normal speed.
- **Animated `-10s / +10s` Seek Ripples** — Curved double-tap ripple indicators on left/right sides.
- **Icon-Only Brightness & Volume Overlays (`150%` Boost)** — Non-overlapping vertical slider overlays during vertical swipes, with software loudness boost up to `150%`.
- **Subtitle Styling (Per Video)** — Font size, color, shadow/background box, vertical offset, and external `.srt`/`.ass`/`.ssa`/`.vtt` files remembered per video.
- **Video-to-Audio & Countdown** — One-tap **Play in Background** via notification shade media controls + 5-second Next Episode countdown card.
- **Orientation & Aspect Controls** — Auto-rotates cleanly between `16:9` landscape and `9:16` vertical videos, PiP, Flip H/V, Rotate `90°`, Native Android Share, Set as Wallpaper, and Media Inspector.

### Dedicated Music Mode
- **Album Art & System Mini-Player** — Persistent in-app mini-player and Android 14+ lock-screen / notification shade media card (`ChalchitraMusicService.kt`).
- **Dynamic Album-Art Backdrop & Synced `.lrc` Lyrics** — Tints Now Playing softly from cover art colors and auto-scrolls sidecar `.lrc` lyric files (`LrcParser.kt`).
- **Queue, Playlists & Equalizer** — Play Next, Add to Queue, custom Playlists, 5-band EQ, icon Shuffle/Repeat toggles, Play-Count tracking, and **Most Played / Recently Played** smart playlists.

### Mobile UI & File Management
- AirSilo **Lemongrass + Light / Dark / Auto** animated themes, swipeable navigation tabs, built-in **Folder Browser**, **Continue Watching** history, **Recycle Bin** (Restore / Permanent Delete), and Android 14+ **Predictive Back**.

### Building the Android APK

1. Open `chalchitra_android` in **Android Studio** and run **Build → Build APK(s)**, or via Gradle:
   ```powershell
   cd G:\Airsilo\apps\chalchitra-android
   .\gradlew.bat assembleRelease
   ```
2. Output per-ABI (`arm64-v8a`, `armeabi-v7a`) and `universal` APKs appear in `app\build\outputs\apk\release\`.

---

## License

GNU General Public License v3.0. See [LICENSE](LICENSE). `libmpv` components are licensed under LGPL v2.1+.
