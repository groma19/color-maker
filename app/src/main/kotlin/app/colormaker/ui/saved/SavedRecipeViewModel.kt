package app.colormaker.ui.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.colormaker.data.PaletteRepository
import app.colormaker.data.SavedRecipe
import app.colormaker.data.SavedRecipes
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SavedRecipeState(
    val recipe: SavedRecipe,
    /** The recipe's palette still has all its paints, so it can be opened in the editor. */
    val editable: Boolean,
)

class SavedRecipeViewModel(
    private val id: Long,
    private val savedRecipes: SavedRecipes,
    palettes: PaletteRepository,
) : ViewModel() {

    /** Null while loading, or once the recipe has been deleted. */
    val state: StateFlow<SavedRecipeState?> = combine(savedRecipes.recipe(id), palettes.palettes) { recipe, all ->
        recipe?.let {
            val palette = all.firstOrNull { info -> info.id == it.paletteId }
            val editable = palette != null && palette.isUsable && it.ingredients.all { item -> palette.paint(item.paintId) != null }
            SavedRecipeState(it, editable)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            savedRecipes.delete(id)
            onDeleted()
        }
    }
}
