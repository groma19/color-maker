package app.colormaker.data

import app.colormaker.engine.Palette
import app.colormaker.engine.mixing.PaintMixer
import app.colormaker.engine.solver.RecipeSolver

/**
 * Preparing a palette for mixing takes a moment, so solvers are reused. They are keyed by the
 * palette's content, so editing a paint gives a fresh solver.
 */
class SolverProvider {
    private val solvers = object : LinkedHashMap<Palette, RecipeSolver>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Palette, RecipeSolver>) = size > MAX_CACHED
    }

    @Synchronized
    fun forPalette(palette: Palette): RecipeSolver = solvers.getOrPut(palette) { RecipeSolver(PaintMixer(palette)) }

    private companion object {
        const val MAX_CACHED = 8
    }
}
