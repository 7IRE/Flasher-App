# Flasher — Issue Backlog & Legacy Audit

This file tracks every verified issue discovered in **Flasher V1.0** (tagged [`V0.0.1`](https://github.com/7IRE/Flasher-App/releases/tag/V0.0.1), commit `4ab8c3b`) and resolved during the **V2.0.0** rework (with the **V2.1.0** Interactive OLED Dial UI overhaul tracked in [`docs/specs/007-interactive-dial-ui.md`](./docs/specs/007-interactive-dial-ui.md)).

Every rework task follows the Spec-Driven workflow documented in [`AGENTS.md`](./AGENTS.md): pick an issue below, review its linked spec in [`docs/specs/`](./docs/specs/), implement with tests, and check off the box in the same PR/commit.

---

## Summary

| Category | Critical | High | Medium | Low | Resolved / Total |
| --- | :---: | :---: | :---: | :---: | :---: |
| Backend & Service (`BUG`) | 3 | 6 | 2 | 1 | 12 / 12 |
| UI, UX & Accessibility (`UI`) | 0 | 2 | 5 | 1 | 8 / 8 |
| Architecture & Code Quality (`ARCH`) | 0 | 0 | 3 | 2 | 5 / 5 |
| Build & Dependencies (`BUILD`) | 0 | 0 | 2 | 1 | 2 / 3 |
| Testing (`TEST`) | 0 | 1 | 0 | 0 | 0 / 1 *(58 unit tests done; UI tests open)* |
| Repository Hygiene (`REPO`) | 0 | 0 | 1 | 1 | 2 / 2 |
| **Total** | **3** | **9** | **13** | **6** | **29 / 31** |

---

## 1. Backend & Foreground Service Reliability (`BUG`)

Spec: [`docs/specs/001-torch-backend-reliability.md`](./docs/specs/001-torch-backend-reliability.md)

- [x] **BUG-001** (`Critical`) — **`FOREGROUND_SERVICE_CAMERA` declared without runtime `CAMERA` permission**
  - **Location**: `app/src/main/AndroidManifest.xml:4-7,31-34`
  - **Root cause**: Manifest requests `CAMERA` and `FOREGROUND_SERVICE_CAMERA` and sets `android:foregroundServiceType="camera"`, yet neither `MainActivity` nor `AppScreen` ever requests runtime `CAMERA` permission.
  - **Impact**: On Android 14+ (API 34+), calling `startForegroundService()` / `ServiceCompat.startForeground()` with `FOREGROUND_SERVICE_TYPE_CAMERA` throws `SecurityException`.
  - **Fix direction**: Per **Option A**, remove `CAMERA` and `FOREGROUND_SERVICE_CAMERA` permissions for torch usage and switch to `foregroundServiceType="specialUse"` (with `PROPERTY_SPECIAL_USE_FGS_SUBTYPE`). In Phase 3 (Mic Sync), add `microphone` dynamically only while Mic Sync is active and `RECORD_AUDIO` is granted.

- [x] **BUG-002** (`Critical`) — **Swallowed exception in `startForeground()` risks ANR/crash**
  - **Location**: `app/src/main/java/com/its7ire/flasher/Service/flasherService.kt:30-43`
  - **Root cause**: `ServiceCompat.startForeground(...)` is wrapped in `try/catch (e: Exception)` that only calls `e.printStackTrace()`.
  - **Impact**: If `startForeground()` fails after `context.startForegroundService()`, Android terminates the app within ~5 seconds with `ForegroundServiceDidNotStartInTimeException`.
  - **Fix direction**: Fail explicitly (update repository error state and call `stopSelf()` cleanly) if foreground promotion fails, and log via structured logging.

- [x] **BUG-003** (`Critical`) — **Coroutine scope leak & ON/OFF race in `onDestroy()`**
  - **Location**: `app/src/main/java/com/its7ire/flasher/Service/flasherService.kt:23,79-83`
  - **Root cause**: `private val serviceScope = CoroutineScope(Dispatchers.Default)` lacks a `SupervisorJob()` and is never cancelled in `onDestroy()`. `onDestroy()` only calls `blinkJob?.cancel()` and immediately calls `toggleFlashlight(this, false)` on the main thread while `blinkJob` may still be executing `setTorchMode(..., true)` on `Dispatchers.Default`.
  - **Impact**: Flashlight can remain stuck **ON** after stopping the service; leaked coroutine jobs continue running.
  - **Fix direction**: Use `SupervisorJob() + Dispatchers.Default`, cancel the scope in `onDestroy()`, and serialize all torch hardware calls through a single `Mutex` inside `TorchController` so the final OFF call always wins.

- [x] **BUG-004** (`High`) — **Foreground Service lifecycle driven from Composable `LaunchedEffect`**
  - **Location**: `app/src/main/java/com/its7ire/flasher/Screen/MainScreen.kt:37-48`
  - **Root cause**: `AppScreen` calls `context.startForegroundService(intent)` / `context.stopService(intent)` inside `LaunchedEffect(isOn, flashSpeed)`.
  - **Impact**: Calls `stopService()` needlessly on initial launch (`isOn = false, flashSpeed = 0`). On every configuration change (rotation, dark mode, font scale, split-screen resize), `LaunchedEffect` re-runs and restarts/flickers the strobe loop.
  - **Fix direction**: Drive service commands explicitly from `FlashViewModel` / a `FlasherController` using distinct intent actions (`ACTION_START`, `ACTION_UPDATE_MODE`, `ACTION_STOP`), never from Compose side effects.

- [x] **BUG-005** (`High`) — **`START_STICKY` restarts with `null` intent after process kill**
  - **Location**: `app/src/main/java/com/its7ire/flasher/Service/flasherService.kt:28,44-50`
  - **Root cause**: Service returns `START_STICKY`. When Android restarts it with `intent == null`, `speed` defaults to `-1`, the service still calls `startForeground()` unnecessarily, and then calls `stopSelf()`.
  - **Impact**: Wasted foreground start and risk of Android 14+ background FGS restriction crash on system restart.
  - **Fix direction**: Return `START_NOT_STICKY` and validate intent/action before starting foreground work.

- [x] **BUG-006** (`High`) — **Blind camera selection (`cameraIdList[0]`) on every blink tick**
  - **Location**: `app/src/main/java/com/its7ire/flasher/composables/ToggleFlashLight.kt:15-22`
  - **Root cause**: Picks `cameraManager.cameraIdList[0]` without checking `CameraCharacteristics.FLASH_INFO_AVAILABLE` or `LENS_FACING_BACK`. Also fetches `CameraManager` and iterates `cameraIdList` every tick (every 50 ms at speed 6).
  - **Impact**: Fails on foldables, tablets, or devices where index `0` lacks a flash unit; wastes binder calls during high-frequency strobing.
  - **Fix direction**: Resolve and cache the flash-capable rear camera ID once inside `Camera2TorchController` (holding `applicationContext`).

- [x] **BUG-007** (`High`) — **No `CameraManager.TorchCallback` or state sync**
  - **Location**: `app/src/main/java/com/its7ire/flasher/Service/flasherService.kt`, `app/src/main/java/com/its7ire/flasher/viewmodel/AppScreenViewModel.kt`
  - **Root cause**: App never registers `TorchCallback`, and `FlashViewModel` holds isolated local `MutableStateFlow`s with no link to `FlasherService`.
  - **Impact**: UI shows ON when Quick Settings, the Camera app, or thermal throttling turns the torch OFF. Swiping/reopening the app resets UI to OFF while the strobe keeps running.
  - **Fix direction**: Introduce a shared `FlasherStateRepository` updated by both `FlasherService` and `CameraManager.TorchCallback`.

- [x] **BUG-008** (`High`) — **Hardware exceptions swallowed silently**
  - **Location**: `app/src/main/java/com/its7ire/flasher/composables/ToggleFlashLight.kt:24-33`
  - **Root cause**: `CameraAccessException`, `IllegalArgumentException`, and `Exception` are caught and only printed with `e.printStackTrace()`.
  - **Impact**: UI glows ON with zero indication when the camera is busy, flash hardware is missing, or torch activation fails.
  - **Fix direction**: Emit typed hardware states (`Available`, `Unavailable`, `InUseByOtherApp`, `ThermalLimited`, `Error(msg)`) to the UI snackbar/status badge.

- [x] **BUG-009** (`High`) — **Broken/incomplete foreground notification & missing `POST_NOTIFICATIONS` request**
  - **Location**: `app/src/main/java/com/its7ire/flasher/Service/flasherService.kt:87-103`, `app/src/main/AndroidManifest.xml:6`
  - **Root cause**: `POST_NOTIFICATIONS` is never requested at runtime (API 33+). Notification text says `"Tap to open app"` without a `PendingIntent`. No **Stop / Turn Off** action button exists. Uses generic `android.R.drawable.ic_menu_camera`.
  - **Impact**: Users on Android 13+ may not see the notification, tapping it does nothing, and users cannot stop a strobe directly from the shade.
  - **Fix direction**: Request `POST_NOTIFICATIONS` politely on API 33+, add a `PendingIntent` content intent to launch `MainActivity`, add an `ACTION_STOP` notification button, update content text dynamically with current mode, and add a custom monochrome vector icon.

- [x] **BUG-010** (`Medium`) — **No `WakeLock` or IPC latency compensation during high-speed strobe**
  - **Location**: `app/src/main/java/com/its7ire/flasher/Service/flasherService.kt:60-74`
  - **Root cause**: `delay(50)` ignores `setTorchMode()` IPC latency (often 15–80 ms on real devices) and runs without a bounded `PARTIAL_WAKE_LOCK`.
  - **Impact**: Strobe freezes/stutters when the screen turns off or Doze activates; 50 ms toggles can overheat or stall some camera drivers.
  - **Fix direction**: Acquire a timeout-bounded `PARTIAL_WAKE_LOCK` only while an active timed pattern runs with screen off, enforce a safe minimum pulse/cooldown floor, and measure monotonic elapsed time (`SystemClock.elapsedRealtime()`) for drift-free timing.

- [x] **BUG-011** (`Medium`) — **No `onTaskRemoved()`, auto-off safety timer, or photosensitive warning**
  - **Location**: `app/src/main/java/com/its7ire/flasher/Service/flasherService.kt`, `app/src/main/java/com/its7ire/flasher/Screen/MainScreen.kt`
  - **Root cause**: No defined behavior when user swipes the app away from Recents, no safety shutoff timer, and no warning before rapid strobing (> 3 Hz).
  - **Impact**: Battery drain, LED overheating, and photosensitive epilepsy risk.
  - **Fix direction**: Add configurable auto-off timer, battery/thermal guard, explicit `onTaskRemoved()` behavior (keep alive only while notification Stop action is active, or stop cleanly per setting), and warning dialog/badge for high-Hz strobe.

- [x] **BUG-012** (`Low`) — **Manifest marks camera and flash as strictly required**
  - **Location**: `app/src/main/AndroidManifest.xml:8-9`
  - **Root cause**: `android:required="true"` on both `android.hardware.camera` and `android.hardware.camera.flash`.
  - **Impact**: Prevents installation on flashless tablets/Chromebooks that could still use **Screen RGB Light** and **Screen Morse** modes.
  - **Fix direction**: Set `android:required="false"` when implementing Screen RGB (Spec 004) and gracefully disable torch-only controls when hardware lacks a flash unit.

---

## 2. UI, UX & Accessibility (`UI`)

Spec: [`docs/specs/002-ui-redesign.md`](./docs/specs/002-ui-redesign.md)

- [x] **UI-001** (`High`) — **Oversized fixed layout clips on compact/landscape screens**
  - **Location**: `app/src/main/java/com/its7ire/flasher/Screen/MainScreen.kt:51-78`, `app/src/main/java/com/its7ire/flasher/composables/ToggleButton.kt:53`
  - **Root cause**: All 6 speed buttons reuse the `160.dp` `GlowingPowerButton` (4 rows × `160.dp` = `640.dp` minimum height) inside a non-scrollable `Column`.
  - **Impact**: Buttons clip or overlap on smaller phones, split-screen windows, and landscape orientation.
  - **Fix direction**: Single hero power button + compact segmented mode selector + scrollable contextual control card.

- [x] **UI-002** (`High`) — **Hardcoded `contentDescription = "Power"` on all 7 buttons**
  - **Location**: `app/src/main/java/com/its7ire/flasher/composables/ToggleButton.kt:94`
  - **Root cause**: Every button instance uses the same hardcoded string `"Power"` with no `Role` or `stateDescription`.
  - **Impact**: Screen readers (TalkBack) announce every speed button identically as `"Power"`, making the app unusable with accessibility services.
  - **Fix direction**: Pass explicit localized `contentDescription`, `stateDescription`, and `Role.Button` / `Role.Switch` semantics to all interactive controls.

- [x] **UI-003** (`Medium`) — **Hardcoded dark button hex colors ignore `MaterialTheme`**
  - **Location**: `app/src/main/java/com/its7ire/flasher/composables/ToggleButton.kt:47-48`
  - **Root cause**: `darkGray = Color(0xFF333333)` and `buttonSurface = Color(0xFF1E1E1E)` are hardcoded.
  - **Impact**: Breaks visual consistency and contrast in Light Mode.
  - **Fix direction**: Use `MaterialTheme.colorScheme` tokens exclusively across Dark-first OLED and optional Light Mode themes.

- [x] **UI-004** (`Medium`) — **Light XML window theme causes white startup flash**
  - **Location**: `app/src/main/res/values/themes.xml:4`
  - **Root cause**: `parent="android:Theme.Material.Light.NoActionBar"`.
  - **Impact**: Blinding white flash before Compose renders when opening the flashlight app in the dark.
  - **Fix direction**: Switch base window background to dark OLED (`#0B0D12`) matching the Dark-first default theme.

- [x] **UI-005** (`Medium`) — **Cannot return to Steady Torch (`speed = 0`) without turning Power OFF**
  - **Location**: `app/src/main/java/com/its7ire/flasher/viewmodel/AppScreenViewModel.kt:20-30`
  - **Root cause**: `setSpeed(speed)` only sets speeds `1..6` and `togglePower()` resets `flashSpeed = 0` only when turning off.
  - **Impact**: Users must turn the light OFF and ON again just to stop strobing and return to steady torch.
  - **Fix direction**: Expose live mode switching (`Steady`, `Strobe`, `Morse`, `Screen RGB`, `Sound Sync`) while active.

- [x] **UI-006** (`Medium`) — **Unclear speed controls & missing status/feedback UI**
  - **Location**: `app/src/main/java/com/its7ire/flasher/Screen/MainScreen.kt:64-77`
  - **Root cause**: Speed buttons show only `LooksOne`..`Looks6` icons with no Hz/BPM/ms labels; no header, active-mode status pill, permission banner, or error snackbar exists.
  - **Impact**: Users cannot tell what `1` vs `6` means or diagnose failures.
  - **Fix direction**: Add top status pill, labeled speed presets + continuous Hz slider, permission rationale banner, and `SnackbarHost`.

- [x] **UI-007** (`Medium`) — **GMS downloadable fonts fail offline / on de-Googled devices**
  - **Location**: `app/src/main/java/com/its7ire/flasher/ui/theme/Type.kt:13-31`
  - **Root cause**: Loads `Roboto` and `Amaranth` via `com.google.android.gms.fonts`.
  - **Impact**: Inconsistent fallback typography on AOSP/emulator/offline devices and unnecessary Play Services dependency.
  - **Fix direction**: Bundle chosen `.ttf` font files in `res/font/` or use clean system typography.

- [x] **UI-008** (`Low`) — **`@Preview` composable triggers real hardware torch call**
  - **Location**: `app/src/main/java/com/its7ire/flasher/composables/ToggleButton.kt:104-119`
  - **Root cause**: `fun preview()` calls `toggleFlashlight(context, isOn)` directly inside `onClick`.
  - **Impact**: Violates Compose purity and can fail or throw inside preview/interactive mode.
  - **Fix direction**: Keep `@Preview` composables pure with fake/in-memory state only.

---

## 3. Architecture & Code Quality (`ARCH`)

- [x] **ARCH-001** (`Medium`) — **Hardware logic placed inside `composables/` package**
  - **Location**: `app/src/main/java/com/its7ire/flasher/composables/ToggleFlashLight.kt`
  - **Fix direction**: Move camera/torch hardware logic into `data/torch/Camera2TorchController.kt` behind a `TorchController` interface.

- [x] **ARCH-002** (`Medium`) — **Non-standard Kotlin package, file, and parameter naming**
  - **Location**: `Screen/`, `Service/`, `flasherService.kt`, `MainScreen.kt`, `ToggleButton.kt`, `AppScreenViewModel.kt`
  - **Details**:
    - Capitalized packages: `Screen/`, `Service/` → lowercase `ui/screen/`, `service/`
    - `flasherService.kt` declares `class FlasherService` → `FlasherService.kt`
    - `MainScreen.kt` declares `fun AppScreen` → align names
    - `ToggleButton.kt` declares `fun GlowingPowerButton` and lowercase `fun preview()`
    - `AppScreenViewModel.kt` declares `class FlashViewModel` → align names
    - Parameter `Icon: ImageVector` shadows `androidx.compose.material3.Icon` → rename to `icon`

- [x] **ARCH-003** (`Medium`) — **Hardcoded strings, intent keys, notification IDs, and magic delays**
  - **Location**: `flasherService.kt:28,60-68,88,93,99-100`, `MainScreen.kt:39`
  - **Fix direction**: Move UI/notification strings to `res/values/strings.xml`, centralize intent actions/extras/channel IDs in `FlasherContract` constants, and model modes/speeds with a sealed `FlashMode` type.

- [x] **ARCH-004** (`Low`) — **Dead code, unused imports, and unused theme definitions**
  - **Location**: `AppScreenViewModel.kt:3-6`, `Type.kt:4-6`, `Theme.kt:2,10,14` + unused contrast palettes & `ColorFamily`, `Color.kt` (225 lines mostly unused), `res/values/colors.xml` (template `purple_*`/`teal_*`).
  - **Fix direction**: Prune unused imports, palettes, and template resources during Phase 1/2 rework.

- [x] **ARCH-005** (`Low`) — **Redundant API 26 (`Build.VERSION_CODES.O`) version check**
  - **Location**: `app/src/main/java/com/its7ire/flasher/Service/flasherService.kt:91`
  - **Root cause**: `minSdk = 26`, so `SDK_INT >= O` is always `true`.
  - **Fix direction**: Remove dead `if` branch and call `createNotificationChannel` directly.

---

## 4. Build & Dependencies (`BUILD`)

- [x] **BUILD-001** (`Medium`) — **Hardcoded outdated dependencies bypass version catalog & BOM**
  - **Location**: `app/build.gradle.kts:39-42` vs `gradle/libs.versions.toml`
  - **Details**:
    - `ui-text-google-fonts:1.7.0` (bypassed Compose BOM `2026.02.01`; may be removed per `UI-007`)
    - `material-icons-core:1.7.0` & `material-icons-extended:1.7.0` (hardcoded, large artifact footprint)
    - `lifecycle-viewmodel-compose:2.6.1` (mismatched with `lifecycle-runtime-ktx:2.11.0`)
  - **Fix direction**: Move all dependencies to `gradle/libs.versions.toml` aligned with the BOM and lifecycle versions.

- [x] **BUILD-002** (`Medium`) — **R8 release shrinking/optimization disabled**
  - **Location**: `app/build.gradle.kts:23-27` (`optimization { enable = false }`)
  - **Impact**: Larger release APK (especially with `material-icons-extended`).
  - **Fix direction**: Enable R8 optimization for release builds with verified keep rules in Phase 4.

- [ ] **BUILD-003** (`Low`) — **Verify `compileSdk` / `targetSdk = 37` tooling & CI compatibility**
  - **Location**: `app/build.gradle.kts:8-15`
  - **Fix direction**: Confirm CI runner SDK availability and test runtime behavior on API 26, 33, 34, and latest target SDK.

---

## 5. Testing (`TEST`)

- [ ] **TEST-001** (`High`) — **Zero real unit or UI tests** *(Unit suite expanded to 51 passing tests across 12 test classes; Compose UI tests remain optional on emulator/device.)*
  - **Location**: `app/src/test/java/com/its7ire/flasher/ExampleUnitTest.kt`, `app/src/androidTest/java/com/its7ire/flasher/ExampleInstrumentedTest.kt`
  - **Fix direction**: Add JUnit tests for `FlashMode` timing, `MorseEncoder`, beat detector math (Mic Sync), `FlashViewModel` with fake `TorchController`, plus Compose UI tests for mode switching and accessibility labels.

---

## 6. Repository Hygiene (`REPO`)

- [x] **REPO-001** (`Medium`) — **`.idea/` files tracked in git & `.kotlin/` missing from `.gitignore`**
  - **Location**: `.gitignore`, `.idea/*` (10 previously tracked files)
  - **Resolution**: Consolidated `.gitignore` and untracked `.idea/` via `git rm -r --cached .idea` while keeping local IDE files on disk.

- [x] **REPO-002** (`Low`) — **Missing contributor, agent, audit, and spec docs**
  - **Resolution**: Added `issue.md`, `AGENTS.md`, `README.md`, `CONTRIBUTING.md`, `docs/specs/`, and GitHub Actions CI (`.github/workflows/android-ci.yml`).
