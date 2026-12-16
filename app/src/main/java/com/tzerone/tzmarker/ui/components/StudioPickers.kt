package com.tzerone.tzmarker.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tzerone.tzmarker.R
import com.tzerone.tzmarker.domain.PresetColors
import com.tzerone.tzmarker.ui.theme.StudioTheme
import kotlin.math.roundToInt

@Composable
fun ColorPickerSheetContent(
    currentColorArgb: Int,
    onSelectColor: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = StudioTheme.palette
    val initialHsv = remember(currentColorArgb) {
        FloatArray(3).also { AndroidColor.colorToHSV(currentColorArgb, it) }
    }
    var hue by remember(currentColorArgb) { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember(currentColorArgb) { mutableFloatStateOf(initialHsv[1]) }
    var value by remember(currentColorArgb) { mutableFloatStateOf(initialHsv[2]) }
    val previewArgb = AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionLabel(text = stringResource(R.string.color_presets))
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            PresetColors.all.forEachIndexed { index, preset ->
                val selected = preset.argb == currentColorArgb
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) palette.accent else palette.border,
                            shape = CircleShape,
                        )
                        .padding(3.dp)
                        .clip(CircleShape)
                        .background(Color(preset.argb))
                        .clickable {
                            onSelectColor(preset.argb)
                            onDismiss()
                        }
                        .testTag("color_preset_$index"),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        val checkTint = if (preset.argb == PresetColors.White) palette.textPrimary else Color.White
                        Icon(
                            imageVector = StudioIcons.Check,
                            contentDescription = null,
                            tint = checkTint,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        SectionLabel(text = stringResource(R.string.color_custom))
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(previewArgb))
                    .border(1.dp, palette.border, RoundedCornerShape(10.dp)),
            )
            Spacer(modifier = Modifier.width(12.dp))
            MonoText(
                text = String.format(java.util.Locale.US, "#%06X", 0xFFFFFF and previewArgb),
                color = palette.textPrimary,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.color_hue),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textMuted,
        )
        StudioSlider(
            value = hue,
            onValueChange = { hue = it },
            valueRange = 0f..360f,
            valueLabel = "${hue.roundToInt()}",
        )

        Text(
            text = stringResource(R.string.color_saturation),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textMuted,
        )
        StudioSlider(
            value = sat,
            onValueChange = { sat = it },
            valueRange = 0f..1f,
            valueLabel = "${(sat * 100).roundToInt()}%",
        )

        Text(
            text = stringResource(R.string.color_brightness),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textMuted,
        )
        StudioSlider(
            value = value,
            onValueChange = { value = it },
            valueRange = 0.1f..1f,
            valueLabel = "${(value * 100).roundToInt()}%",
        )

        Spacer(modifier = Modifier.height(12.dp))
        PillButton(
            text = stringResource(R.string.action_apply),
            onClick = {
                onSelectColor(previewArgb)
                onDismiss()
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("apply_custom_color_button"),
        )
    }
}

@Composable
fun BrushSizeSheetContent(
    sizeDp: Float,
    colorArgb: Int,
    onSizeChange: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = StudioTheme.palette
    Column(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = palette.background,
            border = BorderStroke(1.dp, palette.border),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(sizeDp.coerceIn(2f, 40f).dp)
                        .clip(CircleShape)
                        .background(Color(colorArgb)),
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        StudioSlider(
            value = sizeDp,
            onValueChange = onSizeChange,
            valueRange = 2f..40f,
            valueLabel = "${sizeDp.roundToInt()}dp",
        )
        Spacer(modifier = Modifier.height(14.dp))
        PillButton(
            text = stringResource(R.string.action_apply),
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
