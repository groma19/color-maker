package app.colormaker.ui.recipe

import androidx.lifecycle.ViewModel
import app.colormaker.data.PaletteRepository
import app.colormaker.data.SolverProvider
import app.colormaker.engine.Ingredient
import app.colormaker.engine.Paint
import app.colormaker.engine.Recipe
import app.colormaker.engine.color.Srgb

data class RecipeRow(val paint: Paint, val parts: Int, val share: Double)

data class RecipeState(
    val target: Srgb,
    val exact: Recipe,
    val simplified: Recipe,
    val rows: List<RecipeRow>,
)

class RecipeViewModel(
    target: Srgb,
    paletteId: Long,
    ingredients: List<Ingredient>,
    palettes: PaletteRepository,
    solvers: SolverProvider,
) : ViewModel() {

    val state: RecipeState

    init {
        val palette = palettes.get(paletteId).palette
        val solver = solvers.forPalette(paletteId)
        val exact = solver.evaluate(target, ingredients)
        val simplified = solver.simplify(target, exact)
        val rows = exact.ingredients.indices
            .map { index ->
                RecipeRow(
                    paint = palette.paint(exact.ingredients[index].paintId),
                    parts = simplified.ingredients[index].parts.toInt(),
                    share = exact.fractions[index],
                )
            }
            .sortedByDescending { it.share }
        state = RecipeState(target, exact, simplified, rows)
    }
}
