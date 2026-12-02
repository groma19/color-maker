package app.colormaker.ui.recipe

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import app.colormaker.R
import app.colormaker.engine.color.Srgb
import app.colormaker.engine.mixing.Medium
import app.colormaker.ui.components.ColourNames
import app.colormaker.ui.components.DeltaETier
import app.colormaker.ui.components.formatParts
import app.colormaker.ui.components.mediumName

data class ShareableRecipe(
    val name: String?,
    val target: Srgb,
    val deltaE: Double,
    val paletteName: String,
    val medium: Medium,
    val ingredients: List<Pair<String, Double>>,
    val amounts: List<String>? = null,
)

fun Context.shareRecipe(recipe: ShareableRecipe) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, recipe.name ?: resources.getString(R.string.share_heading))
        putExtra(Intent.EXTRA_TEXT, recipe.toText(resources))
    }
    startActivity(Intent.createChooser(send, null))
}

fun ShareableRecipe.toText(resources: Resources): String = buildString {
    appendLine(name ?: resources.getString(R.string.share_heading))
    appendLine(resources.getString(R.string.share_target, target.toHex(), ColourNames.describe(resources, target)))
    appendLine(resources.getString(R.string.share_palette, paletteName, resources.getString(mediumName(medium))))
    appendLine()
    ingredients.forEach { (paint, parts) ->
        val count = formatParts(parts)
        appendLine("• ${resources.getQuantityString(R.plurals.parts, if (count == "1") 1 else 2, count)} $paint")
    }
    amounts?.let { lines ->
        appendLine()
        appendLine(resources.getString(R.string.share_amounts))
        lines.forEach { appendLine("• $it") }
    }
    appendLine()
    appendLine(resources.getString(R.string.share_match, resources.getString(DeltaETier.of(deltaE).label), deltaE))
    append(resources.getString(R.string.share_footer))
}

