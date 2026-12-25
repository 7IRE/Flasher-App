package com.its7ire.flasher.ui.screen

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Looks3
import androidx.compose.material.icons.filled.Looks4
import androidx.compose.material.icons.filled.Looks5
import androidx.compose.material.icons.filled.Looks6
import androidx.compose.material.icons.filled.LooksOne
import androidx.compose.material.icons.filled.LooksTwo
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.its7ire.flasher.R
import com.its7ire.flasher.domain.FlashMode
import com.its7ire.flasher.domain.FlasherState
import com.its7ire.flasher.ui.components.GlowingPowerButton
import com.its7ire.flasher.ui.theme.AppTheme
import com.its7ire.flasher.ui.viewmodel.FlashViewModel
import kotlin.math.abs

/**
 * Stateful entry composable for Phase 1.
 *
 * Service lifecycle is intentionally driven by [FlashViewModel] -> [FlasherController],
 * never by Compose [LaunchedEffect]. (Full OLED visual redesign lands in Phase 2 / Spec 002.)
 */
@Composable
fun MainScreen(
    viewModel: FlashViewModel,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var askedNotificationPermission by rememberSaveable { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* Optional permission: app works regardless. */ }
    )

    LaunchedEffect(state.lastError) {
        val error = state.lastError ?: return@LaunchedEffect
        onShowMessage(error)
        viewModel.dismissError()
    }

    val requestNotificationsIfNeeded = {
        if (!askedNotificationPermission &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                askedNotificationPermission = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    MainScreenContent(
        state = state,
        onTogglePower = {
            if (!state.isOn) requestNotificationsIfNeeded()
            viewModel.togglePower()
        },
        onSelectSteady = {
            requestNotificationsIfNeeded()
            viewModel.setSteadyMode()
        },
        onSelectStrobeHz = { hz ->
            requestNotificationsIfNeeded()
            viewModel.setStrobeFrequency(hz)
        },
        modifier = modifier
    )
}

@Composable
internal fun MainScreenContent(
    state: FlasherState,
    onTogglePower: () -> Unit,
    onSelectSteady: () -> Unit,
    onSelectStrobeHz: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val presetIcons = listOf(
        Icons.Filled.LooksOne,
        Icons.Filled.LooksTwo,
        Icons.Filled.Looks3,
        Icons.Filled.Looks4,
        Icons.Filled.Looks5,
        Icons.Filled.Looks6
    )

    val activeStrobeHz = (state.activeMode as? FlashMode.Strobe)?.safeFrequencyHz
    val isSteadyActive = state.activeMode is FlashMode.Steady

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            GlowingPowerButton(
                isOn = state.isOn,
                onClick = onTogglePower,
                icon = Icons.Filled.PowerSettingsNew,
                contentDescription = stringResource(R.string.cd_power_button)
            )
        }

        FilterChip(
            selected = isSteadyActive,
            onClick = onSelectSteady,
            label = { Text(text = stringResource(R.string.cd_steady_mode)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.FlashlightOn,
                    contentDescription = null
                )
            }
        )

        FlashMode.strobePresets.chunked(2).forEachIndexed { rowIndex, rowPresets ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                rowPresets.forEachIndexed { colIndex, preset ->
                    val index = rowIndex * 2 + colIndex
                    val isSelected = activeStrobeHz != null &&
                        abs(activeStrobeHz - preset.frequencyHz) < 0.01f
                    GlowingPowerButton(
                        isOn = isSelected,
                        onClick = { onSelectStrobeHz(preset.frequencyHz) },
                        icon = presetIcons[index],
                        contentDescription = stringResource(
                            R.string.cd_strobe_preset,
                            preset.label,
                            preset.frequencyHz
                        ),
                        stateText = stringResource(
                            if (isSelected) R.string.state_selected else R.string.state_not_selected
                        )
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MainScreenPreview() {
    AppTheme(darkTheme = true, dynamicColor = false) {
        MainScreenContent(
            state = FlasherState(activeMode = FlashMode.Steady, isTorchLit = true),
            onTogglePower = {},
            onSelectSteady = {},
            onSelectStrobeHz = {}
        )
    }
}
