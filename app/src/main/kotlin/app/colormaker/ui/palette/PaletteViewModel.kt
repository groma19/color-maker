package app.colormaker.ui.palette

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.colormaker.data.PaletteInfo
import app.colormaker.data.PaletteRepository
import app.colormaker.engine.mixing.Accuracy
import app.colormaker.engine.mixing.Medium
import app.colormaker.engine.mixing.PaintMixer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PaletteState(
    val info: PaletteInfo,
    /** Empty until the palette has a white to measure paints against. */
    val accuracy: Map<Long, Accuracy> = emptyMap(),
)

class PaletteViewModel(
    private val paletteId: Long,
    private val repository: PaletteRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<PaletteState?>(null)

    /** Null while loading, or once the palette has been deleted. */
    val state: StateFlow<PaletteState?> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.palettes
                .map { all -> all.firstOrNull { it.id == paletteId } }
                .collect { info ->
                    _state.value = info?.let { PaletteState(it, accuracyOf(it)) }
                }
        }
    }

    fun update(name: String, medium: Medium) {
        viewModelScope.launch { repository.updatePalette(paletteId, name, medium) }
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deletePalette(paletteId)
            onDeleted()
        }
    }

    fun copy(name: String, onCopied: (Long) -> Unit) {
        viewModelScope.launch { onCopied(repository.copyPalette(paletteId, name)) }
    }

    private suspend fun accuracyOf(info: PaletteInfo): Map<Long, Accuracy> {
        if (info.white == null) return emptyMap()
        return withContext(Dispatchers.Default) {
            val mixer = PaintMixer(info.palette)
            info.paints.associate { it.paint.id to mixer.accuracyOf(it.paint.id) }
        }
    }
}
