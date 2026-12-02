package app.colormaker.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "palettes")
data class PaletteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val medium: String,
    val whitePaintId: Long? = null,
)

@Entity(
    tableName = "paints",
    foreignKeys = [
        ForeignKey(
            entity = PaletteEntity::class,
            parentColumns = ["id"],
            childColumns = ["paletteId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("paletteId")],
)
data class PaintEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val paletteId: Long,
    val name: String,
    val pigmentCode: String? = null,
    val masstoneArgb: Int,
    val tintArgb: Int? = null,
    val tintPaintParts: Double? = null,
    val tintWhiteParts: Double? = null,
)

data class PaletteWithPaints(
    @Embedded val palette: PaletteEntity,
    @Relation(parentColumn = "id", entityColumn = "paletteId")
    val paints: List<PaintEntity>,
)
