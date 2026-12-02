package app.colormaker.engine.spectral

import app.colormaker.engine.color.Xyz
import app.colormaker.engine.math.Matrix
import app.colormaker.engine.math.bradfordAdaptation
import app.colormaker.engine.math.times
import kotlin.math.exp
import kotlin.math.pow

/**
 * Converts reflectance curves to colours.
 *
 * Built from analytic formulas only: the Wyman–Sloan–Shirley (2013) fit of the CIE 1931 2° colour
 * matching functions, and a 6504 K black body standing in for D65, adapted to the exact D65 white
 * point with the Bradford transform.
 */
internal object SpectralSpace {
    const val BANDS = 36
    private const val FIRST_WAVELENGTH_NM = 380.0
    private const val STEP_NM = 10.0

    val wavelengthsNm = DoubleArray(BANDS) { FIRST_WAVELENGTH_NM + it * STEP_NM }

    /** Maps reflectance to XYZ; a perfect white maps to the D65 white point. */
    val toXyz: Matrix

    /** Maps reflectance to linear sRGB; a perfect white maps to (1, 1, 1). */
    val toLinearRgb: Matrix

    init {
        val weighted: Matrix = arrayOf(
            DoubleArray(BANDS) { cieX(wavelengthsNm[it]) * illuminant(wavelengthsNm[it]) },
            DoubleArray(BANDS) { cieY(wavelengthsNm[it]) * illuminant(wavelengthsNm[it]) },
            DoubleArray(BANDS) { cieZ(wavelengthsNm[it]) * illuminant(wavelengthsNm[it]) },
        )
        val sourceWhite = DoubleArray(3) { weighted[it].sum() }
        val d65 = Xyz.D65_WHITE.let { doubleArrayOf(it.x, it.y, it.z) }
        toXyz = bradfordAdaptation(sourceWhite, d65) * weighted
        toLinearRgb = XYZ_TO_LINEAR_SRGB * toXyz
    }

    fun cieX(nm: Double) =
        1.056 * lobe(nm, 599.8, 37.9, 31.0) + 0.362 * lobe(nm, 442.0, 16.0, 26.7) - 0.065 * lobe(nm, 501.1, 20.4, 26.2)

    fun cieY(nm: Double) = 0.821 * lobe(nm, 568.8, 46.9, 40.5) + 0.286 * lobe(nm, 530.9, 16.3, 31.1)

    fun cieZ(nm: Double) = 1.217 * lobe(nm, 437.0, 11.8, 36.0) + 0.681 * lobe(nm, 459.0, 26.0, 13.8)

    private fun lobe(nm: Double, peak: Double, widthBelow: Double, widthAbove: Double): Double {
        val width = if (nm < peak) widthBelow else widthAbove
        return exp(-0.5 * ((nm - peak) / width).pow(2))
    }

    private fun illuminant(nm: Double) = blackBody(nm, kelvin = 6504.0)

    /** Planck's law, up to a constant factor. */
    fun blackBody(nm: Double, kelvin: Double): Double {
        val metres = nm * 1e-9
        return 1 / (metres.pow(5) * (exp(1.4388e-2 / (metres * kelvin)) - 1))
    }
}

private val XYZ_TO_LINEAR_SRGB: Matrix = arrayOf(
    doubleArrayOf(3.2404542, -1.5371385, -0.4985314),
    doubleArrayOf(-0.9692660, 1.8760108, 0.0415560),
    doubleArrayOf(0.0556434, -0.2040259, 1.0572252),
)
