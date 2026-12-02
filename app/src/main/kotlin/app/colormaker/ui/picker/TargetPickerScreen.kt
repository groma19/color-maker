package app.colormaker.ui.picker

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.colormaker.R
import app.colormaker.engine.color.Srgb
import app.colormaker.ui.components.BackTopBar

@Composable
fun TargetPickerScreen(
    onBack: () -> Unit,
    onPicked: (Srgb) -> Unit,
    onTakePhoto: () -> Unit,
    onPhotoChosen: (Uri) -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(topBar = { BackTopBar(stringResource(R.string.picker_title), onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.picker_tab_wheel)) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(R.string.picker_tab_photo)) })
            }
            when (tab) {
                0 -> WheelPicker(onPicked)
                else -> PhotoSourcePicker(onTakePhoto, onPhotoChosen)
            }
        }
    }
}

@Composable
private fun PhotoSourcePicker(onTakePhoto: () -> Unit, onPhotoChosen: (Uri) -> Unit) {
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(onPhotoChosen)
    }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Button(onClick = onTakePhoto, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text(stringResource(R.string.picker_take_photo))
        }
        OutlinedButton(
            onClick = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) {
            Text(stringResource(R.string.picker_choose_photo))
        }
        Text(
            stringResource(R.string.picker_photo_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun WheelPicker(onPicked: (Srgb) -> Unit) {
    var color by rememberSaveable { mutableStateOf(hsvToSrgb(30f, 0.6f, 0.8f).toHex()) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        HsvPicker(initial = checkNotNull(Srgb.parseHex(color)), onColorChange = { color = it.toHex() })
        Button(onClick = { Srgb.parseHex(color)?.let(onPicked) }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text(stringResource(R.string.picker_find_recipes))
        }
    }
}
