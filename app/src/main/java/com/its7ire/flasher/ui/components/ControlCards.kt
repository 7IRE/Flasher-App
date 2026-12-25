package com.its7ire.flasher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.its7ire.flasher.R
import com.its7ire.flasher.domain.FlashMode
import com.its7ire.flasher.domain.FlasherState
import com.its7ire.flasher.ui.theme.NightVisionRed
import com.its7ire.flasher.ui.theme.NumericTextStyle
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun SteadyControlCard(
    state: FlasherState,
    onStrengthChange: (Int) -> Unit,
    onOpenNightVision: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val strengthCd = stringResource(R.string.cd_strength_slider)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.steady_controls_title),
                    style = MaterialTheme.typography.titleMedium
                )
                if (state.supportsTorchStrength) {
                    Text(
                        text = stringResource(
                            R.string.steady_strength_value,
                            state.steadyStrengthLevel,
                            state.maxStrengthLevel
                        ),
                        style = NumericTextStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (state.supportsTorchStrength) {
                Slider(
                    value = state.steadyStrengthLevel.toFloat(),
                    onValueChange = { onStrengthChange(it.roundToInt()) },
                    valueRange = 1f..state.maxStrengthLevel.toFloat(),
                    steps = (state.maxStrengthLevel - 2).coerceAtLeast(0),
                    enabled = enabled && state.hasFlashUnit,
                    modifier = Modifier.semantics { contentDescription = strengthCd }
                )
            } else {
                Text(
                    text = stringResource(R.string.steady_single_level_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onOpenNightVision,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Filled.NightlightRound,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.steady_open_night_vision))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StrobeControlCard(
    state: FlasherState,
    onFrequencyChange: (Float) -> Unit,
    onSelectPreset: (Float) -> Unit,
    onDutyCycleChange: (Float) -> Unit,
    onTapTempo: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var showDutySlider by remember { mutableStateOf(false) }

    val strobeModel = FlashMode.Strobe(
        frequencyHz = state.selectedStrobeHz,
        dutyCycle = state.selectedStrobeDuty
    )
    val freqCd = stringResource(R.string.cd_frequency_slider)
    val dutyCd = stringResource(R.string.cd_duty_slider)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.strobe_controls_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(
                            R.string.strobe_frequency_readout,
                            strobeModel.safeFrequencyHz,
                            strobeModel.bpm
                        ),
                        style = NumericTextStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (strobeModel.isPhotosensitiveRisk) {
                    AssistChip(
                        onClick = {},
                        label = {
                            Text(
                                text = stringResource(R.string.strobe_warning_badge),
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            labelColor = MaterialTheme.colorScheme.onErrorContainer,
                            leadingIconContentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        border = null
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Slider(
                value = state.selectedStrobeHz,
                onValueChange = { raw ->
                    val snapped = (raw * 10f).roundToInt() / 10f
                    onFrequencyChange(snapped)
                },
                valueRange = FlashMode.Strobe.MIN_FREQUENCY_HZ..FlashMode.Strobe.MAX_FREQUENCY_HZ,
                enabled = enabled,
                modifier = Modifier.semantics { contentDescription = freqCd }
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FlashMode.strobePresets.forEach { preset ->
                    val isSelected = abs(state.selectedStrobeHz - preset.frequencyHz) < 0.08f
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectPreset(preset.frequencyHz) },
                        enabled = enabled,
                        label = {
                            Text(
                                text = "${preset.label} ${formatHz(preset.frequencyHz)}",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        if (state.userPrefs.hapticsEnabled) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onTapTempo()
                    },
                    enabled = enabled
                ) {
                    Icon(
                        imageVector = Icons.Filled.TouchApp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.strobe_tap_tempo))
                }

                TextButton(
                    onClick = { showDutySlider = !showDutySlider },
                    enabled = enabled
                ) {
                    Text(text = stringResource(R.string.strobe_advanced_toggle))
                }
            }

            AnimatedVisibility(visible = showDutySlider) {
                Column(modifier = Modifier.padding(top = 6.dp)) {
                    Text(
                        text = stringResource(
                            R.string.strobe_duty_cycle_label,
                            (state.selectedStrobeDuty * 100).roundToInt()
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = state.selectedStrobeDuty,
                        onValueChange = onDutyCycleChange,
                        valueRange = FlashMode.Strobe.MIN_DUTY_CYCLE..FlashMode.Strobe.MAX_DUTY_CYCLE,
                        enabled = enabled,
                        modifier = Modifier.semantics { contentDescription = dutyCd }
                    )
                }
            }
        }
    }
}

@Composable
fun NightVisionControlCard(
    state: FlasherState,
    onBrightnessChange: (Float) -> Unit,
    onLaunchNightVision: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val sliderCd = stringResource(R.string.cd_night_brightness_slider)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = stringResource(R.string.night_vision_title),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.night_vision_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(
                    R.string.night_vision_brightness,
                    (state.nightVisionBrightness * 200).roundToInt().coerceIn(10, 100)
                ),
                style = NumericTextStyle,
                color = NightVisionRed
            )
            Slider(
                value = state.nightVisionBrightness,
                onValueChange = onBrightnessChange,
                valueRange = 0.05f..0.5f,
                enabled = enabled,
                colors = SliderDefaults.colors(
                    thumbColor = NightVisionRed,
                    activeTrackColor = NightVisionRed
                ),
                modifier = Modifier.semantics { contentDescription = sliderCd }
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onLaunchNightVision,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Filled.NightlightRound,
                    contentDescription = null,
                    tint = NightVisionRed,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.night_vision_launch))
            }
        }
    }
}

private fun formatHz(hz: Float): String {
    return if (hz % 1f == 0f) "${hz.toInt()}Hz" else "${hz}Hz"
}
