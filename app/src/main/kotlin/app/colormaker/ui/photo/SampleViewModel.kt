package app.colormaker.ui.photo

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.colormaker.data.PhotoHolder
import app.colormaker.data.PhotoLoader
import app.colormaker.engine.color.Srgb
import app.colormaker.engine.sampling.PixelBlock
import app.colormaker.engine.sampling.PixelSampler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.min

enum class SampleMode { AREA, PIXEL }

data class SamplePoint(val x: Int, val y: Int)

data class SampleState(
    val photo: Bitmap? = null,
    val failed: Boolean = false,
    val mode: SampleMode = SampleMode.AREA,
    val radius: Int = 1,
    val maxRadius: Int = 1,
    val point: SamplePoint? = null,
    val color: Srgb? = null,
) {
    /** Radius actually sampled: exact-pixel mode reads a single pixel. */
    val effectiveRadius: Int get() = if (mode == SampleMode.PIXEL) 0 else radius
}

class SampleViewModel(
    uri: Uri?,
    private val holder: PhotoHolder,
    private val loader: PhotoLoader,
) : ViewModel() {

    private val _state = MutableStateFlow(SampleState())
    val state: StateFlow<SampleState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val photo = withContext(Dispatchers.IO) {
                runCatching { if (uri != null) loader.load(uri) else holder.current }.getOrNull()
            }
            if (photo == null) {
                _state.update { it.copy(failed = true) }
                return@launch
            }
            val shortSide = min(photo.width, photo.height)
            _state.update {
                it.copy(
                    photo = photo,
                    radius = (shortSide / 100).coerceAtLeast(2),
                    maxRadius = (shortSide / 10).coerceIn(4, 200),
                )
            }
            sampleAt(SamplePoint(photo.width / 2, photo.height / 2))
        }
    }

    fun setMode(mode: SampleMode) {
        _state.update { it.copy(mode = mode) }
        resample()
    }

    fun setRadius(radius: Int) {
        _state.update { it.copy(radius = radius) }
        resample()
    }

    fun sampleAt(point: SamplePoint) {
        val photo = _state.value.photo ?: return
        val clamped = SamplePoint(point.x.coerceIn(0, photo.width - 1), point.y.coerceIn(0, photo.height - 1))
        _state.update { it.copy(point = clamped, color = sample(photo, clamped, it.effectiveRadius)) }
    }

    private fun resample() {
        _state.value.point?.let(::sampleAt)
    }

    private fun sample(photo: Bitmap, point: SamplePoint, radius: Int): Srgb {
        val left = (point.x - radius).coerceAtLeast(0)
        val top = (point.y - radius).coerceAtLeast(0)
        val width = (point.x + radius).coerceAtMost(photo.width - 1) - left + 1
        val height = (point.y + radius).coerceAtMost(photo.height - 1) - top + 1
        val pixels = IntArray(width * height)
        photo.getPixels(pixels, 0, width, left, top, width, height)
        return PixelSampler.medianInCircle(PixelBlock(pixels, width, height), point.x - left, point.y - top, radius)
    }
}
