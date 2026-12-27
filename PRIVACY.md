# Privacy Policy — Flasher

**Last updated:** December 27, 2026
**App:** Flasher (`com.its7ire.flasher`)
**Developer:** 7IRE

Flasher is designed to be simple, private, and completely offline.

## 1. Data Collection & Sharing
Flasher **does not collect, store on servers, sell, or share** any personal data.
- No user accounts or sign-in.
- No advertisements or ad SDKs.
- No analytics, crash-tracking, or telemetry SDKs.
- No internet requests made by the app.

## 2. Permissions Used
- **`FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE`**: Keeps user-initiated flashlight, strobe, Morse code, and custom light sequences running when the screen is off. **No `CAMERA` permission is requested** to control the rear LED flash.
- **`WAKE_LOCK`**: Temporarily keeps the CPU awake during active timed patterns (strobe, Morse, custom sequence, sound sync) so timing stays accurate.
- **`POST_NOTIFICATIONS` *(optional, Android 13+)***: Displays a persistent notification with a quick **Turn Off** button while a light mode is active.
- **`RECORD_AUDIO` / `FOREGROUND_SERVICE_MICROPHONE` *(optional, on demand)***: Requested **only** when you explicitly activate **Sync to Sound (Mic Sync)**.
  - Microphone audio is analyzed **strictly in RAM in real time** to calculate loudness, bass/mid/high energy, and beat triggers.
  - Audio samples are **never recorded to files, saved, logged, or transmitted over any network**.
  - Capture stops immediately when you turn off Sound Sync or swipe the app away.

## 3. Local Storage
Your preferences (theme, haptics, Battery Guard threshold, warning acknowledgement) and saved lighting presets are stored **exclusively on your device** in private app storage (`SharedPreferences`). Uninstalling Flasher or clearing app data permanently deletes them.

## 4. Health & Safety Notice
Strobe modes above **3 Hz** and the **Siren** flashing effect may trigger seizures in individuals with photosensitive epilepsy. Flasher displays a confirmation warning before enabling high-frequency flashing.

## 5. Contact
Questions or issues can be reported on the project repository:
https://github.com/7IRE/Flasher-App/issues
