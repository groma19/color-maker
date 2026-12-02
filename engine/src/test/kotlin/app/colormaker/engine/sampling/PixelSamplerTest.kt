package app.colormaker.engine.sampling

import app.colormaker.engine.color.Srgb
import kotlin.test.Test
import kotlin.test.assertEquals

class PixelSamplerTest {

    private fun block(width: Int, height: Int, color: (Int, Int) -> Int) =
        PixelBlock(IntArray(width * height) { color(it % width, it / width) }, width, height)

    private val ochre = Srgb.from8Bit(200, 150, 70).toArgb()
    private val highlight = Srgb.from8Bit(255, 255, 255).toArgb()

    @Test
    fun `a uniform area gives its colour`() {
        val result = PixelSampler.medianInCircle(block(20, 20) { _, _ -> ochre }, 10, 10, 5)
        assertEquals(ochre, result.toArgb())
    }

    @Test
    fun `a small highlight is ignored`() {
        val pixels = block(21, 21) { x, y -> if (x in 9..11 && y in 9..11) highlight else ochre }
        assertEquals(ochre, PixelSampler.medianInCircle(pixels, 10, 10, 6).toArgb())
    }

    @Test
    fun `pixels outside the circle are not counted`() {
        val pixels = block(21, 21) { x, _ -> if (x < 5) highlight else ochre }
        assertEquals(ochre, PixelSampler.medianInCircle(pixels, 12, 10, 6).toArgb())
    }

    @Test
    fun `a circle at the edge uses the pixels that exist`() {
        val result = PixelSampler.medianInCircle(block(10, 10) { _, _ -> ochre }, 0, 0, 4)
        assertEquals(ochre, result.toArgb())
    }

    @Test
    fun `radius zero is a single pixel`() {
        val pixels = block(5, 5) { x, y -> if (x == 2 && y == 3) highlight else ochre }
        assertEquals(highlight, PixelSampler.medianInCircle(pixels, 2, 3, 0).toArgb())
    }
}
