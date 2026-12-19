# 🎵 SAYARI_MP3

**A professional Android music player — Material 3, Media3, Room, Hilt**

[![CI](https://github.com/medsayari45-ctrl/Apk-for-Mp3/actions/workflows/ci.yml/badge.svg)](https://github.com/medsayari45-ctrl/Apk-for-Mp3/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)

**By [SAYARI Mohamed](https://github.com/medsayari45-ctrl)**

## ✨ Features

- 🎵 Local MP3 player
- 🎶 YouTube audio (background, no video, no WebView)
- 📁 Smart folders (by genre)
- 🎶 Playlists + Favorites + Statistics
- 📝 Lyrics (.lrc, USLT, sibling)
- 🎚 Equalizer + Bass Boost
- ⏲ Sleep timer
- 🌐 3 languages (ar, en, fr)
- 🚗 Android Auto
- 📱 Home widget
- 💾 Backup & restore (JSON)
- 🎨 Dynamic theme
- 🌗 Dark/Light mode

## 🏗 Architecture

See `docs/ARCHITECTURE.md` for details.

**Stack:** Kotlin 1.9.24 · Media3 1.4.1 · Room 2.6.1 · Hilt 2.51.1 · Coil 2.7.0 · DataStore 1.1.1

## 🚀 Build

```bash
git clone https://github.com/medsayari45-ctrl/Apk-for-Mp3.git
cd Apk-for-Mp3
cp local.properties.example local.properties
# edit sdk.dir
./gradlew assembleDebug
```
