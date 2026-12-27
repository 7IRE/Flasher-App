package com.its7ire.flasher.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Sos
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.its7ire.flasher.R
import com.its7ire.flasher.domain.UiModeTab
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch

private data class DialSlot(
    val tab: UiModeTab,
    val angleDeg: Float,
    val icon: ImageVector,
    val labelRes: Int
)

private val dialSlots = listOf(
    DialSlot(UiModeTab.STROBE, 0f, Icons.Filled.Bolt, R.string.mode_strobe),
    DialSlot(UiModeTab.MORSE, 60f, Icons.Filled.Sos, R.string.mode_morse),
    DialSlot(UiModeTab.SCREEN_RGB, 120f, Icons.Filled.Palette, R.string.mode_screen_rgb),
    DialSlot(UiModeTab.MIC_SYNC, 180f, Icons.Filled.GraphicEq, R.string.mode_mic_sync),
    DialSlot(UiModeTab.SEQUENCE, 240f, Icons.Filled.Tune, R.string.mode_sequence),
    DialSlot(UiModeTab.STEADY, 300f, Icons.Filled.FlashlightOn, R.string.mode_steady)
)

/**
 * Responsive polar-coordinate 6-mode rotary dial with:
 * - Icon-only mode buttons (full accessibility descriptions)
 * - Live dynamic radial glow halo & bezel rim (shifts color live in RGB / Kelvin / Dual Split / Mic Sync)
 * - Drag-to-rotate with haptic detents
 * - Always-visible pulsing Center Power Core
 */
@Composable
fun RotaryModeDial(
    selectedTab: UiModeTab,
    isOn: Boolean,
    isPulsingLit: Boolean,
    accentColor: Color,
    secondaryHaloColor: Color?,
    dialSize: Dp,
    enabled: Boolean,
    hapticsEnabled: Boolean,
    onSelectTab: (UiModeTab) -> Unit,
    onTogglePower: () -> Unit,
    modifier: Modifier = Modifier,
    activeModeTab: UiModeTab? = null,
    onPreviewTab: (UiModeTab) -> Unit = onSelectTab
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val latestSelectedTab by rememberUpdatedState(selectedTab)
    val latestOnSelectTab by rememberUpdatedState(onSelectTab)
    val latestOnPreviewTab by rememberUpdatedState(onPreviewTab)
    val animatedAccent by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(durationMillis = 160),
        label = "DialAccent"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = secondaryHaloColor ?: accentColor,
        animationSpec = tween(durationMillis = 160),
        label = "DialSecondary"
    )

    val activeSlot = dialSlots.firstOrNull { it.tab == selectedTab } ?: dialSlots.first()
    val runningSlot = activeModeTab?.let { tab -> dialSlots.firstOrNull { it.tab == tab } }
    val coroutineScope = rememberCoroutineScope()
    // Synchronous float read strictly inside Canvas DrawScope so drags never recompose buttons/core.
    var displayAngle by remember { mutableFloatStateOf(activeSlot.angleDeg) }
    val snapAnim = remember { Animatable(activeSlot.angleDeg) }
    var isDragging by remember { mutableStateOf(false) }

    // Smoothly spring to the active detent when switched by tap/preset or after drag release.
    LaunchedEffect(activeSlot.angleDeg, isDragging) {
        if (!isDragging) {
            val delta = ((activeSlot.angleDeg - displayAngle) % 360f + 540f) % 360f - 180f
            snapAnim.snapTo(displayAngle)
            snapAnim.animateTo(
                targetValue = displayAngle + delta,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f)
            ) {
                displayAngle = value
            }
        }
    }
    val glowStrength by animateFloatAsState(
        targetValue = when {
            secondaryHaloColor != null -> 0.85f
            isOn && isPulsingLit -> 1f
            isOn -> 0.45f
            selectedTab == UiModeTab.SCREEN_RGB -> 0.7f
            else -> 0.18f
        },
        animationSpec = tween(durationMillis = if (isOn) 130 else 260),
        label = "DialGlow"
    )

    val dialPx = with(density) { dialSize.toPx() }
    val buttonSize = (dialSize * 0.21f).coerceIn(34.dp, 48.dp)
    val buttonPx = with(density) { buttonSize.toPx() }
    val coreSize = (dialSize * 0.36f).coerceIn(60.dp, 96.dp)
    val orbitRadiusPx = (dialPx / 2f) - (buttonPx / 2f) - with(density) { 4.dp.toPx() }

    val surfaceBezel = MaterialTheme.colorScheme.surfaceContainerLow
    val surfaceBezelBorder = MaterialTheme.colorScheme.outlineVariant
    val buttonInactiveBg = MaterialTheme.colorScheme.surfaceContainer
    val buttonActiveBg = animatedAccent.copy(alpha = 0.2f)
    val inactiveIconTint = MaterialTheme.colorScheme.onSurfaceVariant
    val powerCoreBg by animateColorAsState(
        targetValue = if (isOn) animatedAccent else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = tween(durationMillis = 160),
        label = "PowerCoreBg"
    )
    val powerCoreBorder by animateColorAsState(
        targetValue = if (isOn) animatedAccent.copy(alpha = 0.9f) else surfaceBezelBorder,
        animationSpec = tween(durationMillis = 160),
        label = "PowerCoreBorder"
    )
    val powerIconTint = if (isOn) {
        // Choose crisp dark or light icon depending on luminance of active color.
        val lum = 0.299f * animatedAccent.red + 0.587f * animatedAccent.green + 0.114f * animatedAccent.blue
        if (lum > 0.55f) Color(0xFF121212) else Color.White
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    val corePx = with(density) { coreSize.toPx() }
    val minDragRadiusPx = (corePx / 2f) + with(density) { 4.dp.toPx() }
    var lastDraggedSlot by remember { mutableIntStateOf(dialSlots.indexOf(activeSlot)) }

    Box(
        modifier = modifier
            .size(dialSize)
            .pointerInput(enabled, hapticsEnabled, minDragRadiusPx) {
                if (!enabled) return@pointerInput
                val cx = size.width / 2f
                val cy = size.height / 2f
                var lastFingerDeg = 0f

                fun fingerAngle(x: Float, y: Float): Float {
                    var deg = (atan2(x - cx, -(y - cy)) * (180.0 / PI)).toFloat()
                    if (deg < 0f) deg += 360f
                    return deg
                }

                fun shortestDelta(fromDeg: Float, toDeg: Float): Float {
                    return ((toDeg - fromDeg) % 360f + 540f) % 360f - 180f
                }

                fun finishDrag() {
                    if (!isDragging) return
                    val safeIdx = lastDraggedSlot.coerceIn(0, dialSlots.lastIndex)
                    val targetSlot = dialSlots[safeIdx]
                    isDragging = false
                    latestOnSelectTab(targetSlot.tab)
                }

                detectDragGestures(
                    onDragStart = { startOffset ->
                        if (hypot(startOffset.x - cx, startOffset.y - cy) < minDragRadiusPx) return@detectDragGestures
                        isDragging = true
                        coroutineScope.launch { snapAnim.stop() }
                        lastFingerDeg = fingerAngle(startOffset.x, startOffset.y)
                        lastDraggedSlot = dialSlots.indexOfFirst { it.tab == latestSelectedTab }.coerceAtLeast(0)
                    },
                    onDragEnd = { finishDrag() },
                    onDragCancel = { finishDrag() },
                    onDrag = { change, _ ->
                        val pos = change.position
                        if (!isDragging) {
                            if (hypot(pos.x - cx, pos.y - cy) < minDragRadiusPx) return@detectDragGestures
                            isDragging = true
                            coroutineScope.launch { snapAnim.stop() }
                            lastFingerDeg = fingerAngle(pos.x, pos.y)
                            lastDraggedSlot = dialSlots.indexOfFirst { it.tab == latestSelectedTab }.coerceAtLeast(0)
                        }
                        if (hypot(pos.x - cx, pos.y - cy) < minDragRadiusPx * 0.75f) return@detectDragGestures
                        change.consume()

                        // Relative 1:1 rotation directly into draw-phase float (zero coroutine allocation!).
                        val deg = fingerAngle(pos.x, pos.y)
                        val stepDelta = shortestDelta(lastFingerDeg, deg)
                        lastFingerDeg = deg
                        displayAngle += stepDelta

                        // 8° hysteresis dead-zone around 60° boundaries (switch only once >38° past center).
                        val currentSlotDeg = dialSlots[lastDraggedSlot].angleDeg
                        val offsetFromSlot = shortestDelta(currentSlotDeg, displayAngle)
                        if (abs(offsetFromSlot) >= 38f) {
                            val norm = ((displayAngle % 360f) + 360f) % 360f
                            val nextIdx = ((norm / 60f).roundToInt()) % dialSlots.size
                            if (nextIdx != lastDraggedSlot) {
                                lastDraggedSlot = nextIdx
                                if (hapticsEnabled) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                latestOnPreviewTab(dialSlots[nextIdx].tab)
                            }
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Ambient radial halo + machined bezel + sweeping glowing arc.
        Canvas(modifier = Modifier.size(dialSize)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f

            // Zero-allocation layered OLED halo (avoids allocating radial Shader objects on every drag frame).
            if (secondaryHaloColor != null) {
                listOf(1.12f to 0.10f, 0.94f to 0.14f, 0.76f to 0.18f).forEach { (scale, alpha) ->
                    val r = radius * scale
                    drawArc(
                        color = animatedAccent.copy(alpha = alpha * glowStrength),
                        startAngle = 90f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(center.x - r, center.y - r),
                        size = Size(r * 2f, r * 2f)
                    )
                    drawArc(
                        color = animatedSecondary.copy(alpha = alpha * glowStrength),
                        startAngle = -90f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(center.x - r, center.y - r),
                        size = Size(r * 2f, r * 2f)
                    )
                }
            } else {
                drawCircle(
                    color = animatedAccent.copy(alpha = 0.10f * glowStrength),
                    radius = radius * 1.12f,
                    center = center
                )
                drawCircle(
                    color = animatedAccent.copy(alpha = 0.16f * glowStrength),
                    radius = radius * 0.92f,
                    center = center
                )
                drawCircle(
                    color = animatedAccent.copy(alpha = 0.22f * glowStrength),
                    radius = radius * 0.72f,
                    center = center
                )
            }

            // Machined outer bezel ring.
            drawCircle(
                color = surfaceBezel,
                radius = radius - 1.dp.toPx(),
                center = center
            )
            drawCircle(
                color = surfaceBezelBorder,
                radius = radius - 1.dp.toPx(),
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // Rotating knurled tick marks around outer bezel for tactile feedback while dragging.
            val currentAngle = displayAngle
            val tickOuter = radius - 3.dp.toPx()
            val tickCount = 24
            for (i in 0 until tickCount) {
                val isMajor = (i % 4) == 0
                val tickInner = tickOuter - if (isMajor) 5.dp.toPx() else 2.5.dp.toPx()
                val rad = (currentAngle + i * (360f / tickCount) - 90f) * (PI / 180.0)
                val cosR = cos(rad).toFloat()
                val sinR = sin(rad).toFloat()
                drawLine(
                    color = if (isMajor) animatedAccent.copy(alpha = 0.5f) else surfaceBezelBorder.copy(alpha = 0.55f),
                    start = Offset(center.x + cosR * tickInner, center.y + sinR * tickInner),
                    end = Offset(center.x + cosR * tickOuter, center.y + sinR * tickOuter),
                    strokeWidth = if (isMajor) 1.5.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Active glowing arc & pointer dot tracking finger smoothly 1:1 while dragging.
            val innerRingR = (coreSize.toPx() / 2f) + 9.dp.toPx()
            drawCircle(
                color = surfaceBezelBorder.copy(alpha = 0.6f),
                radius = innerRingR,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
            drawArc(
                color = animatedAccent.copy(alpha = if (isOn) 1f else 0.78f),
                startAngle = currentAngle - 90f - 28f,
                sweepAngle = 56f,
                useCenter = false,
                topLeft = Offset(center.x - innerRingR, center.y - innerRingR),
                size = Size(innerRingR * 2f, innerRingR * 2f),
                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
            )
            val dotRad = (currentAngle - 90f) * (PI / 180.0)
            drawCircle(
                color = animatedAccent,
                radius = 3.dp.toPx(),
                center = Offset(
                    x = center.x + cos(dotRad).toFloat() * innerRingR,
                    y = center.y + sin(dotRad).toFloat() * innerRingR
                )
            )
        }

        // 6 icon-only mode buttons placed with exact polar coordinates.
        dialSlots.forEach { slot ->
            val rad = (slot.angleDeg - 90f) * (PI / 180.0)
            val dx = (cos(rad) * orbitRadiusPx).roundToInt()
            val dy = (sin(rad) * orbitRadiusPx).roundToInt()
            val isSelected = slot.tab == selectedTab
            val buttonScale by animateFloatAsState(
                targetValue = if (isSelected) 1.09f else 1.0f,
                animationSpec = spring(dampingRatio = 0.7f, stiffness = 450f),
                label = "DialSlotScale"
            )
            val slotBorderColor by animateColorAsState(
                targetValue = if (isSelected) animatedAccent else surfaceBezelBorder,
                animationSpec = tween(durationMillis = 150),
                label = "DialSlotBorder"
            )
            val slotBgColor by animateColorAsState(
                targetValue = if (isSelected) buttonActiveBg else buttonInactiveBg,
                animationSpec = tween(durationMillis = 150),
                label = "DialSlotBg"
            )
            val slotIconTint by animateColorAsState(
                targetValue = if (isSelected) animatedAccent else inactiveIconTint,
                animationSpec = tween(durationMillis = 150),
                label = "DialSlotTint"
            )
            val label = stringResource(slot.labelRes)
            val stateDesc = stringResource(if (isSelected) R.string.state_selected else R.string.state_not_selected)

            Box(
                modifier = Modifier
                    .offset { IntOffset(dx, dy) }
                    .graphicsLayer {
                        scaleX = buttonScale
                        scaleY = buttonScale
                    }
                    .size(buttonSize)
                    .clip(CircleShape)
                    .background(slotBgColor)
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = slotBorderColor,
                        shape = CircleShape
                    )
                    .semantics {
                        contentDescription = label
                        stateDescription = stateDesc
                    }
                    .clickable(
                        enabled = enabled,
                        role = Role.Tab,
                        onClick = {
                            if (hapticsEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onSelectTab(slot.tab)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = slot.icon,
                    contentDescription = null,
                    tint = slotIconTint,
                    modifier = Modifier.size(buttonSize * 0.48f)
                )
            }
        }

        // Always-visible Center Power Core.
        val powerLabel = stringResource(R.string.cd_power_button)
        val powerState = stringResource(if (isOn) R.string.flasher_state_on else R.string.flasher_state_off)
        Box(
            modifier = Modifier
                .size(coreSize)
                .clip(CircleShape)
                .background(powerCoreBg)
                .border(
                    width = 2.dp,
                    color = powerCoreBorder,
                    shape = CircleShape
                )
                .semantics {
                    contentDescription = powerLabel
                    stateDescription = powerState
                }
                .clickable(
                    enabled = enabled,
                    role = Role.Switch,
                    onClick = {
                        if (hapticsEnabled) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        onTogglePower()
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Crossfade(
                targetState = if (isOn) (runningSlot?.icon ?: activeSlot.icon) else Icons.Filled.PowerSettingsNew,
                animationSpec = tween(durationMillis = 140),
                label = "PowerCoreIcon"
            ) { icon ->
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = powerIconTint,
                    modifier = Modifier.size(coreSize * 0.38f)
                )
            }
        }
    }
}
