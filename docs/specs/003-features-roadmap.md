# Spec 003: Feature Roadmap (V2.0 → V3.0)

| Field | Value |
| --- | --- |
| **Spec ID** | `003` |
| **Status** | `V2.1.0 Shipped (Interactive OLED Dial UI)` |
| **Target Phase** | Phases 1 – 4 |
| **Related Issues** | All items in `issue.md` |
| **Last Updated** | `2026-12-26` |

---

## 1. Vision

Transform **Flasher** from a fragile single-screen torch/strobe prototype (`V0.0.1`) into a reliable, privacy-first, Dark-first OLED **lighting & signaling toolkit** for everyday utility, emergencies, photography, and music-synced ambience.

---

## 2. Phased Delivery Plan

```mermaid
flowchart LR
    P0["V0.0.1 Tag\nLegacy Baseline"] --> P1["Phase 1\nReliability Core"]
    P1 --> P2["Phase 2\nUI Redesign & Core"]
    P2 --> P3["Phase 3\nCreative Modes"]
    P3 --> P4["Phase 4\nPower Features & CI"]
```

### Phase 1 — Backend Reliability & Architecture Core
*Spec: [`001-torch-backend-reliability.md`](./001-torch-backend-reliability.md)*
- [x] Package cleanup (`data/torch/`, `domain/`, `service/`, `ui/`)
- [x] `TorchController` interface + `Camera2TorchController` (`Mutex`, cached flash ID, `TorchCallback`)
- [x] `FlasherStateRepository` shared across UI & Service
- [x] `FlasherService` overhaul (`specialUse` FGS — Option A, `SupervisorJob`, `START_NOT_STICKY`, WakeLock, notification `PendingIntent` + Stop action + custom icon)
- [x] Remove unused `CAMERA` & `FOREGROUND_SERVICE_CAMERA` permissions
- [x] Migrate hardcoded dependencies to `gradle/libs.versions.toml`
- [x] Core unit tests (`FlashMode`, fake `TorchController`, `FlashViewModel`)

**Exit criteria**: Zero crashes on API 26–37, zero stuck-ON torch races, full state sync with Quick Settings & Camera app.

---

### Phase 2 — UI Redesign & Core Lighting Controls
*Spec: [`002-ui-redesign.md`](./002-ui-redesign.md)*
- [x] Dark-first OLED theme + optional **Light Mode** / **System** toggle + dark XML startup window
- [x] Responsive scrollable layout (compact phones + landscape two-pane)
- [x] Hero Power Button + live scrollable Mode Selector (switch modes while ON)
- [x] Continuous Strobe slider (`0.5–10 Hz` / BPM) + quick presets + duty-cycle toggle
- [x] **Tap-Tempo Button** (manual beat sync without microphone permission)
- [x] Torch brightness / strength control (API 33+ `turnOnTorchWithStrengthLevel`)
- [x] **Auto-Off Timer + Sleep Fade** (`1m / 5m / 15m / 30m`, gradual dim-out for Screen RGB)
- [x] **Night Vision / Red-Light Mode** (1-tap dim deep-red screen)
- [x] **Battery & Thermal Guard** (configurable auto-off at low battery % or `THERMAL_STATUS_SEVERE+`)
- [x] **Control Lock** (touch lock with press-and-hold unlock for pocket/party/camping use)
- [x] Photosensitive seizure warning for strobe `> 3 Hz`
- [x] Full TalkBack accessibility labels & offline/bundled typography

**Exit criteria**: Passes Compose UI & semantics checks on Dark and Light themes across compact & landscape screens.

---

### Phase 3 — Creative Modes & System Integration
*Specs: [`004-screen-rgb-and-mic-sync.md`](./004-screen-rgb-and-mic-sync.md), [`005-morse-code-flasher.md`](./005-morse-code-flasher.md)*
- [x] **Configurable Morse Code Flasher** (custom messages, WPM, Farnsworth spacing, loop, presets incl. `SOS`, Torch / Screen / Both, live timeline, optional sidetone/haptic)
- [x] **Screen RGB Light** (fullscreen brightness override, HSV color picker, effects: Solid / Breathing / Rainbow / Candle Flicker / Siren, tap-to-hide HUD, `camera.flash required="false"`)
- [x] **Photography / Fill-Light Mode** (Kelvin `2000K–9000K` + tint slider + **dual-color split-screen gradient**)
- [x] **Sync to Sound (Mic Sync)** (on-device RAM-only `AudioRecord` beat/amplitude + 3-band color mapping driving Torch, Screen RGB, or Both; dynamic `specialUse|microphone` FGS)
- [x] **Quick Settings Tile** (`TileService` for 1-tap toggle from shade)
- [x] **App Shortcuts** (long-press launcher icon: `Torch`, `SOS`, `Screen RGB`, `Sound Sync`)
- [x] **Saved Presets** (create, rename, delete, recall favorite combos via SharedPreferences/JSON — e.g., *"Bike Blinker 3 Hz"*, *"Warm 3200K"*, *"SOS"*)

**Exit criteria**: Every mode shares `FlasherStateRepository` cleanly and degrades gracefully on devices without a flash or when optional permissions are denied.

---

### Phase 4 — Power-User Features, Release Hardening & CI
- [x] **Home Screen Widget (`AppWidgetProvider`)** — 1-tap Torch broadcast toggle, SOS & RGB widget (zero-dependency `RemoteViews`)
- [x] **Custom Pattern Sequencer** — define custom On/Off duration step sequences (50 ms–10 s, up to 32 steps, loop toggle)
- [x] **Hardware Shortcut Triggers** — optional double-shake (foreground accelerometer) or volume-button toggle while app is open
- [ ] **Incoming Call / Notification Flash Alerts** — documented as deferred opt-in spec [`006-call-notification-alerts.md`](./006-call-notification-alerts.md) to avoid adding sensitive permissions to the default app
- [x] Enable R8 release optimization & shrinking with verified keep rules (`BUILD-002`)
- [ ] Compose UI + integration test suite & TalkBack audit *(unit suite complete: 58/58 passing)*
- [x] GitHub Actions CI (`./gradlew assembleDebug testDebugUnitTest lintDebug`, using `packages: "platform-tools"`)
- [x] Signed release APK (`V2.0.0`, `versionCode = 2`, ~1.6 MB) & Play Store `specialUse` / privacy notes *(in `001`, `004`, `006`)*

---

## 3. Post-V2.0.0 Backlog

- [ ] Multi-API real-device verification matrix (`BUILD-003`: API 26, 33, 34+, flashless)
- [ ] Compose UI tests & TalkBack walkthrough (`TEST-001`)
- [ ] Morse UI extras: sidetone beep & haptic tick switches, Pause/Restart, inline highlighted preview
- [x] Screen RGB extras: optional Hex color input, OLED max-white heat/power hint *(V2.1 — [`007-interactive-dial-ui.md`](./007-interactive-dial-ui.md))*
- [x] Saved Presets: inline rename action alongside save/apply/delete *(V2.1 — [`007-interactive-dial-ui.md`](./007-interactive-dial-ui.md))*
- [ ] Optional Call/Notification Flash Alerts flavor ([`006-call-notification-alerts.md`](./006-call-notification-alerts.md))

---

## 4. Intentional Non-Goals

To keep Flasher fast, trustworthy, and lightweight, the following are **explicitly out of scope**:
- User accounts, cloud sync, or backend servers
- Ads, tracking SDKs, or analytics
- Recording, saving, or uploading microphone audio (Mic Sync is strictly real-time RAM-only)
- AccessibilityService hacks or hidden background triggers
- Bloat unrelated to lighting/signaling

---

## 5. Feature Priority Matrix

| Feature | Priority | Phase | Status | Extra Permission Required |
| --- | --- | :---: | :---: | --- |
| Reliable FGS Torch & Strobe | P0 | 1 | ✅ V2.0.0 | `POST_NOTIFICATIONS` (API 33+, optional) |
| Dark OLED + Light Toggle UI | P0 | 2 | ✅ V2.0.0 | None |
| Strobe Hz, Tap Tempo, Auto-Off + Sleep Fade | P0 | 2 | ✅ V2.0.0 | None |
| API 33+ Torch Brightness & Battery/Thermal Guard | P1 | 2 | ✅ V2.0.0 | None |
| Night Vision Red-Light & Control Lock | P1 | 2 | ✅ V2.0.0 | None |
| Configurable Morse Code + SOS | P1 | 3 | ✅ V2.0.0 | None |
| Screen RGB + Photo Fill-Light + Dual Split | P1 | 3 | ✅ V2.0.0 | None |
| Sync to Sound (Mic Sync) | P1 | 3 | ✅ V2.0.0 | `RECORD_AUDIO` (runtime, on demand) |
| Quick Settings Tile, App Shortcuts, Saved Presets | P1 | 3 | ✅ V2.0.0 | None |
| Home Screen Widget (`AppWidgetProvider`) | P2 | 4 | ✅ V2.0.0 | None |
| Custom Pattern Sequencer | P2 | 4 | ✅ V2.0.0 | None |
| Hardware Triggers (Shake / Volume) | P2 | 4 | ✅ V2.0.0 | None |
| Call / Notification Flash Alerts | P3 | 4+ | 📝 Spec 006 | `READ_PHONE_STATE` / Notification Listener (opt-in) |
