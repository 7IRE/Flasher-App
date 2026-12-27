# Spec 007: True OLED Interactive Dial UI, Color Wheel & Play Store Polish

| Field | Value |
| --- | --- |
| **Spec ID** | `007` |
| **Status** | `Shipped (V2.1.0)` |
| **Target Version** | `V2.1.0` (`versionCode = 3`) |
| **Related Issues** | `UI-001`–`UI-008` refinement, Play Store launch |
| **Last Updated** | `2026-12-27` |

---

## 1. Problem Statement

The V2.0.0 stacked-card dashboard works reliably, but feels like a generic settings form:
- Too many competing Material `FilterChip` / `AssistChip` rows ("chip soup").
- Long vertical scrolling pushes the Power button off-screen while tweaking modes.
- Blind flat sliders for RGB Hue / Saturation / Kelvin instead of visual color gradients and a 2D Color Wheel.
- Current cyan lightning bolt app icon crops outside Android's 66/108 adaptive safe zone, breaks Android 13+ `<monochrome>` themed icons, and mismatches the dark hardware identity.

## 2. Goals & Non-Goals

### Goals
- Transform Flasher into a **single-screen, zero-scroll machined hardware instrument** on **True OLED Black (`#000000`)** with matching warm-stone **Light Mode**.
- Keep **100% of V2.0.0 functionality** intact — zero dropped modes, presets, safety guards, or system integrations.
- Replace blind RGB controls with **instant color swatch dots**, a **2D Compose `Canvas` HSV Color Wheel**, **#HEX input**, and **real gradient vertical slider tracks**.
- Make the **entire center instrument halo, dial arc, and Power Core rim** glow live with the active RGB / Kelvin / Dual Split / Sound Sync / Night Red color.
- Keep **system fonts** with tabular monospace numerals (`tnum`).
- Distinct **Copper `#FF6B35`** + **Teal `#4FDBC8`** brand accents, with **Crimson `#FF3B30` (dark) / `#B3261E` (light) + icon + text** reserved for photosensitive warnings (`> 3 Hz` strobe and `Siren`).
- Ship **Concept T3 (Full Copper Torch)** adaptive + monochrome + Play Store icons.
- Add `PRIVACY.md` + in-app Privacy/Safety section for Play Store compliance.

### Non-Goals
- Modifying the proven `V2.0.0` `FlasherService` / `Camera2TorchController` / `MicSyncEngine` concurrency model.
- Adding third-party font files, color-picker libraries, ads, or analytics.

## 3. UI Architecture

1. **Top Bar**: `Flasher` · Live status pill · Auto-off timer pill · Control Lock toggle · Settings gear.
2. **Live Readout Strip**: Bold active mode name + badge + tabular telemetry + live visual preview (color bar / 3-band Bass-Mid-High bars / beam pulse) + crimson warning badge when `> 3 Hz` or `Siren`.
3. **Center Instrument** (responsive via `BoxWithConstraints` for `360 dp` → tablets & landscape):
   - **Left Vertical Slider** (custom gradient track, tap-to-jump + drag + TalkBack semantics)
   - **Polar 6-Mode Rotary Dial** (icon-only buttons with `contentDescription`, sweeping glow arc, drag-to-rotate with haptic detents, **live ambient color halo**)
   - **Center Power Core** (always visible, pulsing with hardware torch/beat state)
   - **Right Vertical Slider** (secondary parameter per mode)
4. **Compact Swappable Mode Dock**: Quick mode controls + mode-aware sheet button (`Edit Message`, `Color Wheel`, `Sound Options`, `Edit Steps`).
5. **Thin Saved Presets Strip**: `+ Save` + scrollable preset pills + `Manage` (apply / inline rename / delete).

### Mode-Specific Twin Vertical Sliders (Honest Hardware Controls)
| Mode | Left Slider | Right Slider |
| --- | --- | --- |
| **Torch** | Strength *(API 33+ or single-level readout)* | Auto-Off quick scrub *(0–30m)* |
| **Strobe** | Speed (`0.5–10 Hz`, copper→crimson `>3 Hz`) | Duty Cycle (`10–90%`) |
| **Morse** | Speed (`5–25 WPM`) | Loop Pause (`1–10s`) |
| **RGB** | Hue (rainbow track) / Kelvin (`2000K–9000K` track) | Saturation (white→hue) / Tint (green↔magenta) |
| **Sound** | Sensitivity (`10–100%`) | Threshold (`5–90%`) |
| **Sequence** | Draft Step Duration (`50 ms – 10 s`) | Active Pattern Preview / Loop quick toggle |

## 4. Acceptance Criteria

- [x] Fits cleanly without horizontal overflow on `360 dp` width, flex-scales pill/swatch rows across full width, and scrolls right pane safely on short landscape screens.
- [x] All 6 modes visible simultaneously around the dial; active Power Core never scrolls off-screen and stays pinned at the exact same portrait position across all 6 modes.
- [x] Consistent left/right slider fills across quantitative modes; full-track spectrum gradients reserved for `SCREEN_RGB` color pickers.
- [x] Smooth draw-phase 1:1 rotary dial drag with relative grab, 8° hysteresis dead-zone, spring detent snap, bezel ticks, deferred live IPC mid-drag, and coordinated leaf-level transitions.
- [x] Color Wheel, Swatches, Hex input, Kelvin fill, and Dual Split all update the live dial halo immediately (with `0..359°` hue preservation).
- [x] `Siren` and `> 3 Hz` Strobe both trigger distinct crimson warning badge + one-time confirmation dialog (skipped when opening fullscreen from Sound Sync).
- [x] Saved Presets support Save, Apply, **Rename**, and Delete (guarded by Control Lock).
- [x] Concept T3 adaptive icon stays fully inside 66/108 safe zone with a clean `evenOdd` silhouette `<monochrome>` layer.
- [x] `PRIVACY.md` present and linked from Settings.
- [x] Zero lint errors/warnings (`ObsoleteSdkInt` and `UnusedResources` cleared), all 58 unit tests pass, R8 release builds cleanly (~1.6 MB).
