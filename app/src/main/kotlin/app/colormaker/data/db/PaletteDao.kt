package app.colormaker.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PaletteDao {
    @Transaction
    @Query("SELECT * FROM palettes ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<PaletteWithPaints>>

    @Query("SELECT * FROM palettes WHERE id = :id")
    suspend fun palette(id: Long): PaletteEntity?

    @Insert
    suspend fun insert(palette: PaletteEntity): Long

    @Update
    suspend fun update(palette: PaletteEntity)

    @Query("DELETE FROM palettes WHERE id = :id")
    suspend fun deletePalette(id: Long)

    @Insert
    suspend fun insert(paint: PaintEntity): Long

    @Insert
    suspend fun insertPaints(paints: List<PaintEntity>): List<Long>

    @Update
    suspend fun update(paint: PaintEntity)

    @Query("DELETE FROM paints WHERE id = :id")
    suspend fun deletePaint(id: Long)
}
