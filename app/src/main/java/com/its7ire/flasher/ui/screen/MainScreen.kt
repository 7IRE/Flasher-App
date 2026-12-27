package com.its7ire.flasher.ui.screen

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.its7ire.flasher.R
import com.its7ire.flasher.data.morse.MorseEncoder
import com.its7ire.flasher.domain.ColorUtils
import com.its7ire.flasher.domain.CustomPattern
import com.its7ire.flasher.domain.FlashMode
import com.its7ire.flasher.domain.FlasherState
import com.its7ire.flasher.domain.MicSyncConfig
import com.its7ire.flasher.domain.MicSyncPalette
import com.its7ire.flasher.domain.MorseConfig
import com.its7ire.flasher.domain.OutputTarget
import com.its7ire.flasher.domain.PresetKind
import com.its7ire.flasher.domain.SavedPreset
import com.its7ire.flasher.domain.ScreenRgbConfig
import com.its7ire.flasher.domain.ScreenRgbEffect
import com.its7ire.flasher.domain.ThemeMode
import com.its7ire.flasher.domain.TimedStep
import com.its7ire.flasher.domain.TorchHardwareState
import com.its7ire.flasher.domain.UiModeTab
import com.its7ire.flasher.ui.components.ColorPickerSheet
import com.its7ire.flasher.ui.components.ControlLockBanner
import com.its7ire.flasher.ui.components.MorseEditSheet
import com.its7ire.flasher.ui.components.PresetManageSheet
import com.its7ire.flasher.ui.components.RotaryModeDial
import com.its7ire.flasher.ui.components.SequenceEditSheet
import com.its7ire.flasher.ui.components.SettingsBottomSheet
import com.its7ire.flasher.ui.components.SoundOptionsSheet
import com.its7ire.flasher.ui.components.VerticalInstrumentSlider
import com.its7ire.flasher.ui.theme.AppTheme
import com.its7ire.flasher.ui.theme.NightVisionRed
import com.its7ire.flasher.ui.theme.NumericLargeTextStyle
import com.its7ire.flasher.ui.theme.NumericTextStyle
import com.its7ire.flasher.ui.viewmodel.FlashViewModel
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private data class QuickSwatch(
    val name: String,
    val useKelvin: Boolean,
    val kelvin: Float = 4_500f,
    val argb: Int = 0xFFFFFFFF.toInt()
)

private val quickSwatches = listOf(
    QuickSwatch("Warm", useKelvin = true, kelvin = 2_700f, argb = ColorUtils.kelvinToArgb(2_700f)),
    QuickSwatch("Daylight", useKelvin = true, kelvin = 5_600f, argb = ColorUtils.kelvinToArgb(5_600f)),
    QuickSwatch("Red", useKelvin = false, argb = ColorUtils.hsvToArgb(0f, 1f, 1f)),
    QuickSwatch("Orange", useKelvin = false, argb = ColorUtils.hsvToArgb(25f, 1f, 1f)),
    QuickSwatch("Amber", useKelvin = false, argb = ColorUtils.hsvToArgb(45f, 1f, 1f)),
    QuickSwatch("Green", useKelvin = false, argb = ColorUtils.hsvToArgb(130f, 0.9f, 1f)),
    QuickSwatch("Cyan", useKelvin = false, argb = ColorUtils.hsvToArgb(185f, 0.9f, 1f)),
    QuickSwatch("Blue", useKelvin = false, argb = ColorUtils.hsvToArgb(220f, 0.95f, 1f)),
    QuickSwatch("Purple", useKelvin = false, argb = ColorUtils.hsvToArgb(275f, 0.85f, 1f)),
    QuickSwatch("Pink", useKelvin = false, argb = ColorUtils.hsvToArgb(325f, 0.85f, 1f))
)

@Composable
fun MainScreen(
    viewModel: FlashViewModel,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingStrobeWarning by viewModel.pendingPhotosensitiveMode.collectAsStateWithLifecycle()
    val pendingSirenWarning by viewModel.pendingSirenWarning.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showColorPicker by rememberSaveable { mutableStateOf(false) }
    var showMorseEdit by rememberSaveable { mutableStateOf(false) }
    var showSoundOptions by rememberSaveable { mutableStateOf(false) }
    var showSequenceEdit by rememberSaveable { mutableStateOf(false) }
    var showPresetManager by rememberSaveable { mutableStateOf(false) }
    var askedNotifications by rememberSaveable { mutableStateOf(false) }
    var pendingStartMicAfterGrant by rememberSaveable { mutableStateOf(false) }
    var draftSeqDurationMs by rememberSaveable { mutableFloatStateOf(250f) }

    var notificationsGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> notificationsGranted = granted }
    )
    val micPermissionDeniedMsg = stringResource(R.string.error_mic_permission_required)
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            micGranted = granted
            if (granted && pendingStartMicAfterGrant) {
                pendingStartMicAfterGrant = false
                viewModel.togglePower()
            } else if (!granted) {
                pendingStartMicAfterGrant = false
                onShowMessage(micPermissionDeniedMsg)
            }
        }
    )

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        notificationsGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        micGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    LaunchedEffect(state.lastError) {
        val error = state.lastError ?: return@LaunchedEffect
        onShowMessage(error)
        viewModel.dismissError()
    }

    val requestNotificationsIfNeeded = {
        if (!notificationsGranted &&
            !askedNotifications &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            askedNotifications = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val warningResetMsg = stringResource(R.string.settings_reset_warning_done)

    MainScreenContent(
        state = state,
        hasMicPermission = micGranted,
        draftSeqDurationMs = draftSeqDurationMs,
        onDraftSeqDurationChange = { draftSeqDurationMs = it },
        onTogglePower = {
            if (!state.isOn && state.selectedTab == UiModeTab.MIC_SYNC && !micGranted) {
                pendingStartMicAfterGrant = true
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                return@MainScreenContent
            }
            if (!state.isOn && state.selectedTab != UiModeTab.SCREEN_RGB) {
                requestNotificationsIfNeeded()
            }
            viewModel.togglePower()
        },
        onSelectTab = { tab -> viewModel.selectTab(tab, commitLiveModeSwitch = true) },
        onPreviewTab = { tab -> viewModel.selectTab(tab, commitLiveModeSwitch = false) },
        onStrengthChange = viewModel::setSteadyStrengthLevel,
        onFrequencyPreviewChange = viewModel::previewStrobeFrequency,
        onFrequencyCommit = viewModel::commitStrobeFrequency,
        onSelectStrobePreset = { hz ->
            requestNotificationsIfNeeded()
            viewModel.setStrobeFrequency(hz, activateIfOff = true)
        },
        onDutyPreviewChange = viewModel::previewStrobeDutyCycle,
        onDutyCommit = viewModel::commitStrobeFrequency,
        onTapTempo = { viewModel.recordTapTempo(SystemClock.elapsedRealtime()) },
        onUpdateMorseConfig = viewModel::updateMorseConfig,
        onUpdateScreenRgbConfig = viewModel::updateScreenRgbConfig,
        onLaunchScreenRgb = { viewModel.setScreenRgbFullscreen(true) },
        onLaunchNightVision = { viewModel.setNightVisionActive(true) },
        onUpdateMicSyncConfig = viewModel::updateMicSyncConfig,
        onRequestMicPermission = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
        onAddCustomStep = viewModel::addCustomStep,
        onCustomLoopChange = viewModel::setCustomLoop,
        onApplyPreset = { preset ->
            if (preset.kind == PresetKind.MIC_SYNC && !micGranted) {
                pendingStartMicAfterGrant = true
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
            viewModel.applyPreset(preset)
        },
        onAutoOffChange = viewModel::setAutoOffDuration,
        onCycleAutoOff = {
            val options = FlashMode.autoOffOptionsMs
            val currentIdx = options.indexOf(state.autoOffDurationMs)
            val next = options[(currentIdx + 1) % options.size]
            viewModel.setAutoOffDuration(next)
        },
        onToggleLock = { viewModel.setControlLocked(!state.isControlLocked) },
        onOpenSettings = { showSettings = true },
        onOpenColorPicker = { showColorPicker = true },
        onOpenMorseEdit = { showMorseEdit = true },
        onOpenSoundOptions = { showSoundOptions = true },
        onOpenSequenceEdit = { showSequenceEdit = true },
        onOpenPresetManager = { showPresetManager = true },
        modifier = modifier
    )

    if (pendingStrobeWarning != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissPhotosensitiveWarning,
            title = { Text(stringResource(R.string.photo_warning_title)) },
            text = { Text(stringResource(R.string.photo_warning_message)) },
            confirmButton = {
                TextButton(onClick = viewModel::confirmPhotosensitiveWarning) {
                    Text(stringResource(R.string.photo_warning_continue))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissPhotosensitiveWarning) {
                    Text(stringResource(R.string.photo_warning_cancel))
                }
            }
        )
    }

    if (pendingSirenWarning) {
        AlertDialog(
            onDismissRequest = viewModel::dismissSirenWarning,
            title = { Text(stringResource(R.string.siren_warning_title)) },
            text = { Text(stringResource(R.string.siren_warning_message)) },
            confirmButton = {
                TextButton(onClick = viewModel::confirmSirenWarning) {
                    Text(stringResource(R.string.photo_warning_continue))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissSirenWarning) {
                    Text(stringResource(R.string.photo_warning_cancel))
                }
            }
        )
    }

    if (showColorPicker) {
        ColorPickerSheet(
            config = state.screenRgbConfig,
            onUpdateConfig = viewModel::updateScreenRgbConfig,
            onDismiss = { showColorPicker = false }
        )
    }

    if (showMorseEdit) {
        MorseEditSheet(
            state = state,
            onUpdateConfig = viewModel::updateMorseConfig,
            onDismiss = { showMorseEdit = false }
        )
    }

    if (showSoundOptions) {
        SoundOptionsSheet(
            state = state,
            hasMicPermission = micGranted,
            onRequestMicPermission = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
            onUpdateConfig = viewModel::updateMicSyncConfig,
            onDismiss = { showSoundOptions = false }
        )
    }

    if (showSequenceEdit) {
        SequenceEditSheet(
            state = state,
            draftDurationMs = draftSeqDurationMs,
            onDraftDurationChange = { draftSeqDurationMs = it },
            onAddStep = viewModel::addCustomStep,
            onRemoveStep = viewModel::removeCustomStep,
            onResetSteps = viewModel::resetCustomSteps,
            onLoopChange = viewModel::setCustomLoop,
            onDismiss = { showSequenceEdit = false }
        )
    }

    if (showPresetManager) {
        PresetManageSheet(
            presets = state.savedPresets,
            onSaveCurrent = viewModel::saveCurrentAsPreset,
            onApply = { preset ->
                if (preset.kind == PresetKind.MIC_SYNC && !micGranted) {
                    pendingStartMicAfterGrant = true
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
                viewModel.applyPreset(preset)
            },
            onRename = viewModel::renamePreset,
            onDelete = viewModel::deletePreset,
            onDismiss = { showPresetManager = false }
        )
    }

    if (showSettings) {
        SettingsBottomSheet(
            userPrefs = state.userPrefs,
            onDismiss = { showSettings = false },
            onThemeModeChange = viewModel::setThemeMode,
            onDynamicColorChange = viewModel::setDynamicColorEnabled,
            onHapticsChange = viewModel::setHapticsEnabled,
            onShakeToggleChange = viewModel::setShakeToggleEnabled,
            onVolumeToggleChange = viewModel::setVolumeToggleEnabled,
            onBatteryGuardChange = viewModel::setBatteryGuardPercent,
            onResetWarning = {
                viewModel.resetPhotosensitiveWarning()
                onShowMessage(warningResetMsg)
            }
        )
    }
}

@Composable
internal fun MainScreenContent(
    state: FlasherState,
    hasMicPermission: Boolean,
    draftSeqDurationMs: Float,
    onDraftSeqDurationChange: (Float) -> Unit,
    onTogglePower: () -> Unit,
    onSelectTab: (UiModeTab) -> Unit,
    onStrengthChange: (Int) -> Unit,
    onFrequencyPreviewChange: (Float) -> Unit,
    onFrequencyCommit: () -> Unit,
    onSelectStrobePreset: (Float) -> Unit,
    onDutyPreviewChange: (Float) -> Unit,
    onDutyCommit: () -> Unit,
    onTapTempo: () -> Unit,
    onUpdateMorseConfig: ((MorseConfig) -> MorseConfig) -> Unit,
    onUpdateScreenRgbConfig: ((ScreenRgbConfig) -> ScreenRgbConfig) -> Unit,
    onLaunchScreenRgb: () -> Unit,
    onLaunchNightVision: () -> Unit,
    onUpdateMicSyncConfig: ((MicSyncConfig) -> MicSyncConfig) -> Unit,
    onRequestMicPermission: () -> Unit,
    onAddCustomStep: (TimedStep) -> Unit,
    onCustomLoopChange: (Boolean) -> Unit,
    onApplyPreset: (SavedPreset) -> Unit,
    onAutoOffChange: (Long?) -> Unit,
    onCycleAutoOff: () -> Unit,
    onToggleLock: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenColorPicker: () -> Unit,
    onOpenMorseEdit: () -> Unit,
    onOpenSoundOptions: () -> Unit,
    onOpenSequenceEdit: () -> Unit,
    onOpenPresetManager: () -> Unit,
    modifier: Modifier = Modifier,
    onPreviewTab: (UiModeTab) -> Unit = onSelectTab
) {
    val controlsEnabled = !state.isControlLocked

    // Live full-instrument accent shifts dynamically to the actual chosen color in RGB / Sound / Night Red.
    val rgbPrimaryColor = if (state.screenRgbConfig.useKelvin) {
        Color(ColorUtils.kelvinToArgb(state.screenRgbConfig.kelvin, state.screenRgbConfig.tint))
    } else {
        Color(state.screenRgbConfig.primaryColorArgb)
    }
    // Plain color passed down so leaf composables animate locally without recomposing the full screen.
    val dialAccent = when (state.selectedTab) {
        UiModeTab.SCREEN_RGB -> if (state.screenRgbConfig.effect == ScreenRgbEffect.NIGHT_RED) {
            NightVisionRed
        } else {
            rgbPrimaryColor
        }
        UiModeTab.MIC_SYNC -> when (state.micSyncConfig.palette) {
            MicSyncPalette.NEON -> {
                val s = state.micSyncSample
                if (state.isOn && s.level > 0.05f) {
                    Color(
                        ColorUtils.packArgb(
                            255,
                            (s.lowEnergy * 255f).toInt().coerceIn(40, 255),
                            (s.midEnergy * 255f).toInt().coerceIn(40, 255),
                            (s.highEnergy * 255f).toInt().coerceIn(60, 255)
                        )
                    )
                } else {
                    MaterialTheme.colorScheme.secondary
                }
            }
            MicSyncPalette.BASS_WARM -> MaterialTheme.colorScheme.primary
            MicSyncPalette.RAINBOW -> Color(
                ColorUtils.hsvToArgb((state.micSyncSample.level * 280f + 160f) % 360f, 0.9f, 1f)
            )
            MicSyncPalette.SINGLE_COLOR -> rgbPrimaryColor
        }
        UiModeTab.STROBE -> if (state.selectedStrobeHz > FlashMode.Strobe.PHOTOSENSITIVE_WARNING_HZ) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.primary
        }
        UiModeTab.MORSE -> MaterialTheme.colorScheme.primary
        UiModeTab.SEQUENCE -> MaterialTheme.colorScheme.secondary
        UiModeTab.STEADY -> MaterialTheme.colorScheme.primary
    }

    val secondaryHaloColor = if (
        state.selectedTab == UiModeTab.SCREEN_RGB &&
        state.screenRgbConfig.effect == ScreenRgbEffect.DUAL_SPLIT
    ) {
        Color(state.screenRgbConfig.secondaryColorArgb)
    } else {
        null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        InstrumentTopBar(
            state = state,
            enabled = controlsEnabled,
            onCycleTimer = onCycleAutoOff,
            onToggleLock = onToggleLock,
            onOpenSettings = onOpenSettings
        )

        AnimatedVisibility(
            visible = state.isControlLocked,
            enter = fadeIn(tween(150)) + expandVertically(),
            exit = fadeOut(tween(110)) + shrinkVertically()
        ) {
            ControlLockBanner(onUnlock = onToggleLock)
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val containerMaxWidth = maxWidth
            val containerMaxHeight = maxHeight
            val isWide = containerMaxWidth >= 600.dp

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val leftPaneW = (containerMaxWidth - 16.dp) * 0.50f
                    val sliderTrackW = (leftPaneW * 0.105f).coerceIn(34.dp, 44.dp)
                    val sliderColW = maxOf(50.dp, sliderTrackW + 14.dp)
                    val maxDialForWidth = leftPaneW - (sliderColW * 2) - 10.dp
                    val maxDialForHeight = containerMaxHeight - 8.dp
                    val dialSize = minOf(maxDialForWidth, maxDialForHeight).coerceIn(156.dp, 320.dp)
                    val sliderH = (containerMaxHeight - 52.dp).coerceIn(124.dp, 290.dp)

                    CenterInstrumentRow(
                        state = state,
                        enabled = controlsEnabled,
                        dialAccent = dialAccent,
                        secondaryHaloColor = secondaryHaloColor,
                        dialSize = dialSize,
                        sliderHeight = sliderH,
                        sliderTrackWidth = sliderTrackW,
                        draftSeqDurationMs = draftSeqDurationMs,
                        onDraftSeqDurationChange = onDraftSeqDurationChange,
                        onSelectTab = onSelectTab,
                        onPreviewTab = onPreviewTab,
                        onTogglePower = onTogglePower,
                        onStrengthChange = onStrengthChange,
                        onAutoOffChange = onAutoOffChange,
                        onFrequencyPreviewChange = onFrequencyPreviewChange,
                        onFrequencyCommit = onFrequencyCommit,
                        onDutyPreviewChange = onDutyPreviewChange,
                        onDutyCommit = onDutyCommit,
                        onUpdateMorseConfig = onUpdateMorseConfig,
                        onUpdateScreenRgbConfig = onUpdateScreenRgbConfig,
                        onUpdateMicSyncConfig = onUpdateMicSyncConfig,
                        onCustomLoopChange = onCustomLoopChange,
                        modifier = Modifier.weight(0.50f)
                    )

                    // Right pane expands to fill height cleanly on tablets and scrolls without squishing on short phones.
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(0.50f)
                            .fillMaxHeight()
                    ) {
                        val rightPaneHeight = maxHeight
                        val rightDockInnerWidth = (maxWidth - 28.dp).coerceAtLeast(180.dp)
                        val dockMinHeight = if (rightPaneHeight >= 310.dp) {
                            (rightPaneHeight - 168.dp).coerceAtLeast(136.dp)
                        } else {
                            0.dp
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
                        ) {
                            ReadoutStrip(state = state, accentColor = dialAccent)
                            ModeBottomDock(
                                state = state,
                                hasMicPermission = hasMicPermission,
                                enabled = controlsEnabled,
                                draftSeqDurationMs = draftSeqDurationMs,
                                minHeight = dockMinHeight,
                                innerWidth = rightDockInnerWidth,
                                onSelectStrobePreset = onSelectStrobePreset,
                                onTapTempo = onTapTempo,
                                onUpdateMorseConfig = onUpdateMorseConfig,
                                onUpdateScreenRgbConfig = onUpdateScreenRgbConfig,
                                onLaunchScreenRgb = onLaunchScreenRgb,
                                onLaunchNightVision = onLaunchNightVision,
                                onUpdateMicSyncConfig = onUpdateMicSyncConfig,
                                onRequestMicPermission = onRequestMicPermission,
                                onAddCustomStep = onAddCustomStep,
                                onCustomLoopChange = onCustomLoopChange,
                                onOpenColorPicker = onOpenColorPicker,
                                onOpenMorseEdit = onOpenMorseEdit,
                                onOpenSoundOptions = onOpenSoundOptions,
                                onOpenSequenceEdit = onOpenSequenceEdit
                            )
                            SavedPresetsStrip(
                                presets = state.savedPresets,
                                enabled = controlsEnabled,
                                onApply = onApplyPreset,
                                onOpenManager = onOpenPresetManager
                            )
                        }
                    }
                }
            } else {
                // Constant slot heights across all 6 modes so the center dial never jumps or resizes on tab change.
                val readoutMinH = 96.dp
                val dockMinH = 168.dp
                val presetsEstimate = 42.dp
                val gapsEstimate = 30.dp
                val availableCenterH = (containerMaxHeight - readoutMinH - dockMinH - presetsEstimate - gapsEstimate)
                    .coerceAtLeast(180.dp)
                val sliderTrackW = (containerMaxWidth * 0.10f).coerceIn(36.dp, 46.dp)
                val sliderColW = maxOf(52.dp, sliderTrackW + 14.dp)
                val maxDialForWidth = containerMaxWidth - (sliderColW * 2) - 12.dp
                val dialSize = minOf(maxDialForWidth, availableCenterH).coerceIn(176.dp, 316.dp)
                val sliderHeight = (availableCenterH - 52.dp).coerceIn(156.dp, 300.dp)

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReadoutStrip(state = state, accentColor = dialAccent, minHeight = readoutMinH)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CenterInstrumentRow(
                            state = state,
                            enabled = controlsEnabled,
                            dialAccent = dialAccent,
                            secondaryHaloColor = secondaryHaloColor,
                            dialSize = dialSize,
                            sliderHeight = sliderHeight,
                            sliderTrackWidth = sliderTrackW,
                            draftSeqDurationMs = draftSeqDurationMs,
                            onDraftSeqDurationChange = onDraftSeqDurationChange,
                            onSelectTab = onSelectTab,
                            onPreviewTab = onPreviewTab,
                            onTogglePower = onTogglePower,
                            onStrengthChange = onStrengthChange,
                            onAutoOffChange = onAutoOffChange,
                            onFrequencyPreviewChange = onFrequencyPreviewChange,
                            onFrequencyCommit = onFrequencyCommit,
                            onDutyPreviewChange = onDutyPreviewChange,
                            onDutyCommit = onDutyCommit,
                            onUpdateMorseConfig = onUpdateMorseConfig,
                            onUpdateScreenRgbConfig = onUpdateScreenRgbConfig,
                            onUpdateMicSyncConfig = onUpdateMicSyncConfig,
                            onCustomLoopChange = onCustomLoopChange,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    ModeBottomDock(
                        state = state,
                        hasMicPermission = hasMicPermission,
                        enabled = controlsEnabled,
                        draftSeqDurationMs = draftSeqDurationMs,
                        minHeight = dockMinH,
                        innerWidth = (containerMaxWidth - 28.dp).coerceAtLeast(180.dp),
                        onSelectStrobePreset = onSelectStrobePreset,
                        onTapTempo = onTapTempo,
                        onUpdateMorseConfig = onUpdateMorseConfig,
                        onUpdateScreenRgbConfig = onUpdateScreenRgbConfig,
                        onLaunchScreenRgb = onLaunchScreenRgb,
                        onLaunchNightVision = onLaunchNightVision,
                        onUpdateMicSyncConfig = onUpdateMicSyncConfig,
                        onRequestMicPermission = onRequestMicPermission,
                        onAddCustomStep = onAddCustomStep,
                        onCustomLoopChange = onCustomLoopChange,
                        onOpenColorPicker = onOpenColorPicker,
                        onOpenMorseEdit = onOpenMorseEdit,
                        onOpenSoundOptions = onOpenSoundOptions,
                        onOpenSequenceEdit = onOpenSequenceEdit
                    )

                    SavedPresetsStrip(
                        presets = state.savedPresets,
                        enabled = controlsEnabled,
                        onApply = onApplyPreset,
                        onOpenManager = onOpenPresetManager
                    )
                }
            }
        }
    }
}

@Composable
private fun InstrumentTopBar(
    state: FlasherState,
    enabled: Boolean,
    onCycleTimer: () -> Unit,
    onToggleLock: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val isLive = state.isOn || state.isScreenRgbFullscreen || state.isNightVisionActive
    val statusText = when {
        state.hardwareState is TorchHardwareState.InUseByOtherApp -> stringResource(R.string.status_busy)
        state.hardwareState is TorchHardwareState.ThermalLimited -> stringResource(R.string.status_thermal)
        isLive -> "LIVE"
        else -> stringResource(R.string.status_off)
    }
    val targetDotColor = when {
        state.hardwareState is TorchHardwareState.InUseByOtherApp ||
            state.hardwareState is TorchHardwareState.ThermalLimited -> MaterialTheme.colorScheme.error
        isLive -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outline
    }
    val statusDotColor by animateColorAsState(
        targetValue = targetDotColor,
        animationSpec = tween(durationMillis = 150),
        label = "TopStatusDot"
    )
    val statusTextColor by animateColorAsState(
        targetValue = if (isLive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 150),
        label = "TopStatusText"
    )

    val timerText = state.autoOffRemainingMs?.let { formatCountdown(it) }
        ?: state.autoOffDurationMs?.let { "${it / 60_000L}m" }
        ?: stringResource(R.string.timer_off)
    val timerCd = stringResource(R.string.cd_timer_chip, timerText)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(statusDotColor)
                    )
                    AnimatedContent(
                        targetState = statusText,
                        transitionSpec = {
                            fadeIn(tween(120)) togetherWith fadeOut(tween(80)) using SizeTransform(clip = false)
                        },
                        label = "TopStatusLabel"
                    ) { text ->
                        Text(
                            text = text,
                            style = NumericTextStyle,
                            color = statusTextColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(999.dp))
                    .clip(RoundedCornerShape(999.dp))
                    .semantics { contentDescription = timerCd }
                    .clickable(enabled = enabled, onClick = onCycleTimer)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = timerText,
                        style = NumericTextStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }

            val lockTint by animateColorAsState(
                targetValue = if (state.isControlLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                animationSpec = tween(durationMillis = 140),
                label = "LockIconTint"
            )
            IconButton(onClick = onToggleLock) {
                Crossfade(
                    targetState = state.isControlLocked,
                    animationSpec = tween(durationMillis = 140),
                    label = "LockIcon"
                ) { locked ->
                    Icon(
                        imageVector = if (locked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                        contentDescription = stringResource(
                            if (locked) R.string.cd_unlock_controls else R.string.cd_lock_controls
                        ),
                        tint = lockTint
                    )
                }
            }
            IconButton(onClick = onOpenSettings, enabled = enabled) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.cd_open_settings)
                )
            }
        }
    }
}

@Composable
private fun ReadoutStrip(
    state: FlasherState,
    accentColor: Color,
    minHeight: Dp = 0.dp
) {
    val animatedAccent by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(durationMillis = 160),
        label = "ReadoutAccent"
    )
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            AnimatedContent(
                targetState = state.selectedTab,
                transitionSpec = {
                    fadeIn(animationSpec = tween(140)) togetherWith fadeOut(animationSpec = tween(90)) using
                        SizeTransform(clip = false)
                },
                label = "ReadoutTransition",
                modifier = Modifier.weight(1f)
            ) { tab ->
                val (title, badge, telemetry) = when (tab) {
                    UiModeTab.STEADY -> Triple(
                        stringResource(R.string.mode_steady),
                        stringResource(R.string.mode_badge_steady),
                        if (state.supportsTorchStrength) {
                            "Lvl ${state.steadyStrengthLevel}/${state.maxStrengthLevel}"
                        } else if (!state.hasFlashUnit) {
                            stringResource(R.string.status_unavailable)
                        } else {
                            "Single level LED"
                        }
                    )
                    UiModeTab.STROBE -> {
                        val m = FlashMode.Strobe(state.selectedStrobeHz, state.selectedStrobeDuty)
                        Triple(
                            stringResource(R.string.mode_strobe),
                            stringResource(R.string.mode_badge_strobe),
                            "${"%.1f".format(Locale.US, m.safeFrequencyHz)} Hz • ${m.bpm} BPM • ${(m.safeDutyCycle * 100).roundToInt()}%"
                        )
                    }
                    UiModeTab.MORSE -> {
                        val msg = state.morseConfig.message.ifBlank { "—" }
                        Triple(
                            stringResource(R.string.mode_morse),
                            stringResource(R.string.mode_badge_morse),
                            "${msg.take(10)} • ${state.morseConfig.wpm} WPM"
                        )
                    }
                    UiModeTab.SCREEN_RGB -> {
                        val info = if (state.screenRgbConfig.useKelvin) {
                            "${state.screenRgbConfig.kelvin.roundToInt()}K • ${state.screenRgbConfig.effect.name.lowercase().replaceFirstChar(Char::uppercase)}"
                        } else {
                            "${ColorUtils.toHexString(state.screenRgbConfig.primaryColorArgb)} • ${state.screenRgbConfig.effect.name.lowercase().replaceFirstChar(Char::uppercase)}"
                        }
                        Triple(
                            stringResource(R.string.mode_screen_rgb),
                            stringResource(R.string.mode_badge_rgb),
                            info
                        )
                    }
                    UiModeTab.MIC_SYNC -> Triple(
                        stringResource(R.string.mode_mic_sync),
                        stringResource(R.string.mode_badge_sound),
                        "RAM only • ${(state.micSyncConfig.sensitivity * 100).roundToInt()}% sens"
                    )
                    UiModeTab.SEQUENCE -> Triple(
                        stringResource(R.string.mode_sequence),
                        stringResource(R.string.mode_badge_seq),
                        "${state.customSteps.size} steps • ${if (state.customLoop) "Loop" else "Once"}"
                    )
                }

                val showWarning = (tab == UiModeTab.STROBE &&
                    state.selectedStrobeHz > FlashMode.Strobe.PHOTOSENSITIVE_WARNING_HZ) ||
                    (tab == UiModeTab.SCREEN_RGB && state.screenRgbConfig.effect == ScreenRgbEffect.SIREN)

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = animatedAccent.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = badge,
                                style = NumericTextStyle,
                                color = animatedAccent,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = telemetry,
                        style = NumericLargeTextStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    AnimatedVisibility(
                        visible = showWarning,
                        enter = fadeIn(tween(130)) + expandVertically(),
                        exit = fadeOut(tween(90)) + shrinkVertically()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (tab == UiModeTab.STROBE) {
                                        stringResource(R.string.strobe_warning_badge)
                                    } else {
                                        stringResource(R.string.rgb_siren_warning_badge)
                                    },
                                    style = NumericTextStyle,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Live miniature visualizer: GPU-scaled Bass/Mid/High bars + active color swatch.
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val (b1, b2, b3) = when (state.selectedTab) {
                    UiModeTab.MIC_SYNC -> Triple(
                        state.micSyncSample.lowEnergy.coerceIn(0.18f, 1f),
                        state.micSyncSample.midEnergy.coerceIn(0.18f, 1f),
                        state.micSyncSample.highEnergy.coerceIn(0.18f, 1f)
                    )
                    else -> if (state.isOn || state.isScreenRgbFullscreen) {
                        Triple(0.65f, 1f, 0.78f)
                    } else {
                        Triple(0.28f, 0.55f, 0.35f)
                    }
                }
                val barTint by animateColorAsState(
                    targetValue = if (state.isOn || state.selectedTab == UiModeTab.SCREEN_RGB) {
                        animatedAccent.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    animationSpec = tween(durationMillis = 150),
                    label = "ReadoutBarTint"
                )
                Box(
                    modifier = Modifier
                        .width(6.dp)
                        .height(26.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(animatedAccent)
                )
                listOf(b1, b2, b3).forEachIndexed { idx, frac ->
                    val animScale by animateFloatAsState(
                        targetValue = frac,
                        animationSpec = tween(durationMillis = 120),
                        label = "ReadoutBar$idx"
                    )
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(26.dp)
                            .graphicsLayer {
                                transformOrigin = TransformOrigin(0.5f, 1f)
                                scaleY = animScale
                            }
                            .clip(RoundedCornerShape(999.dp))
                            .background(barTint)
                    )
                }
            }
        }
    }
}

@Composable
private fun CenterInstrumentRow(
    state: FlasherState,
    enabled: Boolean,
    dialAccent: Color,
    secondaryHaloColor: Color?,
    dialSize: Dp,
    sliderHeight: Dp,
    draftSeqDurationMs: Float,
    onDraftSeqDurationChange: (Float) -> Unit,
    onSelectTab: (UiModeTab) -> Unit,
    onTogglePower: () -> Unit,
    onStrengthChange: (Int) -> Unit,
    onAutoOffChange: (Long?) -> Unit,
    onFrequencyPreviewChange: (Float) -> Unit,
    onFrequencyCommit: () -> Unit,
    onDutyPreviewChange: (Float) -> Unit,
    onDutyCommit: () -> Unit,
    onUpdateMorseConfig: ((MorseConfig) -> MorseConfig) -> Unit,
    onUpdateScreenRgbConfig: ((ScreenRgbConfig) -> ScreenRgbConfig) -> Unit,
    onUpdateMicSyncConfig: ((MicSyncConfig) -> MicSyncConfig) -> Unit,
    onCustomLoopChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    sliderTrackWidth: Dp = 36.dp,
    onPreviewTab: (UiModeTab) -> Unit = onSelectTab
) {
    val rainbowGradient = remember {
        (0..6).map { i -> Color(ColorUtils.hsvToArgb((i * 60f) % 360f, 1f, 1f)) }
    }
    val kelvinGradient = remember {
        listOf(
            Color(ColorUtils.kelvinToArgb(2_000f)),
            Color(ColorUtils.kelvinToArgb(3_500f)),
            Color(ColorUtils.kelvinToArgb(5_500f)),
            Color(ColorUtils.kelvinToArgb(9_000f))
        )
    }

    val isActive = state.isOn || state.isScreenRgbFullscreen
    val activeModeTab = when {
        state.activeMode is FlashMode.Steady -> UiModeTab.STEADY
        state.activeMode is FlashMode.Strobe -> UiModeTab.STROBE
        state.activeMode is FlashMode.Morse -> UiModeTab.MORSE
        state.activeMode is FlashMode.MicSync -> UiModeTab.MIC_SYNC
        state.activeMode is FlashMode.Custom -> UiModeTab.SEQUENCE
        state.isScreenRgbFullscreen -> UiModeTab.SCREEN_RGB
        else -> null
    }
    val currentHsv = remember(state.screenRgbConfig.primaryColorArgb) {
        ColorUtils.argbToHsv(state.screenRgbConfig.primaryColorArgb)
    }
    // Preserve hue across 0% saturation (white) and avoid 360° wrapping back to 0°.
    var preservedHue by rememberSaveable { mutableFloatStateOf(currentHsv.first.coerceIn(0f, 359f)) }
    LaunchedEffect(currentHsv) {
        if (currentHsv.second > 0.01f) {
            preservedHue = currentHsv.first.coerceIn(0f, 359f)
        }
    }
    val effectiveHue = if (currentHsv.second > 0.01f) currentHsv.first.coerceIn(0f, 359f) else preservedHue

    val isPulsingLit = when (state.activeMode) {
        is FlashMode.Strobe, is FlashMode.Morse, is FlashMode.Custom -> state.isTorchLit || state.morseScreenLit
        is FlashMode.MicSync -> state.micSyncSample.isBeat || state.micSyncSample.level > 0.35f
        else -> isActive
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // LEFT VERTICAL SLIDER (honest primary control per mode, smooth crossfade on rotation)
        AnimatedContent(
            targetState = state.selectedTab,
            transitionSpec = {
                fadeIn(animationSpec = tween(130)) togetherWith fadeOut(animationSpec = tween(80)) using
                    SizeTransform(clip = false)
            },
            label = "LeftSliderTransition"
        ) { tab ->
            when (tab) {
            UiModeTab.STEADY -> VerticalInstrumentSlider(
                value = if (state.supportsTorchStrength) state.steadyStrengthLevel.toFloat() else 2f,
                valueRange = 1f..state.maxStrengthLevel.coerceAtLeast(2).toFloat(),
                label = stringResource(R.string.slider_beam),
                valueText = if (state.supportsTorchStrength) {
                    "${state.steadyStrengthLevel}/${state.maxStrengthLevel}"
                } else {
                    stringResource(R.string.slider_single_level)
                },
                accessibilityLabel = stringResource(R.string.cd_strength_slider),
                enabled = enabled && state.supportsTorchStrength && state.hasFlashUnit,
                accentColor = MaterialTheme.colorScheme.primary,
                trackHeight = sliderHeight, trackWidth = sliderTrackWidth,
                onValueChange = { onStrengthChange(it.roundToInt()) }
            )

            UiModeTab.STROBE -> VerticalInstrumentSlider(
                value = state.selectedStrobeHz,
                valueRange = FlashMode.Strobe.MIN_FREQUENCY_HZ..FlashMode.Strobe.MAX_FREQUENCY_HZ,
                label = stringResource(R.string.slider_speed),
                valueText = "${"%.1f".format(Locale.US, state.selectedStrobeHz)}Hz",
                accessibilityLabel = stringResource(R.string.cd_frequency_slider),
                enabled = enabled,
                accentColor = if (state.selectedStrobeHz > 3f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                trackHeight = sliderHeight, trackWidth = sliderTrackWidth,
                onValueChange = { onFrequencyPreviewChange((it * 10f).roundToInt() / 10f) },
                onValueChangeFinished = onFrequencyCommit
            )

            UiModeTab.MORSE -> VerticalInstrumentSlider(
                value = state.morseConfig.wpm.toFloat(),
                valueRange = MorseEncoder.MIN_WPM.toFloat()..MorseEncoder.MAX_WPM.toFloat(),
                label = stringResource(R.string.slider_wpm),
                valueText = "${state.morseConfig.wpm}",
                accessibilityLabel = stringResource(R.string.slider_wpm),
                enabled = enabled,
                accentColor = MaterialTheme.colorScheme.primary,
                trackHeight = sliderHeight, trackWidth = sliderTrackWidth,
                onValueChange = { raw -> onUpdateMorseConfig { it.copy(wpm = raw.roundToInt()) } }
            )

            UiModeTab.SCREEN_RGB -> {
                if (state.screenRgbConfig.useKelvin) {
                    val kelvinCol = Color(ColorUtils.kelvinToArgb(state.screenRgbConfig.kelvin))
                    VerticalInstrumentSlider(
                        value = state.screenRgbConfig.kelvin,
                        valueRange = ColorUtils.MIN_KELVIN..ColorUtils.MAX_KELVIN,
                        label = stringResource(R.string.slider_warmth),
                        valueText = "${(state.screenRgbConfig.kelvin / 100f).roundToInt() * 100}K",
                        accessibilityLabel = stringResource(R.string.slider_warmth),
                        enabled = enabled,
                        accentColor = kelvinCol,
                        thumbColor = kelvinCol,
                        trackGradient = kelvinGradient,
                        trackHeight = sliderHeight, trackWidth = sliderTrackWidth,
                        onValueChange = { k -> onUpdateScreenRgbConfig { it.copy(useKelvin = true, kelvin = k) } }
                    )
                } else {
                    val hueCol = Color(ColorUtils.hsvToArgb(effectiveHue, 1f, 1f))
                    VerticalInstrumentSlider(
                        value = effectiveHue,
                        valueRange = 0f..359f,
                        label = stringResource(R.string.slider_hue),
                        valueText = "${effectiveHue.roundToInt()}°",
                        accessibilityLabel = stringResource(R.string.slider_hue),
                        enabled = enabled,
                        accentColor = hueCol,
                        thumbColor = Color(state.screenRgbConfig.primaryColorArgb),
                        trackGradient = rainbowGradient,
                        trackHeight = sliderHeight, trackWidth = sliderTrackWidth,
                        onValueChange = { raw ->
                            val safeHue = raw.coerceIn(0f, 359f)
                            preservedHue = safeHue
                            onUpdateScreenRgbConfig {
                                it.copy(
                                    useKelvin = false,
                                    primaryColorArgb = ColorUtils.hsvToArgb(
                                        safeHue,
                                        currentHsv.second.coerceAtLeast(0.15f),
                                        1f
                                    )
                                )
                            }
                        }
                    )
                }
            }

            UiModeTab.MIC_SYNC -> VerticalInstrumentSlider(
                value = state.micSyncConfig.sensitivity,
                valueRange = 0.1f..1f,
                label = stringResource(R.string.slider_sens),
                valueText = "${(state.micSyncConfig.sensitivity * 100).roundToInt()}%",
                accessibilityLabel = stringResource(R.string.slider_sens),
                enabled = enabled,
                accentColor = MaterialTheme.colorScheme.secondary,
                trackHeight = sliderHeight, trackWidth = sliderTrackWidth,
                onValueChange = { v -> onUpdateMicSyncConfig { it.copy(sensitivity = v) } }
            )

            UiModeTab.SEQUENCE -> {
                val roundedMs = ((draftSeqDurationMs / 50f).roundToLong() * 50L).coerceIn(
                    CustomPattern.MIN_STEP_DURATION_MS,
                    CustomPattern.MAX_STEP_DURATION_MS
                )
                VerticalInstrumentSlider(
                    value = draftSeqDurationMs,
                    valueRange = CustomPattern.MIN_STEP_DURATION_MS.toFloat()..CustomPattern.MAX_STEP_DURATION_MS.toFloat(),
                    label = stringResource(R.string.slider_step),
                    valueText = if (roundedMs >= 1_000L) "${"%.1f".format(Locale.US, roundedMs / 1_000f)}s" else "${roundedMs}ms",
                    accessibilityLabel = stringResource(R.string.slider_step),
                    enabled = enabled,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    trackHeight = sliderHeight, trackWidth = sliderTrackWidth,
                    onValueChange = onDraftSeqDurationChange
                )
            }
            }
        }

        // CENTER POLAR ROTARY DIAL + POWER CORE
        RotaryModeDial(
            selectedTab = state.selectedTab,
            activeModeTab = activeModeTab,
            isOn = isActive,
            isPulsingLit = isPulsingLit,
            accentColor = dialAccent,
            secondaryHaloColor = secondaryHaloColor,
            dialSize = dialSize,
            enabled = enabled,
            hapticsEnabled = state.userPrefs.hapticsEnabled,
            onSelectTab = onSelectTab,
            onPreviewTab = onPreviewTab,
            onTogglePower = onTogglePower
        )

        // RIGHT VERTICAL SLIDER (honest secondary control per mode, smooth crossfade on rotation)
        AnimatedContent(
            targetState = state.selectedTab,
            transitionSpec = {
                fadeIn(animationSpec = tween(130)) togetherWith fadeOut(animationSpec = tween(80)) using
                    SizeTransform(clip = false)
            },
            label = "RightSliderTransition"
        ) { tab ->
            when (tab) {
            UiModeTab.STEADY -> {
                val timerMin = (state.autoOffDurationMs ?: 0L) / 60_000L
                VerticalInstrumentSlider(
                    value = timerMin.toFloat().coerceIn(0f, 30f),
                    valueRange = 0f..30f,
                    label = stringResource(R.string.slider_timer),
                    valueText = if (timerMin == 0L) stringResource(R.string.timer_off) else "${timerMin}m",
                    accessibilityLabel = stringResource(R.string.timer_label),
                    enabled = enabled,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    trackHeight = sliderHeight, trackWidth = sliderTrackWidth,
                    onValueChange = { raw ->
                        val mins = raw.roundToLong()
                        onAutoOffChange(if (mins <= 0L) null else mins * 60_000L)
                    }
                )
            }

            UiModeTab.STROBE -> VerticalInstrumentSlider(
                value = state.selectedStrobeDuty,
                valueRange = FlashMode.Strobe.MIN_DUTY_CYCLE..FlashMode.Strobe.MAX_DUTY_CYCLE,
                label = stringResource(R.string.slider_duty),
                valueText = "${(state.selectedStrobeDuty * 100).roundToInt()}%",
                accessibilityLabel = stringResource(R.string.cd_duty_slider),
                enabled = enabled,
                accentColor = MaterialTheme.colorScheme.secondary,
                trackHeight = sliderHeight, trackWidth = sliderTrackWidth,
                onValueChange = onDutyPreviewChange,
                onValueChangeFinished = onDutyCommit
            )

            UiModeTab.MORSE -> VerticalInstrumentSlider(
                value = (state.morseConfig.loopPauseMs / 1_000f).coerceIn(1f, 10f),
                valueRange = 1f..10f,
                label = stringResource(R.string.slider_pause),
                valueText = "${(state.morseConfig.loopPauseMs / 1_000f).roundToInt()}s",
                accessibilityLabel = stringResource(R.string.slider_pause),
                enabled = enabled,
                accentColor = MaterialTheme.colorScheme.secondary,
                trackHeight = sliderHeight, trackWidth = sliderTrackWidth,
                onValueChange = { secs -> onUpdateMorseConfig { it.copy(loopPauseMs = secs.roundToInt() * 1_000L) } }
            )

            UiModeTab.SCREEN_RGB -> {
                if (state.screenRgbConfig.useKelvin) {
                    VerticalInstrumentSlider(
                        value = state.screenRgbConfig.tint,
                        valueRange = -1f..1f,
                        label = stringResource(R.string.slider_tint),
                        valueText = when {
                            state.screenRgbConfig.tint < -0.1f -> "G"
                            state.screenRgbConfig.tint > 0.1f -> "M"
                            else -> "0"
                        },
                        accessibilityLabel = stringResource(R.string.rgb_tint_label),
                        enabled = enabled,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        trackGradient = listOf(Color(0xFF8CFF9E), Color.White, Color(0xFFFF8CF2)),
                        trackHeight = sliderHeight, trackWidth = sliderTrackWidth,
                        onValueChange = { t -> onUpdateScreenRgbConfig { it.copy(useKelvin = true, tint = t) } }
                    )
                } else {
                    val fullHue = Color(ColorUtils.hsvToArgb(effectiveHue, 1f, 1f))
                    VerticalInstrumentSlider(
                        value = currentHsv.second,
                        valueRange = 0f..1f,
                        label = stringResource(R.string.slider_sat),
                        valueText = "${(currentHsv.second * 100).roundToInt()}%",
                        accessibilityLabel = stringResource(R.string.slider_sat),
                        enabled = enabled,
                        accentColor = fullHue,
                        thumbColor = Color(state.screenRgbConfig.primaryColorArgb),
                        trackGradient = listOf(Color.White, fullHue),
                        trackHeight = sliderHeight, trackWidth = sliderTrackWidth,
                        onValueChange = { s ->
                            onUpdateScreenRgbConfig {
                                it.copy(useKelvin = false, primaryColorArgb = ColorUtils.hsvToArgb(effectiveHue, s, 1f))
                            }
                        }
                    )
                }
            }

            UiModeTab.MIC_SYNC -> VerticalInstrumentSlider(
                value = state.micSyncConfig.threshold,
                valueRange = 0.05f..0.9f,
                label = stringResource(R.string.slider_thresh),
                valueText = "${(state.micSyncConfig.threshold * 100).roundToInt()}%",
                accessibilityLabel = stringResource(R.string.slider_thresh),
                enabled = enabled,
                accentColor = MaterialTheme.colorScheme.primary,
                trackHeight = sliderHeight, trackWidth = sliderTrackWidth,
                onValueChange = { v -> onUpdateMicSyncConfig { it.copy(threshold = v) } }
            )

            UiModeTab.SEQUENCE -> VerticalInstrumentSlider(
                value = state.customSteps.size.toFloat(),
                valueRange = 1f..CustomPattern.MAX_STEPS.toFloat(),
                label = stringResource(R.string.slider_steps),
                valueText = "${state.customSteps.size}/${CustomPattern.MAX_STEPS}",
                accessibilityLabel = stringResource(R.string.slider_steps),
                enabled = false,
                accentColor = MaterialTheme.colorScheme.primary,
                trackHeight = sliderHeight, trackWidth = sliderTrackWidth,
                onValueChange = {}
            )
        }
        }
    }
}

@Composable
private fun ModeBottomDock(
    state: FlasherState,
    hasMicPermission: Boolean,
    enabled: Boolean,
    draftSeqDurationMs: Float,
    onSelectStrobePreset: (Float) -> Unit,
    onTapTempo: () -> Unit,
    onUpdateMorseConfig: ((MorseConfig) -> MorseConfig) -> Unit,
    onUpdateScreenRgbConfig: ((ScreenRgbConfig) -> ScreenRgbConfig) -> Unit,
    onLaunchScreenRgb: () -> Unit,
    onLaunchNightVision: () -> Unit,
    onUpdateMicSyncConfig: ((MicSyncConfig) -> MicSyncConfig) -> Unit,
    onRequestMicPermission: () -> Unit,
    onAddCustomStep: (TimedStep) -> Unit,
    onCustomLoopChange: (Boolean) -> Unit,
    onOpenColorPicker: () -> Unit,
    onOpenMorseEdit: () -> Unit,
    onOpenSoundOptions: () -> Unit,
    onOpenSequenceEdit: () -> Unit,
    minHeight: Dp = 0.dp,
    innerWidth: Dp = 0.dp
) {
    val haptics = LocalHapticFeedback.current

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
    ) {
        AnimatedContent(
            targetState = state.selectedTab,
            transitionSpec = {
                fadeIn(animationSpec = tween(120)) togetherWith fadeOut(animationSpec = tween(70)) using
                    SizeTransform(clip = false)
            },
            label = "ModeDockTransition"
        ) { tab ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
            ) {
                when (tab) {
                UiModeTab.STEADY -> {
                    Text(
                        text = if (state.supportsTorchStrength) {
                            stringResource(R.string.steady_strength_value, state.steadyStrengthLevel, state.maxStrengthLevel)
                        } else {
                            stringResource(R.string.steady_single_level_note)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                    DockActionPill(
                        text = stringResource(R.string.rgb_effect_night_red),
                        icon = Icons.Filled.NightlightRound,
                        tint = NightVisionRed,
                        enabled = enabled,
                        onClick = onLaunchNightVision,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                UiModeTab.STROBE -> {
                    FlexPillStrip(
                        items = FlashMode.strobePresets,
                        minItemWidth = 54.dp,
                        spacing = 6.dp,
                        knownWidth = innerWidth
                    ) { preset, itemModifier ->
                        val selected = abs(state.selectedStrobeHz - preset.frequencyHz) < 0.08f
                        val text = if (preset.frequencyHz % 1f == 0f) {
                            "${preset.frequencyHz.toInt()} Hz"
                        } else {
                            "${preset.frequencyHz} Hz"
                        }
                        DockPill(
                            text = text,
                            selected = selected,
                            enabled = enabled,
                            onClick = { onSelectStrobePreset(preset.frequencyHz) },
                            modifier = itemModifier
                        )
                    }
                    DockActionPill(
                        text = stringResource(R.string.strobe_tap_tempo),
                        icon = Icons.Filled.TouchApp,
                        enabled = enabled,
                        onClick = {
                            if (state.userPrefs.hapticsEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onTapTempo()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                UiModeTab.MORSE -> {
                    val preview = remember(state.morseConfig.message) {
                        MorseEncoder.encodeToPreview(state.morseConfig.message)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = preview.morseText.ifEmpty { stringResource(R.string.morse_preview_empty) },
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        DockActionPill(
                            text = stringResource(R.string.action_edit_message),
                            icon = Icons.Filled.Edit,
                            enabled = enabled,
                            onClick = onOpenMorseEdit
                        )
                    }
                    FlexPillStrip(
                        items = MorseEncoder.builtInPresets,
                        minItemWidth = 58.dp,
                        spacing = 6.dp,
                        knownWidth = innerWidth
                    ) { (label, msg), itemModifier ->
                        DockPill(
                            text = label,
                            selected = state.morseConfig.message.equals(msg, ignoreCase = true),
                            enabled = enabled,
                            onClick = { onUpdateMorseConfig { it.copy(message = msg) } },
                            modifier = itemModifier
                        )
                    }
                }

                UiModeTab.SCREEN_RGB -> {
                    // Flex color swatches without BoxWithConstraints subcomposition overhead when width is known.
                    val wheelCd = stringResource(R.string.cd_open_color_picker)
                    val swatchRowContent: @Composable (Dp) -> Unit = { availW ->
                        val totalItems = 1 + quickSwatches.size
                        val spacing = 6.dp
                        val candidateSize = (availW - spacing * (totalItems - 1)) / totalItems
                        val fitsFlex = candidateSize >= 28.dp
                        val swatchSize = if (fitsFlex) candidateSize.coerceAtMost(40.dp) else 36.dp

                        val swatchRowModifier = if (fitsFlex) {
                            Modifier.fillMaxWidth()
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        }
                        Row(
                            modifier = swatchRowModifier,
                            horizontalArrangement = if (fitsFlex) {
                                Arrangement.SpaceBetween
                            } else {
                                Arrangement.spacedBy(8.dp)
                            },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(swatchSize)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                    .semantics { contentDescription = wheelCd }
                                    .clickable(enabled = enabled, onClick = onOpenColorPicker),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size((swatchSize * 0.5f).coerceIn(16.dp, 22.dp))
                                )
                            }

                            quickSwatches.forEach { swatch ->
                                val isSelected = if (swatch.useKelvin) {
                                    state.screenRgbConfig.useKelvin && abs(state.screenRgbConfig.kelvin - swatch.kelvin) < 250f
                                } else {
                                    !state.screenRgbConfig.useKelvin && state.screenRgbConfig.primaryColorArgb == swatch.argb
                                }
                                val borderWidth by animateDpAsState(
                                    targetValue = if (isSelected) 2.5.dp else 1.dp,
                                    animationSpec = tween(durationMillis = 120),
                                    label = "SwatchBorderW"
                                )
                                val borderColor by animateColorAsState(
                                    targetValue = if (isSelected) Color.White else MaterialTheme.colorScheme.outlineVariant,
                                    animationSpec = tween(durationMillis = 120),
                                    label = "SwatchBorderC"
                                )
                                val cd = stringResource(R.string.cd_color_swatch, swatch.name)
                                Box(
                                    modifier = Modifier
                                        .size(swatchSize)
                                        .clip(CircleShape)
                                        .background(Color(swatch.argb))
                                        .border(
                                            width = borderWidth,
                                            color = borderColor,
                                            shape = CircleShape
                                        )
                                        .semantics { contentDescription = cd }
                                        .clickable(enabled = enabled) {
                                            onUpdateScreenRgbConfig {
                                                if (swatch.useKelvin) {
                                                    it.copy(useKelvin = true, kelvin = swatch.kelvin, effect = ScreenRgbEffect.SOLID)
                                                } else {
                                                    it.copy(useKelvin = false, primaryColorArgb = swatch.argb)
                                                }
                                            }
                                        }
                                )
                            }
                        }
                    }
                    if (innerWidth > 0.dp) {
                        swatchRowContent(innerWidth)
                    } else {
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            swatchRowContent(maxWidth)
                        }
                    }

                    FlexPillStrip(
                        items = ScreenRgbEffect.entries,
                        minItemWidth = 76.dp,
                        spacing = 6.dp,
                        knownWidth = innerWidth
                    ) { effect, itemModifier ->
                        val label = when (effect) {
                            ScreenRgbEffect.SOLID -> stringResource(R.string.rgb_effect_solid)
                            ScreenRgbEffect.BREATHING -> stringResource(R.string.rgb_effect_breathing)
                            ScreenRgbEffect.RAINBOW -> stringResource(R.string.rgb_effect_rainbow)
                            ScreenRgbEffect.CANDLE_FLICKER -> stringResource(R.string.rgb_effect_candle)
                            ScreenRgbEffect.SIREN -> stringResource(R.string.rgb_effect_siren)
                            ScreenRgbEffect.DUAL_SPLIT -> stringResource(R.string.rgb_effect_dual_split)
                            ScreenRgbEffect.NIGHT_RED -> stringResource(R.string.rgb_effect_night_red)
                        }
                        DockPill(
                            text = label,
                            selected = state.screenRgbConfig.effect == effect,
                            enabled = enabled,
                            onClick = { onUpdateScreenRgbConfig { it.copy(effect = effect) } },
                            modifier = itemModifier
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DockActionPill(
                            text = stringResource(R.string.action_edit_color),
                            icon = Icons.Filled.Palette,
                            enabled = enabled,
                            onClick = onOpenColorPicker,
                            modifier = Modifier.weight(1f)
                        )
                        DockActionPill(
                            text = stringResource(R.string.action_fullscreen),
                            icon = Icons.Filled.OpenInFull,
                            enabled = enabled,
                            onClick = onLaunchScreenRgb,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                UiModeTab.MIC_SYNC -> {
                    FlexPillStrip(
                        items = OutputTarget.entries,
                        minItemWidth = 68.dp,
                        spacing = 8.dp,
                        knownWidth = innerWidth
                    ) { target, itemModifier ->
                        val allowed = state.hasFlashUnit || target == OutputTarget.SCREEN
                        val label = when (target) {
                            OutputTarget.TORCH -> stringResource(R.string.target_torch)
                            OutputTarget.SCREEN -> stringResource(R.string.target_screen)
                            OutputTarget.BOTH -> stringResource(R.string.target_both)
                        }
                        DockPill(
                            text = label,
                            selected = state.micSyncConfig.target == target,
                            enabled = enabled && allowed,
                            onClick = { onUpdateMicSyncConfig { it.copy(target = target) } },
                            modifier = itemModifier
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!hasMicPermission) {
                            DockActionPill(
                                text = stringResource(R.string.permission_allow),
                                enabled = enabled,
                                onClick = onRequestMicPermission,
                                modifier = Modifier.weight(1f)
                            )
                        } else if (state.micSyncConfig.target != OutputTarget.TORCH) {
                            DockActionPill(
                                text = stringResource(R.string.action_fullscreen),
                                icon = Icons.Filled.OpenInFull,
                                tint = MaterialTheme.colorScheme.secondary,
                                enabled = enabled,
                                onClick = onLaunchScreenRgb,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        DockActionPill(
                            text = stringResource(R.string.action_sound_options),
                            icon = Icons.Filled.Tune,
                            enabled = enabled,
                            onClick = onOpenSoundOptions,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                UiModeTab.SEQUENCE -> {
                    val roundedMs = ((draftSeqDurationMs / 50f).roundToLong() * 50L).coerceIn(
                        CustomPattern.MIN_STEP_DURATION_MS,
                        CustomPattern.MAX_STEP_DURATION_MS
                    )
                    FlexPillStrip(
                        items = state.customSteps,
                        minItemWidth = 78.dp,
                        spacing = 8.dp,
                        knownWidth = innerWidth
                    ) { step, itemModifier ->
                        DockPill(
                            text = "${if (step.isOn) "ON" else "OFF"} ${step.durationMs}ms",
                            selected = step.isOn,
                            enabled = false,
                            onClick = {},
                            modifier = itemModifier
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DockActionPill(
                            text = stringResource(R.string.sequence_add_on),
                            enabled = enabled && state.customSteps.size < CustomPattern.MAX_STEPS,
                            onClick = { onAddCustomStep(TimedStep(isOn = true, durationMs = roundedMs)) },
                            modifier = Modifier.weight(1f)
                        )
                        DockActionPill(
                            text = stringResource(R.string.sequence_add_off),
                            enabled = enabled && state.customSteps.size < CustomPattern.MAX_STEPS,
                            onClick = { onAddCustomStep(TimedStep(isOn = false, durationMs = roundedMs)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DockPill(
                            text = stringResource(
                                R.string.action_loop_state,
                                stringResource(if (state.customLoop) R.string.flasher_state_on else R.string.flasher_state_off)
                            ),
                            selected = state.customLoop,
                            enabled = enabled,
                            onClick = { onCustomLoopChange(!state.customLoop) },
                            modifier = Modifier.weight(1f)
                        )
                        DockActionPill(
                            text = stringResource(R.string.action_edit_steps),
                            icon = Icons.Filled.Edit,
                            enabled = enabled,
                            onClick = onOpenSequenceEdit,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun SavedPresetsStrip(
    presets: List<SavedPreset>,
    enabled: Boolean,
    onApply: (SavedPreset) -> Unit,
    onOpenManager: () -> Unit
) {
    // Keep Manage compact so presets (e.g. Bike 3Hz, SOS, Warm 3200K) flex-fill 100% width cleanly.
    val manageCd = stringResource(R.string.action_manage_presets)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .size(38.dp)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                .clip(CircleShape)
                .semantics { contentDescription = manageCd }
                .clickable(enabled = enabled, onClick = onOpenManager)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.BookmarkAdd,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        FlexPillStrip(
            items = presets,
            minItemWidth = 74.dp,
            spacing = 6.dp,
            modifier = Modifier.weight(1f)
        ) { preset, itemModifier ->
            DockPill(
                text = preset.name,
                selected = false,
                enabled = enabled,
                onClick = { onApply(preset) },
                modifier = itemModifier
            )
        }
    }
}

/**
 * Flex-scaling strip: distributes items evenly across 100% of available width when they fit;
 * falls back seamlessly to horizontal scrolling with consistent min item widths when narrow.
 */
@Composable
private fun <T> FlexPillStrip(
    items: List<T>,
    minItemWidth: Dp,
    spacing: Dp = 8.dp,
    modifier: Modifier = Modifier,
    knownWidth: Dp = 0.dp,
    content: @Composable (item: T, modifier: Modifier) -> Unit
) {
    val renderRow: @Composable (Dp) -> Unit = { availW ->
        val totalGaps = spacing * (items.size - 1).coerceAtLeast(0)
        val fitsAllFlex = items.isNotEmpty() && (availW - totalGaps) / items.size >= minItemWidth
        if (fitsAllFlex) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    content(item, Modifier.weight(1f))
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    content(item, Modifier.widthIn(min = minItemWidth))
                }
            }
        }
    }
    if (knownWidth > 0.dp) {
        Box(modifier = modifier.fillMaxWidth()) { renderRow(knownWidth) }
    } else {
        BoxWithConstraints(modifier = modifier.fillMaxWidth()) { renderRow(maxWidth) }
    }
}

@Composable
private fun DockPill(
    text: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = tween(durationMillis = 120),
        label = "DockPillBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        animationSpec = tween(durationMillis = 120),
        label = "DockPillBorder"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(durationMillis = 120),
        label = "DockPillText"
    )
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        modifier = modifier
            .heightIn(min = 38.dp)
            .border(
                width = 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(999.dp)
            )
            .clip(RoundedCornerShape(999.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DockActionPill(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .heightIn(min = 38.dp)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatCountdown(remainingMs: Long): String {
    val totalSeconds = (remainingMs / 1_000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

@Preview(showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun MainScreenDialDarkPreview() {
    AppTheme(themeMode = ThemeMode.DARK) {
        Surface(color = MaterialTheme.colorScheme.background) {
            MainScreenContent(
                state = FlasherState(
                    activeMode = FlashMode.Strobe(frequencyHz = 4.0f),
                    selectedTab = UiModeTab.STROBE,
                    selectedStrobeHz = 4.0f,
                    isTorchLit = true,
                    savedPresets = listOf(
                        SavedPreset("1", "Bike 3Hz", PresetKind.STROBE, strobeHz = 3f),
                        SavedPreset("2", "SOS", PresetKind.MORSE)
                    )
                ),
                hasMicPermission = true,
                draftSeqDurationMs = 250f,
                onDraftSeqDurationChange = {},
                onTogglePower = {},
                onSelectTab = {},
                onStrengthChange = {},
                onFrequencyPreviewChange = {},
                onFrequencyCommit = {},
                onSelectStrobePreset = {},
                onDutyPreviewChange = {},
                onDutyCommit = {},
                onTapTempo = {},
                onUpdateMorseConfig = {},
                onUpdateScreenRgbConfig = {},
                onLaunchScreenRgb = {},
                onLaunchNightVision = {},
                onUpdateMicSyncConfig = {},
                onRequestMicPermission = {},
                onAddCustomStep = {},
                onCustomLoopChange = {},
                onApplyPreset = {},
                onAutoOffChange = {},
                onCycleAutoOff = {},
                onToggleLock = {},
                onOpenSettings = {},
                onOpenColorPicker = {},
                onOpenMorseEdit = {},
                onOpenSoundOptions = {},
                onOpenSequenceEdit = {},
                onOpenPresetManager = {}
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 820, heightDp = 380)
@Composable
private fun MainScreenDialRgbLandscapePreview() {
    AppTheme(themeMode = ThemeMode.DARK) {
        Surface(color = MaterialTheme.colorScheme.background) {
            MainScreenContent(
                state = FlasherState(
                    selectedTab = UiModeTab.SCREEN_RGB,
                    screenRgbConfig = ScreenRgbConfig(
                        effect = ScreenRgbEffect.SIREN,
                        primaryColorArgb = ColorUtils.hsvToArgb(200f, 0.9f, 1f)
                    ),
                    savedPresets = listOf(
                        SavedPreset("1", "Bike 3Hz", PresetKind.STROBE, strobeHz = 3f),
                        SavedPreset("2", "Warm 3200K", PresetKind.SCREEN_RGB, rgbUseKelvin = true, rgbKelvin = 3200f)
                    )
                ),
                hasMicPermission = true,
                draftSeqDurationMs = 250f,
                onDraftSeqDurationChange = {},
                onTogglePower = {},
                onSelectTab = {},
                onStrengthChange = {},
                onFrequencyPreviewChange = {},
                onFrequencyCommit = {},
                onSelectStrobePreset = {},
                onDutyPreviewChange = {},
                onDutyCommit = {},
                onTapTempo = {},
                onUpdateMorseConfig = {},
                onUpdateScreenRgbConfig = {},
                onLaunchScreenRgb = {},
                onLaunchNightVision = {},
                onUpdateMicSyncConfig = {},
                onRequestMicPermission = {},
                onAddCustomStep = {},
                onCustomLoopChange = {},
                onApplyPreset = {},
                onAutoOffChange = {},
                onCycleAutoOff = {},
                onToggleLock = {},
                onOpenSettings = {},
                onOpenColorPicker = {},
                onOpenMorseEdit = {},
                onOpenSoundOptions = {},
                onOpenSequenceEdit = {},
                onOpenPresetManager = {}
            )
        }
    }
}
