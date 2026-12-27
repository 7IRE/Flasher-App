# Spec 004: Screen RGB Light, Fill-Light & Sync to Sound (Mic Sync)

| Field | Value |
| --- | --- |
| **Spec ID** | `004` |
| **Status** | `Implemented (V2.0.0 — Pending Device Check)` |
| **Target Phase** | Phase 3 |
| **Related Issues** | `BUG-012` |
| **Last Updated** | `2026-12-26` |

---

## 1. Problem Statement

The rear camera LED is single-color and unavailable on flashless devices (tablets/Chromebooks). Meanwhile, users want ambient RGB lighting, photography/video fill lighting, night-vision red lighting, and music-reactive flashing synced to ambient sound using either the rear LED, the screen, or both together.

## 2. Goals & Non-Goals

### Goals
- Turn any Android screen into a high-brightness **RGB / Fill-Light** surface with rich ambient effects and dual-color split gradients.
- Provide a **privacy-first, real-time Sync to Sound (Mic Sync)** engine driving Torch, Screen RGB, or Both.
- Make Flasher installable on flashless devices (`android:required="false"` for `camera` and `camera.flash`).
- Protect battery, display, and LED hardware with safe cooldowns and auto-off timers.

### Non-Goals
- Recording, persisting, buffering to disk, or transmitting microphone audio anywhere.
- Capturing system internal audio via `MediaProjection` (v1 uses microphone input only).

---

## 3. Part A — Screen RGB & Photography Fill-Light Engine

### Functional Requirements
- **RGB-1 (Fullscreen Override)**: Enters fullscreen immersive mode with `window.attributes.screenBrightness = 1.0f` (configurable via vertical swipe gesture; **always restored** to previous value on exit) and `FLAG_KEEP_SCREEN_ON`.
- **RGB-2 (Color Controls)**:
  - **HSV Color Wheel + `#HEX` input** (`ColorPickerSheet`) alongside Kelvin Fill & Dual Split *(shipped in `V2.1.0` — see [`007-interactive-dial-ui.md`](./007-interactive-dial-ui.md))*.
  - **Photography Fill-Light Mode**: Kelvin temperature slider (`2000K` candle → `3200K` warm → `5500K` daylight → `6500K` neutral → `9000K` cool) plus subtle green/magenta **tint** slider.
  - **Night Vision Shortcut**: Instant dim deep-red (`#8B0000`) at low screen brightness (`0.05–0.5f`).
- **RGB-3 (Dual-Color Split Screen)**: Horizontal or vertical two-color gradient with adjustable blend/split position and optional swap/rotate.
- **RGB-4 (Animated Effects)**:
  - `Solid`
  - `Breathing` (smooth sine brightness pulse with configurable period)
  - `Rainbow Cycle` (smooth hue rotation)
  - `Candle Flicker` (warm organic pseudo-random luminance jitter)
  - `Siren / Alert` (alternating dual-color flash with photosensitive warning)
- **RGB-5 (Minimal HUD & Control Lock)**:
  - Tap screen to toggle minimal overlay controls; `BackHandler` closes cleanly unless locked.
  - Vertical swipe adjusts screen brightness smoothly with live `%` readout.
  - Compatible with **Control Lock** (`ControlLockBanner` rendered when locked) and **Sleep Fade** (gradual brightness ramp-down over last 30s of auto-off timer across all effects incl. `SIREN` & `DUAL_SPLIT`).
- **RGB-6 (OLED Note — Shipped in `V2.1.0`)**: Subtle hint displayed in `ScreenRgbOverlay` when running full-white at `>= 85%` brightness to respect screen heat/power.

---

## 4. Part B — Sync to Sound (Mic Sync) Engine

### Privacy Guarantee
> Microphone audio is processed **strictly in RAM in real time** to compute loudness/beat/frequency-band energy. Zero audio samples are ever written to storage, logged, or transmitted over the network. An explicit privacy badge is shown inside the Sound Sync UI before requesting permission.

### Audio Processing Pipeline
```mermaid
flowchart LR
    MIC["AudioRecord\n(16-bit PCM, 16kHz–22.05kHz mono)"] --> WIN["Ring Buffer Frame\n(20–40 ms)"]
    WIN --> RMS["RMS Amplitude &\nNoise Floor Tracker"]
    WIN --> BAND["3-Band Energy Split\n(Low / Mid / High)"]
    RMS --> BEAT["Adaptive Onset / Beat Detector\n(sensitivity + threshold + attack/decay)"]
    BEAT --> GATE["Hardware Safety Gate\n(cooldown >= 60–80ms,\nduty-cycle limit)"]
    GATE --> TORCH["Rear Torch Pulse"]
    BAND --> COLOR["RGB Color/Brightness Mapper\n(Neon | Bass Warm | Rainbow | Single)"]
    COLOR --> SCREEN["Screen RGB Surface"]
```

### Functional Requirements
- **MIC-1 (Output Targets)**: `Torch Only`, `Screen RGB Only`, or `Torch + Screen RGB Synced`.
- **MIC-2 (User Controls)**:
  - **Sensitivity** (`Low` → `High`) controlling gain relative to ambient noise floor.
  - **Threshold** slider to prevent background chatter from triggering flashes.
  - **Smoothing / Decay** slider (snappy strobe vs. smooth pulse).
  - **Color Palette** (for Screen RGB): `Neon`, `Bass Warm`, `Rainbow Beat`, `Single Selected Color`.
  - Live visual level meter + beat-trigger LED indicator in the UI.
- **MIC-3 (Hardware Safety Gate)**:
  - Torch output enforces minimum cooldown (`>= 60–80 ms` between ON toggles) and duty-cycle clamping to prevent LED driver freeze/overheating.
  - Screen RGB runs smoothly at UI frame rate (up to 60 fps) with zero hardware torch latency constraint.
- **MIC-4 (Dynamic Permissions & FGS Type — Option A Extension)**:
  - `RECORD_AUDIO` is requested **only** when the user taps **Start Sound Sync** (never on app launch).
  - `AndroidManifest.xml` expands `FlasherService` to:
    ```xml
    <uses-permission android:name="android.permission.RECORD_AUDIO" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_MICROPHONE" />

    <service
        android:name=".service.FlasherService"
        android:exported="false"
        android:foregroundServiceType="specialUse|microphone">
        <property
            android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE"
            android:value="Continuous user-initiated strobe, SOS, and Morse flashlight signaling while screen is off." />
    </service>
    ```
  - When running Torch/Strobe/Morse, `FlasherService` calls `ServiceCompat.startForeground()` with `FOREGROUND_SERVICE_TYPE_SPECIAL_USE` **only**.
  - When running Mic Sync in the background, it passes `FOREGROUND_SERVICE_TYPE_MICROPHONE` **only** while `RECORD_AUDIO` is granted and mic capture is active; releases `AudioRecord` immediately when stopped.

## 5. Edge Cases & Error Handling

- **Permission denied (`RECORD_AUDIO`)** → Keep Screen RGB and all non-mic modes working; show clear inline explanation with one-tap **Grant Permission** / **Open App Settings** and remind user of **Tap Tempo** as a no-permission alternative.
- **Microphone taken by another app (phone call / recorder)** → Monitor `AudioManager.AudioRecordingCallback` using our own `clientAudioSessionId` / `isClientSilenced` (API 29+) so always-on voice assistants don't cause false positives; pause Mic Sync cleanly, release `AudioRecord`, and display snackbar `"Microphone in use by another app"`.
- **Silent room / noisy club** → Adaptive moving-average noise floor avoids getting stuck permanently ON or completely dead.
- **Flashless device** → Automatically lock output target to `Screen RGB Only` with explanatory caption.
- **Screen RGB exit** → Always restore original `screenBrightness` and clear `FLAG_KEEP_SCREEN_ON` in `DisposableEffect.onDispose`.

## 6. Acceptance Criteria

- [x] App installs and runs cleanly on a flashless device/emulator (with `camera.flash required="false"`).
- [x] Screen RGB smoothly renders all effects, Kelvin fill-light, dual-color split, Night Vision red, and restores original screen brightness upon exit.
- [x] Mic Sync never requests `RECORD_AUDIO` on app startup; only when activated.
- [x] Mic Sync stops and releases `AudioRecord` immediately on Stop, notification Turn Off, or mic conflict.
- [x] Zero audio files or network calls are created during Mic Sync.

## 7. Verification & Test Plan

- **Unit tests**:
  - `ColorUtilsTest` (Kelvin warm/cool sanity checks + `hsvToArgb` / `argbToHsv` round-trip).
  - `BeatDetectorTest` (silence, impulse spikes, held loud frame gating).
  - `TorchCooldownGateTest` (enforces minimum `80 ms` gap and `65 ms` max pulse duration).
- **Manual device tests**: Play music from another speaker, verify Torch + Screen RGB responsiveness, deny/revoke `RECORD_AUDIO` mid-session, receive a phone call during Mic Sync, verify battery/thermal guard behavior, verify original brightness restores after exiting Screen RGB.
