package app.colormaker.engine.color

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SrgbTest {

    @Test
    fun `hex round trip`() {
        assertEquals("#1A2B3C", Srgb.parseHex("#1a2b3c")!!.toHex())
    }

    @Test
    fun `short hex expands`() {
        assertEquals("#FFAA00", Srgb.parseHex("fa0")!!.toHex())
    }

    @Test
    fun `invalid hex is rejected`() {
        assertNull(Srgb.parseHex("#12345"))
        assertNull(Srgb.parseHex("zzzzzz"))
    }

    @Test
    fun `argb round trip`() {
        val color = Srgb.from8Bit(12, 200, 99)
        assertEquals(color, Srgb.fromArgb(color.toArgb()))
    }
}
