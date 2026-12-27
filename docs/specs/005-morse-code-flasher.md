# Spec 005: Configurable Morse Code Flasher

| Field | Value |
| --- | --- |
| **Spec ID** | `005` |
| **Status** | `Implemented (V2.0.0 — Pending Device Check)` |
| **Target Phase** | Phase 3 |
| **Related Issues** | `TEST-001` |
| **Last Updated** | `2026-12-26` |

---

## 1. Problem Statement

Users want more than a fixed strobe or hardcoded SOS blink: Flasher should let them compose, save, preview, and transmit any custom **Morse code** message using the rear Torch, the Screen, or both, with full control over speed, timing, and repetition.

## 2. Goals & Non-Goals

### Goals
- Provide a pure-Kotlin, 100% unit-testable `MorseEncoder` supporting International Morse Code (`A–Z`, `0–9`, common punctuation).
- Support configurable WPM speed, Farnsworth spacing (optional), repeat/loop interval, output target (`Torch` / `Screen` / `Both`), and built-in/custom saved presets.
- Display a live visual timeline highlighting the exact character and dot/dash currently transmitting.

### Non-Goals
- Optical camera-based Morse *receiver/decoder* (out of scope for now; can be a separate future spec).

## 3. Standard Morse Timing

Using the PARIS standard:
- Base dot unit: `unitMs = (1200f / wpm).toLong()`
  - Example: at `10 WPM`, `1u = 120 ms` (ideal for camera LED hardware latency).
  - Example: at `5 WPM`, `1u = 240 ms` (very clear outdoor visibility).
  - Example: at `20 WPM`, `1u = 60 ms` (minimum recommended floor for hardware LEDs; show note if faster).

| Element | State | Duration |
| --- | --- | :---: |
| Dot (`.`) | ON | `1u` |
| Dash (`-`) | ON | `3u` |
| Gap inside same character | OFF | `1u` |
| Gap between characters | OFF | `3u` *(or scaled with Farnsworth)* |
| Gap between words (space) | OFF | `7u` *(or scaled with Farnsworth)* |

## 4. Requirements

### Functional Requirements
- **MORSE-1 (Encoding)**: Support `A–Z`, `0–9`, and punctuation (`.`, `,`, `?`, `'`, `!`, `/`, `(`, `)`, `&`, `:`, `;`, `=`, `+`, `-`, `_`, `"`, `$`, `@`). Flag unsupported characters inline before playback (skip or strip cleanly on confirm).
- **MORSE-2 (Message Input)**: Max length `200` characters with live character counter and instant Morse preview (`... --- ...`).
- **MORSE-3 (Configuration Controls)**:
  - **Speed**: `5 – 25 WPM` slider (default `10 WPM`). Warn gently above `18 WPM` when output includes rear Torch due to LED IPC latency.
  - **Farnsworth Spacing** (optional toggle): lengthen inter-character and word gaps for easier human reading without slowing dots/dashes.
  - **Loop Mode**: `Once` or `Repeat` with configurable pause between repeats (`1s – 10s`, default `3s`).
  - **Output Target**: `Torch`, `Screen` (fullscreen white, amber, or red flash), or `Both`.
  - **Feedback Extras** (model fields ready, UI toggles queued post-V2.0.0; both default OFF): subtle audio sidetone beep (`~700 Hz`) and/or gentle haptic pulse per symbol.
- **MORSE-4 (Presets)**:
  - Built-in read-only presets: `SOS`, `HELP`, `CQ`, `OK`.
  - User-saved custom messages (save, apply, rename, delete — inline rename shipped in `V2.1.0`) persisted locally via `SharedPrefsPresetRepository` (JSON).
- **MORSE-5 (Live Playback Feedback)**:
  - Shows active transmitting character and symbol (`.` / `-`) inline and inside fullscreen max-brightness `ScreenMorseOverlay` (`FLAG_KEEP_SCREEN_ON`, `BackHandler`, tap anywhere to stop).
  - *(Post-V2.0.0 polish: Pause/Restart buttons & highlighted character range in preview.)*
- **MORSE-6 (Background Execution)**:
  - Playback runs inside `FlasherService` (`PatternEngine`) so torch Morse continues reliably with the screen off, with live notification progress and Stop action.

### Non-Functional Requirements
- **NFR-1**: `MorseEncoder` has zero Android framework dependencies and 100% deterministic unit test coverage.
- **NFR-2**: Playback uses `SystemClock.elapsedRealtime()` scheduling to prevent cumulative drift on long messages.

## 5. Data Model Sketch

```kotlin
data class MorseSymbolStep(
    val charIndex: Int,
    val character: Char,
    val symbol: Char?, // '.', '-', or null for gap
    val isOn: Boolean,
    val durationMs: Long
)

data class MorseConfig(
    val message: String = "SOS",
    val wpm: Int = 10,
    val farnsworthEnabled: Boolean = false,
    val farnsworthExtraMultiplier: Float = 2.0f,
    val loop: Boolean = true,
    val loopPauseMs: Long = 3_000L,
    val target: OutputTarget = OutputTarget.TORCH,
    val screenColorArgb: Int = 0xFFFFFFFF.toInt(),
    val audioSidetoneEnabled: Boolean = false,
    val hapticEnabled: Boolean = false
)
```

## 6. Edge Cases & Error Handling

- **Empty or whitespace-only message** → Disable Start button with helper text `"Enter a message to transmit"`.
- **Unsupported characters (e.g., emoji)** → Highlight offending characters and ignore them during compilation, showing count skipped.
- **Torch unavailable on device** → Default target to `Screen` and explain why `Torch` is disabled.
- **Rapid config change during playback** → Cleanly restart compilation from start (or pause safely) without overlapping coroutine loops.

## 7. Acceptance Criteria

- [x] `"SOS"` encodes identically to `... --- ...` with exact `1u/3u/1u/3u/7u` ratios.
- [x] Custom messages up to 200 chars play reliably in Torch, Screen, and Both modes.
- [x] Live UI highlights each character and symbol in sync with the flash.
- [x] Saved presets persist across app restarts.
- [x] Stopping via notification or in-app Stop guarantees the torch ends OFF.

## 8. Verification & Test Plan

- **Unit tests**: `MorseEncoderTest` covering full alphabet, digits, punctuation, spaces, unsupported chars, empty string, WPM scaling, Farnsworth spacing, and `"SOS"` exact step sequence.
- **Manual device tests**: Verify Torch Morse with screen off, Screen Morse brightness restore on exit, Repeat pause timing, and optional sidetone/haptic sync.
