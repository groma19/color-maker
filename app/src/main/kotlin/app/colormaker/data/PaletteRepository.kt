package app.colormaker.data

import app.colormaker.engine.Paint
import app.colormaker.engine.Palette
import app.colormaker.engine.TintSample
import app.colormaker.engine.color.Srgb
import app.colormaker.engine.mixing.Medium
import kotlinx.coroutines.flow.Flow

data class PaintInfo(val paint: Paint, val pigmentCode: String? = null)

data class PaletteInfo(
    val id: Long,
    val name: String,
    val medium: Medium,
    val paints: List<PaintInfo>,
    val whiteId: Long?,
    val isStarter: Boolean,
) {
    val white: PaintInfo? get() = paints.firstOrNull { it.paint.id == whiteId }

    /** Mixing needs the white as the reference and at least one other paint. */
    val isUsable: Boolean get() = white != null && paints.size >= 2

    val palette: Palette get() = Palette(medium, paints.map { it.paint }, checkNotNull(whiteId) { "Palette $name has no white" })

    fun paint(id: Long): PaintInfo? = paints.firstOrNull { it.paint.id == id }
}

data class PaintDraft(
    val name: String,
    val pigmentCode: String?,
    val masstone: Srgb,
    val tint: TintSample?,
)

interface PaletteRepository {
    /** Your own palettes first, then the starter palettes. */
    val palettes: Flow<List<PaletteInfo>>

    suspend fun palette(id: Long): PaletteInfo?

    suspend fun createPalette(name: String, medium: Medium): Long

    suspend fun updatePalette(id: Long, name: String, medium: Medium)

    suspend fun deletePalette(id: Long)

    /** Copies any palette, starter ones included, into a new palette of your own. */
    suspend fun copyPalette(id: Long, name: String): Long

    /** Adds a paint when [paintId] is null, otherwise replaces it. Returns the paint's id. */
    suspend fun savePaint(paletteId: Long, paintId: Long?, draft: PaintDraft, isWhite: Boolean): Long

    suspend fun deletePaint(paletteId: Long, paintId: Long)
}
