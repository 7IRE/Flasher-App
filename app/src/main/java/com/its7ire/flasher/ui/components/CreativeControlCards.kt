package com.its7ire.flasher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.its7ire.flasher.R
import com.its7ire.flasher.data.morse.MorseEncoder
import com.its7ire.flasher.domain.ColorUtils
import com.its7ire.flasher.domain.FlasherState
import com.its7ire.flasher.domain.MicSyncConfig
import com.its7ire.flasher.domain.MicSyncPalette
import com.its7ire.flasher.domain.MorseConfig
import com.its7ire.flasher.domain.OutputTarget
import com.its7ire.flasher.domain.SavedPreset
import com.its7ire.flasher.domain.ScreenRgbConfig
import com.its7ire.flasher.domain.ScreenRgbEffect
import com.its7ire.flasher.ui.theme.NumericTextStyle
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MorseControlCard(
    state: FlasherState,
    onUpdateConfig: ((MorseConfig) -> MorseConfig) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val config = state.morseConfig
    val preview = remember(config.message) { MorseEncoder.encodeToPreview(config.message) }
    val unitMs = remember(config.wpm) { MorseEncoder.unitDurationMs(config.wpm) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = stringResource(R.string.morse_controls_title),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = config.message,
                onValueChange = { raw ->
                    onUpdateConfig { it.copy(message = raw.take(MorseEncoder.MAX_MESSAGE_LENGTH)) }
                },
                label = { Text(stringResource(R.string.morse_message_label)) },
                placeholder = { Text(stringResource(R.string.morse_message_hint)) },
                supportingText = {
                    Text(
                        stringResource(
                            R.string.morse_char_count,
                            config.message.length,
                            MorseEncoder.MAX_MESSAGE_LENGTH
                        )
                    )
                },
                singleLine = true,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MorseEncoder.builtInPresets.forEach { (label, msg) ->
                    FilterChip(
                        selected = config.message.equals(msg, ignoreCase = true),
                        enabled = enabled,
                        onClick = { onUpdateConfig { it.copy(message = msg) } },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = preview.morseText.ifEmpty { stringResource(R.string.morse_preview_empty) },
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    state.morseActiveStep?.let { step ->
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(
                                R.string.morse_active_char,
                                step.character.toString(),
                                step.symbol?.toString() ?: ""
                            ),
                            style = NumericTextStyle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (preview.unsupportedChars.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(
                                R.string.morse_unsupported_warning,
                                preview.unsupportedChars.joinToString(" ")
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.morse_wpm_label, config.wpm, unitMs),
                style = NumericTextStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = config.wpm.toFloat(),
                onValueChange = { raw -> onUpdateConfig { it.copy(wpm = raw.roundToInt()) } },
                valueRange = MorseEncoder.MIN_WPM.toFloat()..MorseEncoder.MAX_WPM.toFloat(),
                enabled = enabled
            )
            if (config.wpm > MorseEncoder.HIGH_WPM_TORCH_WARNING && config.target != OutputTarget.SCREEN) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.morse_high_wpm_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            OutputTargetRow(
                selected = config.target,
                hasFlashUnit = state.hasFlashUnit,
                enabled = enabled,
                onSelect = { target -> onUpdateConfig { it.copy(target = target) } }
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.morse_loop_label), style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = config.loop,
                    enabled = enabled,
                    onCheckedChange = { checked -> onUpdateConfig { it.copy(loop = checked) } }
                )
            }

            if (config.loop) {
                Text(
                    text = stringResource(R.string.morse_pause_label, config.loopPauseMs / 1_000f),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = (config.loopPauseMs / 1_000f).coerceIn(1f, 10f),
                    onValueChange = { secs ->
                        onUpdateConfig { it.copy(loopPauseMs = (secs.roundToInt() * 1_000L)) }
                    },
                    valueRange = 1f..10f,
                    enabled = enabled
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.morse_farnsworth_label), style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = config.farnsworthEnabled,
                    enabled = enabled,
                    onCheckedChange = { checked -> onUpdateConfig { it.copy(farnsworthEnabled = checked) } }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScreenRgbControlCard(
    state: FlasherState,
    onUpdateConfig: ((ScreenRgbConfig) -> ScreenRgbConfig) -> Unit,
    onLaunchFullscreen: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val config = state.screenRgbConfig
    val primaryHsv = remember(config.primaryColorArgb) { ColorUtils.argbToHsv(config.primaryColorArgb) }
    val secondaryHsv = remember(config.secondaryColorArgb) { ColorUtils.argbToHsv(config.secondaryColorArgb) }
    val primaryHue = primaryHsv.first
    val primarySat = primaryHsv.second
    val secondaryHue = secondaryHsv.first

    val previewColor = if (config.useKelvin) {
        Color(ColorUtils.kelvinToArgb(config.kelvin, config.tint))
    } else {
        Color(config.primaryColorArgb)
    }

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
                    text = stringResource(R.string.rgb_controls_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(previewColor)
                )
            }

            if (config.effect == ScreenRgbEffect.SIREN) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.rgb_siren_warning_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ScreenRgbEffect.entries.forEach { effect ->
                    val label = when (effect) {
                        ScreenRgbEffect.SOLID -> stringResource(R.string.rgb_effect_solid)
                        ScreenRgbEffect.BREATHING -> stringResource(R.string.rgb_effect_breathing)
                        ScreenRgbEffect.RAINBOW -> stringResource(R.string.rgb_effect_rainbow)
                        ScreenRgbEffect.CANDLE_FLICKER -> stringResource(R.string.rgb_effect_candle)
                        ScreenRgbEffect.SIREN -> stringResource(R.string.rgb_effect_siren)
                        ScreenRgbEffect.DUAL_SPLIT -> stringResource(R.string.rgb_effect_dual_split)
                        ScreenRgbEffect.NIGHT_RED -> stringResource(R.string.rgb_effect_night_red)
                    }
                    FilterChip(
                        selected = config.effect == effect,
                        enabled = enabled,
                        onClick = { onUpdateConfig { it.copy(effect = effect) } },
                        label = { Text(label) }
                    )
                }
            }

            if (config.effect != ScreenRgbEffect.RAINBOW && config.effect != ScreenRgbEffect.NIGHT_RED) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !config.useKelvin,
                        enabled = enabled,
                        onClick = { onUpdateConfig { it.copy(useKelvin = false) } },
                        label = { Text(stringResource(R.string.rgb_color_mode_hue)) }
                    )
                    FilterChip(
                        selected = config.useKelvin,
                        enabled = enabled,
                        onClick = { onUpdateConfig { it.copy(useKelvin = true) } },
                        label = { Text(stringResource(R.string.rgb_color_mode_kelvin)) }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (config.useKelvin) {
                    Text(
                        text = stringResource(R.string.rgb_kelvin_readout, config.kelvin.roundToInt()),
                        style = NumericTextStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Slider(
                        value = config.kelvin,
                        onValueChange = { k -> onUpdateConfig { it.copy(kelvin = k) } },
                        valueRange = ColorUtils.MIN_KELVIN..ColorUtils.MAX_KELVIN,
                        enabled = enabled
                    )
                    Text(
                        text = stringResource(R.string.rgb_tint_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = config.tint,
                        onValueChange = { t -> onUpdateConfig { it.copy(tint = t) } },
                        valueRange = -1f..1f,
                        enabled = enabled
                    )
                } else {
                    Text(
                        text = stringResource(R.string.rgb_hue_label, primaryHue.roundToInt()),
                        style = NumericTextStyle
                    )
                    Slider(
                        value = primaryHue,
                        onValueChange = { h ->
                            onUpdateConfig {
                                it.copy(primaryColorArgb = ColorUtils.hsvToArgb(h, primarySat.coerceAtLeast(0.05f), 1f))
                            }
                        },
                        valueRange = 0f..360f,
                        enabled = enabled
                    )
                    Text(
                        text = stringResource(R.string.rgb_sat_label, (primarySat * 100).roundToInt()),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = primarySat,
                        onValueChange = { s ->
                            onUpdateConfig {
                                it.copy(primaryColorArgb = ColorUtils.hsvToArgb(primaryHue, s, 1f))
                            }
                        },
                        valueRange = 0f..1f,
                        enabled = enabled
                    )
                }
            }

            if (config.effect == ScreenRgbEffect.DUAL_SPLIT || config.effect == ScreenRgbEffect.SIREN) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.rgb_secondary_hue_label, secondaryHue.roundToInt()),
                    style = NumericTextStyle
                )
                Slider(
                    value = secondaryHue,
                    onValueChange = { h ->
                        onUpdateConfig {
                            it.copy(secondaryColorArgb = ColorUtils.hsvToArgb(h, 1f, 1f))
                        }
                    },
                    valueRange = 0f..360f,
                    enabled = enabled
                )
            }

            if (config.effect == ScreenRgbEffect.DUAL_SPLIT) {
                Text(
                    text = stringResource(
                        R.string.rgb_split_pos_label,
                        (config.splitPosition * 100).roundToInt()
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = config.splitPosition,
                    onValueChange = { p -> onUpdateConfig { it.copy(splitPosition = p) } },
                    valueRange = 0.1f..0.9f,
                    enabled = enabled
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.rgb_split_vertical), style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = config.splitVertical,
                        enabled = enabled,
                        onCheckedChange = { checked -> onUpdateConfig { it.copy(splitVertical = checked) } }
                    )
                }
            }

            if (config.effect == ScreenRgbEffect.SIREN) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.rgb_siren_warning_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onLaunchFullscreen,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Filled.OpenInFull,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.rgb_launch_fullscreen))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MicSyncControlCard(
    state: FlasherState,
    hasMicPermission: Boolean,
    onRequestMicPermission: () -> Unit,
    onUpdateConfig: ((MicSyncConfig) -> MicSyncConfig) -> Unit,
    onOpenScreenRgb: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val config = state.micSyncConfig
    val sample = state.micSyncSample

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
                    text = stringResource(R.string.mic_controls_title),
                    style = MaterialTheme.typography.titleMedium
                )
                if (state.isOn && state.activeMode is com.its7ire.flasher.domain.FlashMode.MicSync) {
                    val isBeat = sample.isBeat
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isBeat) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GraphicEq,
                                contentDescription = null,
                                tint = if (isBeat) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(if (isBeat) R.string.mic_beat_detected else R.string.mic_listening),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isBeat) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.PrivacyTip,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.mic_privacy_badge),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!hasMicPermission) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.permission_mic_title),
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = stringResource(R.string.permission_mic_body),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        TextButton(onClick = onRequestMicPermission) {
                            Text(stringResource(R.string.permission_allow))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { sample.level.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BandMeterBar(stringResource(R.string.mic_band_bass), sample.lowEnergy, Modifier.weight(1f))
                BandMeterBar(stringResource(R.string.mic_band_mid), sample.midEnergy, Modifier.weight(1f))
                BandMeterBar(stringResource(R.string.mic_band_high), sample.highEnergy, Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutputTargetRow(
                selected = config.target,
                hasFlashUnit = state.hasFlashUnit,
                enabled = enabled,
                onSelect = { target -> onUpdateConfig { it.copy(target = target) } }
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.mic_palette_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MicSyncPalette.entries.forEach { palette ->
                    val label = when (palette) {
                        MicSyncPalette.NEON -> stringResource(R.string.mic_palette_neon)
                        MicSyncPalette.BASS_WARM -> stringResource(R.string.mic_palette_bass)
                        MicSyncPalette.RAINBOW -> stringResource(R.string.mic_palette_rainbow)
                        MicSyncPalette.SINGLE_COLOR -> stringResource(R.string.mic_palette_single)
                    }
                    FilterChip(
                        selected = config.palette == palette,
                        enabled = enabled,
                        onClick = { onUpdateConfig { it.copy(palette = palette) } },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.mic_sensitivity_label, (config.sensitivity * 100).roundToInt()),
                style = NumericTextStyle
            )
            Slider(
                value = config.sensitivity,
                onValueChange = { v -> onUpdateConfig { it.copy(sensitivity = v) } },
                valueRange = 0.1f..1f,
                enabled = enabled
            )

            Text(
                text = stringResource(R.string.mic_threshold_label, (config.threshold * 100).roundToInt()),
                style = NumericTextStyle
            )
            Slider(
                value = config.threshold,
                onValueChange = { v -> onUpdateConfig { it.copy(threshold = v) } },
                valueRange = 0.05f..0.9f,
                enabled = enabled
            )

            Text(
                text = stringResource(R.string.mic_smoothing_label, (config.smoothing * 100).roundToInt()),
                style = NumericTextStyle
            )
            Slider(
                value = config.smoothing,
                onValueChange = { v -> onUpdateConfig { it.copy(smoothing = v) } },
                valueRange = 0f..0.9f,
                enabled = enabled
            )

            if (config.target != OutputTarget.TORCH) {
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onOpenScreenRgb,
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.OpenInFull,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.mic_open_screen_rgb))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OutputTargetRow(
    selected: OutputTarget,
    hasFlashUnit: Boolean,
    enabled: Boolean,
    onSelect: (OutputTarget) -> Unit
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.target_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutputTarget.entries.forEach { target ->
            val allowed = hasFlashUnit || target == OutputTarget.SCREEN
            val label = when (target) {
                OutputTarget.TORCH -> stringResource(R.string.target_torch)
                OutputTarget.SCREEN -> stringResource(R.string.target_screen)
                OutputTarget.BOTH -> stringResource(R.string.target_both)
            }
            FilterChip(
                selected = selected == target,
                enabled = enabled && allowed,
                onClick = { onSelect(target) },
                label = { Text(label) }
            )
        }
    }
}

@Composable
private fun BandMeterBar(label: String, value: Float, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        LinearProgressIndicator(
            progress = { value.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
        )
    }
}

@Composable
fun SavedPresetsBar(
    presets: List<SavedPreset>,
    enabled: Boolean,
    onApply: (SavedPreset) -> Unit,
    onDelete: (String) -> Unit,
    onOpenSaveDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.presets_title),
                    style = MaterialTheme.typography.titleMedium
                )
                TextButton(onClick = onOpenSaveDialog, enabled = enabled) {
                    Icon(
                        imageVector = Icons.Filled.BookmarkAdd,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.presets_save_action))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                presets.forEach { preset ->
                    AssistChip(
                        onClick = { onApply(preset) },
                        enabled = enabled,
                        label = { Text(preset.name) },
                        trailingIcon = {
                            IconButton(
                                onClick = { onDelete(preset.id) },
                                enabled = enabled,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.cd_delete_preset, preset.name),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}
