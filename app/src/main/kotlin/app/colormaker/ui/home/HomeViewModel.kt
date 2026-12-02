package app.colormaker.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.colormaker.data.PaletteInfo
import app.colormaker.data.PaletteRepository
import app.colormaker.data.SavedRecipe
import app.colormaker.data.SavedRecipes
import app.colormaker.engine.mixing.Medium
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(private val repository: PaletteRepository, savedRecipes: SavedRecipes) : ViewModel() {

    val palettes: StateFlow<List<PaletteInfo>?> =
        repository.palettes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val recipes: StateFlow<List<SavedRecipe>> =
        savedRecipes.all.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun createPalette(name: String, medium: Medium, onCreated: (Long) -> Unit) {
        viewModelScope.launch { onCreated(repository.createPalette(name, medium)) }
    }
}
