package app.colormaker.ui.palette

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.colormaker.R
import app.colormaker.engine.mixing.Medium
import app.colormaker.ui.components.mediumLabel

/** Asks for a palette's name and, when [medium] is given, its medium. */
@Composable
fun PaletteDialog(
    title: String,
    confirmLabel: String,
    initialName: String,
    medium: Medium?,
    onDismiss: () -> Unit,
    onConfirm: (name: String, medium: Medium?) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var selectedMedium by remember { mutableStateOf(medium) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.palette_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                selectedMedium?.let { current ->
                    Text(stringResource(R.string.palette_medium), style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        Medium.entries.forEachIndexed { index, option ->
                            SegmentedButton(
                                selected = option == current,
                                onClick = { selectedMedium = option },
                                shape = SegmentedButtonDefaults.itemShape(index, Medium.entries.size),
                                label = { Text(mediumLabel(option), maxLines = 1) },
                                icon = {},
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name, selectedMedium) }, enabled = name.isNotBlank()) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
