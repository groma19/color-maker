package app.colormaker.engine.solver

import app.colormaker.engine.Ingredient
import app.colormaker.engine.Recipe
import app.colormaker.engine.color.Lab
import app.colormaker.engine.color.Srgb
import app.colormaker.engine.color.deltaE2000
import app.colormaker.engine.color.toLab
import app.colormaker.engine.color.toSrgb
import app.colormaker.engine.math.nelderMead
import app.colormaker.engine.mixing.OpticalPaint
import app.colormaker.engine.mixing.PaintMixer
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln

class RecipeSolver(
    private val mixer: PaintMixer,
    private val settings: SolverSettings = SolverSettings(),
) {

    /**
     * Finds recipes of up to [maxPaints] paints for [target]. Emits the ranked results after each
     * recipe size is done, so the best simple recipes can be shown while larger ones are searched.
     */
    fun search(target: Srgb, maxPaints: Int): Flow<List<Recipe>> = flow {
        val targetLab = target.toLab()
        val ids = mixer.paintIds
        val found = mutableListOf<Candidate>()

        var previous = ids.map { candidate(targetLab, listOf(it), doubleArrayOf(1.0)) }
        found += previous
        emit(ranked(found))

        for (size in 2..maxPaints.coerceAtMost(ids.size)) {
            val seeds = previous.sortedBy { it.deltaE }.take(if (size == 2) ids.size else settings.beamWidth)
            val starts = seeds
                .flatMap { seed -> ids.filter { it !in seed.paintIds }.map { seed to it } }
                .distinctBy { (seed, added) -> (seed.paintIds + added).toSet() }
                .map { (seed, added) -> bestStart(targetLab, seed, added) }
            currentCoroutineContext().ensureActive()

            previous = starts
                .sortedBy { it.deltaE }
                .take(settings.refinedPerSize)
                .map { refine(targetLab, it) }
            found += previous.filter { it.deltaE < it.extendedDeltaE - settings.minimumImprovement }
            emit(ranked(found))
        }
    }

    /**
     * Adjusts the amounts of the unlocked ingredients so the mix gets as close to [target] as possible.
     * Locked ingredients keep their parts exactly.
     */
    fun rebalance(target: Srgb, ingredients: List<Ingredient>, lockedPaintIds: Set<Long>): Recipe {
        val targetLab = target.toLab()
        val locked = ingredients.map { it.paintId in lockedPaintIds }.toMutableList()
        if (locked.none { it }) locked[0] = true
        val free = ingredients.indices.filter { !locked[it] }
        if (free.isEmpty()) return evaluate(target, ingredients)

        val scale = ingredients.indices.filter { locked[it] }.map { ingredients[it].parts }.average()
        val paints = ingredients.map { mixer.opticalOf(it.paintId) }
        val parts = ingredients.map { it.parts }.toDoubleArray()

        fun applyFree(point: DoubleArray) {
            free.forEachIndexed { index, ingredient -> parts[ingredient] = scale * exp(point[index].coerceIn(-12.0, 12.0)) }
        }

        val start = DoubleArray(free.size) { ln(ingredients[free[it]].parts.coerceAtLeast(1e-3 * scale) / scale) }
        val best = nelderMead(start) { point ->
            applyFree(point)
            mixer.mixLab(paints, parts).deltaE2000(targetLab)
        }
        applyFree(best.point)
        return evaluate(target, ingredients.mapIndexed { index, it -> it.copy(parts = parts[index]) })
    }

    /**
     * Rewrites [recipe] in small whole parts (like 1 : 3) that a painter can measure, giving up at
     * most [SolverSettings.simplificationTolerance] of ΔE compared with the exact recipe.
     */
    fun simplify(target: Srgb, recipe: Recipe): Recipe {
        val fractions = recipe.fractions
        val candidates = (recipe.paintCount..settings.maxSimplifiedParts).flatMap { total ->
            wholePartCandidates(fractions.map { it * total })
        }.distinct().map { parts ->
            evaluate(target, recipe.ingredients.mapIndexed { index, it -> it.copy(parts = parts[index].toDouble()) })
        }
        val acceptable = recipe.deltaE + settings.simplificationTolerance
        return candidates
            .filter { it.deltaE <= acceptable }
            .minWithOrNull(compareBy<Recipe> { it.ingredients.sumOf { ingredient -> ingredient.parts } }.thenBy { it.deltaE })
            ?: candidates.minBy { it.deltaE }
    }

    fun evaluate(target: Srgb, ingredients: List<Ingredient>): Recipe {
        val mixed = mixer.mix(ingredients)
        return Recipe(ingredients, mixed.srgb, mixed.lab.deltaE2000(target.toLab()))
    }

    private fun wholePartCandidates(exact: List<Double>): List<List<Int>> =
        exact.fold(listOf(emptyList())) { partial, value ->
            val below = floor(value).toInt().coerceAtLeast(1)
            partial.flatMap { prefix -> listOf(below, below + 1).distinct().map { prefix + it } }
        }

    private fun bestStart(targetLab: Lab, seed: Candidate, added: Long): Candidate {
        val paintIds = seed.paintIds + added
        val shares = if (seed.paintIds.size == 1) PAIR_SHARES else ADDED_SHARES
        return shares
            .map { share -> DoubleArray(paintIds.size) { if (it < seed.paintIds.size) seed.fractions[it] * (1 - share) else share } }
            .map { candidate(targetLab, paintIds, it, extendedDeltaE = seed.deltaE) }
            .minBy { it.deltaE }
    }

    private fun refine(targetLab: Lab, start: Candidate): Candidate {
        val paints = start.paintIds.map { mixer.opticalOf(it) }
        val logRatios = DoubleArray(start.fractions.size - 1) { ln(start.fractions[it + 1] / start.fractions[0]) }
        val best = nelderMead(logRatios) { point -> deltaE(targetLab, paints, softmax(point)) }
        return candidate(targetLab, start.paintIds, softmax(best.point), start.extendedDeltaE)
    }

    private fun candidate(
        targetLab: Lab,
        paintIds: List<Long>,
        fractions: DoubleArray,
        extendedDeltaE: Double = Double.POSITIVE_INFINITY,
    ) = Candidate(
        paintIds = paintIds,
        fractions = fractions,
        deltaE = deltaE(targetLab, paintIds.map { mixer.opticalOf(it) }, fractions),
        extendedDeltaE = extendedDeltaE,
    )

    private fun deltaE(targetLab: Lab, paints: List<OpticalPaint>, amounts: DoubleArray) =
        mixer.mixLab(paints, amounts).deltaE2000(targetLab)

    private fun ranked(found: List<Candidate>): List<Recipe> = found
        .groupBy { it.paintIds.size }
        .flatMap { (_, sameSize) ->
            sameSize.distinctBy { it.paintIds.toSet() }.sortedBy { it.deltaE }.take(settings.resultsPerSize)
        }
        .sortedBy { it.deltaE + settings.extraPaintPenalty * (it.paintIds.size - 1) }
        .map { it.toRecipe() }

    private fun Candidate.toRecipe(): Recipe {
        val ingredients = paintIds.mapIndexed { index, id -> Ingredient(id, fractions[index]) }
        val lab = mixer.mix(ingredients).lab
        return Recipe(ingredients, lab.toSrgb(), deltaE)
    }

    /** [extendedDeltaE] is the ΔE of the smaller recipe this one was built from. */
    private class Candidate(
        val paintIds: List<Long>,
        val fractions: DoubleArray,
        val deltaE: Double,
        val extendedDeltaE: Double,
    )

    private companion object {
        val PAIR_SHARES = (1..19).map { it / 20.0 }
        val ADDED_SHARES = listOf(0.03, 0.08, 0.15, 0.3, 0.5)

        fun softmax(logRatios: DoubleArray): DoubleArray {
            val weights = DoubleArray(logRatios.size + 1) { if (it == 0) 1.0 else exp(logRatios[it - 1].coerceIn(-12.0, 12.0)) }
            val total = weights.sum()
            return DoubleArray(weights.size) { weights[it] / total }
        }
    }
}

