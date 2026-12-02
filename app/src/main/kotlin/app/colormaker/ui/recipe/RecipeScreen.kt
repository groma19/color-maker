package app.colormaker.ui.recipe

import android.content.res.Resources
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.colormaker.R
import app.colormaker.data.MixingAmount
import app.colormaker.engine.Paint
import app.colormaker.ui.components.BackTopBar
import app.colormaker.ui.components.DeltaETier
import app.colormaker.ui.components.PaintDot
import app.colormaker.ui.components.SplitSwatch
import app.colormaker.ui.components.formatParts
import app.colormaker.ui.components.partsLabel
import kotlinx.coroutines.launch

@Composable
fun RecipeScreen(viewModel: RecipeViewModel, onBack: () -> Unit) {
    val loaded by viewModel.state.collectAsStateWithLifecycle()
    val state = loaded ?: return
    val amount by viewModel.amount.collectAsStateWithLifecycle()
    var paintChoice by remember { mutableStateOf<PaintChoice?>(null) }
    var partsEditing by remember { mutableStateOf<EditableIngredient?>(null) }
    var saving by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val savedMessage = stringResource(R.string.recipe_saved)

    Scaffold(
        topBar = {
            BackTopBar(stringResource(R.string.recipe_title), onBack) {
                IconButton(onClick = viewModel::undo, enabled = state.canUndo) {
                    Icon(painterResource(R.drawable.ic_undo), stringResource(R.string.recipe_undo))
                }
                IconButton(onClick = viewModel::redo, enabled = state.canRedo) {
                    Icon(painterResource(R.drawable.ic_redo), stringResource(R.string.recipe_redo))
                }
                IconButton(onClick = { saving = true }) {
                    Icon(painterResource(R.drawable.ic_bookmark), stringResource(R.string.recipe_save))
                }
                IconButton(onClick = { context.shareRecipe(state.toShareable(amount, context.resources)) }) {
                    Icon(painterResource(R.drawable.ic_share), stringResource(R.string.recipe_share))
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Comparison(state)
            KeepTargetSwitch(state, viewModel::setKeepTarget)

            Card(Modifier.fillMaxWidth()) {
                state.draft.ingredients.forEachIndexed { index, ingredient ->
                    if (index > 0) HorizontalDivider()
                    IngredientRow(
                        ingredient = ingredient,
                        share = state.shareOf(index),
                        canRemove = state.draft.ingredients.size > 1,
                        canSwap = state.availablePaints.isNotEmpty(),
                        onIncrease = { viewModel.increase(ingredient.paint.id) },
                        onDecrease = { viewModel.decrease(ingredient.paint.id) },
                        onEditParts = { partsEditing = ingredient },
                        onToggleLock = { viewModel.toggleLock(ingredient.paint.id) },
                        onSwap = { paintChoice = PaintChoice.Swap(ingredient.paint.id) },
                        onRemove = { viewModel.remove(ingredient.paint.id) },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = { paintChoice = PaintChoice.Add },
                    enabled = state.availablePaints.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(painterResource(R.drawable.ic_add), contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.recipe_add_paint))
                }
                OutlinedButton(onClick = viewModel::roundToWholeParts, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.recipe_round), textAlign = TextAlign.Center)
                }
            }

            TipsCard(state.tips, state.draft.ingredients)

            AmountCard(amount, state.draft.ingredients, viewModel::setAmount)

            MediumNote(state.medium)
            Text(
                stringResource(R.string.recipe_test_tip),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (saving) {
        SaveDialog(
            initialName = state.saved?.name ?: stringResource(R.string.save_default_name, state.target.toHex()),
            initialNote = state.saved?.note.orEmpty(),
            onDismiss = { saving = false },
            onSave = { name, note ->
                saving = false
                viewModel.save(name, note) { scope.launch { snackbar.showSnackbar(savedMessage) } }
            },
        )
    }

    paintChoice?.let { choice ->
        PaintPickerDialog(
            paints = state.availablePaints,
            onDismiss = { paintChoice = null },
            onPick = { paint ->
                paintChoice = null
                when (choice) {
                    PaintChoice.Add -> viewModel.add(paint.id)
                    is PaintChoice.Swap -> viewModel.swap(choice.paintId, paint.id)
                }
            },
        )
    }

    partsEditing?.let { ingredient ->
        PartsDialog(
            ingredient = ingredient,
            onDismiss = { partsEditing = null },
            onConfirm = { parts ->
                partsEditing = null
                viewModel.setParts(ingredient.paint.id, parts)
            },
        )
    }
}

private sealed interface PaintChoice {
    data object Add : PaintChoice
    data class Swap(val paintId: Long) : PaintChoice
}

@Composable
private fun Comparison(state: RecipeState) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.recipe_target), Modifier.weight(1f), textAlign = TextAlign.Center)
            Text(stringResource(R.string.recipe_mix), Modifier.weight(1f), textAlign = TextAlign.Center)
        }
        SplitSwatch(state.target, state.result.color, Modifier.fillMaxWidth().height(140.dp))
        Text(
            "${stringResource(DeltaETier.of(state.result.deltaE).label)} · " +
                stringResource(R.string.delta_e_value, state.result.deltaE),
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
private fun KeepTargetSwitch(state: RecipeState, onChange: (Boolean) -> Unit) {
    val keepTarget = state.draft.keepTarget
    Card(
        colors = if (keepTarget) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        } else {
            CardDefaults.cardColors()
        },
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.recipe_keep_target), style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(
                        when {
                            keepTarget && state.allLocked -> R.string.recipe_all_locked
                            keepTarget -> R.string.recipe_keep_target_on
                            else -> R.string.recipe_keep_target_off
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Spacer(Modifier.width(12.dp))
            Switch(checked = keepTarget, onCheckedChange = onChange)
        }
    }
}

@Composable
private fun IngredientRow(
    ingredient: EditableIngredient,
    share: Double,
    canRemove: Boolean,
    canSwap: Boolean,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
    onEditParts: () -> Unit,
    onToggleLock: () -> Unit,
    onSwap: () -> Unit,
    onRemove: () -> Unit,
) {
    Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PaintDot(ingredient.paint.masstone, size = 28.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(ingredient.paint.name, style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(R.string.recipe_share_of_mix, share * 100),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconToggleButton(checked = ingredient.locked, onCheckedChange = { onToggleLock() }) {
                Icon(
                    painterResource(if (ingredient.locked) R.drawable.ic_lock else R.drawable.ic_lock_open),
                    stringResource(if (ingredient.locked) R.string.recipe_unlock else R.string.recipe_lock, ingredient.paint.name),
                )
            }
            RowMenu(ingredient.paint.name, canSwap = canSwap, canRemove = canRemove, onSwap = onSwap, onRemove = onRemove)
        }
        Row(Modifier.padding(start = 32.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDecrease, enabled = ingredient.parts > 0.5) {
                Icon(painterResource(R.drawable.ic_remove), stringResource(R.string.recipe_less, ingredient.paint.name))
            }
            Text(
                partsLabel(ingredient.parts),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .width(110.dp)
                    .clickable(onClick = onEditParts)
                    .padding(vertical = 8.dp),
            )
            IconButton(onClick = onIncrease) {
                Icon(painterResource(R.drawable.ic_add), stringResource(R.string.recipe_more_paint, ingredient.paint.name))
            }
        }
    }
}

@Composable
private fun RowMenu(paintName: String, canSwap: Boolean, canRemove: Boolean, onSwap: () -> Unit, onRemove: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(painterResource(R.drawable.ic_more_vert), stringResource(R.string.recipe_more_for, paintName))
        }
        RowMenuItems(expanded, canSwap, canRemove, onDismiss = { expanded = false }, onSwap, onRemove)
    }
}

@Composable
private fun RowMenuItems(
    expanded: Boolean,
    canSwap: Boolean,
    canRemove: Boolean,
    onDismiss: () -> Unit,
    onSwap: () -> Unit,
    onRemove: () -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.recipe_swap)) },
            enabled = canSwap,
            onClick = {
                onDismiss()
                onSwap()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.recipe_remove)) },
            enabled = canRemove,
            onClick = {
                onDismiss()
                onRemove()
            },
        )
    }
}

@Composable
private fun PaintPickerDialog(paints: List<Paint>, onDismiss: () -> Unit, onPick: (Paint) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.recipe_choose_paint)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                paints.forEach { paint ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onPick(paint) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PaintDot(paint.masstone, size = 24.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(paint.name, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun PartsDialog(ingredient: EditableIngredient, onDismiss: () -> Unit, onConfirm: (Double) -> Unit) {
    var text by remember { mutableStateOf(formatParts(ingredient.parts)) }
    val parsed = text.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.recipe_edit_parts, ingredient.paint.name)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(stringResource(R.string.recipe_parts_label)) },
                singleLine = true,
                isError = parsed == null,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = { parsed?.let(onConfirm) }, enabled = parsed != null) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun SaveDialog(initialName: String, initialNote: String, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var name by remember { mutableStateOf(initialName) }
    var note by remember { mutableStateOf(initialNote) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.save_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.save_dialog_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.save_dialog_note)) },
                    placeholder = { Text(stringResource(R.string.save_dialog_note_hint)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, note) }, enabled = name.isNotBlank()) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

private fun RecipeState.toShareable(amount: MixingAmount, resources: Resources): ShareableRecipe {
    val ingredients = draft.ingredients
    val portions = Quantities.portions(ingredients.map { it.parts }, amount)
    return ShareableRecipe(
        name = saved?.name,
        target = target,
        deltaE = result.deltaE,
        paletteName = paletteName,
        medium = medium,
        ingredients = ingredients.map { it.paint.name to it.parts },
        amounts = portions?.zip(ingredients) { portion, ingredient -> "${portionText(resources, portion)} ${ingredient.paint.name}" },
    )
}
