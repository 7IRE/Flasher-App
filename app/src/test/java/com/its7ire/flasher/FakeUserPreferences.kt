package com.its7ire.flasher

import com.its7ire.flasher.domain.ThemeMode
import com.its7ire.flasher.domain.UserPrefs
import com.its7ire.flasher.domain.UserPreferences

class FakeUserPreferences(
    initial: UserPrefs = UserPrefs()
) : UserPreferences {
    var stored: UserPrefs = initial
        private set

    override fun load(): UserPrefs = stored

    override fun setThemeMode(mode: ThemeMode) {
        stored = stored.copy(themeMode = mode)
    }

    override fun setDynamicColorEnabled(enabled: Boolean) {
        stored = stored.copy(dynamicColorEnabled = enabled)
    }

    override fun setHapticsEnabled(enabled: Boolean) {
        stored = stored.copy(hapticsEnabled = enabled)
    }

    override fun setBatteryGuardPercent(percent: Int) {
        stored = stored.copy(batteryGuardPercent = percent)
    }

    override fun setPhotosensitiveWarningAccepted(accepted: Boolean) {
        stored = stored.copy(photosensitiveWarningAccepted = accepted)
    }

    override fun setShakeToggleEnabled(enabled: Boolean) {
        stored = stored.copy(shakeToggleEnabled = enabled)
    }

    override fun setVolumeToggleEnabled(enabled: Boolean) {
        stored = stored.copy(volumeToggleEnabled = enabled)
    }
}
