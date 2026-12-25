package com.its7ire.flasher.data.prefs

import android.content.Context
import androidx.core.content.edit
import com.its7ire.flasher.domain.ThemeMode
import com.its7ire.flasher.domain.UserPrefs
import com.its7ire.flasher.domain.UserPreferences

/**
 * Zero-dependency SharedPreferences persistence for lightweight user settings.
 */
class SharedPrefsUserPreferences(context: Context) : UserPreferences {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun load(): UserPrefs {
        val themeName = prefs.getString(KEY_THEME_MODE, ThemeMode.DARK.name)
        val themeMode = runCatching { ThemeMode.valueOf(themeName ?: ThemeMode.DARK.name) }
            .getOrDefault(ThemeMode.DARK)

        return UserPrefs(
            themeMode = themeMode,
            dynamicColorEnabled = prefs.getBoolean(KEY_DYNAMIC_COLOR, false),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
            batteryGuardPercent = prefs.getInt(
                KEY_BATTERY_GUARD_PCT,
                UserPrefs.DEFAULT_BATTERY_GUARD_PERCENT
            ).coerceIn(0, 50),
            photosensitiveWarningAccepted = prefs.getBoolean(KEY_PHOTO_WARNING_ACCEPTED, false),
            shakeToggleEnabled = prefs.getBoolean(KEY_SHAKE_TOGGLE, false),
            volumeToggleEnabled = prefs.getBoolean(KEY_VOLUME_TOGGLE, false)
        )
    }

    override fun setThemeMode(mode: ThemeMode) {
        prefs.edit { putString(KEY_THEME_MODE, mode.name) }
    }

    override fun setDynamicColorEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_DYNAMIC_COLOR, enabled) }
    }

    override fun setHapticsEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_HAPTICS, enabled) }
    }

    override fun setBatteryGuardPercent(percent: Int) {
        prefs.edit { putInt(KEY_BATTERY_GUARD_PCT, percent.coerceIn(0, 50)) }
    }

    override fun setPhotosensitiveWarningAccepted(accepted: Boolean) {
        prefs.edit { putBoolean(KEY_PHOTO_WARNING_ACCEPTED, accepted) }
    }

    override fun setShakeToggleEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_SHAKE_TOGGLE, enabled) }
    }

    override fun setVolumeToggleEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_VOLUME_TOGGLE, enabled) }
    }

    companion object {
        private const val PREFS_NAME = "flasher_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val KEY_BATTERY_GUARD_PCT = "battery_guard_percent"
        private const val KEY_PHOTO_WARNING_ACCEPTED = "photosensitive_warning_accepted"
        private const val KEY_SHAKE_TOGGLE = "shake_toggle_enabled"
        private const val KEY_VOLUME_TOGGLE = "volume_toggle_enabled"
    }
}
