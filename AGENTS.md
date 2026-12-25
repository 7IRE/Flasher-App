# AGENTS.md — Contributor & AI Agent Guide for Flasher

Welcome! This file tells any AI coding agent or human contributor what **Flasher** is, its current state, how to build/test it, what rules to follow, and **what to work on next**.

---

## 1. Project Snapshot

- **App Name**: Flasher (`com.its7ire.flasher`)
- **Platform**: Android (Kotlin, Jetpack Compose, Material 3, Camera2 Torch API)
- **SDK Config**: `minSdk = 26`, `compileSdk = 37`, `targetSdk = 37`, Java 11
- **Current State**: **Legacy V1.0 → V2.0 Spec-Driven Rework**
  - The original legacy codebase is preserved at git tag **`V0.0.1`** (`4ab8c3b` on `master`).
  - All rework happens on feature/docs branches — **do not break or rewrite `V0.0.1`**.
  - App Kotlin source has **not** been modified yet on `docs/rework-foundation`; documentation, `.gitignore`, `issue.md`, and `docs/specs/` are finalized first.

---

## 2. Mandatory Spec-Driven Workflow

Always follow this loop for any code change:

1. **Pick an item** from [`issue.md`](./issue.md) or [`docs/specs/003-features-roadmap.md`](./docs/specs/003-features-roadmap.md).
2. **Read its spec** in [`docs/specs/`](./docs/specs/) (`001`–`005`). If no spec exists for your change, copy [`docs/specs/_template.md`](./docs/specs/_template.md) and write one first.
3. **Plan before editing**: state exact files, tests, and edge cases. Get review/alignment if the change affects permissions, FGS types, or public UX.
4. **Implement cleanly** following the guardrails in Section 5.
5. **Verify**: run build, unit tests, and lint (commands in Section 3).
6. **Update tracking**: check off resolved items in [`issue.md`](./issue.md) and update spec status/checkboxes in the same PR/commit.

---

## 3. Build, Test & Lint Commands

```bash
# Build debug APK
./gradlew assembleDebug

# Run local unit tests
./gradlew testDebugUnitTest

# Run Android Lint checks
./gradlew lintDebug

# Run instrumented tests (requires connected device/emulator)
./gradlew connectedDebugAndroidTest
```

*(Dependencies are managed in `gradle/libs.versions.toml`. Do not add hardcoded versions in `app/build.gradle.kts`.)*

---

## 4. What to Work On Next (Priority Order)

Start from the top unless the user directs otherwise:

1. **Phase 1 — Backend Reliability & Architecture Core** (`docs/specs/001-torch-backend-reliability.md`)
   - Fixes `BUG-001`–`BUG-012`, `ARCH-001`–`ARCH-003`, `ARCH-005`, `BUILD-001`, `TEST-001` (unit baseline).
   - Key deliverables: rename packages to lowercase (`data/torch/`, `domain/`, `service/`, `ui/`), implement `Camera2TorchController` (`Mutex` + cached flash ID + `TorchCallback`), `FlasherStateRepository`, `FlasherService` (`specialUse` FGS — Option A, remove `CAMERA` permissions, `SupervisorJob`, `START_NOT_STICKY`, WakeLock, notification `PendingIntent` + Stop action), move deps to `libs.versions.toml`, add unit tests.
2. **Phase 2 — UI Redesign & Core Lighting Controls** (`docs/specs/002-ui-redesign.md`)
   - Fixes `UI-001`–`UI-008`, `ARCH-004`.
   - Key deliverables: Dark-first OLED + optional Light/System theme toggle, dark XML startup window, responsive scrollable layout, Hero Power Button, live Mode Selector, Strobe Hz slider + presets + Tap Tempo, API 33+ brightness strength, Night Vision Red mode, Auto-Off Timer + Sleep Fade, Battery & Thermal Guard, Control Lock, photosensitive warning, TalkBack accessibility, bundled/system fonts.
3. **Phase 3 — Creative Modes & System Integration** (`docs/specs/004-screen-rgb-and-mic-sync.md`, `docs/specs/005-morse-code-flasher.md`)
   - Configurable Morse Code Flasher (`MorseEncoder` + presets incl. `SOS` + Torch/Screen/Both + live timeline).
   - Screen RGB Light + Photography Fill-Light (Kelvin + tint + dual-color split gradient + effects + `camera.flash required="false"`).
   - Sync to Sound / Mic Sync (on-device RAM-only `AudioRecord` + dynamic `specialUse|microphone` FGS).
   - Quick Settings Tile (`TileService`), App Shortcuts, Saved Presets (DataStore).
4. **Phase 4 — Power-User Features, Release & CI** (`docs/specs/003-features-roadmap.md`)
   - Home Screen Widget (Glance), Custom Pattern Sequencer, Hardware Triggers (Shake/Volume), optional Call/Notification Flash Alerts, R8 optimization (`BUILD-002`), Compose UI tests, GitHub Actions CI.

---

## 5. Non-Negotiable Coding Guardrails

- **Never** call `CameraManager.setTorchMode()` inside Composables or `@Preview` functions.
- **Never** call `startForegroundService()` / `stopService()` inside Compose `LaunchedEffect`. Drive `FlasherService` via explicit actions from `FlasherController` / `ViewModel`.
- **Never** silently swallow hardware or foreground service exceptions with `printStackTrace()`. Emit typed states to `FlasherStateRepository`.
- **Never** re-add `CAMERA` or `FOREGROUND_SERVICE_CAMERA` permissions for torch usage (Option A uses `specialUse`).
- **Never** persist, log, or upload audio data in Mic Sync — real-time RAM-only processing.
- **Never** hardcode user-visible strings, button hex colors, or `"Power"` `contentDescription` values. Use `strings.xml` and `MaterialTheme.colorScheme`.
- **Never** commit `.idea/`, `.kotlin/`, `local.properties`, keystores, APKs, or build outputs.
- **Always** use lowercase Kotlin package names (`ui/screen/`, `service/`, `data/torch/`, `domain/`).
- **Always** keep `FlasherService` coroutine calls serialized with a `Mutex` so OFF always wins on shutdown.

---

## 6. Key Files & Docs Map

| Path | Purpose |
| --- | --- |
| [`README.md`](./README.md) | Overview, current V1.0 architecture, connection diagram, roadmap, quickstart |
| [`issue.md`](./issue.md) | Full audited issue backlog (`BUG`, `UI`, `ARCH`, `BUILD`, `TEST`, `REPO`) |
| [`CONTRIBUTING.md`](./CONTRIBUTING.md) | Branching, commits, PR checklist |
| [`docs/specs/001-torch-backend-reliability.md`](./docs/specs/001-torch-backend-reliability.md) | Backend, `TorchController`, `FlasherService`, FGS Option A |
| [`docs/specs/002-ui-redesign.md`](./docs/specs/002-ui-redesign.md) | Dark-first OLED + optional Light UI & accessibility |
| [`docs/specs/003-features-roadmap.md`](./docs/specs/003-features-roadmap.md) | Complete phased feature roadmap & priority matrix |
| [`docs/specs/004-screen-rgb-and-mic-sync.md`](./docs/specs/004-screen-rgb-and-mic-sync.md) | Screen RGB, Photo Fill-Light & Mic Sync |
| [`docs/specs/005-morse-code-flasher.md`](./docs/specs/005-morse-code-flasher.md) | Configurable Morse code encoder & player |
| [`docs/specs/_template.md`](./docs/specs/_template.md) | Template for new specs |

---

## 7. Known Gotchas

- `minSdk = 26`: API 26 (`Build.VERSION_CODES.O`) checks are redundant.
- `compileSdk` / `targetSdk = 37`: Verify local SDK/CI toolchain availability before upgrading Gradle/AGP.
- `foregroundServiceType="specialUse"` requires `<property android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE" ... />` on Android 14+.
- `foregroundServiceType="microphone"` must **only** be passed to `ServiceCompat.startForeground()` when Mic Sync is active **and** `RECORD_AUDIO` is granted.
- Downloadable GMS fonts (`Type.kt`) fail on offline/de-Googled devices — replace with bundled or system fonts in Phase 2.
