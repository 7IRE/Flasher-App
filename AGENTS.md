# AGENTS.md — Contributor & AI Agent Guide for Flasher

Welcome! This file tells any AI coding agent or human contributor what **Flasher** is, its current state, how to build/test it, what rules to follow, and **what to work on next**.

---

## 1. Project Snapshot

- **App Name**: Flasher (`com.its7ire.flasher`)
- **Platform**: Android (Kotlin, Jetpack Compose, Material 3, Camera2 Torch API)
- **SDK Config**: `minSdk = 26`, `compileSdk = 37`, `targetSdk = 37`, Java 11 (JDK 21 toolchain)
- **Version**: **`2.1.0`** (`versionCode = 3`), R8 release optimization enabled (~1.6 MB APK)
- **Current State**: **V2.1.0 Shipped on `master`**
  - All 4 rework phases (`001`–`005`), 22 audit fixes (`V2.0.0`), and the **True OLED Interactive Dial UI + Color Wheel + Concept T3 Torch Icon + performance polish (`007`, `V2.1.0`)** are merged and tagged **`V2.1.0`**.
  - The original legacy V1.0 codebase remains preserved at git tag **`V0.0.1`** (`4ab8c3b`) — **do not move or delete `V0.0.1`**.
  - Automated verification: **58 passing unit tests** across 12 suites, `lintDebug` & `lintVitalRelease` clean (0 errors, 0 warnings, 0 `ObsoleteSdkInt`, 0 `UnusedResources`), GitHub Actions CI active.

---

## 2. Mandatory Spec-Driven Workflow

Always follow this loop for any code change:

1. **Pick an item** from [`issue.md`](./issue.md) or [`docs/specs/003-features-roadmap.md`](./docs/specs/003-features-roadmap.md) (Post-V2.0.0 Backlog).
2. **Read its spec** in [`docs/specs/`](./docs/specs/) (`001`–`007`). If no spec exists for your change, copy [`docs/specs/_template.md`](./docs/specs/_template.md) and write one first.
3. **Plan before editing**: state exact files, tests, and edge cases. Get review/alignment if the change affects permissions, FGS types, or public UX.
4. **Implement cleanly** following the guardrails in Section 5.
5. **Verify**: run build, unit tests, and lint (commands in Section 3).
6. **Update tracking**: check off resolved items in [`issue.md`](./issue.md) and update spec status/checkboxes in the same PR/commit.

---

## 3. Build, Test & Lint Commands

```bash
# Build debug APK
./gradlew assembleDebug

# Run all 58 local unit tests
./gradlew testDebugUnitTest

# Run Android Lint checks
./gradlew lintDebug

# Build R8-optimized release APK (unsigned)
./gradlew assembleRelease

# Run instrumented tests (requires connected device/emulator)
./gradlew connectedDebugAndroidTest
```

*(Dependencies are managed in `gradle/libs.versions.toml`. Do not add hardcoded versions in `app/build.gradle.kts`.)*

---

## 4. What to Work On Next (Post-V2.0.0 Backlog)

Phases 1–4 are complete in `V2.0.0`. Prioritize from here unless the user directs otherwise:

1. **Device Verification & Multi-API Matrix (`BUILD-003`)**
   - Verify on real devices across API 26, 33 (`POST_NOTIFICATIONS` + strength level), and 34+ (`specialUse` / `microphone` FGS): rotation during strobe, Camera/Quick Settings conflict, rapid Stop taps, Mic Sync hotword coexistence, Night Vision / Screen RGB brightness restore, Widget 1-tap toggle, QS Tile subtitle.
2. **Compose UI & Instrumented Tests (`TEST-001`)**
   - Add Compose UI tests for mode switching, Control Lock hold-to-unlock, theme switching, photosensitive warning dialog, and TalkBack semantics labels.
3. **UX & Feature Polish (Specs `004` & `005`)**
   - Morse: wire UI toggles for `audioSidetoneEnabled` / `hapticEnabled`, Pause/Restart controls, and active character highlighting in the preview box.
   - Screen RGB: `CustomPattern` preset step preview *(Hex input, OLED heat hint, and inline preset rename shipped in `V2.1.0`)*.
4. **Optional Deferred Feature (`docs/specs/006-call-notification-alerts.md`)**
   - Opt-in incoming call / notification flash alerts (keep out of the default manifest unless gated behind explicit user opt-in / flavor).

---

## 5. Non-Negotiable Coding Guardrails

- **Never** call `CameraManager.setTorchMode()` inside Composables or `@Preview` functions.
- **Never** call `startForegroundService()` / `stopService()` inside Compose `LaunchedEffect`. Drive `FlasherService` via explicit actions from `FlasherController` / `ViewModel`.
- **Never** silently swallow hardware or foreground service exceptions with `printStackTrace()`. Emit typed states to `FlasherStateRepository`.
- **Never** re-add `CAMERA` or `FOREGROUND_SERVICE_CAMERA` permissions for torch usage (Option A uses `specialUse`).
- **Never** persist, log, or upload audio data in Mic Sync — real-time RAM-only processing.
- **Never** hardcode user-visible strings, button hex colors, or `"Power"` `contentDescription` values. Use `strings.xml` and `MaterialTheme.colorScheme`.
- **Never** commit `.idea/`, `.kotlin/`, `local.properties`, keystores, APKs, `app/release/`, or build outputs.
- **Always** use lowercase Kotlin package names (`ui/screen/`, `service/`, `data/torch/`, `domain/`, `widget/`).
- **Always** keep `Camera2TorchController` hardware calls serialized with a `Mutex` so OFF always wins on shutdown.
- **Always** avoid resetting the running Auto-Off timer on `ACTION_UPDATE_MODE` unless `EXTRA_AUTO_OFF_MS` is explicitly provided.

---

## 6. Key Files & Docs Map

| Path | Purpose |
| --- | --- |
| [`README.md`](./README.md) | User-friendly overview, screenshots, download link & privacy summary |
| [`docs/ARCHITECTURE.md`](./docs/ARCHITECTURE.md) | Technical file tree, connection diagram, permissions matrix & build commands |
| [`PRIVACY.md`](./PRIVACY.md) | Play Store-ready offline / RAM-only privacy policy |
| [`issue.md`](./issue.md) | Audited legacy issue backlog (`29/31` resolved; `58` unit tests passing) |
| [`CONTRIBUTING.md`](./CONTRIBUTING.md) | Branching, commits, PR checklist |
| [`docs/specs/001-torch-backend-reliability.md`](./docs/specs/001-torch-backend-reliability.md) | Backend, `TorchController`, `FlasherService`, FGS Option A |
| [`docs/specs/002-ui-redesign.md`](./docs/specs/002-ui-redesign.md) | Dark-first OLED + optional Light UI & accessibility |
| [`docs/specs/003-features-roadmap.md`](./docs/specs/003-features-roadmap.md) | Complete phased feature roadmap & backlog |
| [`docs/specs/004-screen-rgb-and-mic-sync.md`](./docs/specs/004-screen-rgb-and-mic-sync.md) | Screen RGB, Photo Fill-Light & Mic Sync |
| [`docs/specs/005-morse-code-flasher.md`](./docs/specs/005-morse-code-flasher.md) | Configurable Morse code encoder & player |
| [`docs/specs/006-call-notification-alerts.md`](./docs/specs/006-call-notification-alerts.md) | Deferred opt-in call & notification flash alerts |
| [`docs/specs/007-interactive-dial-ui.md`](./docs/specs/007-interactive-dial-ui.md) | True OLED Interactive Dial UI, Color Wheel & T3 Torch Icon (`V2.1.0`) |
| [`docs/specs/_template.md`](./docs/specs/_template.md) | Template for new specs |

---

## 7. Known Gotchas

- `minSdk = 26`: API 26 (`Build.VERSION_CODES.O`) checks are redundant.
- `compileSdk` / `targetSdk = 37`: Verify local SDK/CI toolchain availability before upgrading Gradle/AGP.
- GitHub Actions CI uses `android-actions/setup-android@v3` with `packages: "platform-tools"` because the legacy `tools` package was removed by Google.
- `foregroundServiceType="specialUse"` requires `<property android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE" ... />` on Android 14+.
- `foregroundServiceType="microphone"` must **only** be passed to `ServiceCompat.startForeground()` when Mic Sync is active **and** `RECORD_AUDIO` is granted.
- `SharedPrefsPresetRepository` and `SharedPrefsUserPreferences` intentionally use zero-dependency `SharedPreferences` + `org.json` (no DataStore dependency).
- Home Screen Widget uses `AppWidgetProvider` + `RemoteViews` (no Glance dependency) and handles `ACTION_TOGGLE_TORCH` via broadcast without opening `MainActivity`.
- Release builds have R8 enabled (`optimization { enable = true }`); keep rules live in `app/src/main/keepRules/rules.keep`.
