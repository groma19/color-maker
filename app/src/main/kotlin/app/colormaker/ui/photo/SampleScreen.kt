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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import app.colormaker.ui.components.colourName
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
                        val (active, other) = if (state.pickingWhite) state.white to state.colour else state.colour to state.white
                        PhotoViewer(
                            image = image,
                            point = active?.point,
                            radius = if (state.pickingWhite) state.radius else state.colourRadius,
                            onPointChange = viewModel::moveTo,
                            otherPoint = other?.point,
                            otherRadius = if (state.pickingWhite) state.colourRadius else state.radius,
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
            stringResource(if (state.pickingWhite) R.string.sample_white_picking else R.string.sample_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ModeSelector(state.mode, enabled = !state.pickingWhite, onSelect = viewModel::setMode)
        if (state.mode == SampleMode.AREA || state.pickingWhite) {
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
        WhiteReferenceRow(state, viewModel)
        state.color?.let { color ->
            ResultRow(color, state.colour?.seen.takeIf { state.white != null }, enabled = !state.pickingWhite, onPicked)
        }
    }
}

@Composable
private fun ModeSelector(selected: SampleMode, enabled: Boolean, onSelect: (SampleMode) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        val modes = SampleMode.entries
        modes.forEachIndexed { index, mode ->
            SegmentedButton(
                selected = selected == mode,
                onClick = { onSelect(mode) },
                enabled = enabled,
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
}

@Composable
private fun WhiteReferenceRow(state: SampleState, viewModel: SampleViewModel) {
    val white = state.white
    val reference = state.whiteReference
    when {
        white == null -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(R.string.sample_white_add_hint),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(onClick = viewModel::startPickingWhite) { Text(stringResource(R.string.sample_white_add)) }
        }
        else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Swatch(white.seen, Modifier.size(32.dp))
                Text(
                    stringResource(R.string.sample_white_set),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f),
                )
                if (state.pickingWhite) {
                    Button(onClick = viewModel::finishPickingWhite) { Text(stringResource(R.string.sample_white_done)) }
                } else {
                    TextButton(onClick = viewModel::startPickingWhite) { Text(stringResource(R.string.sample_white_change)) }
                    TextButton(onClick = viewModel::removeWhite) { Text(stringResource(R.string.sample_white_remove)) }
                }
            }
            val warning = when {
                reference == null -> null
                reference.isClipped -> R.string.sample_white_clipped
                reference.isTooDark -> R.string.sample_white_dark
                else -> null
            }
            warning?.let {
                Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun ResultRow(color: Srgb, uncorrected: Srgb?, enabled: Boolean, onPicked: (Srgb) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Swatch(color, Modifier.size(56.dp))
        Column(Modifier.weight(1f)) {
            Text(color.toHex(), style = MaterialTheme.typography.titleMedium)
            Text(colourName(color), style = MaterialTheme.typography.bodySmall)
            uncorrected?.let {
                Text(
                    stringResource(R.string.sample_uncorrected, it.toHex()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Button(onClick = { onPicked(color) }, enabled = enabled) { Text(stringResource(R.string.sample_use)) }
    }
}
