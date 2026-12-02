package app.colormaker.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [PaletteEntity::class, PaintEntity::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun palettes(): PaletteDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "color-maker.db").build()
    }
}
