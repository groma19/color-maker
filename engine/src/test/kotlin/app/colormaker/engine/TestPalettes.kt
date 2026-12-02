package app.colormaker.engine

import app.colormaker.engine.color.Srgb
import app.colormaker.engine.mixing.Medium

object TestPalettes {
    const val WHITE = 1L
    const val BLACK = 2L
    const val YELLOW = 3L
    const val RED = 4L
    const val CRIMSON = 5L
    const val ULTRAMARINE = 6L
    const val PHTHALO = 7L
    const val OCHRE = 8L
    const val UMBER = 9L

    private val paints = listOf(
        Paint(WHITE, "Titanium White", hex("#F4F4F0")),
        Paint(BLACK, "Ivory Black", hex("#1C1C1E")),
        Paint(YELLOW, "Cadmium Yellow", hex("#F2C200")),
        Paint(RED, "Cadmium Red", hex("#C8231E")),
        Paint(CRIMSON, "Alizarin Crimson", hex("#5E1424")),
        Paint(ULTRAMARINE, "Ultramarine Blue", hex("#1E2A78")),
        Paint(PHTHALO, "Phthalo Blue", hex("#0C2440")),
        Paint(OCHRE, "Yellow Ochre", hex("#C08A2E")),
        Paint(UMBER, "Burnt Umber", hex("#4A3020")),
    )

    val basicOils = Palette(Medium.OIL, paints, WHITE)

    fun paint(id: Long) = paints.first { it.id == id }

    private fun hex(value: String) = Srgb.parseHex(value)!!
}
