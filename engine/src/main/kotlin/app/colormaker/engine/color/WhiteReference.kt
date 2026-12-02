package app.colormaker.engine.color

import app.colormaker.engine.math.Matrix
import app.colormaker.engine.math.bradfordAdaptation
import app.colormaker.engine.math.times

/**
 * Corrects colours in a photo using a white surface photographed in the same light.
 *
 * The photographed white is mapped to one fixed [STANDARD], which removes both the tint of the
 * light and the exposure. Photos corrected against the same white paint therefore agree, even
 * when they were taken in different light.
 */
class WhiteReference(val seen: Srgb) {
    private val seenXyz = seen.toLinear().toXyz()
    private val adaptation: Matrix = bradfordAdaptation(seenXyz.toArray(), STANDARD.toLinear().toXyz().toArray())

    /** A white that is pure white in the photo may be brighter than the camera could record. */
    val isClipped: Boolean get() = maxOf(seen.r, seen.g, seen.b) >= CLIPPED

    /** Too dark to be a white, or so dim that noise dominates the correction. */
    val isTooDark: Boolean get() = seenXyz.y < TOO_DARK_LUMINANCE

    fun correct(color: Srgb): Srgb {
        val xyz = adaptation * color.toLinear().toXyz().toArray()
        return Xyz(xyz[0], xyz[1], xyz[2]).toLinearRgb().toSrgb()
    }

    companion object {
        /** A slightly off-full white, close to how real white paints measure. */
        val STANDARD = Srgb(0.95, 0.95, 0.95)

        private const val CLIPPED = 0.995
        private const val TOO_DARK_LUMINANCE = 0.1
    }
}

private fun Xyz.toArray() = doubleArrayOf(x, y, z)
