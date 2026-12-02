package app.colormaker.ui.saved

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.colormaker.R
import app.colormaker.data.SavedRecipe
import app.colormaker.ui.components.BackTopBar
import app.colormaker.ui.components.DeltaELine
import app.colormaker.ui.components.PaintDot
import app.colormaker.ui.components.SplitSwatch
import app.colormaker.ui.components.mediumLabel
import app.colormaker.ui.components.partsLabel
import app.colormaker.ui.recipe.ShareableRecipe
import app.colormaker.ui.recipe.shareRecipe

@Composable
fun SavedRecipeScreen(viewModel: SavedRecipeViewModel, onBack: () -> Unit, onOpenInEditor: (SavedRecipe) -> Unit) {
    val loaded by viewModel.state.collectAsStateWithLifecycle()
    val state = loaded ?: return
    val recipe = state.recipe
    val context = LocalContext.current
    var confirmingDelete by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            BackTopBar(recipe.name, onBack) {
                IconButton(onClick = { context.shareRecipe(recipe.toShareable()) }) {
                    Icon(painterResource(R.drawable.ic_share), stringResource(R.string.recipe_share))
                }
                IconButton(onClick = { confirmingDelete = true }) {
                    Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.saved_delete))
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SplitSwatch(recipe.target, recipe.mix, Modifier.fillMaxWidth().height(120.dp))
            Text(
                stringResource(
                    R.string.saved_from,
                    recipe.paletteName,
                    mediumLabel(recipe.medium),
                    DateUtils.formatDateTime(context, recipe.createdAt, DateUtils.FORMAT_SHOW_DATE),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (recipe.note.isNotBlank()) Text(recipe.note, style = MaterialTheme.typography.bodyLarge)

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    recipe.ingredients.forEach { item ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PaintDot(item.paintColor, size = 28.dp)
                            Text(item.paintName, Modifier.weight(1f).padding(start = 12.dp))
                            Text(partsLabel(item.parts), style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    DeltaELine(recipe.deltaE)
                }
            }

            if (state.editable) {
                Button(onClick = { onOpenInEditor(recipe) }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                    Text(stringResource(R.string.saved_open))
                }
            } else {
                Text(
                    stringResource(R.string.saved_palette_gone),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (confirmingDelete) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            text = { Text(stringResource(R.string.saved_delete_confirm, recipe.name)) },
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

private fun SavedRecipe.toShareable() = ShareableRecipe(
    name = name,
    target = target,
    deltaE = deltaE,
    paletteName = paletteName,
    medium = medium,
    ingredients = ingredients.map { it.paintName to it.parts },
)
