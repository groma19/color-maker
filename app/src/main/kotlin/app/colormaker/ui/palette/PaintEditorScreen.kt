package app.colormaker.ui.palette

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.colormaker.R
import app.colormaker.engine.color.Srgb
import app.colormaker.ui.components.BackTopBar
import app.colormaker.ui.components.Swatch
import app.colormaker.ui.components.colourName
import app.colormaker.ui.picker.ColorWheelDialog

@Composable
fun PaintEditorScreen(
    viewModel: PaintEditorViewModel,
    onBack: () -> Unit,
    onTakePhoto: () -> Unit,
    onPhotoChosen: (Uri) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val form = state.form
    var confirmingDelete by remember { mutableStateOf(false) }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(onPhotoChosen)
    }

    fun photoActions(field: SwatchField) = PhotoActions(
        onCamera = {
            viewModel.awaitPhoto(field)
            onTakePhoto()
        },
        onGallery = {
            viewModel.awaitPhoto(field)
            gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
    )

    Scaffold(
        topBar = {
            BackTopBar(stringResource(if (state.isNew) R.string.paint_new else R.string.paint_edit), onBack) {
                if (!state.isNew) {
                    IconButton(onClick = { confirmingDelete = true }) {
                        Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.paint_delete))
                    }
                }
            }
        },
    ) { padding ->
        if (!state.loaded) return@Scaffold
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = form.name,
                onValueChange = { text -> viewModel.update { copy(name = text) } },
                label = { Text(stringResource(R.string.paint_name)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = form.pigmentCode,
                onValueChange = { text -> viewModel.update { copy(pigmentCode = text) } },
                label = { Text(stringResource(R.string.paint_pigment)) },
                placeholder = { Text(stringResource(R.string.paint_pigment_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.paint_is_white), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.paint_is_white_hint), style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = form.isWhite, onCheckedChange = { checked -> viewModel.update { copy(isWhite = checked) } })
            }

            SwatchSection(
                title = stringResource(R.string.paint_masstone),
                hint = stringResource(R.string.paint_masstone_hint),
                color = form.masstone,
                onColorPicked = { picked -> viewModel.update { withSwatch(SwatchField.MASSTONE, picked) } },
                actions = photoActions(SwatchField.MASSTONE),
            )

            if (!form.isWhite) {
                SwatchSection(
                    title = stringResource(R.string.paint_tint),
                    hint = stringResource(R.string.paint_tint_hint),
                    color = form.tint,
                    onColorPicked = { picked -> viewModel.update { withSwatch(SwatchField.TINT, picked) } },
                    actions = photoActions(SwatchField.TINT),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        NumberField(stringResource(R.string.paint_tint_paint_parts), form.tintPaintParts, Modifier.weight(1f)) { text ->
                            viewModel.update { copy(tintPaintParts = text) }
                        }
                        NumberField(stringResource(R.string.paint_tint_white_parts), form.tintWhiteParts, Modifier.weight(1f)) { text ->
                            viewModel.update { copy(tintWhiteParts = text) }
                        }
                    }
                    if (form.tintHex.isNotEmpty()) {
                        TextButton(onClick = { viewModel.update { copy(tintHex = "") } }) {
                            Text(stringResource(R.string.paint_tint_clear))
                        }
                    }
                }
            }

            Button(
                onClick = { viewModel.save(onBack) },
                enabled = form.canSave,
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) {
                Text(stringResource(R.string.paint_save))
            }
        }
    }

    if (confirmingDelete) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            text = { Text(stringResource(R.string.paint_delete)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmingDelete = false
                    viewModel.delete(onBack)
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmingDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

private class PhotoActions(val onCamera: () -> Unit, val onGallery: () -> Unit)

@Composable
private fun SwatchSection(
    title: String,
    hint: String,
    color: Srgb?,
    onColorPicked: (Srgb) -> Unit,
    actions: PhotoActions,
    extra: @Composable () -> Unit = {},
) {
    var pickingColor by rememberSaveable { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            HorizontalDivider()
            if (color != null) {
                Row(
                    Modifier.fillMaxWidth().clickable { pickingColor = true },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Swatch(color, Modifier.size(64.dp))
                    Column {
                        Text(colourName(color), style = MaterialTheme.typography.bodyLarge)
                        Text(color.toHex(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { pickingColor = true }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.paint_wheel))
                }
                OutlinedButton(onClick = actions.onCamera, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.paint_camera))
                }
                OutlinedButton(onClick = actions.onGallery, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.paint_gallery))
                }
            }
            extra()
        }
    }

    if (pickingColor) {
        ColorWheelDialog(
            initial = color ?: DefaultWheelColor,
            onDismiss = { pickingColor = false },
            onPicked = { picked ->
                pickingColor = false
                onColorPicked(picked)
            },
        )
    }
}

private val DefaultWheelColor = Srgb(0.8, 0.5, 0.32)

@Composable
private fun NumberField(label: String, value: String, modifier: Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        isError = value.trim().replace(',', '.').toDoubleOrNull()?.let { it <= 0 } ?: true,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        modifier = modifier,
    )
}
