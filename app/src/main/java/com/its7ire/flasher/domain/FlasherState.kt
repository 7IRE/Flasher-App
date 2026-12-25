package com.its7ire.flasher.domain

/**
 * Mode tab currently selected in the main UI.
 */
enum class UiModeTab {
    STEADY,
    STROBE,
    NIGHT_RED
}

/**
 * Typed hardware availability & error states emitted by the torch layer.
 */
sealed interface TorchHardwareState {
    data object Unknown : TorchHardwareState
    data object Available : TorchHardwareState
    data object Unavailable : TorchHardwareState
    data object InUseByOtherApp : TorchHardwareState
    data class ThermalLimited(val detail: String? = null) : TorchHardwareState
    data class Error(val message: String, val causeType: String? = null) : TorchHardwareState
}

/**
 * Immutable snapshot shared across FlasherService, ViewModel, Quick Settings Tile, and Widgets.
 */
data class FlasherState(
    val activeMode: FlashMode = FlashMode.Off,
    val selectedTab: UiModeTab = UiModeTab.STEADY,
    val selectedStrobeHz: Float = FlashMode.Strobe.DEFAULT_FREQUENCY_HZ,
    val selectedStrobeDuty: Float = FlashMode.Strobe.DEFAULT_DUTY_CYCLE,
    val hasFlashUnit: Boolean = true,
    val maxStrengthLevel: Int = 1,
    val steadyStrengthLevel: Int = 1,
    val isTorchLit: Boolean = false,
    val isServiceRunning: Boolean = false,
    val hardwareState: TorchHardwareState = TorchHardwareState.Unknown,
    val autoOffDurationMs: Long? = null,
    val autoOffRemainingMs: Long? = null,
    val isNightVisionActive: Boolean = false,
    val nightVisionBrightness: Float = 0.12f,
    val isControlLocked: Boolean = false,
    val userPrefs: UserPrefs = UserPrefs(),
    val lastError: String? = null
) {
    val isOn: Boolean
        get() = activeMode !is FlashMode.Off

    val supportsTorchStrength: Boolean
        get() = maxStrengthLevel > 1
}
