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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.its7ire.flasher.R
import com.its7ire.flasher.domain.CustomPattern
import com.its7ire.flasher.domain.FlasherState
import com.its7ire.flasher.domain.TimedStep
import com.its7ire.flasher.ui.theme.NumericTextStyle
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SequenceControlCard(
    state: FlasherState,
    onAddStep: (TimedStep) -> Unit,
    onRemoveStep: (Int) -> Unit,
    onResetSteps: () -> Unit,
    onLoopChange: (Boolean) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    var draftDurationMs by remember { mutableFloatStateOf(250f) }
    val canAddMore = state.customSteps.size < CustomPattern.MAX_STEPS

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
                    text = stringResource(R.string.sequence_controls_title),
                    style = MaterialTheme.typography.titleMedium
                )
                TextButton(onClick = onResetSteps, enabled = enabled) {
                    Text(stringResource(R.string.sequence_reset))
                }
            }

            Text(
                text = stringResource(R.string.sequence_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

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
                        enabled = enabled,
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
                                    enabled = enabled,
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

            Spacer(modifier = Modifier.height(12.dp))

            val roundedMs = ((draftDurationMs / 50f).roundToLong() * 50L).coerceIn(
                CustomPattern.MIN_STEP_DURATION_MS,
                CustomPattern.MAX_STEP_DURATION_MS
            )
            Text(
                text = stringResource(R.string.sequence_duration_label, roundedMs),
                style = NumericTextStyle,
                color = MaterialTheme.colorScheme.primary
            )
            Slider(
                value = draftDurationMs,
                onValueChange = { draftDurationMs = it },
                valueRange = CustomPattern.MIN_STEP_DURATION_MS.toFloat()..CustomPattern.MAX_STEP_DURATION_MS.toFloat(),
                enabled = enabled && canAddMore
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(100L, 250L, 500L, 1_000L, 3_000L, 5_000L).forEach { quickMs ->
                    val label = if (quickMs >= 1_000L) "${quickMs / 1_000L}s" else "${quickMs}ms"
                    FilterChip(
                        selected = roundedMs == quickMs,
                        enabled = enabled && canAddMore,
                        onClick = { draftDurationMs = quickMs.toFloat() },
                        label = { Text(label) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onAddStep(TimedStep(isOn = true, durationMs = roundedMs)) },
                    enabled = enabled && canAddMore,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.sequence_add_on))
                }
                OutlinedButton(
                    onClick = { onAddStep(TimedStep(isOn = false, durationMs = roundedMs)) },
                    enabled = enabled && canAddMore,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.sequence_add_off))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.sequence_loop_label), style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = state.customLoop,
                    enabled = enabled,
                    onCheckedChange = onLoopChange
                )
            }
        }
    }
}
