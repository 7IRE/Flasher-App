package com.its7ire.flasher.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.its7ire.flasher.R
import com.its7ire.flasher.ui.theme.AppTheme

@Composable
fun GlowingPowerButton(
    isOn: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    stateText: String = stringResource(if (isOn) R.string.flasher_state_on else R.string.flasher_state_off)
) {
    val glowAlpha by animateFloatAsState(
        targetValue = if (isOn) 1f else 0f,
        animationSpec = tween(durationMillis = 300),
        label = "GlowAnimation"
    )

    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveRingColor = MaterialTheme.colorScheme.outlineVariant
    val buttonSurface = MaterialTheme.colorScheme.surfaceContainerHigh
    val iconTint = if (isOn) activeColor else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(160.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    val buttonRadius = 40.dp.toPx()
                    val ringWidth = 4.dp.toPx()
                    val ringRadius = buttonRadius + 12.dp.toPx()

                    if (glowAlpha > 0f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    activeColor.copy(alpha = 0.6f * glowAlpha),
                                    Color.Transparent
                                ),
                                radius = ringRadius + (30.dp.toPx() * glowAlpha)
                            ),
                            radius = ringRadius + 30.dp.toPx()
                        )
                    }

                    drawCircle(
                        color = if (isOn) activeColor else inactiveRingColor,
                        radius = ringRadius,
                        style = Stroke(width = ringWidth)
                    )
                }
        )

        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(buttonSurface)
                .semantics { stateDescription = stateText }
                .clickable(
                    role = Role.Switch,
                    onClickLabel = contentDescription,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(36.dp)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun GlowingPowerButtonPreview() {
    AppTheme(darkTheme = true, dynamicColor = false) {
        var isOn by remember { mutableStateOf(false) }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            GlowingPowerButton(
                isOn = isOn,
                onClick = { isOn = !isOn },
                icon = Icons.Filled.PowerSettingsNew,
                contentDescription = stringResource(R.string.cd_power_button)
            )
        }
    }
}
