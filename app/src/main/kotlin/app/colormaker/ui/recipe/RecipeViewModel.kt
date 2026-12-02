package app.colormaker.ui.recipe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.colormaker.data.MixingAmount
import app.colormaker.data.MixingSettings
import app.colormaker.data.PaletteInfo
import app.colormaker.data.PaletteRepository
import app.colormaker.data.SavedIngredient
import app.colormaker.data.SavedRecipe
import app.colormaker.data.SavedRecipes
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class RecipeState(
    val target: Srgb,
    val draft: RecipeDraft,
    val result: Recipe,
    val availablePaints: List<Paint>,
    val canUndo: Boolean,
    val canRedo: Boolean,
    val allLocked: Boolean,
    val paletteName: String,
    val medium: Medium,
    val tips: List<MixingTip>,
    /** Set when this recipe was opened from, or has been saved to, the saved recipes. */
    val saved: SavedRecipe?,
) {
    fun shareOf(index: Int): Double = result.fractions[index]
}

class RecipeViewModel(
    target: Srgb,
    private val paletteId: Long,
    ingredients: List<Ingredient>,
    palettes: PaletteRepository,
    solvers: SolverProvider,
    private val mixingSettings: MixingSettings,
    private val savedRecipes: SavedRecipes,
    savedRecipeId: Long?,
) : ViewModel() {

    private lateinit var editor: RecipeEditor
    private lateinit var palette: PaletteInfo
    private var saved: SavedRecipe? = null

    val amount: StateFlow<MixingAmount> = mixingSettings.amount

    /** Edits run one at a time, in order, off the main thread: re-balancing takes a few milliseconds. */
    private val editing = Dispatchers.Default.limitedParallelism(1)

    private val _state = MutableStateFlow<RecipeState?>(null)

    /** Null while the palette loads. */
    val state: StateFlow<RecipeState?> = _state.asStateFlow()

    init {
        viewModelScope.launch(editing) {
            palette = palettes.palette(paletteId) ?: return@launch
            saved = savedRecipeId?.let { savedRecipes.recipe(it).first() }
            editor = RecipeEditor(target, palette.palette, solvers.forPalette(palette.palette), ingredients)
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

    /** Saves the recipe as it is now; a recipe opened from the saved ones is updated in place. */
    fun save(name: String, note: String, onSaved: () -> Unit) {
        viewModelScope.launch {
            val recipe = withContext(editing) {
                val result = editor.result
                SavedRecipe(
                    id = saved?.id ?: 0,
                    name = name,
                    note = note,
                    target = editor.target,
                    mix = result.color,
                    paletteId = paletteId,
                    paletteName = palette.name,
                    medium = palette.medium,
                    ingredients = editor.draft.ingredients.map {
                        SavedIngredient(it.paint.id, it.paint.name, it.paint.masstone, it.parts)
                    },
                    deltaE = result.deltaE,
                    createdAt = saved?.createdAt ?: System.currentTimeMillis(),
                )
            }
            val id = savedRecipes.save(recipe)
            withContext(editing) {
                saved = recipe.copy(id = id, name = name.trim(), note = note.trim())
                _state.value = snapshot()
            }
            onSaved()
        }
    }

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
        paletteName = palette.name,
        medium = palette.medium,
        tips = editor.tips,
        saved = saved,
    )
}
