package app.colormaker.engine.spectral

import app.colormaker.engine.color.Srgb
import app.colormaker.engine.color.toLinear
import app.colormaker.engine.math.times
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReflectanceUpsamplingTest {

    @Test
    fun `perfect white maps to linear rgb white`() {
        val rgb = SpectralSpace.toLinearRgb * DoubleArray(SpectralSpace.BANDS) { 1.0 }
        rgb.forEach { assertEquals(1.0, it, 1e-6) }
    }

    @Test
    fun `reconstructed curves reproduce their colour and stay in range`() {
        val steps = listOf(0.02, 0.25, 0.5, 0.75, 0.98)
        for (r in steps) for (g in steps) for (b in steps) {
            val linear = Srgb(r, g, b).toLinear()
            val curve = ReflectanceUpsampling.reflectanceOf(linear)
            val back = SpectralSpace.toLinearRgb * curve

            assertTrue(curve.all { it > 0 && it < 1 })
            assertEquals(linear.r, back[0], 1e-6, "red of ($r, $g, $b)")
            assertEquals(linear.g, back[1], 1e-6, "green of ($r, $g, $b)")
            assertEquals(linear.b, back[2], 1e-6, "blue of ($r, $g, $b)")
        }
    }
}
