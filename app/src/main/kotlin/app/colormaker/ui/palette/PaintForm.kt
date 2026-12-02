package app.colormaker.ui.palette

import app.colormaker.data.PaintDraft
import app.colormaker.data.PaintInfo
import app.colormaker.engine.TintSample
import app.colormaker.engine.color.Srgb

enum class SwatchField { MASSTONE, TINT }

/** What the paint editor is filling in. Colours are typed as hex or picked from a photo. */
data class PaintForm(
    val name: String = "",
    val pigmentCode: String = "",
    val isWhite: Boolean = false,
    val masstoneHex: String = "",
    val tintHex: String = "",
    val tintPaintParts: String = "1",
    val tintWhiteParts: String = "10",
) {
    val masstone: Srgb? get() = Srgb.parseHex(masstoneHex)
    val tint: Srgb? get() = Srgb.parseHex(tintHex)

    private val paintParts: Double? get() = tintPaintParts.toPositiveNumber()
    private val whiteParts: Double? get() = tintWhiteParts.toPositiveNumber()

    val tintRatioValid: Boolean get() = paintParts != null && whiteParts != null

    /** A tint sample counts only for paints other than the white, and only when complete. */
    private val tintSample: TintSample?
        get() {
            val color = tint ?: return null
            if (isWhite) return null
            return TintSample(color, paintParts ?: return null, whiteParts ?: return null)
        }

    val canSave: Boolean
        get() = name.isNotBlank() && masstone != null && (isWhite || tintHex.isBlank() || (tint != null && tintRatioValid))

    fun withSwatch(field: SwatchField, color: Srgb) = when (field) {
        SwatchField.MASSTONE -> copy(masstoneHex = color.toHex())
        SwatchField.TINT -> copy(tintHex = color.toHex())
    }

    fun toDraft(): PaintDraft? {
        if (!canSave) return null
        return PaintDraft(name.trim(), pigmentCode.trim().ifBlank { null }, checkNotNull(masstone), tintSample)
    }

    companion object {
        fun from(info: PaintInfo, isWhite: Boolean): PaintForm {
            val tint = info.paint.tint
            return PaintForm(
                name = info.paint.name,
                pigmentCode = info.pigmentCode.orEmpty(),
                isWhite = isWhite,
                masstoneHex = info.paint.masstone.toHex(),
                tintHex = tint?.color?.toHex().orEmpty(),
                tintPaintParts = tint?.paintParts?.let(::formatNumber) ?: "1",
                tintWhiteParts = tint?.whiteParts?.let(::formatNumber) ?: "10",
            )
        }

        private fun formatNumber(value: Double) = if (value == Math.rint(value)) value.toLong().toString() else value.toString()
    }
}

private fun String.toPositiveNumber(): Double? = trim().replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 }
