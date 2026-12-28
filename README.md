<p align="center">
  <img src="docs/screenshots/icon.png" alt="Flasher app icon" width="128" height="128" />
</p>

<h1 align="center">Flasher</h1>

<p align="center">
  A clean, private flashlight, strobe, Morse code, screen color light, and sound-reactive lighting app for Android.
</p>

<p align="center">
  <a href="https://github.com/7IRE/Flasher-App/releases/latest">
    <img src="https://img.shields.io/badge/Get%20it%20on-GitHub-FF6B35?style=for-the-badge&logo=github&logoColor=white" alt="Get it on GitHub" />
  </a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Version-2.1.0-1D1B19?style=flat-square" alt="Version 2.1.0" />
  <img src="https://img.shields.io/badge/Android-8.0%2B-1D1B19?style=flat-square&logo=android&logoColor=4FDBC8" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Ads-None-1D1B19?style=flat-square" alt="No Ads" />
  <img src="https://img.shields.io/badge/Offline-100%25-1D1B19?style=flat-square" alt="100% Offline" />
</p>

---

## Screenshots

| Steady | Strobe | Morse |
| :---: | :---: | :---: |
| <img src="docs/screenshots/steady.png" alt="Steady flashlight mode" width="240" /> | <img src="docs/screenshots/strobe.png" alt="Strobe mode with high-frequency warning" width="240" /> | <img src="docs/screenshots/morse.png" alt="Morse code SOS mode" width="240" /> |

| Screen RGB | Color & Warmth Picker | Sound Sync |
| :---: | :---: | :---: |
| <img src="docs/screenshots/rgb.png" alt="Screen RGB color mode with glowing dial" width="240" /> | <img src="docs/screenshots/color_picker.png" alt="Color wheel and Kelvin warmth picker" width="240" /> | <img src="docs/screenshots/sound.png" alt="Sound Sync mode" width="240" /> |

---

## Features

- **Flashlight (Steady)**: Adjustable brightness on supported phones, plus a quick **Night Vision Red** screen light for dark rooms.
- **Strobe**: Smooth speed and pulse-width sliders, quick presets, **Tap Tempo**, and a safety warning before flashing fast (`>3 Hz`).
- **Morse Code**: Type any message, pick a preset like **SOS** or **HELP**, adjust speed and repeat pauses, and flash with the rear light, screen, or both.
- **Screen RGB & Fill-Light**: Turn your display into a full-screen color light or warm/cool camera fill-light with quick swatches, a **Color Wheel**, `#HEX` entry, dual-color split, and effects like *Breathing*, *Rainbow*, *Candle*, and *Siren*.
- **Sound Sync**: Reacts to music or sound around you in real time using your rear light, screen, or both.
- **Custom Patterns**: Create your own repeating ON/OFF flash sequences.
- **Everyday Convenience**:
  - Interactive rotating dial with dark **OLED** and **Light** themes
  - **Auto-off timer** (`1m` to `30m`), **Battery Guard**, and **Control Lock** (hold to unlock)
  - Save, rename, and reuse your favorite **Presets**
  - **Quick Settings tile**, **Home screen widget**, and app icon shortcuts
  - Optional double-shake or volume-button toggle while the app is open

---

## Download & Install

1. Go to [**Releases**](https://github.com/7IRE/Flasher-App/releases/latest).
2. Download the latest signed **`.apk`** file.
3. Open it on your Android phone (Android 8.0 or newer) and install.

*No camera flash? Screen RGB, Night Vision, and Screen Morse still work on any device.*

---

## Privacy

- **No accounts, no ads, no tracking, and no internet needed.**
- Flasher does **not** ask for Camera permission.
- **Sound Sync** only asks for microphone access when you use it. Audio is analyzed live in memory and is **never recorded, saved, or uploaded**.
- Read the full policy in [`PRIVACY.md`](./PRIVACY.md).

---

## For Developers

All technical details (project structure, architecture diagram, permissions breakdown, and build commands) live in [`docs/ARCHITECTURE.md`](./docs/ARCHITECTURE.md).

- Contributor guide: [`CONTRIBUTING.md`](./CONTRIBUTING.md)
- AI agent & codebase guide: [`AGENTS.md`](./AGENTS.md)
- Feature specs: [`docs/specs/`](./docs/specs/)
- Legacy issue audit: [`issue.md`](./issue.md)

*(Older versions remain tagged at [`V2.0.0`](https://github.com/7IRE/Flasher-App/releases/tag/V2.0.0) and [`V0.0.1`](https://github.com/7IRE/Flasher-App/releases/tag/V0.0.1).)*
