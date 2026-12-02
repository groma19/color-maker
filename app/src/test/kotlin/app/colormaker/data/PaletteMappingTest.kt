package app.colormaker.data

import app.colormaker.engine.Paint
import app.colormaker.engine.TintSample
import app.colormaker.engine.color.Srgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletteMappingTest {
    @Test
    fun `paints survive storage`() {
        val withTint = PaintInfo(Paint(3, "Blue", Srgb.from8Bit(31, 43, 122), TintSample(Srgb.from8Bit(140, 150, 200), 1.0, 10.0)), "PB29")
        val plain = PaintInfo(Paint(4, "Black", Srgb.from8Bit(30, 29, 28)))
        assertEquals(withTint, withTint.toEntity(paletteId = 9).toInfo())
        assertEquals(plain, plain.toEntity(paletteId = 9).toInfo())
    }

    @Test
    fun `blank pigment codes are not stored`() {
        assertNull(PaintInfo(Paint(1, "White", Srgb(1.0, 1.0, 1.0)), "  ").toEntity(1).pigmentCode)
    }

    @Test
    fun `starter palettes are usable and never clash with stored ids`() {
        val starters = StarterPalettes.all()
        assertTrue(starters.all { it.isUsable && it.isStarter && it.id < 0 })
        assertEquals(starters.size, starters.map { it.id }.toSet().size)
    }

    @Test
    fun `a palette without white cannot mix`() {
        val paints = listOf(PaintInfo(Paint(1, "Red", Srgb(0.8, 0.2, 0.1))), PaintInfo(Paint(2, "Blue", Srgb(0.1, 0.2, 0.6))))
        val info = PaletteInfo(1, "Mine", app.colormaker.engine.mixing.Medium.OIL, paints, whiteId = null, isStarter = false)
        assertFalse(info.isUsable)
    }
}
