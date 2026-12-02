package app.colormaker.data

import app.colormaker.engine.Paint
import app.colormaker.engine.Palette
import app.colormaker.engine.color.Srgb
import app.colormaker.engine.mixing.Medium

/**
 * Generic pigments with typical masstone colours. Real brands differ, so these are approximate
 * until replaced by calibrated swatches.
 */
object StarterPalettes {
    private const val WHITE = 1L

    private val pigments = listOf(
        Paint(WHITE, "Titanium White", hex("#F5F5F0")),
        Paint(2, "Ivory Black", hex("#1E1D1C")),
        Paint(3, "Lemon Yellow", hex("#F2E030")),
        Paint(4, "Cadmium Yellow", hex("#F0B400")),
        Paint(5, "Yellow Ochre", hex("#C28A35")),
        Paint(6, "Cadmium Red", hex("#D7341F")),
        Paint(7, "Alizarin Crimson", hex("#5C1A23")),
        Paint(8, "Burnt Sienna", hex("#7A3B1F")),
        Paint(9, "Burnt Umber", hex("#43301F")),
        Paint(10, "Ultramarine Blue", hex("#1F2B7A")),
        Paint(11, "Phthalo Blue", hex("#0D2240")),
        Paint(12, "Cerulean Blue", hex("#2A6FB0")),
        Paint(13, "Phthalo Green", hex("#0B3B2E")),
        Paint(14, "Dioxazine Violet", hex("#2A1638")),
    )

    private val basicIds = setOf(WHITE, 2L, 4L, 6L, 10L)

    private val sets = listOf(
        "Basic five" to pigments.filter { it.id in basicIds },
        "Full range" to pigments,
    )

    fun all(): List<PaletteInfo> = Medium.entries.flatMapIndexed { mediumIndex, medium ->
        sets.mapIndexed { setIndex, (name, paints) ->
            PaletteInfo(
                id = (mediumIndex * sets.size + setIndex + 1).toLong(),
                name = name,
                palette = Palette(medium, paints, WHITE),
            )
        }
    }

    private fun hex(value: String) = requireNotNull(Srgb.parseHex(value))
}
