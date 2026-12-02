package app.colormaker.ui.recipe

import app.colormaker.engine.Ingredient
import app.colormaker.engine.color.Lab
import app.colormaker.engine.color.deltaE2000

sealed interface MixingTip {
    /** Put the paint with the largest share down first and work the others into it. */
    data class StartWith(val paintId: Long) : MixingTip

    /** A small change in this paint shifts the colour a lot, so it goes in last, bit by bit. */
    data class AddSlowly(val paintId: Long) : MixingTip
}

object MixingTips {
    /** ΔE00 caused by adding one percent of the mix more of a paint, above which it counts as strong. */
    private const val STRONG_PER_PERCENT = 1.0

    fun forRecipe(ingredients: List<Ingredient>, colourOf: (List<Ingredient>) -> Lab): List<MixingTip> {
        if (ingredients.size < 2) return emptyList()
        val base = ingredients.maxBy { it.parts }
        val mixed = colourOf(ingredients)
        val onePercent = ingredients.sumOf { it.parts } / 100

        val strong = ingredients
            .filter { it != base }
            .filter { candidate ->
                val nudged = ingredients.map { if (it == candidate) it.copy(parts = it.parts + onePercent) else it }
                colourOf(nudged).deltaE2000(mixed) > STRONG_PER_PERCENT
            }
            .map { MixingTip.AddSlowly(it.paintId) }

        return listOf(MixingTip.StartWith(base.paintId)) + strong
    }
}
