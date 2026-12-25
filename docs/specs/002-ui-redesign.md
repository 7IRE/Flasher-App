# Spec 002: UI/UX Redesign, Theme System & Accessibility

| Field | Value |
| --- | --- |
| **Spec ID** | `002` |
| **Status** | `Implemented (Phase 2 — Pending Visual Device Check)` |
| **Target Phase** | Phase 2 |
| **Related Issues** | `UI-001` – `UI-008`, `ARCH-004` |
| **Last Updated** | `2026-12-26` |

---

## 1. Problem Statement

The V1.0 UI consists of 7 identical `160.dp` `GlowingPowerButton` widgets stacked in a non-scrollable column (`640.dp` minimum height), hardcoded dark button hex colors, an unlabelled `LooksOne`–`Looks6` speed grid, a blinding white XML startup theme, GMS downloadable fonts that fail offline, and hardcoded `"Power"` `contentDescription` on every button.

## 2. Goals & Non-Goals

### Goals
- **Dark-first OLED** aesthetic (`#0B0D12` base / `#000000` pure-black OLED option) suited for night use, with an **optional Light Mode** toggle (`Dark` default / `Light` / `System`).
- Clean visual hierarchy: one hero Power toggle, compact live Mode Selector, and contextual control card inside a scrollable responsive layout (works on small phones, split-screen, and landscape).
- Zero hardcoded colors/strings; full Material 3 token compliance.
- Complete TalkBack accessibility (unique descriptions, states, roles, ≥ 48 dp touch targets, WCAG AA contrast).
- Smooth live mode switching (e.g., `Strobe` → `Steady`) without turning Power off.

### Non-Goals
- Overloading the main screen with every setting at once — secondary settings live in a clean Settings bottom sheet/screen.

## 3. Visual & Theme Design

### Theme Strategy
- **Default**: Dark-first OLED (`ThemeMode.DARK`).
- **User Toggle** (in Top Bar / Settings): `Dark (Default)` | `Light` | `System`.
- **Dynamic Color** (Android 12+): Optional toggle (off by default to keep crisp high-contrast signal colors in the dark).
- **XML Startup Window**: Dark `#0B0D12` background in `res/values/themes.xml` so there is never a white flash at launch.
- **Typography**: Bundle clean fonts in `res/font/` or use system geometric sans-serif + monospace for Hz/BPM/WPM/Morse readouts (remove GMS `com.google.android.gms.fonts` dependency).

### Color Token Direction
| Role | Dark-first OLED | Optional Light |
| --- | --- | --- |
| Background | `#0B0D12` | `#F6F8FC` |
| Surface Container | `#141821` | `#FFFFFF` |
| Primary Accent (Active Glow) | `#4DA3FF` / `#64B5F6` | `#1565C0` |
| On-Active / Emergency Accent (SOS/Warning) | `#FF6B6B` | `#C62828` |
| Night-Vision Red Preset | `#6E0000` / `#B71C1C` | Same |
| Subtle Outline / Inactive | `#2A3140` | `#CBD5E1` |

## 4. Screen Layout & Navigation

```text
┌─────────────────────────────────────────────┐
│  ⚡ Flasher     [ STROBE • 4.0 Hz ]   🔒 ⚙  │  Top bar: title, status pill,
├─────────────────────────────────────────────┤  control lock, settings/theme
│                                             │
│                 ╭─────────╮                 │
│                ╱    ⏻      ╲                │  Hero Power Button
│                ╲           ╱                │  (animated radial glow,
│                 ╰─────────╯                 │   haptic click, real state)
│                 Tap to stop                 │
│                                             │
├─────────────────────────────────────────────┤
│  [Steady] [Strobe] [Morse] [RGB] [MicSync]  │  Scrollable Mode Chips
├─────────────────────────────────────────────┤  (live switching while ON)
│  ┌───────────────────────────────────────┐  │
│  │  Strobe Controls                      │  │
│  │  Frequency: 4.0 Hz (240 BPM)    [⚠]  │  │  Contextual Control Card
│  │  ───────●───────────────────────      │  │  (adapts per selected mode)
│  │  [Slow] [Pulse] [Med] [Fast] [Max]    │  │
│  │  [ Tap Tempo ]   [ + Save Preset ]    │  │
│  └───────────────────────────────────────┘  │
├─────────────────────────────────────────────┤
│  Timer: [Off] [1m] [5m] [15m] [30m]         │  Utility Bar (auto-off,
│  Saved Presets: [Bike 3Hz] [Reading] ...    │  presets, permission banner)
└─────────────────────────────────────────────┘
```

### Contextual Control Cards by Mode
1. **Steady**:
   - Brightness / Strength slider (API 33+ hardware strength levels; gracefully displays `"Single-level flash on this device"` on older APIs).
   - Quick one-tap **Night Vision** shortcut.
2. **Strobe**:
   - Continuous frequency slider (`0.5 Hz` – `10.0 Hz`) showing both `Hz` and `BPM`.
   - Quick preset chips (`Slow 0.5Hz`, `Pulse 1Hz`, `Medium 2.5Hz`, `Fast 5Hz`, `Max 8Hz`).
   - **Tap Tempo** button (manual beat sync without Mic permission).
   - Duty-cycle slider (optional advanced toggle).
   - **Photosensitive Warning**: Inline warning badge + one-time confirmation dialog before starting strobe `> 3 Hz`.
3. **Morse** (Spec 005):
   - Message text input + char counter + quick chips (`SOS`, `HELP`, saved messages).
   - WPM speed slider (`5–25 WPM`), Loop toggle + pause delay.
   - Output target (`Torch` / `Screen` / `Both`).
   - Live dot/dash visual timeline highlighting active symbol.
4. **Screen RGB** (Spec 004):
   - Color wheel / HSV sliders + Kelvin fill-light slider (`2000K–9000K`) + tint.
   - Effect chips (`Solid`, `Breathing`, `Rainbow`, `Candle Flicker`, `Siren`, `Dual Split`, `Night Red`).
   - **Launch Fullscreen Light** button (tap to hide/show HUD, swipe vertically for brightness).
5. **Sound Sync / Mic Sync** (Spec 004):
   - Clear privacy chip (*"On-device only • never recorded"*).
   - Output target (`Torch` / `Screen RGB` / `Both`).
   - Live animated audio level meter + beat trigger indicator.
   - Sensitivity & threshold sliders, palette selector (`Neon`, `Bass Warm`, `Rainbow`, `Single Color`).

### Additional UI Elements
- **Control Lock (`🔒`)**: Locks touch inputs (hold 1.5s to unlock) to avoid accidental taps in pocket/party/camping.
- **Settings Sheet (`⚙`)**: Theme mode (`Dark` / `Light` / `System`), Dynamic Color, Auto-off default, Battery & Thermal Guard thresholds, Hardware triggers (Shake / Volume-button toggle), Call/Notification Flash Alerts, Accessibility/Haptics, About & Privacy.
- **Permission Banner**: Contextual inline card (shown only when `POST_NOTIFICATIONS` or `RECORD_AUDIO` is denied/needed), never blocking unrelated features.
- **Snackbar Host**: Displays real hardware errors (`Camera busy`, `No flash unit`, `Battery guard paused`).
- **Responsive Layout**: On wide/landscape screens (`>= 600dp`), place the Hero Power Button on the left pane and the Mode Selector + Control Card on the right pane.

## 5. Accessibility & Interaction Rules

- Every icon button, chip, and slider must have a unique, localized `contentDescription` and `stateDescription` (e.g., `"Strobe mode, selected"` / `"Power button, torch is on"`).
- Minimum touch target size: `48.dp × 48.dp`.
- Respect system reduced-motion setting (`Animator.durationScale` / compose motion check) where appropriate.
- Subtle haptic feedback on Power toggle, Tap Tempo, and Control Lock.
- `@Preview` composables must remain 100% pure (zero `CameraManager` / `Service` calls).

## 6. Acceptance Criteria

- [x] App launches directly on a dark background with zero white flash.
- [x] All controls fit cleanly and scroll smoothly on a compact 360×640 dp screen and in landscape orientation.
- [x] Users can toggle between **Dark (default)**, **Light**, and **System** themes cleanly with no hardcoded dark hex leftovers.
- [x] Switching from `Strobe` to `Steady` (or any compatible mode) works live without toggling Power OFF first.
- [x] TalkBack reads distinct, meaningful labels and state descriptions for every control.
- [x] All `@Preview` functions render without touching hardware APIs.

## 7. Verification & Test Plan

- Compose UI tests verifying mode selection, live status pill updates, theme switching, control lock unlock gesture, and semantics labels.
- Manual visual inspection on compact phone, large phone, landscape orientation, Dark OLED, and Light Mode.
