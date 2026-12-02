package app.colormaker.data

import app.colormaker.engine.Paint
import app.colormaker.engine.color.Srgb
import app.colormaker.engine.mixing.Medium

/**
 * Generic pigments with typical masstone colours. Real brands differ, so these are approximate
 * until replaced by calibrated swatches. Starter palettes have negative ids so they never clash
 * with palettes stored in the database.
 */
object StarterPalettes {
    private const val WHITE = 1L

    private val pigments = listOf(
        PaintInfo(Paint(WHITE, "Titanium White", hex("#F5F5F0")), "PW6"),
        PaintInfo(Paint(2, "Ivory Black", hex("#1E1D1C")), "PBk9"),
        PaintInfo(Paint(3, "Lemon Yellow", hex("#F2E030")), "PY3"),
        PaintInfo(Paint(4, "Cadmium Yellow", hex("#F0B400")), "PY35"),
        PaintInfo(Paint(5, "Yellow Ochre", hex("#C28A35")), "PY43"),
        PaintInfo(Paint(6, "Cadmium Red", hex("#D7341F")), "PR108"),
        PaintInfo(Paint(7, "Alizarin Crimson", hex("#5C1A23")), "PR83"),
        PaintInfo(Paint(8, "Burnt Sienna", hex("#7A3B1F")), "PR101"),
        PaintInfo(Paint(9, "Burnt Umber", hex("#43301F")), "PBr7"),
        PaintInfo(Paint(10, "Ultramarine Blue", hex("#1F2B7A")), "PB29"),
        PaintInfo(Paint(11, "Phthalo Blue", hex("#0D2240")), "PB15"),
        PaintInfo(Paint(12, "Cerulean Blue", hex("#2A6FB0")), "PB35"),
        PaintInfo(Paint(13, "Phthalo Green", hex("#0B3B2E")), "PG7"),
        PaintInfo(Paint(14, "Dioxazine Violet", hex("#2A1638")), "PV23"),
    )

    private val basicIds = setOf(WHITE, 2L, 4L, 6L, 10L)

    private val sets = listOf(
        "Basic five" to pigments.filter { it.paint.id in basicIds },
        "Full range" to pigments,
    )

    fun all(): List<PaletteInfo> = Medium.entries.flatMapIndexed { mediumIndex, medium ->
        sets.mapIndexed { setIndex, (name, paints) ->
            PaletteInfo(
                id = -(mediumIndex * sets.size + setIndex + 1).toLong(),
                name = name,
                medium = medium,
                paints = paints,
                whiteId = WHITE,
                isStarter = true,
            )
        }
    }

    private fun hex(value: String) = requireNotNull(Srgb.parseHex(value))
}
