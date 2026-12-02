package app.colormaker

import android.app.Application
import android.content.Context
import app.colormaker.data.PaletteRepository
import app.colormaker.data.PhotoHolder
import app.colormaker.data.PhotoLoader
import app.colormaker.data.SolverProvider
import app.colormaker.data.StarterPaletteRepository

class ColorMakerApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}

class AppContainer(context: Context) {
    val palettes: PaletteRepository = StarterPaletteRepository()
    val solvers = SolverProvider(palettes)
    val photos = PhotoHolder()
    val photoLoader = PhotoLoader(context.contentResolver)
}
