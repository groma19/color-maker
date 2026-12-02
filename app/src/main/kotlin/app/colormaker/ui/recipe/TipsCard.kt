package app.colormaker.ui.recipe

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.colormaker.R

@Composable
fun TipsCard(tips: List<MixingTip>, ingredients: List<EditableIngredient>) {
    if (tips.isEmpty()) return
    fun nameOf(paintId: Long) = ingredients.firstOrNull { it.paint.id == paintId }?.paint?.name.orEmpty()

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.tips_title), style = MaterialTheme.typography.titleMedium)
            tips.forEach { tip ->
                val text = when (tip) {
                    is MixingTip.StartWith -> stringResource(R.string.tip_start_with, nameOf(tip.paintId))
                    is MixingTip.AddSlowly -> stringResource(R.string.tip_add_slowly, nameOf(tip.paintId))
                }
                Text("• $text", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
