package app.colormaker.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.colormaker.R
import app.colormaker.engine.mixing.Medium

@Composable
fun mediumLabel(medium: Medium): String = stringResource(
    when (medium) {
        Medium.ACRYLIC -> R.string.medium_acrylic
        Medium.OIL -> R.string.medium_oil
        Medium.EGG_TEMPERA -> R.string.medium_egg_tempera
    },
)

fun formatParts(parts: Double): String =
    if (parts == Math.rint(parts)) parts.toLong().toString() else "%.1f".format(parts)

@Composable
fun partsLabel(parts: Double): String {
    val formatted = formatParts(parts)
    return pluralStringResource(R.plurals.parts, if (formatted == "1") 1 else 2, formatted)
}
