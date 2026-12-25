# Flasher

> A reliable, privacy-first Android flashlight, strobe, Morse code, Screen RGB, and sound-synced lighting toolkit built with Kotlin & Jetpack Compose.

**Current Release:** [`V2.0.0`](https://github.com/7IRE/Flasher-App/releases/tag/V2.0.0) (`versionCode = 2`, `minSdk = 26`, `targetSdk = 37`)
- The original legacy V1.0 codebase is preserved at tag [`V0.0.1`](https://github.com/7IRE/Flasher-App/releases/tag/V0.0.1) (`4ab8c3b`).
- Built via Spec-Driven Development — see [`docs/specs/`](./docs/specs/), [`issue.md`](./issue.md), and [`AGENTS.md`](./AGENTS.md).

---

## Table of Contents

- [Features](#features)
- [App Structure (V2.0.0)](#app-structure-v200)
- [How Components Are Connected](#how-components-are-connected)
- [Permissions & Privacy](#permissions--privacy)
- [Quickstart (Build, Test & Lint)](#quickstart-build-test--lint)
- [Specs, Backlog & Contributing](#specs-backlog--contributing)

---

## Features

### Core Torch & Reliability
- **Steady Torch** with Android 13+ (API 33+) hardware brightness strength control (`turnOnTorchWithStrengthLevel`)
- **Precision Strobe** with continuous `0.5–10.0 Hz` (BPM) slider, duty-cycle slider (`10–90%`), 5 quick presets (`Slow`, `Pulse`, `Medium`, `Fast`, `Max`), **Tap Tempo**, and photosensitive seizure warning above `3 Hz`
- **Reliable Foreground Service (`specialUse`)** with `START_NOT_STICKY`, `Mutex`-serialized `Camera2TorchController`, `TorchCallback` state sync, bounded `PARTIAL_WAKE_LOCK`, dynamic notification controls (**Tap to Open** + **Turn Off**), and structured error feedback (no silent failures)
- **Safety & Protection**: **Auto-Off Timer** (`Off`, `1m`, `5m`, `15m`, `30m`) with live countdown & Sleep Fade, **Battery Guard** (auto-stop when unplugged below threshold), **Thermal Guard** (`THERMAL_STATUS_SEVERE+`), and **Control Lock** (press-and-hold 1.5s to unlock)

### Creative & Signaling Modes
- **Configurable Morse Code Flasher**: Full International Morse Code (`A–Z`, `0–9`, punctuation), custom messages up to 200 chars, WPM speed (`5–25 WPM`), optional Farnsworth spacing, loop & pause controls, built-in presets (`SOS`, `HELP`, `CQ`, `OK`), live active symbol readout, and **Torch / Screen / Both** output (with fullscreen max-brightness `ScreenMorseOverlay`)
- **Screen RGB & Photography Fill-Light**: Fullscreen brightness-override surface with HSV color picker, **Kelvin Fill-Light (`2000K–9000K`) + green/magenta tint**, **Dual-Color Split** gradient (horizontal/vertical), **Night Vision Red**, `Breathing`, `Rainbow`, `Candle Flicker`, and `Siren` effects, vertical drag brightness, tap-to-hide HUD, and automatic brightness restoration on exit
- **Sync to Sound (Mic Sync)**: Real-time, RAM-only beat & 3-band (**Bass / Mid / High**) audio reactivity driving **Torch**, **Screen RGB**, or **Both**, with live level & band meters, sensitivity/threshold/smoothing sliders, palettes (`Neon`, `Bass Warm`, `Rainbow`, `Single`), and an LED safety cooldown gate
- **Custom Pattern Sequencer**: Build repeating ON/OFF step sequences (`50 ms – 10 s` per step, up to 32 steps) with quick duration chips and loop toggle

### UI & System Integration
- **Dark-first OLED UI** (`#0B0D12`) with optional **Light** / **System** theme toggle, optional Android 12+ Dynamic Color, dark XML startup window (no white launch flash), responsive portrait + two-pane landscape layout (`>= 600dp`), offline system typography, and TalkBack accessibility labels
- **Quick Settings Tile** (`TileService`) with live API 29+ mode subtitle
- **Home Screen Widget** (`AppWidgetProvider`) with 1-tap Torch ON/OFF broadcast toggle, SOS, and RGB shortcuts
- **App Shortcuts** (long-press launcher icon: `Torch`, `SOS`, `RGB Light`, `Sound Sync`)
- **Saved Presets** persisted locally as JSON (`SharedPrefsPresetRepository`) — supports Steady, Strobe, Morse, Screen RGB (incl. Kelvin/tint/split), Mic Sync, and Custom Sequences
- **Optional Hardware Triggers** *(default OFF, foreground-only)*: Double-shake accelerometer toggle and Volume-button toggle
- **Flashless Device Support**: `camera`, `camera.flash`, and `microphone` are marked `android:required="false"` so devices without a rear LED can still use Screen RGB, Night Vision, and Screen Morse

---

## App Structure (V2.0.0)

```text
Flasher/
├── .github/workflows/
│   └── android-ci.yml                          # GitHub Actions: assembleDebug, testDebugUnitTest, lintDebug
├── app/
│   ├── build.gradle.kts                        # minSdk 26, compileSdk/targetSdk 37, version 2.0.0 (code 2), R8 enabled
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml             # specialUse|microphone FGS, QS Tile, Widget, Shortcuts (no CAMERA perm)
│       │   ├── keepRules/rules.keep            # R8 keep rules for manifest entry points
│       │   ├── java/com/its7ire/flasher/
│       │   │   ├── FlasherApp.kt               # App-scoped container & TorchCallback startup
│       │   │   ├── MainActivity.kt             # Edge-to-edge host, overlays, shortcuts, Shake/Volume triggers
│       │   │   ├── data/
│       │   │   │   ├── audio/
│       │   │   │   │   ├── BeatDetector.kt     # RMS, adaptive noise floor & 3-band IIR energy split
│       │   │   │   │   ├── MicSyncEngine.kt    # RAM-only AudioRecord capture & session-aware conflict check
│       │   │   │   │   └── TorchCooldownGate.kt # Minimum LED pulse cooldown safety gate
│       │   │   │   ├── morse/
│       │   │   │   │   └── MorseEncoder.kt     # PARIS-standard International Morse encoder
│       │   │   │   ├── prefs/
│       │   │   │   │   ├── SharedPrefsPresetRepository.kt
│       │   │   │   │   └── SharedPrefsUserPreferences.kt
│       │   │   │   ├── sensor/
│       │   │   │   │   ├── ShakeDetector.kt    # Pure-Kotlin double-shake detector
│       │   │   │   │   └── ShakeTriggerController.kt
│       │   │   │   └── torch/
│       │   │   │       ├── TorchController.kt
│       │   │   │       ├── Camera2TorchController.kt # Mutex, cached rear flash ID, API 33+ strength, TorchCallback
│       │   │   │       └── PatternEngine.kt    # Drift-compensated monotonic pattern & Morse runner
│       │   │   ├── domain/
│       │   │   │   ├── ColorUtils.kt           # Kelvin-to-ARGB, HSV/ARGB round-trip conversions
│       │   │   │   ├── CustomPattern.kt        # Validation & wire codec for custom sequences
│       │   │   │   ├── FlashMode.kt            # Off | Steady | Strobe | Morse | MicSync | Custom
│       │   │   │   ├── FlasherContract.kt      # Intent actions, extras, notification & WakeLock constants
│       │   │   │   ├── FlasherController.kt    # Service-command interface
│       │   │   │   ├── FlasherState.kt         # Immutable state & TorchHardwareState
│       │   │   │   ├── FlasherStateRepository.kt # Single source of truth StateFlow
│       │   │   │   ├── SavedPreset.kt          # Preset model & repository interface
│       │   │   │   ├── TapTempoCalculator.kt   # Tap interval -> clamped Hz calculator
│       │   │   │   └── UserPreferences.kt      # Theme, guards, haptics & trigger preferences
│       │   │   ├── service/
│       │   │   │   ├── AndroidFlasherController.kt # Dispatches explicit START/UPDATE/STOP intents
│       │   │   │   ├── FlasherService.kt       # Dynamic specialUse/microphone FGS, WakeLock, Timer, Guards
│       │   │   │   └── FlasherTileService.kt   # Quick Settings Tile with API 29+ subtitle
│       │   │   ├── ui/
│       │   │   │   ├── components/
│       │   │   │   │   ├── ControlCards.kt     # SteadyControlCard & StrobeControlCard
│       │   │   │   │   ├── ControlLockOverlay.kt # Press-and-hold (1.5s) unlock banner
│       │   │   │   │   ├── CreativeControlCards.kt # Morse, Screen RGB, Mic Sync & Saved Presets cards
│       │   │   │   │   ├── GlowingPowerButton.kt # Animated pulsing hero power button
│       │   │   │   │   ├── SequenceControlCard.kt # Custom Pattern step editor
│       │   │   │   │   └── SettingsBottomSheet.kt # Theme, dynamic color, haptics, triggers, battery guard
│       │   │   │   ├── screen/
│       │   │   │   │   ├── MainScreen.kt       # Responsive single-pane / two-pane dashboard
│       │   │   │   │   ├── NightVisionOverlay.kt # Fullscreen dim deep-red light
│       │   │   │   │   ├── ScreenMorseOverlay.kt # Max-brightness tap-to-stop Screen Morse
│       │   │   │   │   └── ScreenRgbOverlay.kt # Fullscreen RGB, Kelvin fill-light, effects & Mic Sync visuals
│       │   │   │   ├── theme/
│       │   │   │   │   ├── Color.kt            # Dark OLED & optional Light tokens
│       │   │   │   │   ├── Theme.kt            # AppTheme
│       │   │   │   │   └── Type.kt             # Offline system sans-serif & monospace styles
│       │   │   │   └── viewmodel/
│       │   │   │       └── FlashViewModel.kt
│       │   │   └── widget/
│       │   │       └── FlasherAppWidgetProvider.kt # 1-tap Torch broadcast toggle, SOS & RGB widget
│       │   └── res/
│       │       ├── layout/widget_flasher.xml
│       │       └── xml/                        # shortcuts.xml, flasher_widget_info.xml, backup rules
│       ├── test/                               # 51 unit tests across 12 test suites + test fakes
│       └── androidTest/                        # Template instrumented test
├── gradle/libs.versions.toml                   # Version catalog (AGP 9.3.1, Kotlin 2.2.10, Compose BOM 2026.02.01)
├── docs/specs/                                 # Spec-Driven Development documents (Specs 001–006)
├── issue.md                                    # Audited legacy issue backlog & resolution checklist
├── AGENTS.md                                   # AI agent & contributor onboarding guide
└── CONTRIBUTING.md                             # Branch, commit & PR workflow
```

---

## How Components Are Connected

```mermaid
flowchart TB
    UI["Compose UI\n(MainScreen / Overlays / Settings)"] --> VM["FlashViewModel"]
    QS["Quick Settings Tile\n(FlasherTileService)"] --> CTRL["FlasherController\n(AndroidFlasherController)"]
    WD["Home Screen Widget\n(FlasherAppWidgetProvider)"] --> CTRL
    SH["Shake / Volume Triggers\n(MainActivity foreground)"] --> VM
    VM --> CTRL
    CTRL -->|"ACTION_START / UPDATE / STOP"| SVC["FlasherService\n(specialUse | microphone*)"]
    SVC --> ENG["PatternEngine\n(Strobe / Morse / Custom)"]
    SVC --> MIC["MicSyncEngine\n(RAM-only AudioRecord)"]
    ENG --> TC["Camera2TorchController\n(Mutex + cached ID + TorchCallback)"]
    MIC --> TC
    TC <--> CAM["Android CameraManager"]
    TC -->|"TorchHardwareState / isTorchLit"| REPO["FlasherStateRepository\n(StateFlow<FlasherState>)"]
    SVC -->|"ActiveMode, Timer, Morse, MicSync, Errors"| REPO
    REPO --> VM
    REPO --> QS
```

*\* `foregroundServiceType="microphone"` is passed dynamically to `ServiceCompat.startForeground()` **only** when **Sync to Sound** is running and `RECORD_AUDIO` is granted. All other modes run with `foregroundServiceType="specialUse"` and require no `CAMERA` permission.*

---

## Permissions & Privacy

| Permission | Required? | Purpose |
| --- | :---: | --- |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Yes (normal) | Keeps torch, strobe, Morse, and custom sequences running with the screen off (no `CAMERA` permission required) |
| `WAKE_LOCK` | Yes (normal) | Bounded partial WakeLock for steady timing during screen-off patterns |
| `POST_NOTIFICATIONS` | Optional (API 33+) | Displays active mode notification with quick **Turn Off** button |
| `RECORD_AUDIO` / `FOREGROUND_SERVICE_MICROPHONE` | Optional (on demand) | Requested **only** when starting **Sync to Sound**; audio is analyzed strictly in RAM in real time and never recorded, saved, or uploaded |

- **Zero accounts, zero ads, zero analytics, zero cloud sync.**

---

## Quickstart (Build, Test & Lint)

### Prerequisites
- Android Studio (supporting AGP `9.3.1` / Kotlin `2.2.10`)
- JDK 21 (Gradle toolchain configured via Foojay resolver)
- Android SDK Platform `37`

### Commands
```bash
git clone https://github.com/7IRE/Flasher-App.git
cd Flasher-App

# Build debug APK
./gradlew assembleDebug

# Run all 51 local unit tests
./gradlew testDebugUnitTest

# Run Android Lint
./gradlew lintDebug

# Build R8-optimized release APK (~1.6 MB)
./gradlew assembleRelease
```

---

## Specs, Backlog & Contributing

- **Issue audit & checklist**: [`issue.md`](./issue.md)
- **Spec 001 — Torch Backend & FGS Reliability**: [`docs/specs/001-torch-backend-reliability.md`](./docs/specs/001-torch-backend-reliability.md)
- **Spec 002 — UI/UX Redesign, Theme & Accessibility**: [`docs/specs/002-ui-redesign.md`](./docs/specs/002-ui-redesign.md)
- **Spec 003 — Feature Roadmap**: [`docs/specs/003-features-roadmap.md`](./docs/specs/003-features-roadmap.md)
- **Spec 004 — Screen RGB, Fill-Light & Sync to Sound**: [`docs/specs/004-screen-rgb-and-mic-sync.md`](./docs/specs/004-screen-rgb-and-mic-sync.md)
- **Spec 005 — Configurable Morse Code Flasher**: [`docs/specs/005-morse-code-flasher.md`](./docs/specs/005-morse-code-flasher.md)
- **Spec 006 — Optional Call & Notification Flash Alerts (Deferred)**: [`docs/specs/006-call-notification-alerts.md`](./docs/specs/006-call-notification-alerts.md)
- **Contributor & AI Agent Guide**: [`AGENTS.md`](./AGENTS.md) · [`CONTRIBUTING.md`](./CONTRIBUTING.md)

**Workflow:** `Issue (issue.md) → Spec (docs/specs/) → Plan → Implement → Test → Update issue.md`
