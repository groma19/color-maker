package app.colormaker.data

import app.colormaker.engine.mixing.PaintMixer
import app.colormaker.engine.solver.RecipeSolver
import java.util.concurrent.ConcurrentHashMap

/** Preparing a palette for mixing takes a moment, so solvers are built once per palette and reused. */
class SolverProvider(private val palettes: PaletteRepository) {
    private val solvers = ConcurrentHashMap<Long, RecipeSolver>()

    fun forPalette(paletteId: Long): RecipeSolver =
        solvers.getOrPut(paletteId) { RecipeSolver(PaintMixer(palettes.get(paletteId).palette)) }
}
