package app.colormaker.ui.results

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.colormaker.data.PaletteInfo
import app.colormaker.data.PaletteRepository
import app.colormaker.data.SolverProvider
import app.colormaker.engine.Ingredient
import app.colormaker.engine.Paint
import app.colormaker.engine.Palette
import app.colormaker.engine.Recipe
import app.colormaker.engine.color.Srgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RecipeSummary(
    val exact: Recipe,
    val simplified: Recipe,
    val paints: List<Paint>,
)

data class ResultsState(
    val target: Srgb,
    val palettes: List<PaletteInfo> = emptyList(),
    val selectedPaletteId: Long? = null,
    val maxPaints: Int = ResultsViewModel.DEFAULT_MAX_PAINTS,
    val recipes: List<RecipeSummary> = emptyList(),
    val searching: Boolean = true,
) {
    val selectedPalette: PaletteInfo? get() = palettes.firstOrNull { it.id == selectedPaletteId }

    val outOfReach: Boolean get() = !searching && recipes.isNotEmpty() && recipes.minOf { it.exact.deltaE } > 5

    /** Closeness weighed against simplicity: each extra paint has to earn its place. */
    val bestMatch: RecipeSummary?
        get() = recipes.minByOrNull { it.simplified.deltaE + EXTRA_PAINT_PENALTY * (it.exact.paintCount - 1) }

    /** Recipes that make a clearly different colour are hidden, unless nothing better exists. */
    private val usefulRecipes: List<RecipeSummary>
        get() = recipes.filter { it.simplified.deltaE < USEFUL_DELTA_E }.ifEmpty { recipes.take(3) }

    val sections: List<Pair<Int, List<RecipeSummary>>>
        get() = usefulRecipes
            .groupBy { it.exact.paintCount }
            .toSortedMap()
            .map { (count, list) -> count to list.sortedBy { it.simplified.deltaE } }

    private companion object {
        const val USEFUL_DELTA_E = 10.0
        const val EXTRA_PAINT_PENALTY = 0.5
    }
}

class ResultsViewModel(
    target: Srgb,
    palettes: PaletteRepository,
    private val solvers: SolverProvider,
) : ViewModel() {

    private val _state = MutableStateFlow(ResultsState(target = target))
    val state: StateFlow<ResultsState> = _state.asStateFlow()

    private var search: Job? = null
    private var searchedPalette: Palette? = null

    init {
        viewModelScope.launch {
            palettes.palettes
                .map { all -> all.filter { it.isUsable } }
                .distinctUntilChanged()
                .collect { usable ->
                    val selected = usable.firstOrNull { it.id == _state.value.selectedPaletteId } ?: usable.firstOrNull()
                    _state.update { it.copy(palettes = usable, selectedPaletteId = selected?.id) }
                    if (selected?.palette != searchedPalette) startSearch()
                }
        }
    }

    fun selectPalette(id: Long) {
        _state.update { it.copy(selectedPaletteId = id) }
        startSearch()
    }

    fun selectMaxPaints(count: Int) {
        _state.update { it.copy(maxPaints = count) }
        startSearch()
    }

    private fun startSearch() {
        search?.cancel()
        val current = _state.value
        val palette = current.selectedPalette?.palette ?: return
        val solver = solvers.forPalette(palette)
        searchedPalette = palette

        _state.update { it.copy(recipes = emptyList(), searching = true) }
        search = viewModelScope.launch {
            val summaries = HashMap<List<Ingredient>, RecipeSummary>()
            solver.search(current.target, current.maxPaints)
                .map { recipes ->
                    recipes.map { recipe ->
                        summaries.getOrPut(recipe.ingredients) {
                            RecipeSummary(
                                exact = recipe,
                                simplified = solver.simplify(current.target, recipe),
                                paints = recipe.ingredients.map { palette.paint(it.paintId) },
                            )
                        }
                    }
                }
                .flowOn(Dispatchers.Default)
                .collect { summaries -> _state.update { it.copy(recipes = summaries) } }
            _state.update { it.copy(searching = false) }
        }
    }

    companion object {
        const val DEFAULT_MAX_PAINTS = 3
        val MAX_PAINTS_OPTIONS = 1..5
    }
}
