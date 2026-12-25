# Spec 006: Optional Call & Notification Flash Alerts

| Field | Value |
| --- | --- |
| **Spec ID** | `006` |
| **Status** | `Draft (Deferred Opt-In)` |
| **Target Phase** | Phase 4+ / Optional Play Flavor |
| **Related Issues** | None |
| **Last Updated** | `2026-12-26` |

---

## 1. Problem Statement

Some users want brief rear-LED flash pulses for incoming phone calls or selected notifications (accessibility / silent environments). However, declaring `READ_PHONE_STATE` or `BIND_NOTIFICATION_LISTENER_SERVICE` in the main manifest increases permission surface and Play Store review scrutiny for users who never enable alerts.

## 2. Goals & Non-Goals

### Goals
- Define a privacy-safe, opt-in design respecting **Do Not Disturb**, **Battery Guard**, and **per-app allowlists**.
- Keep the default core app free of sensitive call/notification permissions until implemented in an opt-in flavor or approved release.

### Non-Goals
- Reading or storing notification text content, caller names, or phone numbers.
- Running alerts when the device screen is actively unlocked/in-use (configurable).

## 3. Technical Design (When Enabled)

- **Incoming Calls**: `TelephonyCallback.CallStateListener` (API 31+) / `READ_PHONE_STATE` requested **only** when toggle is enabled.
- **Notifications**: `NotificationListenerService` checking only `sbn.packageName` against user allowlist, immediately ignoring notification extras/text.
- **Flash Pattern**: Single crisp pulse (`2 × 120 ms` ON/OFF) via `TorchController.setTorch()` with `TorchCooldownGate`.
- **Guards**: Automatically suppressed when Do Not Disturb is active, when battery is below `batteryGuardPercent`, or when camera is busy.

## 4. Acceptance Criteria

- [ ] Default OFF; zero sensitive permissions requested on first launch.
- [ ] Respects DND, Battery Guard, and Camera-in-use state.
- [ ] Never logs or stores caller ID or notification content.
