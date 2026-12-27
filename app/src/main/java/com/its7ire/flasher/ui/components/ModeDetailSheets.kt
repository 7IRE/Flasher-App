package com.its7ire.flasher.ui.components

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.its7ire.flasher.R
import com.its7ire.flasher.data.morse.MorseEncoder
import com.its7ire.flasher.domain.CustomPattern
import com.its7ire.flasher.domain.FlasherState
import com.its7ire.flasher.domain.MicSyncConfig
import com.its7ire.flasher.domain.MicSyncPalette
import com.its7ire.flasher.domain.MorseConfig
import com.its7ire.flasher.domain.OutputTarget
import com.its7ire.flasher.domain.SavedPreset
import com.its7ire.flasher.domain.TimedStep
import com.its7ire.flasher.ui.theme.NumericTextStyle
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MorseEditSheet(
    state: FlasherState,
    onUpdateConfig: ((MorseConfig) -> MorseConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val config = state.morseConfig
    val preview = remember(config.message) { MorseEncoder.encodeToPreview(config.message) }
    val unitMs = remember(config.wpm) { MorseEncoder.unitDurationMs(config.wpm) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.morse_controls_title), style = MaterialTheme.typography.headlineSmall)

            OutlinedTextField(
                value = config.message,
                onValueChange = { raw ->
                    onUpdateConfig { it.copy(message = raw.take(MorseEncoder.MAX_MESSAGE_LENGTH)) }
                },
                label = { Text(stringResource(R.string.morse_message_label)) },
                placeholder = { Text(stringResource(R.string.morse_message_hint)) },
                supportingText = {
                    Text(stringResource(R.string.morse_char_count, config.message.length, MorseEncoder.MAX_MESSAGE_LENGTH))
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MorseEncoder.builtInPresets.forEach { (label, msg) ->
                    FilterChip(
                        selected = config.message.equals(msg, ignoreCase = true),
                        onClick = { onUpdateConfig { it.copy(message = msg) } },
                        label = { Text(label) }
                    )
                }
            }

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

            Text(
                text = stringResource(R.string.morse_wpm_label, config.wpm, unitMs),
                style = NumericTextStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = config.wpm.toFloat(),
                onValueChange = { raw -> onUpdateConfig { it.copy(wpm = raw.roundToInt()) } },
                valueRange = MorseEncoder.MIN_WPM.toFloat()..MorseEncoder.MAX_WPM.toFloat()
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
            }

            TargetChoiceRow(
                selected = config.target,
                hasFlashUnit = state.hasFlashUnit,
                onSelect = { target -> onUpdateConfig { it.copy(target = target) } }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.morse_loop_label), style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = config.loop,
                    onCheckedChange = { checked -> onUpdateConfig { it.copy(loop = checked) } }
                )
            }

            if (config.loop) {
                Text(
                    text = stringResource(R.string.morse_pause_label, config.loopPauseMs / 1_000f),
                    style = NumericTextStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = (config.loopPauseMs / 1_000f).coerceIn(1f, 10f),
                    onValueChange = { secs ->
                        onUpdateConfig { it.copy(loopPauseMs = secs.roundToInt() * 1_000L) }
                    },
                    valueRange = 1f..10f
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
                    onCheckedChange = { checked -> onUpdateConfig { it.copy(farnsworthEnabled = checked) } }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SoundOptionsSheet(
    state: FlasherState,
    hasMicPermission: Boolean,
    onRequestMicPermission: () -> Unit,
    onUpdateConfig: ((MicSyncConfig) -> MicSyncConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val config = state.micSyncConfig

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.mic_controls_title), style = MaterialTheme.typography.headlineSmall)

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.PrivacyTip,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.mic_privacy_badge),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            if (!hasMicPermission) {
                OutlinedButton(onClick = onRequestMicPermission, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.permission_allow))
                }
            }

            TargetChoiceRow(
                selected = config.target,
                hasFlashUnit = state.hasFlashUnit,
                onSelect = { target -> onUpdateConfig { it.copy(target = target) } }
            )

            Text(stringResource(R.string.mic_palette_label), style = MaterialTheme.typography.labelMedium)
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
                        onClick = { onUpdateConfig { it.copy(palette = palette) } },
                        label = { Text(label) }
                    )
                }
            }

            Text(
                text = stringResource(R.string.mic_smoothing_label, (config.smoothing * 100).roundToInt()),
                style = NumericTextStyle
            )
            Slider(
                value = config.smoothing,
                onValueChange = { v -> onUpdateConfig { it.copy(smoothing = v) } },
                valueRange = 0f..0.9f
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SequenceEditSheet(
    state: FlasherState,
    onAddStep: (TimedStep) -> Unit,
    onRemoveStep: (Int) -> Unit,
    onResetSteps: () -> Unit,
    onLoopChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var draftDurationMs by remember { mutableFloatStateOf(250f) }
    val canAddMore = state.customSteps.size < CustomPattern.MAX_STEPS
    val roundedMs = ((draftDurationMs / 50f).roundToLong() * 50L).coerceIn(
        CustomPattern.MIN_STEP_DURATION_MS,
        CustomPattern.MAX_STEP_DURATION_MS
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.sequence_controls_title), style = MaterialTheme.typography.headlineSmall)
                TextButton(onClick = onResetSteps) {
                    Text(stringResource(R.string.sequence_reset))
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                state.customSteps.forEachIndexed { index, step ->
                    val label = if (step.isOn) {
                        stringResource(R.string.sequence_step_on, step.durationMs)
                    } else {
                        stringResource(R.string.sequence_step_off, step.durationMs)
                    }
                    AssistChip(
                        onClick = {},
                        label = { Text(label, style = NumericTextStyle) },
                        colors = if (step.isOn) {
                            AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        } else {
                            AssistChipDefaults.assistChipColors()
                        },
                        trailingIcon = {
                            if (state.customSteps.size > 1) {
                                IconButton(
                                    onClick = { onRemoveStep(index) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.cd_remove_step, index + 1),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    )
                }
            }

            Text(
                text = stringResource(R.string.sequence_duration_label, roundedMs),
                style = NumericTextStyle,
                color = MaterialTheme.colorScheme.primary
            )
            Slider(
                value = draftDurationMs,
                onValueChange = { draftDurationMs = it },
                valueRange = CustomPattern.MIN_STEP_DURATION_MS.toFloat()..CustomPattern.MAX_STEP_DURATION_MS.toFloat(),
                enabled = canAddMore
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(100L, 250L, 500L, 1_000L, 3_000L, 5_000L).forEach { quickMs ->
                    val label = if (quickMs >= 1_000L) "${quickMs / 1_000L}s" else "${quickMs}ms"
                    FilterChip(
                        selected = roundedMs == quickMs,
                        enabled = canAddMore,
                        onClick = { draftDurationMs = quickMs.toFloat() },
                        label = { Text(label) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onAddStep(TimedStep(isOn = true, durationMs = roundedMs)) },
                    enabled = canAddMore,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.sequence_add_on))
                }
                OutlinedButton(
                    onClick = { onAddStep(TimedStep(isOn = false, durationMs = roundedMs)) },
                    enabled = canAddMore,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.sequence_add_off))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.sequence_loop_label), style = MaterialTheme.typography.bodyMedium)
                Switch(checked = state.customLoop, onCheckedChange = onLoopChange)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PresetManageSheet(
    presets: List<SavedPreset>,
    onSaveCurrent: (String) -> Unit,
    onApply: (SavedPreset) -> Unit,
    onRename: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newName by remember { mutableStateOf("") }
    var editingId by remember { mutableStateOf<String?>(null) }
    var renameDraft by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.presets_title), style = MaterialTheme.typography.headlineSmall)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it.take(32) },
                    label = { Text(stringResource(R.string.presets_name_label)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        onSaveCurrent(newName)
                        newName = ""
                    }
                ) {
                    Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }

            HorizontalDivider()

            presets.forEach { preset ->
                if (editingId == preset.id) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = renameDraft,
                            onValueChange = { renameDraft = it.take(32) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            enabled = renameDraft.isNotBlank(),
                            onClick = {
                                onRename(preset.id, renameDraft)
                                editingId = null
                            }
                        ) {
                            Text(stringResource(R.string.presets_save_action))
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(preset.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    preset.kind.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = {
                                onApply(preset)
                                onDismiss()
                            }) {
                                Text(stringResource(R.string.presets_apply_action))
                            }
                            IconButton(onClick = {
                                editingId = preset.id
                                renameDraft = preset.name
                            }) {
                                Icon(
                                    Icons.Filled.Edit,
                                    contentDescription = stringResource(R.string.cd_rename_preset, preset.name),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = { onDelete(preset.id) }) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.cd_delete_preset, preset.name),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TargetChoiceRow(
    selected: OutputTarget,
    hasFlashUnit: Boolean,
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
                enabled = allowed,
                onClick = { onSelect(target) },
                label = { Text(label) }
            )
        }
    }
}
