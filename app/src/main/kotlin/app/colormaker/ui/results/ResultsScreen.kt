package app.colormaker.ui.results

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.colormaker.R
import app.colormaker.data.PaletteInfo
import app.colormaker.ui.components.BackTopBar
import app.colormaker.ui.components.DeltaELine
import app.colormaker.ui.components.PaintDot
import app.colormaker.ui.components.SplitSwatch
import app.colormaker.ui.components.mediumLabel

@Composable
fun ResultsScreen(
    viewModel: ResultsViewModel,
    onBack: () -> Unit,
    onOpenRecipe: (paletteId: Long, RecipeSummary) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(topBar = { BackTopBar(stringResource(R.string.results_title), onBack) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SearchControls(
                    state = state,
                    onSelectPalette = viewModel::selectPalette,
                    onSelectMaxPaints = viewModel::selectMaxPaints,
                )
            }
            if (state.searching) {
                item {
                    Column {
                        Text(stringResource(R.string.results_searching), style = MaterialTheme.typography.labelMedium)
                        LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 4.dp))
                    }
                }
            }
            if (state.outOfReach) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                        Text(stringResource(R.string.results_out_of_reach), Modifier.padding(16.dp))
                    }
                }
            }
            state.bestMatch?.let { best ->
                item(key = "best-header") { SectionHeader(stringResource(R.string.results_best_match)) }
                item(key = "best") {
                    RecipeCard(best, state, highlighted = true, onClick = { onOpenRecipe(state.selectedPaletteId, best) })
                }
            }
            state.sections.forEach { (paintCount, recipes) ->
                item(key = "header-$paintCount") {
                    SectionHeader(pluralStringResource(R.plurals.results_section, paintCount, paintCount))
                }
                items(recipes, key = { summary -> "recipe-" + summary.exact.ingredients.joinToString { it.paintId.toString() } }) { summary ->
                    RecipeCard(summary, state, highlighted = false, onClick = { onOpenRecipe(state.selectedPaletteId, summary) })
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchControls(
    state: ResultsState,
    onSelectPalette: (Long) -> Unit,
    onSelectMaxPaints: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        var expanded by remember { mutableStateOf(false) }
        val selected = state.palettes.first { it.id == state.selectedPaletteId }

        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
            OutlinedTextField(
                value = paletteLabel(selected),
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.results_palette)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
            )
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                state.palettes.forEach { palette ->
                    DropdownMenuItem(
                        text = { Text(paletteLabel(palette)) },
                        onClick = {
                            expanded = false
                            onSelectPalette(palette.id)
                        },
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.results_max_paints), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.width(12.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                val options = ResultsViewModel.MAX_PAINTS_OPTIONS.toList()
                options.forEachIndexed { index, count ->
                    SegmentedButton(
                        selected = count == state.maxPaints,
                        onClick = { onSelectMaxPaints(count) },
                        shape = SegmentedButtonDefaults.itemShape(index, options.size),
                        label = { Text(count.toString()) },
                    )
                }
            }
        }
    }
}

@Composable
private fun paletteLabel(palette: PaletteInfo) = "${palette.name} · ${mediumLabel(palette.palette.medium)}"

@Composable
private fun SectionHeader(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun RecipeCard(summary: RecipeSummary, state: ResultsState, highlighted: Boolean, onClick: () -> Unit) {
    val colors = if (highlighted) {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    } else {
        CardDefaults.cardColors()
    }
    Card(onClick = onClick, colors = colors, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            SplitSwatch(state.target, summary.simplified.color, Modifier.size(width = 72.dp, height = 56.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                summary.paints.zip(summary.simplified.ingredients).forEach { (paint, ingredient) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PaintDot(paint.masstone, size = 14.dp)
                        Spacer(Modifier.width(6.dp))
                        val parts = ingredient.parts.toInt()
                        Text(
                            "${pluralStringResource(R.plurals.parts, parts, parts)} ${paint.name}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                DeltaELine(summary.simplified.deltaE)
            }
        }
    }
}
