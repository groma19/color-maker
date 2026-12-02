package app.colormaker

import android.app.Application
import android.content.Context
import app.colormaker.data.DatabasePaletteRepository
import app.colormaker.data.MixingSettings
import app.colormaker.data.Onboarding
import app.colormaker.data.PaletteRepository
import app.colormaker.data.PhotoHolder
import app.colormaker.data.PhotoLoader
import app.colormaker.data.SavedRecipes
import app.colormaker.data.SolverProvider
import app.colormaker.data.db.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class ColorMakerApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}

class AppContainer(context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val database = AppDatabase.create(context)

    val palettes: PaletteRepository = DatabasePaletteRepository(database, scope)
    val solvers = SolverProvider()
    val mixingSettings = MixingSettings(context)
    val savedRecipes = SavedRecipes(database)
    val onboarding = Onboarding(context)
    val photos = PhotoHolder()
    val photoLoader = PhotoLoader(context.contentResolver)
}
