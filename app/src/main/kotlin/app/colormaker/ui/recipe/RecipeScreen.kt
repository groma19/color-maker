package app.colormaker.ui.recipe

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.colormaker.R
import app.colormaker.ui.components.DeltaETier
import app.colormaker.ui.components.BackTopBar
import app.colormaker.ui.components.PaintDot
import app.colormaker.ui.components.SplitSwatch

@Composable
fun RecipeScreen(viewModel: RecipeViewModel, onBack: () -> Unit) {
    val state = viewModel.state

    Scaffold(topBar = { BackTopBar(stringResource(R.string.recipe_title), onBack) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.recipe_target), Modifier.weight(1f), textAlign = TextAlign.Center)
                Text(stringResource(R.string.recipe_mix), Modifier.weight(1f), textAlign = TextAlign.Center)
            }
            SplitSwatch(state.target, state.simplified.color, Modifier.fillMaxWidth().height(160.dp))

            Column {
                Text(
                    "${stringResource(DeltaETier.of(state.simplified.deltaE).label)} · " +
                        stringResource(R.string.delta_e_value, state.simplified.deltaE),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    stringResource(R.string.recipe_exact_delta, state.exact.deltaE),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(vertical = 8.dp)) {
                    state.rows.forEachIndexed { index, row ->
                        if (index > 0) HorizontalDivider()
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            PaintDot(row.paint.masstone, size = 28.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(row.paint.name, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    pluralStringResource(R.plurals.parts, row.parts, row.parts),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            Text(
                                "%.1f %%".format(row.share * 100),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Text(
                stringResource(R.string.recipe_exact_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(R.string.recipe_test_tip),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
