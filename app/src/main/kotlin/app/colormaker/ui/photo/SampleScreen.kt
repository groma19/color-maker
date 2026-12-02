package app.colormaker.ui.photo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.colormaker.R
import app.colormaker.engine.color.Srgb
import app.colormaker.ui.components.BackTopBar
import app.colormaker.ui.components.Swatch
import kotlin.math.roundToInt

@Composable
fun SampleScreen(viewModel: SampleViewModel, onBack: () -> Unit, onPicked: (Srgb) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(topBar = { BackTopBar(stringResource(R.string.sample_title), onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            val photo = state.photo
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                when {
                    state.failed -> Text(stringResource(R.string.sample_failed), Modifier.padding(32.dp))
                    photo == null -> CircularProgressIndicator()
                    else -> {
                        val image = remember(photo) { photo.asImageBitmap() }
                        PhotoViewer(
                            image = image,
                            point = state.point,
                            radius = state.effectiveRadius,
                            onPointChange = viewModel::sampleAt,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
            if (photo != null) SampleControls(state, viewModel, onPicked)
        }
    }
}

@Composable
private fun SampleControls(state: SampleState, viewModel: SampleViewModel, onPicked: (Srgb) -> Unit) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(R.string.sample_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            val modes = SampleMode.entries
            modes.forEachIndexed { index, mode ->
                SegmentedButton(
                    selected = state.mode == mode,
                    onClick = { viewModel.setMode(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                    label = {
                        Text(
                            stringResource(
                                when (mode) {
                                    SampleMode.AREA -> R.string.sample_mode_area
                                    SampleMode.PIXEL -> R.string.sample_mode_pixel
                                },
                            ),
                        )
                    },
                )
            }
        }
        if (state.mode == SampleMode.AREA) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.sample_area_size), style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = state.radius.toFloat(),
                    onValueChange = { viewModel.setRadius(it.roundToInt()) },
                    valueRange = 1f..state.maxRadius.toFloat(),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        state.color?.let { color ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Swatch(color, Modifier.size(56.dp))
                Text(color.toHex(), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Button(onClick = { onPicked(color) }) { Text(stringResource(R.string.sample_use)) }
            }
        }
    }
}
