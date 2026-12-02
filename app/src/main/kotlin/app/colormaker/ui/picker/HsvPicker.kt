package app.colormaker.ui.picker

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.colormaker.R
import app.colormaker.engine.color.Srgb
import app.colormaker.ui.components.HexKeyboard
import app.colormaker.ui.components.Swatch
import app.colormaker.ui.components.colourName

/** Colour wheel, brightness slider and hex field kept in step with each other. */
@Composable
fun HsvPicker(
    initial: Srgb,
    onColorChange: (Srgb) -> Unit,
    modifier: Modifier = Modifier,
    wheelPadding: Dp = 24.dp,
) {
    val start = srgbToHsv(initial)
    var hue by rememberSaveable { mutableFloatStateOf(start[0]) }
    var saturation by rememberSaveable { mutableFloatStateOf(start[1]) }
    var brightness by rememberSaveable { mutableFloatStateOf(start[2]) }
    var hexText by rememberSaveable { mutableStateOf(initial.toHex()) }
    val color = hsvToSrgb(hue, saturation, brightness)

    fun setFromHsv(h: Float, s: Float, v: Float) {
        hue = h; saturation = s; brightness = v
        val picked = hsvToSrgb(h, s, v)
        hexText = picked.toHex()
        onColorChange(picked)
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ColorWheel(
            hue = hue,
            saturation = saturation,
            brightness = brightness,
            onHueSaturationChange = { h, s -> setFromHsv(h, s, brightness) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = wheelPadding),
        )

        Text(stringResource(R.string.picker_brightness), style = MaterialTheme.typography.labelLarge)
        Slider(value = brightness, onValueChange = { setFromHsv(hue, saturation, it) })

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Swatch(color, Modifier.size(72.dp))
            OutlinedTextField(
                value = hexText,
                onValueChange = { text ->
                    hexText = text
                    Srgb.parseHex(text)?.let { parsed ->
                        val hsv = srgbToHsv(parsed)
                        hue = hsv[0]; saturation = hsv[1]; brightness = hsv[2]
                        onColorChange(parsed)
                    }
                },
                label = { Text(stringResource(R.string.picker_hex)) },
                supportingText = { Text(colourName(color)) },
                singleLine = true,
                keyboardOptions = HexKeyboard,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun ColorWheelDialog(initial: Srgb, onDismiss: () -> Unit, onPicked: (Srgb) -> Unit) {
    var color by rememberSaveable(stateSaver = SrgbSaver) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.picker_title)) },
        text = {
            HsvPicker(
                initial = initial,
                onColorChange = { color = it },
                modifier = Modifier.verticalScroll(rememberScrollState()),
                wheelPadding = 8.dp,
            )
        },
        confirmButton = { TextButton(onClick = { onPicked(color) }) { Text(stringResource(R.string.picker_use)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

private val SrgbSaver = Saver<Srgb, String>(
    save = { it.toHex() },
    restore = { Srgb.parseHex(it) },
)

internal fun hsvToSrgb(hue: Float, saturation: Float, brightness: Float): Srgb =
    Srgb.fromArgb(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness)))

private fun srgbToHsv(color: Srgb): FloatArray = FloatArray(3).also { AndroidColor.colorToHSV(color.toArgb(), it) }
