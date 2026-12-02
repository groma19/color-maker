package app.colormaker.ui.picker

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.colormaker.R
import app.colormaker.engine.color.Srgb
import app.colormaker.ui.components.BackTopBar
import app.colormaker.ui.components.Swatch

@Composable
fun TargetPickerScreen(onBack: () -> Unit, onPicked: (Srgb) -> Unit) {
    var hue by rememberSaveable { mutableFloatStateOf(30f) }
    var saturation by rememberSaveable { mutableFloatStateOf(0.6f) }
    var brightness by rememberSaveable { mutableFloatStateOf(0.8f) }
    val color = hsvToSrgb(hue, saturation, brightness)
    var hexText by rememberSaveable { mutableStateOf(color.toHex()) }

    fun setFromHsv(h: Float, s: Float, v: Float) {
        hue = h; saturation = s; brightness = v
        hexText = hsvToSrgb(h, s, v).toHex()
    }

    Scaffold(topBar = { BackTopBar(stringResource(R.string.picker_title), onBack) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ColorWheel(
                hue = hue,
                saturation = saturation,
                brightness = brightness,
                onHueSaturationChange = { h, s -> setFromHsv(h, s, brightness) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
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
                        }
                    },
                    label = { Text(stringResource(R.string.picker_hex)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Button(onClick = { onPicked(color) }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text(stringResource(R.string.picker_find_recipes))
            }
        }
    }
}

private fun hsvToSrgb(hue: Float, saturation: Float, brightness: Float): Srgb =
    Srgb.fromArgb(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness)))

private fun srgbToHsv(color: Srgb): FloatArray = FloatArray(3).also { AndroidColor.colorToHSV(color.toArgb(), it) }
