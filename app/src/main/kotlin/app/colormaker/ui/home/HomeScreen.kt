package app.colormaker.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.colormaker.R
import app.colormaker.data.PaletteInfo
import app.colormaker.data.SavedRecipe
import app.colormaker.engine.mixing.Medium
import app.colormaker.ui.components.PaintDot
import app.colormaker.ui.components.SplitSwatch
import app.colormaker.ui.components.formatParts
import app.colormaker.ui.components.mediumLabel
import app.colormaker.ui.palette.PaletteDialog

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onMatchColour: () -> Unit,
    onOpenPalette: (Long) -> Unit,
    onOpenRecipe: (Long) -> Unit,
    onHowItWorks: () -> Unit,
) {
    val palettes by viewModel.palettes.collectAsStateWithLifecycle()
    val recipes by viewModel.recipes.collectAsStateWithLifecycle()
    var creating by remember { mutableStateOf(false) }
    val own = palettes.orEmpty().filter { !it.isStarter }
    val starters = palettes.orEmpty().filter { it.isStarter }

    Scaffold { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                    )
                    TextButton(onClick = onHowItWorks) { Text(stringResource(R.string.home_how_it_works)) }
                }
            }
            item {
                ElevatedCard(onClick = onMatchColour, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.home_match_colour), style = MaterialTheme.typography.titleLarge)
                        Text(stringResource(R.string.home_match_colour_hint), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            if (recipes.isNotEmpty()) {
                item {
                    Text(
                        stringResource(R.string.home_saved_recipes),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
                items(recipes, key = { "recipe-${it.id}" }) { SavedRecipeCard(it, onClick = { onOpenRecipe(it.id) }) }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.home_your_palettes),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { creating = true }) {
                        Icon(painterResource(R.drawable.ic_add), contentDescription = null)
                        Text(stringResource(R.string.home_new_palette), Modifier.padding(start = 4.dp))
                    }
                }
            }
            if (palettes != null && own.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.home_no_palettes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(own, key = { "palette-${it.id}" }) { PaletteCard(it, onClick = { onOpenPalette(it.id) }) }
            item {
                Text(
                    stringResource(R.string.home_starter_palettes),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            items(starters, key = { "palette-${it.id}" }) { PaletteCard(it, onClick = { onOpenPalette(it.id) }) }
        }
    }

    if (creating) {
        PaletteDialog(
            title = stringResource(R.string.palette_dialog_new),
            confirmLabel = stringResource(R.string.palette_create),
            initialName = "",
            medium = Medium.ACRYLIC,
            onDismiss = { creating = false },
            onConfirm = { name, medium ->
                creating = false
                viewModel.createPalette(name, checkNotNull(medium), onOpenPalette)
            },
        )
    }
}

@Composable
private fun SavedRecipeCard(recipe: SavedRecipe, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            SplitSwatch(recipe.target, recipe.mix, Modifier.size(56.dp))
            Column(Modifier.weight(1f).padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(recipe.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    recipe.ingredients.joinToString(" · ") { "${formatParts(it.parts)} ${it.paintName}" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaletteCard(info: PaletteInfo, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${info.name} · ${mediumLabel(info.medium)}", style = MaterialTheme.typography.titleSmall)
            Text(
                if (info.isStarter) {
                    stringResource(R.string.palette_approximate)
                } else {
                    pluralStringResource(R.plurals.palette_paint_count, info.paints.size, info.paints.size)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (info.paints.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    info.paints.forEach { PaintDot(it.paint.masstone, size = 24.dp) }
                }
            }
        }
    }
}
