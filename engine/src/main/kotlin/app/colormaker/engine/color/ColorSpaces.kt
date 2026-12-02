package app.colormaker.engine.color

import kotlin.math.cbrt
import kotlin.math.pow

data class LinearRgb(val r: Double, val g: Double, val b: Double)

data class Xyz(val x: Double, val y: Double, val z: Double) {
    companion object {
        val D65_WHITE = Xyz(0.95047, 1.0, 1.08883)
    }
}

data class Lab(val l: Double, val a: Double, val b: Double)

fun Srgb.toLinear() = LinearRgb(decodeGamma(r), decodeGamma(g), decodeGamma(b))

fun LinearRgb.toSrgb() = Srgb(encodeGamma(r), encodeGamma(g), encodeGamma(b))

fun LinearRgb.toXyz() = Xyz(
    x = 0.4124564 * r + 0.3575761 * g + 0.1804375 * b,
    y = 0.2126729 * r + 0.7151522 * g + 0.0721750 * b,
    z = 0.0193339 * r + 0.1191920 * g + 0.9503041 * b,
)

fun Xyz.toLinearRgb() = LinearRgb(
    r = 3.2404542 * x - 1.5371385 * y - 0.4985314 * z,
    g = -0.9692660 * x + 1.8760108 * y + 0.0415560 * z,
    b = 0.0556434 * x - 0.2040259 * y + 1.0572252 * z,
)

fun Xyz.toLab(): Lab {
    val white = Xyz.D65_WHITE
    val fx = labCompand(x / white.x)
    val fy = labCompand(y / white.y)
    val fz = labCompand(z / white.z)
    return Lab(l = 116 * fy - 16, a = 500 * (fx - fy), b = 200 * (fy - fz))
}

fun Lab.toXyz(): Xyz {
    val white = Xyz.D65_WHITE
    val fy = (l + 16) / 116
    val fx = fy + a / 500
    val fz = fy - b / 200
    return Xyz(white.x * labExpand(fx), white.y * labExpand(fy), white.z * labExpand(fz))
}

fun Srgb.toLab() = toLinear().toXyz().toLab()

fun Lab.toSrgb() = toXyz().toLinearRgb().toSrgb()

private const val LAB_EPSILON = 216.0 / 24389.0
private const val LAB_KAPPA = 24389.0 / 27.0

private fun labCompand(t: Double) = if (t > LAB_EPSILON) cbrt(t) else (LAB_KAPPA * t + 16) / 116

private fun labExpand(f: Double): Double {
    val cubed = f * f * f
    return if (cubed > LAB_EPSILON) cubed else (116 * f - 16) / LAB_KAPPA
}

private fun decodeGamma(c: Double) = if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

private fun encodeGamma(linear: Double): Double {
    val c = linear.coerceIn(0.0, 1.0)
    return if (c <= 0.0031308) 12.92 * c else 1.055 * c.pow(1 / 2.4) - 0.055
}
