package com.its7ire.flasher.ui.screen

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.its7ire.flasher.R
import com.its7ire.flasher.domain.FlashMode
import com.its7ire.flasher.domain.FlasherState
import com.its7ire.flasher.domain.ThemeMode
import com.its7ire.flasher.domain.TorchHardwareState
import com.its7ire.flasher.domain.UiModeTab
import com.its7ire.flasher.ui.components.ControlLockBanner
import com.its7ire.flasher.ui.components.GlowingPowerButton
import com.its7ire.flasher.ui.components.NightVisionControlCard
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
    var askedNotifications by rememberSaveable { mutableStateOf(false) }
    var notificationsGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> notificationsGranted = granted }
    )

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
        showNotificationBanner = !notificationsGranted &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            askedNotifications,
        onTogglePower = {
            if (!state.isOn && state.selectedTab != UiModeTab.NIGHT_RED) {
                requestNotificationsIfNeeded()
            }
            viewModel.togglePower()
        },
        onSelectTab = viewModel::selectTab,
        onStrengthChange = viewModel::setSteadyStrengthLevel,
        onFrequencyChange = { hz -> viewModel.setStrobeFrequency(hz, activateIfOff = false) },
        onSelectPreset = { hz ->
            requestNotificationsIfNeeded()
            viewModel.setStrobeFrequency(hz, activateIfOff = true)
        },
        onDutyCycleChange = viewModel::setStrobeDutyCycle,
        onTapTempo = { viewModel.recordTapTempo(SystemClock.elapsedRealtime()) },
        onNightBrightnessChange = viewModel::setNightVisionBrightness,
        onLaunchNightVision = { viewModel.setNightVisionActive(true) },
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

    if (showSettings) {
        SettingsBottomSheet(
            userPrefs = state.userPrefs,
            onDismiss = { showSettings = false },
            onThemeModeChange = viewModel::setThemeMode,
            onDynamicColorChange = viewModel::setDynamicColorEnabled,
            onHapticsChange = viewModel::setHapticsEnabled,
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
    showNotificationBanner: Boolean,
    onTogglePower: () -> Unit,
    onSelectTab: (UiModeTab) -> Unit,
    onStrengthChange: (Int) -> Unit,
    onFrequencyChange: (Float) -> Unit,
    onSelectPreset: (Float) -> Unit,
    onDutyCycleChange: (Float) -> Unit,
    onTapTempo: () -> Unit,
    onNightBrightnessChange: (Float) -> Unit,
    onLaunchNightVision: () -> Unit,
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
                            .weight(0.45f)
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
                            .weight(0.55f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Spacer(modifier = Modifier.height(4.dp))
                        ControlsPanel(
                            state = state,
                            controlsEnabled = controlsEnabled,
                            showNotificationBanner = showNotificationBanner,
                            onSelectTab = onSelectTab,
                            onStrengthChange = onStrengthChange,
                            onFrequencyChange = onFrequencyChange,
                            onSelectPreset = onSelectPreset,
                            onDutyCycleChange = onDutyCycleChange,
                            onTapTempo = onTapTempo,
                            onNightBrightnessChange = onNightBrightnessChange,
                            onLaunchNightVision = onLaunchNightVision,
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
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Spacer(modifier = Modifier.height(4.dp))
                    HeroPowerSection(
                        state = state,
                        enabled = controlsEnabled,
                        onTogglePower = onTogglePower
                    )
                    ControlsPanel(
                        state = state,
                        controlsEnabled = controlsEnabled,
                        showNotificationBanner = showNotificationBanner,
                        onSelectTab = onSelectTab,
                        onStrengthChange = onStrengthChange,
                        onFrequencyChange = onFrequencyChange,
                        onSelectPreset = onSelectPreset,
                        onDutyCycleChange = onDutyCycleChange,
                        onTapTempo = onTapTempo,
                        onNightBrightnessChange = onNightBrightnessChange,
                        onLaunchNightVision = onLaunchNightVision,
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
        state.isOn -> MaterialTheme.colorScheme.primaryContainer
        state.hardwareState is TorchHardwareState.InUseByOtherApp ||
            state.hardwareState is TorchHardwareState.ThermalLimited -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val pillTextColor = when {
        state.isNightVisionActive -> NightVisionRed
        state.isOn -> MaterialTheme.colorScheme.onPrimaryContainer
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
            fontWeight = FontWeight.Bold
        )

        Surface(
            shape = RoundedCornerShape(50),
            color = pillColor
        ) {
            Text(
                text = statusText,
                style = NumericTextStyle,
                color = pillTextColor,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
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
    val isNightTab = state.selectedTab == UiModeTab.NIGHT_RED
    val isActive = if (isNightTab) state.isNightVisionActive else state.isOn
    val isPulsingLit = when (state.activeMode) {
        is FlashMode.Strobe -> state.isTorchLit
        else -> isActive
    }
    val accent = if (isNightTab) NightVisionRed else MaterialTheme.colorScheme.primary
    val caption = when {
        isNightTab && state.isNightVisionActive -> stringResource(R.string.power_hint_night_open)
        isActive -> stringResource(R.string.power_hint_off)
        else -> stringResource(R.string.power_hint_on)
    }

    GlowingPowerButton(
        isOn = isActive,
        isPulsingLit = isPulsingLit,
        accentColor = accent,
        enabled = enabled,
        hapticsEnabled = state.userPrefs.hapticsEnabled,
        onClick = onTogglePower,
        icon = if (isNightTab) Icons.Filled.NightlightRound else Icons.Filled.PowerSettingsNew,
        contentDescription = stringResource(R.string.cd_power_button),
        caption = caption
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ControlsPanel(
    state: FlasherState,
    controlsEnabled: Boolean,
    showNotificationBanner: Boolean,
    onSelectTab: (UiModeTab) -> Unit,
    onStrengthChange: (Int) -> Unit,
    onFrequencyChange: (Float) -> Unit,
    onSelectPreset: (Float) -> Unit,
    onDutyCycleChange: (Float) -> Unit,
    onTapTempo: () -> Unit,
    onNightBrightnessChange: (Float) -> Unit,
    onLaunchNightVision: () -> Unit,
    onAutoOffChange: (Long?) -> Unit,
    onRequestNotifications: () -> Unit
) {
    val tabs = UiModeTab.entries

    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        tabs.forEachIndexed { index, tab ->
            val label = when (tab) {
                UiModeTab.STEADY -> stringResource(R.string.mode_steady)
                UiModeTab.STROBE -> stringResource(R.string.mode_strobe)
                UiModeTab.NIGHT_RED -> stringResource(R.string.mode_night_red)
            }
            val icon = when (tab) {
                UiModeTab.STEADY -> Icons.Filled.FlashlightOn
                UiModeTab.STROBE -> Icons.Filled.Bolt
                UiModeTab.NIGHT_RED -> Icons.Filled.NightlightRound
            }
            val selected = state.selectedTab == tab

            SegmentedButton(
                selected = selected,
                enabled = controlsEnabled,
                onClick = { onSelectTab(tab) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                icon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                label = { Text(label, maxLines = 1) },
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
            onFrequencyChange = onFrequencyChange,
            onSelectPreset = onSelectPreset,
            onDutyCycleChange = onDutyCycleChange,
            onTapTempo = onTapTempo,
            enabled = controlsEnabled
        )

        UiModeTab.NIGHT_RED -> NightVisionControlCard(
            state = state,
            onBrightnessChange = onNightBrightnessChange,
            onLaunchNightVision = onLaunchNightVision,
            enabled = controlsEnabled
        )
    }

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
                    activeMode = FlashMode.Strobe(frequencyHz = 4.0f),
                    selectedTab = UiModeTab.STROBE,
                    selectedStrobeHz = 4.0f,
                    isTorchLit = true,
                    autoOffDurationMs = 5 * 60_000L,
                    autoOffRemainingMs = 4 * 60_000L + 12_000L
                ),
                showNotificationBanner = false,
                onTogglePower = {},
                onSelectTab = {},
                onStrengthChange = {},
                onFrequencyChange = {},
                onSelectPreset = {},
                onDutyCycleChange = {},
                onTapTempo = {},
                onNightBrightnessChange = {},
                onLaunchNightVision = {},
                onAutoOffChange = {},
                onToggleLock = {},
                onOpenSettings = {},
                onRequestNotifications = {}
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 820)
@Composable
private fun MainScreenLightPreview() {
    AppTheme(themeMode = ThemeMode.LIGHT) {
        Surface(color = MaterialTheme.colorScheme.background) {
            MainScreenContent(
                state = FlasherState(
                    activeMode = FlashMode.Steady(),
                    selectedTab = UiModeTab.STEADY,
                    maxStrengthLevel = 5,
                    steadyStrengthLevel = 3,
                    isTorchLit = true
                ),
                showNotificationBanner = false,
                onTogglePower = {},
                onSelectTab = {},
                onStrengthChange = {},
                onFrequencyChange = {},
                onSelectPreset = {},
                onDutyCycleChange = {},
                onTapTempo = {},
                onNightBrightnessChange = {},
                onLaunchNightVision = {},
                onAutoOffChange = {},
                onToggleLock = {},
                onOpenSettings = {},
                onRequestNotifications = {}
            )
        }
    }
}
