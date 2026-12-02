package app.colormaker.engine.solver

data class SolverSettings(
    /** Best combinations of one size that are extended by one more paint. */
    val beamWidth: Int = 40,
    /** Most promising combinations per size that get fully optimised. */
    val refinedPerSize: Int = 40,
    /** Recipes kept per paint count in the results. */
    val resultsPerSize: Int = 5,
    /** A paint below this share isn't really needed, so the recipe is dropped as a duplicate. */
    val minimumFraction: Double = 0.02,
    /** ΔE added to a recipe's ranking score for every paint beyond the first. */
    val extraPaintPenalty: Double = 0.5,
    /** Largest total of whole parts in a simplified recipe. */
    val maxSimplifiedParts: Int = 20,
    /** How much ΔE may be given up for a simpler whole-part recipe. */
    val simplificationTolerance: Double = 0.5,
)
