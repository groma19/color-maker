package app.colormaker.engine.mixing

import app.colormaker.engine.Ingredient
import app.colormaker.engine.Palette
import app.colormaker.engine.color.Lab
import app.colormaker.engine.color.Srgb
import app.colormaker.engine.color.Xyz
import app.colormaker.engine.color.toLab
import app.colormaker.engine.color.toSrgb
import app.colormaker.engine.spectral.SpectralSpace

data class MixedColor(val srgb: Srgb, val lab: Lab)

/** Predicts the colour of mixes of a palette's paints using two-constant Kubelka–Munk theory. */
class PaintMixer(val palette: Palette) {
    private val surface = SurfaceReflection(palette.medium.internalReflectance)
    private val optical: Map<Long, OpticalPaint>

    init {
        val calibration = Calibration(palette.medium)
        val white = calibration.white(palette.white)
        optical = palette.paints.associate { paint ->
            paint.id to if (paint.id == palette.whiteId) white else calibration.paint(paint, palette.white, white)
        }
    }

    val paintIds: List<Long> get() = palette.paints.map { it.id }

    fun accuracyOf(paintId: Long): Accuracy = optical.getValue(paintId).accuracy

    fun mix(ingredients: List<Ingredient>): MixedColor {
        val lab = mixLab(ingredients.map { optical.getValue(it.paintId) }, ingredients.map { it.parts }.toDoubleArray())
        return MixedColor(lab.toSrgb(), lab)
    }

    internal fun opticalOf(paintId: Long): OpticalPaint = optical.getValue(paintId)

    /** Amounts need not be normalised: K/S of a mix depends only on proportions. */
    internal fun mixLab(paints: List<OpticalPaint>, amounts: DoubleArray): Lab {
        val toXyz = SpectralSpace.toXyz
        var x = 0.0
        var y = 0.0
        var z = 0.0
        for (band in 0 until SpectralSpace.BANDS) {
            var absorption = 0.0
            var scattering = 0.0
            for (index in paints.indices) {
                absorption += amounts[index] * paints[index].absorption[band]
                scattering += amounts[index] * paints[index].scattering[band]
            }
            val seen = surface.toSeen(KubelkaMunk.reflectance(absorption / scattering))
            x += toXyz[0][band] * seen
            y += toXyz[1][band] * seen
            z += toXyz[2][band] * seen
        }
        return Xyz(x, y, z).toLab()
    }
}
