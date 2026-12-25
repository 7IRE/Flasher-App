# Flasher

> An Android flashlight, strobe, Morse code, Screen RGB, and sound-synced lighting toolkit built with Kotlin & Jetpack Compose.

**Status:** 🚧 **V1.0 → V2.0 Spec-Driven Rework in Progress**
- The original legacy V1.0 codebase is preserved at tag [`V0.0.1`](https://github.com/7IRE/Flasher-App/releases/tag/V0.0.1) on `master`.
- All active planning and rework happen on branches following [`AGENTS.md`](./AGENTS.md) and [`docs/specs/`](./docs/specs/).

---

## Table of Contents

- [Current App Structure (V1.0 / `V0.0.1`)](#current-app-structure-v10--v001)
- [How Components Are Connected](#how-components-are-connected)
- [Target Architecture (V2.0 Rework)](#target-architecture-v20-rework)
- [Features](#features)
- [Known Issues & Rework Specs](#known-issues--rework-specs)
- [Quickstart (Build & Run)](#quickstart-build--run)
- [Contributing & Spec-Driven Workflow](#contributing--spec-driven-workflow)

---

## Current App Structure (V1.0 / `V0.0.1`)

The current source code under `app/src/main/java/com/its7ire/flasher/` is small and flat (it will be refactored into the clean layered layout in Phase 1):

```text
Flasher/
├── app/
│   ├── build.gradle.kts                          # SDK 26–37, Compose, hardcoded older icon/font/lifecycle deps
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml               # Declares CAMERA + FGS_CAMERA + POST_NOTIFICATIONS + FlasherService
│       │   ├── java/com/its7ire/flasher/
│       │   │   ├── MainActivity.kt               # Edge-to-edge host, creates FlashViewModel & AppTheme
│       │   │   ├── Screen/
│       │   │   │   └── MainScreen.kt             # AppScreen composable; starts/stops FlasherService via LaunchedEffect
│       │   │   ├── Service/
│       │   │   │   └── flasherService.kt         # FlasherService; runs coroutine blink loop & foreground notification
│       │   │   ├── composables/
│       │   │   │   ├── ToggleButton.kt           # GlowingPowerButton (160dp circular button reused 7×)
│       │   │   │   └── ToggleFlashLight.kt       # toggleFlashlight() CameraManager.setTorchMode helper
│       │   │   ├── viewmodel/
│       │   │   │   └── AppScreenViewModel.kt     # FlashViewModel (local isOn & flashSpeed StateFlows)
│       │   │   └── ui/theme/
│       │   │       ├── Color.kt                  # Generated Material 3 palettes (many unused)
│       │   │       ├── Theme.kt                  # AppTheme (dynamic color + light/dark schemes)
│       │   │       └── Type.kt                   # GMS downloadable fonts (Roboto / Amaranth)
│       │   └── res/                              # Launcher icons, strings.xml, light themes.xml, unused colors.xml
│       ├── test/                                 # Template ExampleUnitTest only
│       └── androidTest/                          # Template ExampleInstrumentedTest only
├── gradle/libs.versions.toml                     # Version catalog (AGP 9.3.1, Kotlin 2.2.10, Compose BOM 2026.02.01)
├── docs/specs/                                   # Spec-Driven Development documents (Specs 001–005)
├── issue.md                                      # Audited legacy issue backlog (31 issues)
├── AGENTS.md                                     # AI agent & contributor onboarding guide
└── CONTRIBUTING.md                               # Branch, commit & PR workflow
```

---

## How Components Are Connected

### Current Flow (V1.0 — legacy, has reliability issues)

```mermaid
flowchart LR
    MA["MainActivity"] --> AS["AppScreen\n(MainScreen.kt)"]
    AS <-->|"isOn / flashSpeed\nStateFlow"| VM["FlashViewModel\n(AppScreenViewModel.kt)"]
    AS -->|"renders 7×"| GB["GlowingPowerButton\n(ToggleButton.kt)"]
    AS -.->|"LaunchedEffect\nstartForegroundService /\nstopService ⚠️"| FS["FlasherService\n(flasherService.kt)"]
    FS -->|"blinkJob coroutine\n50–1000ms delay ⚠️"| TF["toggleFlashlight()\n(ToggleFlashLight.kt)"]
    TF -->|"cameraIdList[0]\nsetTorchMode() ⚠️"| CM["Android CameraManager"]
```

**Why V1.0 is unreliable (see [`issue.md`](./issue.md) for all 31 issues):**
1. **`AppScreen` owns service lifecycle**: `LaunchedEffect` fires on every rotation/config change, restarting or flickering the strobe.
2. **One-way communication**: `FlashViewModel` never hears back from `FlasherService` or `CameraManager.TorchCallback`, so UI state drifts out of sync with reality.
3. **Unnecessary `CAMERA` FGS type**: Manifest asks for `FOREGROUND_SERVICE_CAMERA` without requesting `CAMERA` runtime permission (crashes on Android 14+).
4. **Coroutine race on shutdown**: `onDestroy()` doesn't cancel `serviceScope` or serialize torch calls, so the LED can get stuck ON.
5. **Silent failures**: `toggleFlashlight()` catches and prints exceptions without telling the UI.

### Target Architecture (V2.0 — Spec 001)

```mermaid
flowchart TB
    UI["Compose UI\n(MainScreen / ScreenRGB / Settings)"] --> VM["FlashViewModel"]
    QS["Quick Settings Tile"] --> CTRL["FlasherController"]
    WD["Glance Widget"] --> CTRL
    VM --> CTRL
    CTRL -->|"ACTION_START / UPDATE / STOP"| SVC["FlasherService\n(specialUse | microphone*)"]
    SVC --> ENG["Pattern / Morse / MicSync Engines"]
    ENG --> TC["Camera2TorchController\n(Mutex + cached ID + TorchCallback)"]
    TC <--> CAM["CameraManager"]
    TC -->|"TorchHardwareState"| REPO["FlasherStateRepository\n(Single Source of Truth)"]
    SVC -->|"ActiveMode, Progress, Errors"| REPO
    REPO --> VM
    REPO --> QS
    REPO --> WD
```

*\* `foregroundServiceType="microphone"` is only activated dynamically when **Sync to Sound** is running and `RECORD_AUDIO` is granted.*

---

## Features

### Current (V1.0 / `V0.0.1`)
- Steady flashlight toggle (`speed = 0`)
- 6 fixed blink presets (`1000ms` down to `50ms` half-cycle delays)
- Basic foreground service & notification

### Planned Rework & New Features
*(Tracked in detail in [`docs/specs/003-features-roadmap.md`](./docs/specs/003-features-roadmap.md))*

| Phase | Features | Spec |
| --- | --- | --- |
| **Phase 1: Reliability Core** | Race-free `Camera2TorchController` (`Mutex`, `TorchCallback`), `specialUse` FGS (no `CAMERA` permission needed), shared `FlasherStateRepository`, notification Tap-to-Open + Stop button + custom icon, WakeLock, structured error reporting, unit tests | [`001`](./docs/specs/001-torch-backend-reliability.md) |
| **Phase 2: UI Redesign & Core Controls** | Dark-first OLED UI + optional **Light Mode** / **System** toggle, responsive layout (compact + landscape), live mode switching, continuous Strobe Hz/BPM slider + presets, **Tap Tempo**, API 33+ Torch brightness strength, **Auto-Off Timer + Sleep Fade**, **Night Vision Red-Light**, **Battery & Thermal Guard**, **Control Lock**, photosensitive warning, TalkBack accessibility | [`002`](./docs/specs/002-ui-redesign.md) |
| **Phase 3: Creative Modes & Integration** | **Configurable Morse Code Flasher** (custom messages, WPM, Farnsworth, loop, `SOS` & custom presets, Torch/Screen/Both, live timeline), **Screen RGB Light** (HSV, Breathing, Rainbow, Candle Flicker, Siren, tap-to-hide HUD), **Photography Fill-Light** (Kelvin `2000K–9000K` + tint + dual-color split gradient), **Sync to Sound / Mic Sync** (privacy-first RAM-only beat/band sync driving Torch & Screen RGB), **Quick Settings Tile**, **App Shortcuts**, **Saved Presets** | [`004`](./docs/specs/004-screen-rgb-and-mic-sync.md), [`005`](./docs/specs/005-morse-code-flasher.md) |
| **Phase 4: Power Features & CI** | **Home Screen Widget** (Jetpack Glance), **Custom Pattern Sequencer**, **Hardware Triggers** (Shake / Volume-button toggle), optional **Call / Notification Flash Alerts**, R8 release shrinking, Compose UI tests, GitHub Actions CI | [`003`](./docs/specs/003-features-roadmap.md) |

---

## Known Issues & Rework Specs

- **All audited issues (31 items)**: [`issue.md`](./issue.md)
- **Spec 001 — Torch Backend & FGS Reliability**: [`docs/specs/001-torch-backend-reliability.md`](./docs/specs/001-torch-backend-reliability.md)
- **Spec 002 — UI/UX Redesign, Theme & Accessibility**: [`docs/specs/002-ui-redesign.md`](./docs/specs/002-ui-redesign.md)
- **Spec 003 — Full Feature Roadmap**: [`docs/specs/003-features-roadmap.md`](./docs/specs/003-features-roadmap.md)
- **Spec 004 — Screen RGB, Fill-Light & Sync to Sound**: [`docs/specs/004-screen-rgb-and-mic-sync.md`](./docs/specs/004-screen-rgb-and-mic-sync.md)
- **Spec 005 — Configurable Morse Code Flasher**: [`docs/specs/005-morse-code-flasher.md`](./docs/specs/005-morse-code-flasher.md)

---

## Quickstart (Build & Run)

### Prerequisites
- Android Studio (latest stable supporting AGP `9.3.1` / Kotlin `2.2.10`)
- JDK 11+ (Gradle toolchain configured via Foojay resolver)
- Android SDK Platform `37`

### Commands
```bash
git clone https://github.com/7IRE/Flasher-App.git
cd Flasher-App

# Build debug APK
./gradlew assembleDebug

# Run unit tests
./gradlew testDebugUnitTest

# Run Android Lint
./gradlew lintDebug
```

---

## Privacy

- **Zero accounts, zero ads, zero analytics.**
- **No `CAMERA` permission** needed for flashlight/strobe usage.
- **Mic Sync (Phase 3)** processes microphone audio strictly in RAM in real time — audio is never recorded, saved, or uploaded.

---

## Contributing & Spec-Driven Workflow

New contributors and AI agents should start with [`AGENTS.md`](./AGENTS.md) and [`CONTRIBUTING.md`](./CONTRIBUTING.md):

**Issue (`issue.md`) → Spec (`docs/specs/`) → Plan → Implement → Test → Check off `issue.md`**
