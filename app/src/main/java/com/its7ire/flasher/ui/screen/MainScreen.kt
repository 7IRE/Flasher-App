package com.its7ire.flasher.ui.screen

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sos
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.its7ire.flasher.R
import com.its7ire.flasher.domain.FlashMode
import com.its7ire.flasher.domain.FlasherState
import com.its7ire.flasher.domain.MicSyncConfig
import com.its7ire.flasher.domain.MorseConfig
import com.its7ire.flasher.domain.SavedPreset
import com.its7ire.flasher.domain.ScreenRgbConfig
import com.its7ire.flasher.domain.ThemeMode
import com.its7ire.flasher.domain.TimedStep
import com.its7ire.flasher.domain.TorchHardwareState
import com.its7ire.flasher.domain.UiModeTab
import com.its7ire.flasher.ui.components.ControlLockBanner
import com.its7ire.flasher.ui.components.GlowingPowerButton
import com.its7ire.flasher.ui.components.MicSyncControlCard
import com.its7ire.flasher.ui.components.MorseControlCard
import com.its7ire.flasher.ui.components.SavedPresetsBar
import com.its7ire.flasher.ui.components.ScreenRgbControlCard
import com.its7ire.flasher.ui.components.SequenceControlCard
import com.its7ire.flasher.ui.components.SettingsBottomSheet
import com.its7ire.flasher.ui.components.SteadyControlCard
import com.its7ire.flasher.ui.components.StrobeControlCard
import com.its7ire.flasher.ui.theme.AppTheme
import com.its7ire.flasher.ui.theme.NightVisionRed
import com.its7ire.flasher.ui.theme.NumericTextStyle
import com.its7ire.flasher.ui.viewmodel.FlashViewModel
import java.util.Locale

@Composable
fun MainScreen(
    viewModel: FlashViewModel,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingWarning by viewModel.pendingPhotosensitiveMode.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showSavePresetDialog by rememberSaveable { mutableStateOf(false) }
    var presetNameDraft by rememberSaveable { mutableStateOf("") }
    var askedNotifications by rememberSaveable { mutableStateOf(false) }
    var pendingStartMicAfterGrant by rememberSaveable { mutableStateOf(false) }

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
        showNotificationBanner = !notificationsGranted &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            askedNotifications,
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
        onSelectTab = viewModel::selectTab,
        onStrengthChange = viewModel::setSteadyStrengthLevel,
        onFrequencyPreviewChange = viewModel::previewStrobeFrequency,
        onFrequencyCommit = viewModel::commitStrobeFrequency,
        onSelectPreset = { hz ->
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
        onAddCustomStep = viewModel::addCustomStep,
        onRemoveCustomStep = viewModel::removeCustomStep,
        onResetCustomSteps = viewModel::resetCustomSteps,
        onCustomLoopChange = viewModel::setCustomLoop,
        onRequestMicPermission = {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        },
        onApplySavedPreset = { preset ->
            if (preset.kind == com.its7ire.flasher.domain.PresetKind.MIC_SYNC && !micGranted) {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
            viewModel.applyPreset(preset)
        },
        onDeleteSavedPreset = viewModel::deletePreset,
        onOpenSavePresetDialog = {
            presetNameDraft = ""
            showSavePresetDialog = true
        },
        onAutoOffChange = viewModel::setAutoOffDuration,
        onToggleLock = { viewModel.setControlLocked(!state.isControlLocked) },
        onOpenSettings = { showSettings = true },
        onRequestNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        modifier = modifier
    )

    if (pendingWarning != null) {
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

    if (showSavePresetDialog) {
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            title = { Text(stringResource(R.string.presets_dialog_title)) },
            text = {
                OutlinedTextField(
                    value = presetNameDraft,
                    onValueChange = { presetNameDraft = it.take(32) },
                    label = { Text(stringResource(R.string.presets_name_label)) },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    enabled = presetNameDraft.isNotBlank(),
                    onClick = {
                        viewModel.saveCurrentAsPreset(presetNameDraft)
                        showSavePresetDialog = false
                    }
                ) {
                    Text(stringResource(R.string.presets_confirm_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSavePresetDialog = false }) {
                    Text(stringResource(R.string.presets_cancel))
                }
            }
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
    showNotificationBanner: Boolean,
    onTogglePower: () -> Unit,
    onSelectTab: (UiModeTab) -> Unit,
    onStrengthChange: (Int) -> Unit,
    onFrequencyPreviewChange: (Float) -> Unit,
    onFrequencyCommit: () -> Unit,
    onSelectPreset: (Float) -> Unit,
    onDutyPreviewChange: (Float) -> Unit,
    onDutyCommit: () -> Unit,
    onTapTempo: () -> Unit,
    onUpdateMorseConfig: ((MorseConfig) -> MorseConfig) -> Unit,
    onUpdateScreenRgbConfig: ((ScreenRgbConfig) -> ScreenRgbConfig) -> Unit,
    onLaunchScreenRgb: () -> Unit,
    onLaunchNightVision: () -> Unit,
    onUpdateMicSyncConfig: ((MicSyncConfig) -> MicSyncConfig) -> Unit,
    onAddCustomStep: (TimedStep) -> Unit,
    onRemoveCustomStep: (Int) -> Unit,
    onResetCustomSteps: () -> Unit,
    onCustomLoopChange: (Boolean) -> Unit,
    onRequestMicPermission: () -> Unit,
    onApplySavedPreset: (SavedPreset) -> Unit,
    onDeleteSavedPreset: (String) -> Unit,
    onOpenSavePresetDialog: () -> Unit,
    onAutoOffChange: (Long?) -> Unit,
    onToggleLock: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    val controlsEnabled = !state.isControlLocked

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        TopStatusBar(
            state = state,
            onToggleLock = onToggleLock,
            onOpenSettings = onOpenSettings
        )

        if (state.isControlLocked) {
            Spacer(modifier = Modifier.height(8.dp))
            ControlLockBanner(onUnlock = onToggleLock)
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val isWide = maxWidth >= 600.dp

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.42f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        HeroPowerSection(
                            state = state,
                            enabled = controlsEnabled,
                            onTogglePower = onTogglePower
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Spacer(modifier = Modifier.height(4.dp))
                        ControlsPanel(
                            state = state,
                            hasMicPermission = hasMicPermission,
                            controlsEnabled = controlsEnabled,
                            showNotificationBanner = showNotificationBanner,
                            onSelectTab = onSelectTab,
                            onStrengthChange = onStrengthChange,
                            onFrequencyPreviewChange = onFrequencyPreviewChange,
                            onFrequencyCommit = onFrequencyCommit,
                            onSelectPreset = onSelectPreset,
                            onDutyPreviewChange = onDutyPreviewChange,
                            onDutyCommit = onDutyCommit,
                            onTapTempo = onTapTempo,
                            onUpdateMorseConfig = onUpdateMorseConfig,
                            onUpdateScreenRgbConfig = onUpdateScreenRgbConfig,
                            onLaunchScreenRgb = onLaunchScreenRgb,
                            onLaunchNightVision = onLaunchNightVision,
                            onUpdateMicSyncConfig = onUpdateMicSyncConfig,
                            onAddCustomStep = onAddCustomStep,
                            onRemoveCustomStep = onRemoveCustomStep,
                            onResetCustomSteps = onResetCustomSteps,
                            onCustomLoopChange = onCustomLoopChange,
                            onRequestMicPermission = onRequestMicPermission,
                            onApplySavedPreset = onApplySavedPreset,
                            onDeleteSavedPreset = onDeleteSavedPreset,
                            onOpenSavePresetDialog = onOpenSavePresetDialog,
                            onAutoOffChange = onAutoOffChange,
                            onRequestNotifications = onRequestNotifications
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Spacer(modifier = Modifier.height(2.dp))
                    HeroPowerSection(
                        state = state,
                        enabled = controlsEnabled,
                        onTogglePower = onTogglePower
                    )
                    ControlsPanel(
                        state = state,
                        hasMicPermission = hasMicPermission,
                        controlsEnabled = controlsEnabled,
                        showNotificationBanner = showNotificationBanner,
                        onSelectTab = onSelectTab,
                        onStrengthChange = onStrengthChange,
                        onFrequencyPreviewChange = onFrequencyPreviewChange,
                        onFrequencyCommit = onFrequencyCommit,
                        onSelectPreset = onSelectPreset,
                        onDutyPreviewChange = onDutyPreviewChange,
                        onDutyCommit = onDutyCommit,
                        onTapTempo = onTapTempo,
                        onUpdateMorseConfig = onUpdateMorseConfig,
                        onUpdateScreenRgbConfig = onUpdateScreenRgbConfig,
                        onLaunchScreenRgb = onLaunchScreenRgb,
                        onLaunchNightVision = onLaunchNightVision,
                        onUpdateMicSyncConfig = onUpdateMicSyncConfig,
                        onAddCustomStep = onAddCustomStep,
                        onRemoveCustomStep = onRemoveCustomStep,
                        onResetCustomSteps = onResetCustomSteps,
                        onCustomLoopChange = onCustomLoopChange,
                        onRequestMicPermission = onRequestMicPermission,
                        onApplySavedPreset = onApplySavedPreset,
                        onDeleteSavedPreset = onDeleteSavedPreset,
                        onOpenSavePresetDialog = onOpenSavePresetDialog,
                        onAutoOffChange = onAutoOffChange,
                        onRequestNotifications = onRequestNotifications
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun TopStatusBar(
    state: FlasherState,
    onToggleLock: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val statusText = when {
        state.isNightVisionActive -> stringResource(R.string.status_night_red)
        state.isScreenRgbFullscreen -> stringResource(R.string.status_screen_rgb)
        state.activeMode is FlashMode.MicSync -> stringResource(R.string.status_mic_sync)
        state.activeMode is FlashMode.Custom -> stringResource(R.string.status_sequence)
        state.activeMode is FlashMode.Morse -> stringResource(R.string.status_morse)
        state.activeMode is FlashMode.Strobe -> stringResource(
            R.string.status_strobe,
            state.activeMode.safeFrequencyHz
        )
        state.activeMode is FlashMode.Steady -> stringResource(R.string.status_steady)
        state.hardwareState is TorchHardwareState.InUseByOtherApp -> stringResource(R.string.status_busy)
        state.hardwareState is TorchHardwareState.Unavailable -> stringResource(R.string.status_unavailable)
        state.hardwareState is TorchHardwareState.ThermalLimited -> stringResource(R.string.status_thermal)
        else -> stringResource(R.string.status_off)
    }

    val pillColor = when {
        state.isNightVisionActive -> NightVisionRed.copy(alpha = 0.25f)
        state.isOn || state.isScreenRgbFullscreen -> MaterialTheme.colorScheme.primaryContainer
        state.hardwareState is TorchHardwareState.InUseByOtherApp ||
            state.hardwareState is TorchHardwareState.ThermalLimited -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val pillTextColor = when {
        state.isNightVisionActive -> NightVisionRed
        state.isOn || state.isScreenRgbFullscreen -> MaterialTheme.colorScheme.onPrimaryContainer
        state.hardwareState is TorchHardwareState.InUseByOtherApp ||
            state.hardwareState is TorchHardwareState.ThermalLimited -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Surface(
            shape = RoundedCornerShape(50),
            color = pillColor,
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(horizontal = 8.dp)
        ) {
            Text(
                text = statusText,
                style = NumericTextStyle,
                color = pillTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onToggleLock,
                modifier = Modifier.semantics { role = Role.Button }
            ) {
                Icon(
                    imageVector = if (state.isControlLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                    contentDescription = stringResource(
                        if (state.isControlLocked) R.string.cd_unlock_controls else R.string.cd_lock_controls
                    )
                )
            }
            IconButton(
                onClick = onOpenSettings,
                enabled = !state.isControlLocked
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.cd_open_settings)
                )
            }
        }
    }
}

@Composable
private fun HeroPowerSection(
    state: FlasherState,
    enabled: Boolean,
    onTogglePower: () -> Unit
) {
    val isRgbTab = state.selectedTab == UiModeTab.SCREEN_RGB
    val isActive = state.isOn || state.isScreenRgbFullscreen
    val isPulsingLit = when (state.activeMode) {
        is FlashMode.Strobe, is FlashMode.Morse, is FlashMode.Custom -> state.isTorchLit || state.morseScreenLit
        is FlashMode.MicSync -> state.micSyncSample.isBeat || state.micSyncSample.level > 0.35f
        else -> isActive
    }
    val heroIcon = when {
        state.isOn -> Icons.Filled.PowerSettingsNew
        state.selectedTab == UiModeTab.SCREEN_RGB -> Icons.Filled.Palette
        state.selectedTab == UiModeTab.MIC_SYNC -> Icons.Filled.GraphicEq
        else -> Icons.Filled.PowerSettingsNew
    }
    val caption = when {
        isActive -> stringResource(R.string.power_hint_off)
        isRgbTab -> stringResource(R.string.power_hint_screen_open)
        else -> stringResource(R.string.power_hint_on)
    }

    GlowingPowerButton(
        isOn = isActive,
        isPulsingLit = isPulsingLit,
        enabled = enabled,
        hapticsEnabled = state.userPrefs.hapticsEnabled,
        onClick = onTogglePower,
        icon = heroIcon,
        contentDescription = stringResource(R.string.cd_power_button),
        caption = caption,
        size = 196.dp
    )
}

@Composable
private fun ControlsPanel(
    state: FlasherState,
    hasMicPermission: Boolean,
    controlsEnabled: Boolean,
    showNotificationBanner: Boolean,
    onSelectTab: (UiModeTab) -> Unit,
    onStrengthChange: (Int) -> Unit,
    onFrequencyPreviewChange: (Float) -> Unit,
    onFrequencyCommit: () -> Unit,
    onSelectPreset: (Float) -> Unit,
    onDutyPreviewChange: (Float) -> Unit,
    onDutyCommit: () -> Unit,
    onTapTempo: () -> Unit,
    onUpdateMorseConfig: ((MorseConfig) -> MorseConfig) -> Unit,
    onUpdateScreenRgbConfig: ((ScreenRgbConfig) -> ScreenRgbConfig) -> Unit,
    onLaunchScreenRgb: () -> Unit,
    onLaunchNightVision: () -> Unit,
    onUpdateMicSyncConfig: ((MicSyncConfig) -> MicSyncConfig) -> Unit,
    onAddCustomStep: (TimedStep) -> Unit,
    onRemoveCustomStep: (Int) -> Unit,
    onResetCustomSteps: () -> Unit,
    onCustomLoopChange: (Boolean) -> Unit,
    onRequestMicPermission: () -> Unit,
    onApplySavedPreset: (SavedPreset) -> Unit,
    onDeleteSavedPreset: (String) -> Unit,
    onOpenSavePresetDialog: () -> Unit,
    onAutoOffChange: (Long?) -> Unit,
    onRequestNotifications: () -> Unit
) {
    // Auto-scrolling mode strip keeps active tab visible after shortcuts/presets.
    val tabListState = rememberLazyListState()
    LaunchedEffect(state.selectedTab) {
        tabListState.animateScrollToItem(state.selectedTab.ordinal)
    }

    LazyRow(
        state = tabListState,
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(UiModeTab.entries) { tab ->
            val label = when (tab) {
                UiModeTab.STEADY -> stringResource(R.string.mode_steady)
                UiModeTab.STROBE -> stringResource(R.string.mode_strobe)
                UiModeTab.MORSE -> stringResource(R.string.mode_morse)
                UiModeTab.SCREEN_RGB -> stringResource(R.string.mode_screen_rgb)
                UiModeTab.MIC_SYNC -> stringResource(R.string.mode_mic_sync)
                UiModeTab.SEQUENCE -> stringResource(R.string.mode_sequence)
            }
            val icon = when (tab) {
                UiModeTab.STEADY -> Icons.Filled.FlashlightOn
                UiModeTab.STROBE -> Icons.Filled.Bolt
                UiModeTab.MORSE -> Icons.Filled.Sos
                UiModeTab.SCREEN_RGB -> Icons.Filled.Palette
                UiModeTab.MIC_SYNC -> Icons.Filled.GraphicEq
                UiModeTab.SEQUENCE -> Icons.Filled.Tune
            }
            FilterChip(
                selected = state.selectedTab == tab,
                enabled = controlsEnabled,
                onClick = { onSelectTab(tab) },
                leadingIcon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                label = { Text(label) },
                modifier = Modifier.semantics { contentDescription = label }
            )
        }
    }

    when (state.selectedTab) {
        UiModeTab.STEADY -> SteadyControlCard(
            state = state,
            onStrengthChange = onStrengthChange,
            onOpenNightVision = onLaunchNightVision,
            enabled = controlsEnabled
        )

        UiModeTab.STROBE -> StrobeControlCard(
            state = state,
            onFrequencyPreviewChange = onFrequencyPreviewChange,
            onFrequencyCommit = onFrequencyCommit,
            onSelectPreset = onSelectPreset,
            onDutyPreviewChange = onDutyPreviewChange,
            onDutyCommit = onDutyCommit,
            onTapTempo = onTapTempo,
            enabled = controlsEnabled
        )

        UiModeTab.MORSE -> MorseControlCard(
            state = state,
            onUpdateConfig = onUpdateMorseConfig,
            enabled = controlsEnabled
        )

        UiModeTab.SCREEN_RGB -> ScreenRgbControlCard(
            state = state,
            onUpdateConfig = onUpdateScreenRgbConfig,
            onLaunchFullscreen = onLaunchScreenRgb,
            enabled = controlsEnabled
        )

        UiModeTab.MIC_SYNC -> MicSyncControlCard(
            state = state,
            hasMicPermission = hasMicPermission,
            onRequestMicPermission = onRequestMicPermission,
            onUpdateConfig = onUpdateMicSyncConfig,
            onOpenScreenRgb = onLaunchScreenRgb,
            enabled = controlsEnabled
        )

        UiModeTab.SEQUENCE -> SequenceControlCard(
            state = state,
            onAddStep = onAddCustomStep,
            onRemoveStep = onRemoveCustomStep,
            onResetSteps = onResetCustomSteps,
            onLoopChange = onCustomLoopChange,
            enabled = controlsEnabled
        )
    }

    SavedPresetsBar(
        presets = state.savedPresets,
        enabled = controlsEnabled,
        onApply = onApplySavedPreset,
        onDelete = onDeleteSavedPreset,
        onOpenSaveDialog = onOpenSavePresetDialog
    )

    // Auto-Off Timer Bar
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.timer_label),
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                val remaining = state.autoOffRemainingMs
                if (remaining != null && remaining > 0L) {
                    Text(
                        text = stringResource(R.string.timer_remaining, formatCountdown(remaining)),
                        style = NumericTextStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlashMode.autoOffOptionsMs.forEach { optionMs ->
                    val label = if (optionMs == null) {
                        stringResource(R.string.timer_off)
                    } else {
                        stringResource(R.string.timer_minutes, (optionMs / 60_000L).toInt())
                    }
                    FilterChip(
                        selected = state.autoOffDurationMs == optionMs,
                        enabled = controlsEnabled,
                        onClick = { onAutoOffChange(optionMs) },
                        label = { Text(label) }
                    )
                }
            }
        }
    }

    if (showNotificationBanner) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.secondaryContainer
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.permission_notifications_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = stringResource(R.string.permission_notifications_body),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
                TextButton(onClick = onRequestNotifications) {
                    Text(stringResource(R.string.permission_allow))
                }
            }
        }
    }
}

private fun formatCountdown(remainingMs: Long): String {
    val totalSeconds = (remainingMs / 1_000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

@Preview(showBackground = true, widthDp = 390, heightDp = 820)
@Composable
private fun MainScreenDarkPreview() {
    AppTheme(themeMode = ThemeMode.DARK) {
        Surface(color = MaterialTheme.colorScheme.background) {
            MainScreenContent(
                state = FlasherState(
                    activeMode = FlashMode.Morse(),
                    selectedTab = UiModeTab.MORSE,
                    isTorchLit = true
                ),
                hasMicPermission = true,
                showNotificationBanner = false,
                onTogglePower = {},
                onSelectTab = {},
                onStrengthChange = {},
                onFrequencyPreviewChange = {},
                onFrequencyCommit = {},
                onSelectPreset = {},
                onDutyPreviewChange = {},
                onDutyCommit = {},
                onTapTempo = {},
                onUpdateMorseConfig = {},
                onUpdateScreenRgbConfig = {},
                onLaunchScreenRgb = {},
                onLaunchNightVision = {},
                onUpdateMicSyncConfig = {},
                onAddCustomStep = {},
                onRemoveCustomStep = {},
                onResetCustomSteps = {},
                onCustomLoopChange = {},
                onRequestMicPermission = {},
                onApplySavedPreset = {},
                onDeleteSavedPreset = {},
                onOpenSavePresetDialog = {},
                onAutoOffChange = {},
                onToggleLock = {},
                onOpenSettings = {},
                onRequestNotifications = {}
            )
        }
    }
}
