package app.colormaker.data

import androidx.room.withTransaction
import app.colormaker.data.db.AppDatabase
import app.colormaker.data.db.PaintEntity
import app.colormaker.data.db.PaletteEntity
import app.colormaker.data.db.PaletteWithPaints
import app.colormaker.engine.Paint
import app.colormaker.engine.TintSample
import app.colormaker.engine.color.Srgb
import app.colormaker.engine.mixing.Medium
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class DatabasePaletteRepository(private val database: AppDatabase, scope: CoroutineScope) : PaletteRepository {
    private val dao = database.palettes()
    private val starters = StarterPalettes.all()

    override val palettes: Flow<List<PaletteInfo>> = dao.observeAll()
        .map { stored -> stored.map { it.toInfo() } + starters }
        .stateIn(scope, SharingStarted.Eagerly, null)
        .filterNotNull()

    override suspend fun palette(id: Long): PaletteInfo? = palettes.first().firstOrNull { it.id == id }

    override suspend fun createPalette(name: String, medium: Medium): Long =
        dao.insert(PaletteEntity(name = name.trim(), medium = medium.name))

    override suspend fun updatePalette(id: Long, name: String, medium: Medium) {
        val stored = dao.palette(id) ?: return
        dao.update(stored.copy(name = name.trim(), medium = medium.name))
    }

    override suspend fun deletePalette(id: Long) = dao.deletePalette(id)

    override suspend fun copyPalette(id: Long, name: String): Long = database.withTransaction {
        val source = checkNotNull(palette(id)) { "No palette $id" }
        val copyId = dao.insert(PaletteEntity(name = name.trim(), medium = source.medium.name))
        val newIds = dao.insertPaints(source.paints.map { it.toEntity(copyId).copy(id = 0) })
        val whiteIndex = source.paints.indexOfFirst { it.paint.id == source.whiteId }
        if (whiteIndex >= 0) {
            dao.update(checkNotNull(dao.palette(copyId)).copy(whitePaintId = newIds[whiteIndex]))
        }
        copyId
    }

    override suspend fun savePaint(paletteId: Long, paintId: Long?, draft: PaintDraft, isWhite: Boolean): Long =
        database.withTransaction {
            val entity = PaintInfo(Paint(paintId ?: 0, draft.name.trim(), draft.masstone, draft.tint.takeUnless { isWhite }), draft.pigmentCode)
                .toEntity(paletteId)
            val id = if (paintId == null) dao.insert(entity) else entity.id.also { dao.update(entity) }

            val stored = checkNotNull(dao.palette(paletteId)) { "No palette $paletteId" }
            val white = when {
                isWhite -> id
                stored.whitePaintId == id -> null
                else -> stored.whitePaintId
            }
            if (white != stored.whitePaintId) dao.update(stored.copy(whitePaintId = white))
            id
        }

    override suspend fun deletePaint(paletteId: Long, paintId: Long) = database.withTransaction {
        dao.deletePaint(paintId)
        val stored = dao.palette(paletteId) ?: return@withTransaction
        if (stored.whitePaintId == paintId) dao.update(stored.copy(whitePaintId = null))
    }
}

internal fun PaletteWithPaints.toInfo() = PaletteInfo(
    id = palette.id,
    name = palette.name,
    medium = Medium.valueOf(palette.medium),
    paints = paints.sortedBy { it.id }.map { it.toInfo() },
    whiteId = palette.whitePaintId,
    isStarter = false,
)

internal fun PaintEntity.toInfo(): PaintInfo {
    val tint = if (tintArgb != null && tintPaintParts != null && tintWhiteParts != null) {
        TintSample(Srgb.fromArgb(tintArgb), tintPaintParts, tintWhiteParts)
    } else {
        null
    }
    return PaintInfo(Paint(id, name, Srgb.fromArgb(masstoneArgb), tint), pigmentCode)
}

internal fun PaintInfo.toEntity(paletteId: Long) = PaintEntity(
    id = paint.id,
    paletteId = paletteId,
    name = paint.name,
    pigmentCode = pigmentCode?.trim()?.ifBlank { null },
    masstoneArgb = paint.masstone.toArgb(),
    tintArgb = paint.tint?.color?.toArgb(),
    tintPaintParts = paint.tint?.paintParts,
    tintWhiteParts = paint.tint?.whiteParts,
)
