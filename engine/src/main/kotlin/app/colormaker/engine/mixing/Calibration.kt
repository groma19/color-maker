package app.colormaker.engine.mixing

import app.colormaker.engine.Paint
import app.colormaker.engine.color.Srgb
import app.colormaker.engine.color.toLinear
import app.colormaker.engine.color.toXyz
import app.colormaker.engine.spectral.ReflectanceUpsampling
import app.colormaker.engine.spectral.SpectralSpace
import kotlin.math.abs
import kotlin.math.sqrt

/** Derives optical data (K and S curves) of paints from their colour samples. */
internal class Calibration(medium: Medium) {
    private val surface = SurfaceReflection(medium.internalReflectance)

    /** The white defines the scale: its scattering is 1 at every wavelength. */
    fun white(paint: Paint) = OpticalPaint(
        absorption = absorptionOverScattering(paint.masstone),
        scattering = DoubleArray(SpectralSpace.BANDS) { 1.0 },
        accuracy = if (paint.tint == null) Accuracy.BASIC else Accuracy.CALIBRATED,
    )

    fun paint(paint: Paint, white: Paint, whiteOptical: OpticalPaint): OpticalPaint {
        val masstone = absorptionOverScattering(paint.masstone)
        val tint = paint.tint ?: return basic(paint, white, masstone, Accuracy.BASIC)

        val scattering = scatteringFromTint(masstone, absorptionOverScattering(tint.color), tint.paintFraction, whiteOptical)
            ?: return basic(paint, white, masstone, Accuracy.CALIBRATION_FAILED)
        return OpticalPaint(
            absorption = DoubleArray(SpectralSpace.BANDS) { masstone[it] * scattering[it] },
            scattering = scattering,
            accuracy = Accuracy.CALIBRATED,
        )
    }

    /**
     * Without a tint sample the scattering is estimated from lightness: dark pigments scatter far less
     * light than white. The square root sits between "as much as white" (makes dark paints far too
     * strong) and "proportional to luminance" (too weak).
     */
    private fun basic(paint: Paint, white: Paint, masstone: DoubleArray, accuracy: Accuracy): OpticalPaint {
        val relativeLuminance = paint.masstone.toLinear().toXyz().y / white.masstone.toLinear().toXyz().y
        val scattering = sqrt(relativeLuminance).coerceIn(MIN_SCATTERING, 1.0)
        return OpticalPaint(
            absorption = DoubleArray(SpectralSpace.BANDS) { masstone[it] * scattering },
            scattering = DoubleArray(SpectralSpace.BANDS) { scattering },
            accuracy = accuracy,
        )
    }

    /**
     * Solves the tint mix for the paint's scattering S at each wavelength. With paint fraction c,
     * K = q_m·S for the paint and q_t = (c·K + (1−c)·K_w) / (c·S + (1−c)·S_w) for the tint, so
     * S = (1−c)·(K_w − q_t·S_w) / (c·(q_t − q_m)).
     * Wavelengths where this is unstable (paint and tint nearly equal) take the median of the rest.
     */
    private fun scatteringFromTint(
        masstone: DoubleArray,
        tint: DoubleArray,
        paintFraction: Double,
        white: OpticalPaint,
    ): DoubleArray? {
        val c = paintFraction
        val raw = DoubleArray(SpectralSpace.BANDS) { i ->
            val difference = tint[i] - masstone[i]
            if (abs(difference) < 1e-6 * (1 + masstone[i])) {
                Double.NaN
            } else {
                (1 - c) * (white.absorption[i] - tint[i] * white.scattering[i]) / (c * difference)
            }
        }
        val valid = raw.filter { it.isFinite() && it > 0 }
        if (valid.size < SpectralSpace.BANDS / 2) return null

        val median = valid.sorted()[valid.size / 2]
        val filled = raw.map { if (it.isFinite() && it > 0) it else median }
        return smooth(filled).map { it.coerceIn(MIN_SCATTERING, MAX_SCATTERING) }.toDoubleArray()
    }

    private fun smooth(values: List<Double>): List<Double> = values.indices.map { i ->
        val window = (i - 1..i + 1).filter { it in values.indices }
        window.sumOf { values[it] } / window.size
    }

    private fun absorptionOverScattering(color: Srgb): DoubleArray =
        ReflectanceUpsampling.reflectanceOf(color.toLinear())
            .map { KubelkaMunk.absorptionOverScattering(surface.toBody(it)) }
            .toDoubleArray()

    private companion object {
        const val MIN_SCATTERING = 0.01
        const val MAX_SCATTERING = 100.0
    }
}
