package app.colormaker.ui.recipe

import android.content.res.Resources
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.colormaker.R
import app.colormaker.data.EaselUnit
import app.colormaker.data.MixingAmount
import app.colormaker.data.Scale
import app.colormaker.engine.mixing.Medium
import app.colormaker.ui.components.PaintDot
import java.math.BigDecimal
import java.math.RoundingMode

@Composable
fun AmountCard(amount: MixingAmount, ingredients: List<EditableIngredient>, onChange: (MixingAmount) -> Unit) {
    val portions = Quantities.portions(ingredients.map { it.parts }, amount)

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.amount_title), style = MaterialTheme.typography.titleMedium)
            Choice(
                options = Scale.entries,
                selected = amount.scale,
                label = { stringResource(if (it == Scale.EASEL) R.string.scale_easel else R.string.scale_wall) },
                onSelect = { onChange(amount.copy(scale = it)) },
            )
            when (amount.scale) {
                Scale.EASEL -> {
                    Choice(
                        options = EaselUnit.entries,
                        selected = amount.easelUnit,
                        label = {
                            stringResource(
                                when (it) {
                                    EaselUnit.PARTS -> R.string.unit_parts
                                    EaselUnit.GRAMS -> R.string.unit_grams
                                    EaselUnit.DROPS -> R.string.unit_drops
                                },
                            )
                        },
                        onSelect = { onChange(amount.copy(easelUnit = it)) },
                    )
                    when (amount.easelUnit) {
                        EaselUnit.PARTS -> Hint(stringResource(R.string.amount_parts_hint))
                        EaselUnit.GRAMS -> TotalField(stringResource(R.string.amount_total_grams), amount.grams, MAX_GRAMS) {
                            onChange(amount.copy(grams = it))
                        }
                        EaselUnit.DROPS -> TotalField(stringResource(R.string.amount_total_drops), amount.drops.toDouble(), MAX_DROPS, wholeNumbers = true) {
                            onChange(amount.copy(drops = it.toInt()))
                        }
                    }
                }
                Scale.WALL -> TotalField(stringResource(R.string.amount_total_litres), amount.litres, MAX_LITRES) {
                    onChange(amount.copy(litres = it))
                }
            }

            portions?.let { list ->
                ingredients.zip(list).forEach { (ingredient, portion) ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PaintDot(ingredient.paint.masstone)
                        Text(ingredient.paint.name, Modifier.weight(1f))
                        Text(portionLabel(portion), style = MaterialTheme.typography.titleSmall)
                    }
                }
                if (list.any { it.tooSmall }) Hint(stringResource(R.string.amount_too_small))
            }
            if (amount.scale == Scale.WALL) Hint(stringResource(R.string.amount_wall_tip))
        }
    }
}

@Composable
fun MediumNote(medium: Medium) {
    Hint(
        stringResource(
            when (medium) {
                Medium.ACRYLIC -> R.string.medium_note_acrylic
                Medium.OIL -> R.string.medium_note_oil
                Medium.EGG_TEMPERA -> R.string.medium_note_egg_tempera
            },
        ),
    )
}

@Composable
private fun portionLabel(portion: Portion): String = portionText(LocalContext.current.resources, portion)

fun portionText(resources: Resources, portion: Portion): String {
    if (portion.tooSmall) return resources.getString(R.string.amount_touch)
    val value = formatAmount(portion.amount)
    return when (portion.unit) {
        QuantityUnit.GRAMS -> resources.getString(R.string.amount_grams, value)
        QuantityUnit.DROPS -> resources.getQuantityString(R.plurals.amount_drops, portion.amount.toInt(), value)
        QuantityUnit.MILLILITRES ->
            if (portion.amount >= 1000) {
                resources.getString(R.string.amount_litres, formatAmount(portion.amount / 1000))
            } else {
                resources.getString(R.string.amount_millilitres, value)
            }
    }
}

@Composable
private fun <T> Choice(options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                label = { Text(label(option)) },
            )
        }
    }
}

/** A total that is applied as soon as it is a valid, positive number. */
@Composable
private fun TotalField(label: String, value: Double, max: Double, wholeNumbers: Boolean = false, onChange: (Double) -> Unit) {
    var text by remember { mutableStateOf(formatAmount(value)) }
    fun parse(input: String) = input.trim().replace(',', '.').toDoubleOrNull()
        ?.takeIf { it > 0 && it <= max && (!wholeNumbers || it % 1.0 == 0.0) }

    OutlinedTextField(
        value = text,
        onValueChange = {
            text = it
            parse(it)?.let(onChange)
        },
        label = { Text(label) },
        isError = parse(text) == null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (wholeNumbers) KeyboardType.Number else KeyboardType.Decimal,
            imeAction = ImeAction.Done,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Up to two decimals, without trailing zeros: 2.5, 1.25, 40. */
private fun formatAmount(value: Double): String =
    BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private const val MAX_GRAMS = 10_000.0
private const val MAX_DROPS = 10_000.0
private const val MAX_LITRES = 1_000.0
