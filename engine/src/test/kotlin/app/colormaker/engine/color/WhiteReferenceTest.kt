package app.colormaker.engine.color

import app.colormaker.engine.spectral.ReflectanceUpsampling
import app.colormaker.engine.spectral.SpectralSpace
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WhiteReferenceTest {
    private val paints = listOf("#1F2B7A", "#D7341F", "#F0B400", "#0B3B2E", "#C28A35", "#808080", "#2A6FB0", "#E0A0B0")
        .map { requireNotNull(Srgb.parseHex(it)) }

    @Test
    fun `the reference itself becomes the standard white`() {
        val reference = WhiteReference(Srgb(0.85, 0.80, 0.62))
        assertEquals(0.0, reference.correct(reference.seen).toLab().deltaE2000(WhiteReference.STANDARD.toLab()), 1e-3)
    }

    @Test
    fun `undoes warm and cool light and underexposure`() {
        for (kelvin in listOf(4000.0, 8000.0)) {
            val light = Light(kelvin, exposure = 0.6)
            val reference = WhiteReference(light.photograph(WhiteReference.STANDARD))
            val uncorrected = paints.map { light.photograph(it).toLab().deltaE2000(it.toLab()) }.average()
            val corrected = paints.map { reference.correct(light.photograph(it)).toLab().deltaE2000(it.toLab()) }.average()
            assertTrue(corrected < 2.0, "$kelvin K: ΔE $corrected after correction")
            assertTrue(corrected < uncorrected / 5, "$kelvin K: ΔE $uncorrected before, $corrected after")
        }
    }

    @Test
    fun `flags references that cannot be trusted`() {
        assertTrue(WhiteReference(Srgb(1.0, 1.0, 0.97)).isClipped)
        assertTrue(WhiteReference(Srgb(0.2, 0.2, 0.2)).isTooDark)
        val good = WhiteReference(Srgb(0.8, 0.78, 0.7))
        assertFalse(good.isClipped)
        assertFalse(good.isTooDark)
    }

    /** What a camera without white balance records of a paint under a black-body light. */
    private class Light(kelvin: Double, private val exposure: Double) {
        private val wavelengths = SpectralSpace.wavelengthsNm
        private val power = wavelengths.map { SpectralSpace.blackBody(it, kelvin) }
        private val brightness = wavelengths.indices.sumOf { SpectralSpace.cieY(wavelengths[it]) * power[it] }

        fun photograph(paint: Srgb): Srgb {
            val reflectance = ReflectanceUpsampling.reflectanceOf(paint.toLinear())
            fun channel(matching: (Double) -> Double) =
                exposure * wavelengths.indices.sumOf { matching(wavelengths[it]) * power[it] * reflectance[it] } / brightness
            return Xyz(channel(SpectralSpace::cieX), channel(SpectralSpace::cieY), channel(SpectralSpace::cieZ)).toLinearRgb().toSrgb()
        }
    }
}
