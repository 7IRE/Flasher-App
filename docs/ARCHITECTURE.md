# Flasher — Architecture & Technical Guide

This document contains the technical details, project structure, component connections, permissions matrix, and build instructions for **Flasher `V2.1.0`** (`versionCode = 3`, `minSdk = 26`, `targetSdk = 37`).

For the user-friendly overview, screenshots, and download link, see [`README.md`](../README.md).

---

## App Structure (`V2.1.0`)

```text
Flasher/
├── .github/workflows/
│   └── android-ci.yml                          # GitHub Actions: assembleDebug, testDebugUnitTest, lintDebug
├── app/
│   ├── build.gradle.kts                        # minSdk 26, compileSdk/targetSdk 37, version 2.1.0 (code 3), R8 enabled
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
│       │   │   │   ├── ColorUtils.kt           # Kelvin-to-ARGB, HSV/ARGB round-trips & #HEX parsing/formatting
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
│       │   │   │   │   ├── ColorPickerSheet.kt # 2D HSV Color Wheel, #HEX input, Kelvin Fill & Dual Split sheet
│       │   │   │   │   ├── ControlLockOverlay.kt # Press-and-hold (1.5s) unlock banner
│       │   │   │   │   ├── ModeDetailSheets.kt # MorseEdit, SoundOptions, SequenceEdit & PresetManage sheets
│       │   │   │   │   ├── RotaryModeDial.kt   # Polar 6-mode dial, bezel ticks, live halo & Power Core
│       │   │   │   │   ├── SettingsBottomSheet.kt # Theme, dynamic color, haptics, triggers, battery guard & privacy
│       │   │   │   │   └── VerticalInstrumentSlider.kt # Tactile vertical slider with drag-aware transitions
│       │   │   │   ├── screen/
│       │   │   │   │   ├── MainScreen.kt       # Responsive OLED instrument dial UI + flex mode docks
│       │   │   │   │   ├── NightVisionOverlay.kt # Fullscreen dim deep-red light
│       │   │   │   │   ├── ScreenMorseOverlay.kt # Max-brightness tap-to-stop Screen Morse
│       │   │   │   │   └── ScreenRgbOverlay.kt # Fullscreen RGB, Kelvin fill-light, effects & Mic Sync visuals
│       │   │   │   ├── theme/
│       │   │   │   │   ├── Color.kt            # True OLED Black & warm-stone Light tokens
│       │   │   │   │   ├── Theme.kt            # AppTheme
│       │   │   │   │   └── Type.kt             # Offline system sans-serif & tabular monospace styles
│       │   │   │   └── viewmodel/
│       │   │   │       └── FlashViewModel.kt
│       │   │   └── widget/
│       │   │       └── FlasherAppWidgetProvider.kt # 1-tap Torch broadcast toggle, SOS & RGB widget
│       │   └── res/
│       │       ├── drawable/                   # T3 adaptive icon foreground, background & monochrome silhouette
│       │       ├── layout/widget_flasher.xml
│       │       ├── mipmap-anydpi/              # Adaptive icon definitions (API 26+)
│       │       └── xml/                        # shortcuts.xml, flasher_widget_info.xml, backup rules
│       ├── test/                               # 58 unit tests across 12 test suites + test fakes
│       └── androidTest/                        # Template instrumented test
├── gradle/libs.versions.toml                   # Version catalog (AGP 9.3.1, Kotlin 2.2.10, Compose BOM 2026.02.01)
├── docs/
│   ├── ARCHITECTURE.md                         # This file
│   ├── screenshots/                            # README showcase screenshots & app icon
│   └── specs/                                  # Spec-Driven Development documents (Specs 001–007)
├── PRIVACY.md                                  # Play Store-ready offline/RAM-only privacy policy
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

## Permissions Breakdown

| Permission | Required? | Purpose |
| --- | :---: | --- |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Yes (normal) | Keeps torch, strobe, Morse, and custom sequences running with the screen off (no `CAMERA` permission required) |
| `WAKE_LOCK` | Yes (normal) | Bounded partial WakeLock for steady timing during screen-off patterns |
| `POST_NOTIFICATIONS` | Optional (API 33+) | Displays active mode notification with quick **Turn Off** button |
| `RECORD_AUDIO` / `FOREGROUND_SERVICE_MICROPHONE` | Optional (on demand) | Requested **only** when starting **Sync to Sound**; audio is analyzed strictly in RAM in real time and never recorded, saved, or uploaded |

Flashless devices are supported (`camera`, `camera.flash`, and `microphone` are marked `android:required="false"`).

---

## Build, Test & Lint

### Prerequisites
- Android Studio (supporting AGP `9.3.1` / Kotlin `2.2.10`)
- JDK 21 (Gradle toolchain configured via Foojay resolver)
- Android SDK Platform `37`

### Commands
```bash
# Build debug APK
./gradlew assembleDebug

# Run all 58 local unit tests
./gradlew testDebugUnitTest

# Run Android Lint
./gradlew lintDebug

# Build R8-optimized release APK (~1.6 MB unsigned)
./gradlew assembleRelease
```

---

## Specs & Backlog

- **Issue audit & checklist**: [`issue.md`](../issue.md)
- **Spec 001 — Torch Backend & FGS Reliability**: [`001-torch-backend-reliability.md`](./specs/001-torch-backend-reliability.md)
- **Spec 002 — UI/UX Redesign, Theme & Accessibility**: [`002-ui-redesign.md`](./specs/002-ui-redesign.md)
- **Spec 003 — Feature Roadmap**: [`003-features-roadmap.md`](./specs/003-features-roadmap.md)
- **Spec 004 — Screen RGB, Fill-Light & Sync to Sound**: [`004-screen-rgb-and-mic-sync.md`](./specs/004-screen-rgb-and-mic-sync.md)
- **Spec 005 — Configurable Morse Code Flasher**: [`005-morse-code-flasher.md`](./specs/005-morse-code-flasher.md)
- **Spec 006 — Optional Call & Notification Flash Alerts (Deferred)**: [`006-call-notification-alerts.md`](./specs/006-call-notification-alerts.md)
- **Spec 007 — True OLED Interactive Dial UI, Color Wheel & Icon Refresh**: [`007-interactive-dial-ui.md`](./specs/007-interactive-dial-ui.md)
