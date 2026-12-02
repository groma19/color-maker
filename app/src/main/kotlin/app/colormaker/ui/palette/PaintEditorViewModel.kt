package app.colormaker.ui.palette

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.colormaker.data.PaletteRepository
import app.colormaker.engine.color.Srgb
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PaintEditorState(
    val isNew: Boolean,
    val form: PaintForm = PaintForm(),
    val loaded: Boolean = false,
)

/** Edits the paint [paintId] of a palette, or adds a new paint when it is null. */
class PaintEditorViewModel(
    private val paletteId: Long,
    private val paintId: Long?,
    private val repository: PaletteRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(PaintEditorState(isNew = paintId == null))
    val state: StateFlow<PaintEditorState> = _state.asStateFlow()

    /** The swatch that the photo being picked will fill in. */
    private var awaitingPhotoFor: SwatchField? = null

    init {
        viewModelScope.launch {
            val palette = repository.palette(paletteId) ?: return@launch
            val existing = paintId?.let(palette::paint)
            val form = existing?.let { PaintForm.from(it, isWhite = it.paint.id == palette.whiteId) }
                ?: PaintForm(isWhite = palette.white == null)
            _state.update { it.copy(form = form, loaded = true) }
        }
    }

    fun update(change: PaintForm.() -> PaintForm) = _state.update { it.copy(form = it.form.change()) }

    fun awaitPhoto(field: SwatchField) {
        awaitingPhotoFor = field
    }

    fun applyPhotoColour(color: Srgb) {
        val field = awaitingPhotoFor ?: return
        awaitingPhotoFor = null
        update { withSwatch(field, color) }
    }

    fun save(onSaved: () -> Unit) {
        val form = _state.value.form
        val draft = form.toDraft() ?: return
        viewModelScope.launch {
            repository.savePaint(paletteId, paintId, draft, form.isWhite)
            onSaved()
        }
    }

    fun delete(onDeleted: () -> Unit) {
        val id = paintId ?: return
        viewModelScope.launch {
            repository.deletePaint(paletteId, id)
            onDeleted()
        }
    }
}
