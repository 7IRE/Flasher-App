package com.its7ire.flasher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.its7ire.flasher.R
import com.its7ire.flasher.domain.ColorUtils
import com.its7ire.flasher.domain.ScreenRgbConfig
import com.its7ire.flasher.domain.ScreenRgbEffect
import com.its7ire.flasher.ui.theme.NumericTextStyle
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Interactive 2D HSV Color Wheel + Hex input + Kelvin Fill + Dual Split bottom sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorPickerSheet(
    config: ScreenRgbConfig,
    onUpdateConfig: ((ScreenRgbConfig) -> ScreenRgbConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by remember {
        mutableIntStateOf(
            when {
                config.effect == ScreenRgbEffect.DUAL_SPLIT -> 2
                config.useKelvin -> 1
                else -> 0
            }
        )
    }
    var editingSecondary by remember { mutableStateOf(false) }

    val targetArgb = if (activeTab == 2 && editingSecondary) {
        config.secondaryColorArgb
    } else if (config.useKelvin && activeTab == 1) {
        ColorUtils.kelvinToArgb(config.kelvin, config.tint)
    } else {
        config.primaryColorArgb
    }
    var hexDraft by remember { mutableStateOf(ColorUtils.toHexString(targetArgb)) }
    var hexFocused by remember { mutableStateOf(false) }
    LaunchedEffect(targetArgb, hexFocused) {
        if (!hexFocused) {
            hexDraft = ColorUtils.toHexString(targetArgb)
        }
    }
    val hexTrimmed = hexDraft.trim()
    val hexInvalid = hexTrimmed.isNotEmpty() && hexTrimmed != "#" && ColorUtils.parseHexColor(hexTrimmed) == null

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.picker_title),
                    style = MaterialTheme.typography.headlineSmall
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(targetArgb))
                        .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                )
            }

            val tabs = listOf(
                stringResource(R.string.picker_tab_wheel),
                stringResource(R.string.picker_tab_kelvin),
                stringResource(R.string.picker_tab_split)
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { index, title ->
                    SegmentedButton(
                        selected = activeTab == index,
                        onClick = {
                            activeTab = index
                            when (index) {
                                0 -> onUpdateConfig { it.copy(useKelvin = false) }
                                1 -> onUpdateConfig { it.copy(useKelvin = true, effect = if (it.effect == ScreenRgbEffect.DUAL_SPLIT) ScreenRgbEffect.SOLID else it.effect) }
                                2 -> onUpdateConfig { it.copy(useKelvin = false, effect = ScreenRgbEffect.DUAL_SPLIT) }
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(index, tabs.size),
                        label = { Text(title, maxLines = 1) }
                    )
                }
            }

            when (activeTab) {
                0 -> {
                    val computedHsv = remember(config.primaryColorArgb) { ColorUtils.argbToHsv(config.primaryColorArgb) }
                    var lastHue by remember { mutableFloatStateOf(computedHsv.first) }
                    LaunchedEffect(computedHsv) {
                        if (computedHsv.second > 0.01f) lastHue = computedHsv.first
                    }
                    HsvColorWheel(
                        hue = if (computedHsv.second > 0.01f) computedHsv.first else lastHue,
                        saturation = computedHsv.second,
                        onPick = { h, s ->
                            lastHue = h
                            val newArgb = ColorUtils.hsvToArgb(h, s, 1f)
                            onUpdateConfig { it.copy(useKelvin = false, primaryColorArgb = newArgb) }
                        }
                    )

                    OutlinedTextField(
                        value = hexDraft,
                        onValueChange = { raw ->
                            hexDraft = raw.take(9)
                            val cleaned = raw.trim().removePrefix("#")
                            if (cleaned.length == 6 || cleaned.length == 8) {
                                ColorUtils.parseHexColor(raw)?.let { parsed ->
                                    onUpdateConfig { it.copy(useKelvin = false, primaryColorArgb = parsed) }
                                }
                            }
                        },
                        label = { Text(stringResource(R.string.picker_hex_label)) },
                        isError = hexInvalid,
                        singleLine = true,
                        textStyle = NumericTextStyle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { hexFocused = it.isFocused }
                    )
                }

                1 -> {
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.rgb_kelvin_readout, config.kelvin.roundToInt()),
                            style = NumericTextStyle,
                            color = Color(ColorUtils.kelvinToArgb(config.kelvin, config.tint))
                        )
                        GradientPreviewBar(
                            colors = listOf(
                                Color(ColorUtils.kelvinToArgb(2_000f)),
                                Color(ColorUtils.kelvinToArgb(3_500f)),
                                Color(ColorUtils.kelvinToArgb(5_500f)),
                                Color(ColorUtils.kelvinToArgb(9_000f))
                            )
                        )
                        Slider(
                            value = config.kelvin,
                            onValueChange = { k -> onUpdateConfig { it.copy(useKelvin = true, kelvin = k) } },
                            valueRange = ColorUtils.MIN_KELVIN..ColorUtils.MAX_KELVIN
                        )

                        Text(
                            text = stringResource(R.string.rgb_tint_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        GradientPreviewBar(
                            colors = listOf(Color(0xFF8CFF9E), Color.White, Color(0xFFFF8CF2))
                        )
                        Slider(
                            value = config.tint,
                            onValueChange = { t -> onUpdateConfig { it.copy(useKelvin = true, tint = t) } },
                            valueRange = -1f..1f
                        )
                    }
                }

                2 -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !editingSecondary,
                            onClick = { editingSecondary = false },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color(config.primaryColorArgb))
                                )
                            },
                            label = { Text(stringResource(R.string.picker_color_a)) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = editingSecondary,
                            onClick = { editingSecondary = true },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color(config.secondaryColorArgb))
                                )
                            },
                            label = { Text(stringResource(R.string.picker_color_b)) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    val activeColor = if (editingSecondary) config.secondaryColorArgb else config.primaryColorArgb
                    val computedHsv = remember(activeColor) { ColorUtils.argbToHsv(activeColor) }
                    var lastSplitHue by remember(editingSecondary) { mutableFloatStateOf(computedHsv.first) }
                    LaunchedEffect(computedHsv) {
                        if (computedHsv.second > 0.01f) lastSplitHue = computedHsv.first
                    }
                    HsvColorWheel(
                        hue = if (computedHsv.second > 0.01f) computedHsv.first else lastSplitHue,
                        saturation = computedHsv.second,
                        wheelSize = 186.dp,
                        onPick = { h, s ->
                            lastSplitHue = h
                            val newArgb = ColorUtils.hsvToArgb(h, s, 1f)
                            onUpdateConfig {
                                if (editingSecondary) it.copy(secondaryColorArgb = newArgb)
                                else it.copy(primaryColorArgb = newArgb)
                            }
                        }
                    )

                    Text(
                        text = stringResource(R.string.rgb_split_pos_label, (config.splitPosition * 100).roundToInt()),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = config.splitPosition,
                        onValueChange = { p -> onUpdateConfig { it.copy(splitPosition = p) } },
                        valueRange = 0.1f..0.9f
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.rgb_split_vertical), style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = config.splitVertical,
                            onCheckedChange = { checked -> onUpdateConfig { it.copy(splitVertical = checked) } }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HsvColorWheel(
    hue: Float,
    saturation: Float,
    onPick: (hue: Float, saturation: Float) -> Unit,
    wheelSize: Dp = 216.dp
) {
    val spectrumColors = remember {
        (0..12).map { i -> Color(ColorUtils.hsvToArgb((i * 30f) % 360f, 1f, 1f)) }
    }
    val selectedColor = Color(ColorUtils.hsvToArgb(hue, saturation, 1f))

    Canvas(
        modifier = Modifier
            .size(wheelSize)
            .pointerInput(Unit) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val radius = (minOf(size.width, size.height) / 2f).coerceAtLeast(1f)
                fun pick(offset: Offset) {
                    val dx = offset.x - cx
                    val dy = offset.y - cy
                    val dist = hypot(dx, dy).coerceAtMost(radius)
                    var angle = (atan2(dy, dx) * (180.0 / PI)).toFloat()
                    if (angle < 0f) angle += 360f
                    onPick(angle, (dist / radius).coerceIn(0f, 1f))
                }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    pick(down.position)
                    drag(down.id) { change ->
                        change.consume()
                        pick(change.position)
                    }
                }
            }
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f

        // Smooth hue sweep + white radial saturation wash.
        drawCircle(
            brush = Brush.sweepGradient(colors = spectrumColors, center = center),
            radius = radius,
            center = center
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, Color.White.copy(alpha = 0f)),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )

        // Subtle outer hairline.
        drawCircle(
            color = Color.White.copy(alpha = 0.25f),
            radius = radius,
            center = center,
            style = Stroke(width = 1.5.dp.toPx())
        )

        // Handle positioned at (hue, saturation).
        val rad = hue * (PI / 180.0)
        val handlePos = Offset(
            x = center.x + (cos(rad) * radius * saturation).toFloat(),
            y = center.y + (sin(rad) * radius * saturation).toFloat()
        )
        drawCircle(color = Color.Black.copy(alpha = 0.55f), radius = 14.dp.toPx(), center = handlePos)
        drawCircle(color = Color.White, radius = 12.dp.toPx(), center = handlePos)
        drawCircle(color = selectedColor, radius = 8.5.dp.toPx(), center = handlePos)
    }
}

@Composable
private fun GradientPreviewBar(colors: List<Color>) {
    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(Brush.horizontalGradient(colors))
    )
}
