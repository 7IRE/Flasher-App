# Spec 001: Torch Backend & Foreground Service Reliability

| Field | Value |
| --- | --- |
| **Spec ID** | `001` |
| **Status** | `Implemented (V2.0.0 — Pending Manual Device Verification)` |
| **Target Phase** | Phase 1 |
| **Related Issues** | `BUG-001` – `BUG-012`, `ARCH-001` – `ARCH-003`, `ARCH-005` |
| **Last Updated** | `2026-12-26` |

---

## 1. Problem Statement

In Flasher V1.0 (`V0.0.1`), the torch backend has multiple critical reliability defects:
- Declares `FOREGROUND_SERVICE_CAMERA` without requesting `CAMERA` runtime permission (crashes on Android 14+).
- Calls `startForegroundService()` / `stopService()` from a Composable `LaunchedEffect` (spurious restarts on rotation).
- Leaks `CoroutineScope(Dispatchers.Default)` and can leave the torch stuck **ON** after `onDestroy()`.
- Blindly selects `cameraIdList[0]`, swallows exceptions silently, and has no `TorchCallback` sync.
- Notification has no `PendingIntent`, no Stop action, and never requests `POST_NOTIFICATIONS`.

## 2. Goals & Non-Goals

### Goals
- Make torch ON/OFF/strobe transitions atomic, race-free, and resilient across rotations, process kills, and external torch changes.
- Eliminate unnecessary `CAMERA` runtime permission using **Option A** (`foregroundServiceType="specialUse"`).
- Support future dynamic promotion to `specialUse|microphone` in Phase 3 for Mic Sync (Spec 004).
- Establish a single source of truth (`FlasherStateRepository`) shared by UI, `FlasherService`, Quick Settings Tile, and Widgets.
- Provide actionable error feedback and complete foreground notification controls.

### Non-Goals
- Implementing Screen RGB, Mic Sync, or Morse UI/logic (covered in Specs 002, 004, and 005).
- Adding cloud telemetry or background analytics.

## 3. Requirements

### Functional Requirements
- **FR-1**: `TorchController` locates and caches the primary rear camera with `FLASH_INFO_AVAILABLE == true` (preferring `LENS_FACING_BACK`).
- **FR-2**: Supports steady torch, configurable strobe (`frequencyHz`, `dutyCycle`), timed pattern playback (reusable for Morse/SOS/Custom Sequencer), and optional API 33+ brightness strength (`turnOnTorchWithStrengthLevel`).
- **FR-3**: Registers `CameraManager.TorchCallback` to keep repository state synced when Quick Settings, the Camera app, or thermal throttling alters the torch.
- **FR-4**: `FlasherService` accepts explicit actions (`ACTION_START`, `ACTION_UPDATE_MODE`, `ACTION_STOP`) sent from `FlasherController` / `ViewModel`, never from Compose `LaunchedEffect`. `ACTION_UPDATE_MODE` preserves the running Auto-Off timer unless `EXTRA_AUTO_OFF_MS` is explicitly supplied.
- **FR-5**: Notification shows current active mode, launches `MainActivity` when tapped (`PendingIntent.FLAG_IMMUTABLE`), and includes a working **Turn Off** action button (`ACTION_STOP`).
- **FR-6**: Supports configurable auto-off timer and optional battery/thermal guard (pause/stop below configured battery % or thermal status `SEVERE`/`CRITICAL`).

### Non-Functional Requirements
- **NFR-1 (Concurrency)**: All `setTorchMode()` calls execute serialized through a Kotlin `Mutex`. Stopping the service guarantees the final hardware call is `false`.
- **NFR-2 (Timing)**: Pattern loops use `SystemClock.elapsedRealtime()` drift compensation and enforce a minimum safe hardware toggle floor (default `>= 50–60 ms` per half-cycle) to avoid driver stalls.
- **NFR-3 (Permissions — Option A)**:
  - Phase 1 removes `CAMERA` and `FOREGROUND_SERVICE_CAMERA` permissions.
  - Declares `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`, and `android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE`.
  - Requests `POST_NOTIFICATIONS` gracefully on API 33+ (app still functions if denied, with inline banner noting notification controls may be hidden).
  - Phase 3 extends the service declaration to `specialUse|microphone` and calls `ServiceCompat.startForeground()` with `FOREGROUND_SERVICE_TYPE_MICROPHONE` **only** when Mic Sync is active and `RECORD_AUDIO` is granted.
- **NFR-4 (Battery/WakeLock)**: Acquires a timeout-bounded `PARTIAL_WAKE_LOCK` only while an active timed pattern runs; always releases in `finally` / `onDestroy()`.
- **NFR-5 (Lifecycle)**: `FlasherService` uses `START_NOT_STICKY` so system restarts with `null` intent never trigger spurious foreground crashes.

## 4. Technical Design

```mermaid
flowchart TB
    subgraph UI["Presentation Layer"]
        MS["MainScreen / Compose UI"]
        VM["FlashViewModel"]
        QS["Quick Settings Tile"]
        WD["Home Screen Widget\n(AppWidgetProvider)"]
    end

    subgraph Domain["State & Coordination"]
        REPO["FlasherStateRepository\n(StateFlow<FlasherState>)"]
        CTRL["FlasherController\n(send intent actions)"]
        MODE["FlashMode\n(Off | Steady | Strobe | Morse | ScreenRgb | MicSync | Custom)"]
    end

    subgraph Service["Background Execution"]
        SVC["FlasherService\n(specialUse | microphone* )"]
        ENG["PatternEngine\n(elapsedRealtime loop)"]
    end

    subgraph Hardware["Data / Hardware Layer"]
        TC["TorchController\n(interface)"]
        C2["Camera2TorchController\n(Mutex + TorchCallback)"]
        CAM["Android CameraManager"]
    end

    MS --> VM
    VM --> CTRL
    QS --> CTRL
    WD --> CTRL
    CTRL -->|"ACTION_START / UPDATE / STOP"| SVC
    SVC --> ENG
    ENG --> TC
    TC <|.. C2
    C2 <--> CAM
    C2 -->|"TorchHardwareState"| REPO
    SVC -->|"ActiveMode, Timer, Errors"| REPO
    REPO --> VM
    REPO --> QS
    REPO --> WD
```

### Shipped Package Layout (V2.0.0)
```text
com.its7ire.flasher/
├── MainActivity.kt
├── FlasherApp.kt                      # Application class holding app-scoped deps
├── data/
│   ├── torch/
│   │   ├── TorchController.kt         # Interface
│   │   ├── Camera2TorchController.kt  # Real impl (applicationContext, Mutex, TorchCallback)
│   │   └── PatternEngine.kt           # Drift-compensated Strobe, Morse & Custom runner
│   ├── audio/                         # Mic Sync (Spec 004): BeatDetector, MicSyncEngine, TorchCooldownGate
│   ├── morse/                         # MorseEncoder (Spec 005)
│   ├── sensor/                        # ShakeDetector, ShakeTriggerController
│   └── prefs/                         # SharedPreferences + JSON: user prefs & saved presets
├── domain/
│   ├── ColorUtils.kt                  # Kelvin/HSV/ARGB conversions
│   ├── CustomPattern.kt               # Sequence codec & validation
│   ├── FlashMode.kt                   # Sealed interface for all modes
│   ├── FlasherContract.kt             # Actions, extras, channel ID, notification ID
│   ├── FlasherController.kt           # Service-command interface
│   ├── FlasherState.kt                # TorchHardwareState & FlasherState snapshot
│   ├── FlasherStateRepository.kt      # Single source of truth StateFlow
│   ├── SavedPreset.kt                 # Preset model & repository interface
│   ├── TapTempoCalculator.kt          # Tap interval -> Hz
│   └── UserPreferences.kt             # Prefs model & interface
├── service/
│   ├── AndroidFlasherController.kt    # Dispatches explicit intent actions
│   ├── FlasherService.kt              # Foreground service (specialUse|microphone, START_NOT_STICKY)
│   └── FlasherTileService.kt          # Quick Settings Tile (with API 29+ subtitle)
├── ui/
│   ├── theme/                         # Dark-first OLED + optional Light tokens
│   ├── components/                    # Hero button, control cards, lock banner, settings sheet
│   ├── screen/                        # MainScreen, ScreenRgbOverlay, ScreenMorseOverlay, NightVisionOverlay
│   └── viewmodel/
│       └── FlashViewModel.kt
└── widget/
    └── FlasherAppWidgetProvider.kt    # 1-tap Torch broadcast toggle, SOS & RGB shortcuts
```

### Manifest Snippet (Phase 1 — Option A)
```xml
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_SPECIAL_USE" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />

<service
    android:name=".service.FlasherService"
    android:exported="false"
    android:foregroundServiceType="specialUse">
    <property
        android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE"
        android:value="Continuous user-initiated strobe, SOS, and Morse flashlight signaling while screen is off." />
</service>
```
*(In Phase 3, `FOREGROUND_SERVICE_MICROPHONE` and `RECORD_AUDIO` are added and `foregroundServiceType` becomes `specialUse|microphone`.)*

### Shutdown Guarantee
```kotlin
override fun onDestroy() {
    wakeLock?.takeIf { it.isHeld }?.release()
    serviceScope.cancel()
    // Dedicated non-cancellable cleanup via TorchController mutex
    applicationScope.launch {
        torchController.setTorch(false)
    }
    stateRepository.markStopped()
    super.onDestroy()
}
```

## 5. Edge Cases & Error Handling

- **Camera opened by another app** → `TorchCallback.onTorchModeUnavailable()` triggers `TorchHardwareState.InUseByOtherApp`, stops blinking cleanly, stops service, and shows a snackbar.
- **Device has no flash** → `TorchHardwareState.Unavailable`; torch controls disabled with prompt to use **Screen RGB Light**.
- **Thermal throttling (`PowerManager.THERMAL_STATUS_SEVERE+`)** → Optional Thermal Guard pauses high-frequency strobe/torch and notifies user.
- **Low battery (`<= threshold`)** → Optional Battery Guard turns off torch/strobe and shows notification/snackbar.
- **`startForeground()` throws exception** → Update repository with error message, call `stopSelf()`, never swallow silently.
- **Screen rotation / dark mode switch** → No service intent is re-sent; strobe continues smoothly without flicker.

## 6. Acceptance Criteria

- [x] No `CAMERA` or `FOREGROUND_SERVICE_CAMERA` permission remains in `AndroidManifest.xml`.
- [ ] Rotating the device or toggling Light/Dark theme does not interrupt an active strobe. *(Architecture done; verify on device.)*
- [ ] Stopping from the app OR notification Stop button **always** leaves the LED OFF (tested across 20 rapid start/stop cycles at max speed). *(Mutex & non-cancellable shutdown implemented; verify on device.)*
- [ ] Tapping the notification opens `MainActivity`. *(PendingIntent added; verify on device.)*
- [ ] Turning the flashlight off from Android Quick Settings updates the Flasher UI within 1 second. *(TorchCallback registered; verify on device.)*
- [ ] Opening the Camera app while Flasher is running shows a clear `"Flash in use by another app"` message instead of a fake ON state. *(TorchCallback + Snackbar wired; verify on device.)*

## 7. Verification & Test Plan

- **Unit tests**: Fake `TorchController` verifying `FlasherStateRepository` transitions, `FlashMode` timing math, and rapid start/stop cancellation.
- **Manual device tests**: Test on API 26+, API 33 (notification permission), and API 34+ (FGS `specialUse`), including screen-off strobe, Quick Settings conflict, Camera app conflict, and rapid Stop taps.

## 8. Open Questions

- Google Play policy note: `specialUse` requires a brief justification statement if publishing to Play Store (already documented in `PROPERTY_SPECIAL_USE_FGS_SUBTYPE`).
