package app.colormaker.ui.recipe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.colormaker.data.MixingAmount
import app.colormaker.data.MixingSettings
import app.colormaker.data.PaletteRepository
import app.colormaker.data.SolverProvider
import app.colormaker.engine.Ingredient
import app.colormaker.engine.Paint
import app.colormaker.engine.Recipe
import app.colormaker.engine.color.Srgb
import app.colormaker.engine.mixing.Medium
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class RecipeState(
    val target: Srgb,
    val draft: RecipeDraft,
    val result: Recipe,
    val availablePaints: List<Paint>,
    val canUndo: Boolean,
    val canRedo: Boolean,
    val allLocked: Boolean,
    val medium: Medium,
) {
    fun shareOf(index: Int): Double = result.fractions[index]
}

class RecipeViewModel(
    target: Srgb,
    paletteId: Long,
    ingredients: List<Ingredient>,
    palettes: PaletteRepository,
    solvers: SolverProvider,
    private val mixingSettings: MixingSettings,
) : ViewModel() {

    private lateinit var editor: RecipeEditor
    private lateinit var medium: Medium

    val amount: StateFlow<MixingAmount> = mixingSettings.amount

    /** Edits run one at a time, in order, off the main thread: re-balancing takes a few milliseconds. */
    private val editing = Dispatchers.Default.limitedParallelism(1)

    private val _state = MutableStateFlow<RecipeState?>(null)

    /** Null while the palette loads. */
    val state: StateFlow<RecipeState?> = _state.asStateFlow()

    init {
        viewModelScope.launch(editing) {
            val palette = palettes.palette(paletteId)?.palette ?: return@launch
            medium = palette.medium
            editor = RecipeEditor(target, palette, solvers.forPalette(palette), ingredients)
            _state.value = snapshot()
        }
    }

    fun setParts(paintId: Long, parts: Double) = edit { setParts(paintId, parts) }
    fun increase(paintId: Long) = edit { increase(paintId) }
    fun decrease(paintId: Long) = edit { decrease(paintId) }
    fun toggleLock(paintId: Long) = edit { toggleLock(paintId) }
    fun setKeepTarget(keep: Boolean) = edit { setKeepTarget(keep) }
    fun add(paintId: Long) = edit { add(paintId) }
    fun remove(paintId: Long) = edit { remove(paintId) }
    fun swap(paintId: Long, replacementId: Long) = edit { swap(paintId, replacementId) }
    fun roundToWholeParts() = edit { roundToWholeParts() }
    fun undo() = edit { undo() }
    fun redo() = edit { redo() }

    fun setAmount(amount: MixingAmount) = mixingSettings.update(amount)

    private fun edit(action: RecipeEditor.() -> Unit) {
        viewModelScope.launch(editing) {
            if (!::editor.isInitialized) return@launch
            editor.action()
            _state.value = snapshot()
        }
    }

    private fun snapshot() = RecipeState(
        target = editor.target,
        draft = editor.draft,
        result = editor.result,
        availablePaints = editor.availablePaints,
        canUndo = editor.canUndo,
        canRedo = editor.canRedo,
        allLocked = editor.allLocked,
        medium = medium,
    )
}
