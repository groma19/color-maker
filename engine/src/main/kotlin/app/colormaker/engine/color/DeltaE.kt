package app.colormaker.engine.color

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Euclidean distance in Lab. Cheap, used for coarse comparisons. */
fun Lab.deltaE76(other: Lab): Double {
    val dl = l - other.l
    val da = a - other.a
    val db = b - other.b
    return sqrt(dl * dl + da * da + db * db)
}

/** CIEDE2000 perceptual colour difference. */
fun Lab.deltaE2000(other: Lab): Double {
    val meanChroma = (hypot(a, b) + hypot(other.a, other.b)) / 2
    val g = 0.5 * (1 - sqrt(meanChroma.pow(7) / (meanChroma.pow(7) + 25.0.pow(7))))

    val a1 = (1 + g) * a
    val a2 = (1 + g) * other.a
    val c1 = hypot(a1, b)
    val c2 = hypot(a2, other.b)
    val h1 = hueDegrees(b, a1)
    val h2 = hueDegrees(other.b, a2)

    val deltaL = other.l - l
    val deltaC = c2 - c1
    val bothChromatic = c1 * c2 != 0.0
    val deltaHue = when {
        !bothChromatic -> 0.0
        abs(h2 - h1) <= 180 -> h2 - h1
        h2 - h1 > 180 -> h2 - h1 - 360
        else -> h2 - h1 + 360
    }
    val deltaH = 2 * sqrt(c1 * c2) * sin(Math.toRadians(deltaHue / 2))

    val meanL = (l + other.l) / 2
    val meanC = (c1 + c2) / 2
    val meanHue = when {
        !bothChromatic -> h1 + h2
        abs(h1 - h2) <= 180 -> (h1 + h2) / 2
        h1 + h2 < 360 -> (h1 + h2 + 360) / 2
        else -> (h1 + h2 - 360) / 2
    }

    val t = 1 -
        0.17 * cosDegrees(meanHue - 30) +
        0.24 * cosDegrees(2 * meanHue) +
        0.32 * cosDegrees(3 * meanHue + 6) -
        0.20 * cosDegrees(4 * meanHue - 63)
    val rotation = 30 * exp(-((meanHue - 275) / 25).pow(2))
    val chromaWeight = 2 * sqrt(meanC.pow(7) / (meanC.pow(7) + 25.0.pow(7)))
    val lightnessShift = (meanL - 50).pow(2)
    val sl = 1 + 0.015 * lightnessShift / sqrt(20 + lightnessShift)
    val sc = 1 + 0.045 * meanC
    val sh = 1 + 0.015 * meanC * t
    val rt = -sin(Math.toRadians(2 * rotation)) * chromaWeight

    val termL = deltaL / sl
    val termC = deltaC / sc
    val termH = deltaH / sh
    return sqrt(termL * termL + termC * termC + termH * termH + rt * termC * termH)
}

private fun hueDegrees(b: Double, a: Double): Double {
    if (a == 0.0 && b == 0.0) return 0.0
    val degrees = Math.toDegrees(atan2(b, a))
    return if (degrees < 0) degrees + 360 else degrees
}

private fun cosDegrees(degrees: Double) = cos(Math.toRadians(degrees))
