package app.colormaker.ui.components

import app.colormaker.R
import app.colormaker.engine.color.Srgb
import org.junit.Assert.assertEquals
import org.junit.Test

class ColourNamesTest {
    private fun name(hex: String) = ColourNames.words(requireNotNull(Srgb.parseHex(hex))).last()

    @Test
    fun `names common paint colours`() {
        assertEquals(R.string.colour_white, name("#F5F5F0"))
        assertEquals(R.string.colour_black, name("#111111"))
        assertEquals(R.string.colour_grey, name("#808080"))
        assertEquals(R.string.colour_red, name("#D7341F"))
        assertEquals(R.string.colour_yellow, name("#F0C000"))
        assertEquals(R.string.colour_orange, name("#F08020"))
        assertEquals(R.string.colour_blue, name("#1F2B7A"))
        assertEquals(R.string.colour_green, name("#2E8B3A"))
        assertEquals(R.string.colour_brown, name("#7A3B1F"))
        assertEquals(R.string.colour_pink, name("#F4B0C0"))
        assertEquals(R.string.colour_violet, name("#5A2A90"))
    }

    @Test
    fun `adds lightness and saturation`() {
        assertEquals(
            listOf(R.string.colour_dark, R.string.colour_muted, R.string.colour_green),
            ColourNames.words(requireNotNull(Srgb.parseHex("#3A4A38"))),
        )
    }
}
