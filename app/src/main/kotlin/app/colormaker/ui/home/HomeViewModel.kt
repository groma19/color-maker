package app.colormaker.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.colormaker.data.PaletteInfo
import app.colormaker.data.PaletteRepository
import app.colormaker.engine.mixing.Medium
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(private val repository: PaletteRepository) : ViewModel() {

    val palettes: StateFlow<List<PaletteInfo>?> =
        repository.palettes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun createPalette(name: String, medium: Medium, onCreated: (Long) -> Unit) {
        viewModelScope.launch { onCreated(repository.createPalette(name, medium)) }
    }
}
