package com.its7ire.flasher.domain

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

data class UserPrefs(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dynamicColorEnabled: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val batteryGuardPercent: Int = DEFAULT_BATTERY_GUARD_PERCENT,
    val photosensitiveWarningAccepted: Boolean = false,
    val shakeToggleEnabled: Boolean = false,
    val volumeToggleEnabled: Boolean = false
) {
    companion object {
        const val DEFAULT_BATTERY_GUARD_PERCENT = 10
        val batteryGuardOptions: List<Int> = listOf(0, 5, 10, 15, 20)
    }
}

interface UserPreferences {
    fun load(): UserPrefs
    fun setThemeMode(mode: ThemeMode)
    fun setDynamicColorEnabled(enabled: Boolean)
    fun setHapticsEnabled(enabled: Boolean)
    fun setBatteryGuardPercent(percent: Int)
    fun setPhotosensitiveWarningAccepted(accepted: Boolean)
    fun setShakeToggleEnabled(enabled: Boolean)
    fun setVolumeToggleEnabled(enabled: Boolean)
}
