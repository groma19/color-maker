package app.colormaker.ui.palette

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.colormaker.R
import app.colormaker.data.PaintInfo
import app.colormaker.engine.mixing.Accuracy
import app.colormaker.ui.components.BackTopBar
import app.colormaker.ui.components.PaintDot
import app.colormaker.ui.components.mediumLabel

@Composable
fun PaletteScreen(
    viewModel: PaletteViewModel,
    onBack: () -> Unit,
    onOpenPaint: (paintId: Long?) -> Unit,
    onOpenPalette: (Long) -> Unit,
) {
    val loaded by viewModel.state.collectAsStateWithLifecycle()
    val state = loaded ?: return
    val info = state.info
    var dialog by remember { mutableStateOf<PaletteScreenDialog?>(null) }

    Scaffold(
        topBar = {
            BackTopBar(info.name, onBack) {
                if (!info.isStarter) PaletteMenu(onEdit = { dialog = PaletteScreenDialog.EDIT }, onDelete = { dialog = PaletteScreenDialog.DELETE })
            }
        },
        floatingActionButton = {
            if (!info.isStarter) {
                ExtendedFloatingActionButton(
                    onClick = { onOpenPaint(null) },
                    icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
                    text = { Text(stringResource(R.string.palette_add_paint)) },
                )
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Text(mediumLabel(info.medium), style = MaterialTheme.typography.titleMedium) }
            notice(info.isStarter, info.white == null, info.paints.size)?.let { (text, isStarter) ->
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(stringResource(text))
                            if (isStarter) Button(onClick = { dialog = PaletteScreenDialog.COPY }) { Text(stringResource(R.string.palette_make_copy)) }
                        }
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    info.paints.forEach { paint ->
                        PaintRow(
                            paint = paint,
                            label = accuracyLabel(paint.paint.id == info.whiteId, state.accuracy[paint.paint.id]),
                            onClick = if (info.isStarter) null else ({ onOpenPaint(paint.paint.id) }),
                        )
                    }
                }
            }
        }
    }

    when (dialog) {
        PaletteScreenDialog.EDIT -> PaletteDialog(
            title = stringResource(R.string.palette_dialog_edit),
            confirmLabel = stringResource(R.string.palette_save),
            initialName = info.name,
            medium = info.medium,
            onDismiss = { dialog = null },
            onConfirm = { name, medium ->
                dialog = null
                viewModel.update(name, checkNotNull(medium))
            },
        )
        PaletteScreenDialog.COPY -> PaletteDialog(
            title = stringResource(R.string.palette_dialog_copy),
            confirmLabel = stringResource(R.string.palette_create),
            initialName = stringResource(R.string.palette_copy_name, info.name),
            medium = null,
            onDismiss = { dialog = null },
            onConfirm = { name, _ ->
                dialog = null
                viewModel.copy(name, onOpenPalette)
            },
        )
        PaletteScreenDialog.DELETE -> AlertDialog(
            onDismissRequest = { dialog = null },
            text = { Text(stringResource(R.string.palette_delete_confirm, info.name)) },
            confirmButton = {
                TextButton(onClick = {
                    dialog = null
                    viewModel.delete(onBack)
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(R.string.cancel)) } },
        )
        null -> Unit
    }
}

private enum class PaletteScreenDialog { EDIT, COPY, DELETE }

/** The most useful hint for the palette's state, and whether it offers to copy the palette. */
private fun notice(isStarter: Boolean, missingWhite: Boolean, paintCount: Int): Pair<Int, Boolean>? = when {
    isStarter -> R.string.palette_starter_note to true
    missingWhite -> R.string.palette_needs_white to false
    paintCount < 2 -> R.string.palette_needs_more to false
    else -> null
}

@Composable
private fun accuracyLabel(isWhite: Boolean, accuracy: Accuracy?): String = stringResource(
    when {
        isWhite -> R.string.accuracy_white
        accuracy == null -> R.string.accuracy_waiting
        accuracy == Accuracy.CALIBRATED -> R.string.accuracy_calibrated
        accuracy == Accuracy.CALIBRATION_FAILED -> R.string.accuracy_failed
        else -> R.string.accuracy_basic
    },
)

@Composable
private fun PaintRow(paint: PaintInfo, label: String, onClick: (() -> Unit)?) {
    ListItem(
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
        leadingContent = { PaintDot(paint.paint.masstone, size = 32.dp) },
        headlineContent = { Text(paint.paint.name) },
        supportingContent = {
            Row {
                paint.pigmentCode?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.width(8.dp))
                }
                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )
}

@Composable
private fun PaletteMenu(onEdit: () -> Unit, onDelete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(painterResource(R.drawable.ic_more_vert), stringResource(R.string.recipe_more))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text(stringResource(R.string.palette_edit)) }, onClick = {
                expanded = false
                onEdit()
            })
            DropdownMenuItem(text = { Text(stringResource(R.string.palette_delete)) }, onClick = {
                expanded = false
                onDelete()
            })
        }
    }
}
