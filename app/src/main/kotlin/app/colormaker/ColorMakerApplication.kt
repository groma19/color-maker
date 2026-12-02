package app.colormaker

import android.app.Application
import app.colormaker.data.PaletteRepository
import app.colormaker.data.SolverProvider
import app.colormaker.data.StarterPaletteRepository

class ColorMakerApplication : Application() {
    val container: AppContainer by lazy { AppContainer() }
}

class AppContainer {
    val palettes: PaletteRepository = StarterPaletteRepository()
    val solvers = SolverProvider(palettes)
}
