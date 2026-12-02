package app.colormaker.engine

import app.colormaker.engine.color.Srgb
import app.colormaker.engine.mixing.Medium

/** A swatch of a paint mixed with the palette's white, used to measure how strongly the paint tints. */
data class TintSample(val color: Srgb, val paintParts: Double, val whiteParts: Double) {
    init {
        require(paintParts > 0 && whiteParts > 0) { "Both parts must be positive" }
    }

    val paintFraction: Double get() = paintParts / (paintParts + whiteParts)
}

data class Paint(
    val id: Long,
    val name: String,
    val masstone: Srgb,
    val tint: TintSample? = null,
)

data class Palette(
    val medium: Medium,
    val paints: List<Paint>,
    val whiteId: Long,
) {
    init {
        require(paints.map { it.id }.toSet().size == paints.size) { "Paint ids must be unique" }
        require(paints.any { it.id == whiteId }) { "The white must be one of the palette's paints" }
    }

    val white: Paint get() = paints.first { it.id == whiteId }

    fun paint(id: Long): Paint = paints.first { it.id == id }
}

data class Ingredient(val paintId: Long, val parts: Double)

data class Recipe(
    val ingredients: List<Ingredient>,
    val color: Srgb,
    val deltaE: Double,
) {
    val paintCount: Int get() = ingredients.size

    val fractions: List<Double>
        get() {
            val total = ingredients.sumOf { it.parts }
            return ingredients.map { it.parts / total }
        }
}
