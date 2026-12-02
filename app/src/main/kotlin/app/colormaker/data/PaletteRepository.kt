package app.colormaker.data

import app.colormaker.engine.Palette

data class PaletteInfo(val id: Long, val name: String, val palette: Palette)

interface PaletteRepository {
    fun all(): List<PaletteInfo>

    fun get(id: Long): PaletteInfo
}

class StarterPaletteRepository : PaletteRepository {
    private val palettes = StarterPalettes.all()

    override fun all() = palettes

    override fun get(id: Long) = palettes.first { it.id == id }
}
