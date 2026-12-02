package app.colormaker.engine.color

import kotlin.test.Test
import kotlin.test.assertEquals

class ColorSpacesTest {

    @Test
    fun `white is L 100 with no chroma`() {
        val lab = Srgb(1.0, 1.0, 1.0).toLab()
        assertEquals(100.0, lab.l, 0.01)
        assertEquals(0.0, lab.a, 0.01)
        assertEquals(0.0, lab.b, 0.01)
    }

    @Test
    fun `pure red matches reference Lab`() {
        val lab = Srgb(1.0, 0.0, 0.0).toLab()
        assertEquals(53.24, lab.l, 0.01)
        assertEquals(80.09, lab.a, 0.02)
        assertEquals(67.20, lab.b, 0.02)
    }

    @Test
    fun `srgb survives a round trip through Lab`() {
        for (r in 0..4) for (g in 0..4) for (b in 0..4) {
            val color = Srgb(r / 4.0, g / 4.0, b / 4.0)
            val back = color.toLab().toSrgb()
            assertEquals(color.r, back.r, 1e-5)
            assertEquals(color.g, back.g, 1e-5)
            assertEquals(color.b, back.b, 1e-5)
        }
    }
}
