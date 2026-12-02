package app.colormaker.ui.palette

import app.colormaker.data.PaintInfo
import app.colormaker.engine.Paint
import app.colormaker.engine.TintSample
import app.colormaker.engine.color.Srgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaintFormTest {
    private val complete = PaintForm(name = "Ultramarine", masstoneHex = "#1F2B7A")

    @Test
    fun `needs a name and a valid masstone`() {
        assertTrue(complete.canSave)
        assertFalse(complete.copy(name = " ").canSave)
        assertFalse(complete.copy(masstoneHex = "#12").canSave)
    }

    @Test
    fun `tint sample is optional but must be valid when given`() {
        assertNull(complete.toDraft()?.tint)
        assertFalse(complete.copy(tintHex = "nope").canSave)
        assertFalse(complete.copy(tintHex = "#8090C0", tintWhiteParts = "0").canSave)

        val tint = complete.copy(tintHex = "#8090C0", tintPaintParts = "1", tintWhiteParts = "7,5").toDraft()?.tint
        assertEquals(TintSample(Srgb.parseHex("#8090C0")!!, 1.0, 7.5), tint)
    }

    @Test
    fun `the white has no tint sample`() {
        val white = complete.copy(isWhite = true, tintHex = "nope")
        assertTrue(white.canSave)
        assertNull(white.toDraft()?.tint)
    }

    @Test
    fun `photo colours fill the requested swatch`() {
        val colour = Srgb.parseHex("#336699")!!
        assertEquals("#336699", complete.withSwatch(SwatchField.TINT, colour).tintHex.uppercase())
        assertEquals("#336699", complete.withSwatch(SwatchField.MASSTONE, colour).masstoneHex.uppercase())
    }

    @Test
    fun `round-trips a stored paint`() {
        val paint = PaintInfo(Paint(5, "Red", Srgb.parseHex("#D7341F")!!, TintSample(Srgb.parseHex("#F0B0A8")!!, 1.0, 10.0)), "PR108")
        val draft = PaintForm.from(paint, isWhite = false).toDraft()!!
        assertEquals(paint.paint.name, draft.name)
        assertEquals(paint.pigmentCode, draft.pigmentCode)
        assertEquals(paint.paint.tint, draft.tint)
        assertEquals("10", PaintForm.from(paint, isWhite = false).tintWhiteParts)
    }
}
