package app.colormaker.engine.mixing

import app.colormaker.engine.Ingredient
import app.colormaker.engine.Paint
import app.colormaker.engine.Palette
import app.colormaker.engine.TestPalettes
import app.colormaker.engine.TintSample
import app.colormaker.engine.color.Srgb
import app.colormaker.engine.color.deltaE2000
import app.colormaker.engine.color.toLab
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CalibrationTest {

    private val white = TestPalettes.paint(TestPalettes.WHITE)
    private val masstone = Srgb.parseHex("#0F2A4A")!!

    @Test
    fun `paints without a tint sample are basic`() {
        val mixer = PaintMixer(Palette(Medium.OIL, listOf(white, Paint(2, "Blue", masstone)), white.id))
        assertEquals(Accuracy.BASIC, mixer.accuracyOf(2))
    }

    @Test
    fun `a calibrated paint reproduces its own tint sample`() {
        val tint = Srgb.parseHex("#6F8FC0")!!
        val paint = Paint(2, "Blue", masstone, TintSample(tint, paintParts = 1.0, whiteParts = 10.0))
        val mixer = PaintMixer(Palette(Medium.OIL, listOf(white, paint), white.id))

        val predicted = mixer.mix(listOf(Ingredient(2, 1.0), Ingredient(white.id, 10.0)))
        assertEquals(Accuracy.CALIBRATED, mixer.accuracyOf(2))
        assertTrue(predicted.lab.deltaE2000(tint.toLab()) < 1.5, "predicted ${predicted.srgb.toHex()}")
    }

    @Test
    fun `a stronger tint sample means a stronger paint`() {
        val weakTint = Paint(2, "Weak", masstone, TintSample(Srgb.parseHex("#C8D2E0")!!, 1.0, 10.0))
        val strongTint = Paint(3, "Strong", masstone, TintSample(Srgb.parseHex("#5070A8")!!, 1.0, 10.0))
        val mixer = PaintMixer(Palette(Medium.OIL, listOf(white, weakTint, strongTint), white.id))

        val weakMix = mixer.mix(listOf(Ingredient(2, 1.0), Ingredient(white.id, 4.0))).lab
        val strongMix = mixer.mix(listOf(Ingredient(3, 1.0), Ingredient(white.id, 4.0))).lab
        assertTrue(strongMix.l < weakMix.l - 5)
    }

    @Test
    fun `an impossible tint sample falls back to basic`() {
        val paint = Paint(2, "Blue", masstone, TintSample(masstone, 1.0, 10.0))
        val mixer = PaintMixer(Palette(Medium.OIL, listOf(white, paint), white.id))
        assertEquals(Accuracy.CALIBRATION_FAILED, mixer.accuracyOf(2))
    }
}
