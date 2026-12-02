package app.colormaker.engine.solver

data class SolverSettings(
    /** Best combinations of one size that are extended by one more paint. */
    val beamWidth: Int = 40,
    /** Most promising combinations per size that get fully optimised. */
    val refinedPerSize: Int = 40,
    /** Recipes kept per paint count in the results. */
    val resultsPerSize: Int = 5,
    /** ΔE a recipe must gain over the recipe it extends, or the added paint isn't worth mixing in. */
    val minimumImprovement: Double = 0.25,
    /** ΔE added to a recipe's ranking score for every paint beyond the first. */
    val extraPaintPenalty: Double = 0.5,
    /**
     * Largest total of whole parts in a simplified recipe. Strong paints can need 1 part in 60; the
     * smallest total within [simplificationTolerance] is chosen, so simple recipes stay simple.
     */
    val maxSimplifiedParts: Int = 100,
    /** How much ΔE may be given up for a simpler whole-part recipe. */
    val simplificationTolerance: Double = 0.5,
)
