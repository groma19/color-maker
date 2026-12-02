package app.colormaker.engine.color

/** An sRGB colour with gamma-encoded channels in 0..1. */
data class Srgb(val r: Double, val g: Double, val b: Double) {

    init {
        require(r in 0.0..1.0 && g in 0.0..1.0 && b in 0.0..1.0) { "Channels must be in 0..1: $this" }
    }

    fun toHex(): String = "#%02X%02X%02X".format(r.to8Bit(), g.to8Bit(), b.to8Bit())

    fun toArgb(): Int = (0xFF shl 24) or (r.to8Bit() shl 16) or (g.to8Bit() shl 8) or b.to8Bit()

    companion object {
        fun from8Bit(r: Int, g: Int, b: Int) = Srgb(r / 255.0, g / 255.0, b / 255.0)

        fun fromArgb(argb: Int) = from8Bit((argb shr 16) and 0xFF, (argb shr 8) and 0xFF, argb and 0xFF)

        fun parseHex(hex: String): Srgb? {
            val digits = hex.trim().removePrefix("#")
            val expanded = when (digits.length) {
                3 -> digits.map { "$it$it" }.joinToString("")
                6 -> digits
                else -> return null
            }
            val value = expanded.toIntOrNull(16) ?: return null
            return fromArgb(value)
        }
    }
}

private fun Double.to8Bit(): Int = Math.round(this * 255.0).toInt()
