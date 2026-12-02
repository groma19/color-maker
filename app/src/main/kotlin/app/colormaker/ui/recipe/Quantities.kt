package app.colormaker.ui.recipe

import app.colormaker.data.EaselUnit
import app.colormaker.data.MixingAmount
import app.colormaker.data.Scale
import kotlin.math.floor
import kotlin.math.roundToLong

enum class QuantityUnit { GRAMS, DROPS, MILLILITRES }

/** One paint's measured amount. [tooSmall] means its share is less than one measurable step. */
data class Portion(val amount: Double, val unit: QuantityUnit, val tooSmall: Boolean)

object Quantities {
    /** Measured amounts for each paint, or null when the recipe is to be shown in parts. */
    fun portions(parts: List<Double>, amount: MixingAmount): List<Portion>? {
        val (total, unit) = when {
            amount.scale == Scale.WALL -> amount.litres * 1000 to QuantityUnit.MILLILITRES
            amount.easelUnit == EaselUnit.GRAMS -> amount.grams to QuantityUnit.GRAMS
            amount.easelUnit == EaselUnit.DROPS -> amount.drops.toDouble() to QuantityUnit.DROPS
            else -> return null
        }
        return split(parts, total, stepFor(unit, total)).mapIndexed { index, value ->
            Portion(value, unit, tooSmall = value == 0.0 && parts[index] > 0)
        }
    }

    /** The finest amount that is practical to measure for a batch of this size. */
    fun stepFor(unit: QuantityUnit, total: Double): Double = when (unit) {
        QuantityUnit.GRAMS -> if (total < 100) 0.1 else 1.0
        QuantityUnit.DROPS -> 1.0
        QuantityUnit.MILLILITRES -> when {
            total < 500 -> 5.0
            total < 5000 -> 10.0
            else -> 50.0
        }
    }

    /**
     * Splits [total] in proportion to [parts], in whole multiples of [step], so the amounts add up
     * to exactly the total (largest-remainder rounding).
     */
    fun split(parts: List<Double>, total: Double, step: Double): List<Double> {
        val sum = parts.sum()
        if (sum <= 0 || total <= 0) return parts.map { 0.0 }
        val steps = (total / step).roundToLong()
        val exact = parts.map { it / sum * steps }
        val whole = exact.map { floor(it).toLong() }.toMutableList()
        val leftover = steps - whole.sum()
        exact.indices
            .sortedByDescending { exact[it] - whole[it] }
            .take(leftover.toInt())
            .forEach { whole[it]++ }
        return whole.map { it * step }
    }
}
