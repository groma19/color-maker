package app.colormaker.engine.mixing

import app.colormaker.engine.Ingredient
import app.colormaker.engine.TestPalettes
import app.colormaker.engine.color.deltaE2000
import app.colormaker.engine.color.toLab
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PaintMixerTest {
    private val palette = TestPalettes.basicOils
    private val mixer = PaintMixer(palette)

    @Test
    fun `a paint on its own keeps its colour`() {
        for (paint in palette.paints) {
            val mixed = mixer.mix(listOf(Ingredient(paint.id, 1.0)))
            assertTrue(mixed.lab.deltaE2000(paint.masstone.toLab()) < 0.01, paint.name)
        }
    }

    @Test
    fun `a paint mixed with itself is unchanged`() {
        val single = mixer.mix(listOf(Ingredient(TestPalettes.ULTRAMARINE, 1.0)))
        val doubled = mixer.mix(listOf(Ingredient(TestPalettes.ULTRAMARINE, 1.0), Ingredient(TestPalettes.ULTRAMARINE, 2.0)))
        assertTrue(single.lab.deltaE2000(doubled.lab) < 1e-9)
    }

    @Test
    fun `mixing is order independent`() {
        val forward = mixer.mix(listOf(Ingredient(TestPalettes.YELLOW, 1.0), Ingredient(TestPalettes.RED, 2.0)))
        val backward = mixer.mix(listOf(Ingredient(TestPalettes.RED, 2.0), Ingredient(TestPalettes.YELLOW, 1.0)))
        assertEquals(forward, backward)
    }

    @Test
    fun `adding white makes a colour lighter`() {
        val blue = mixer.mix(listOf(Ingredient(TestPalettes.ULTRAMARINE, 1.0))).lab
        val tint = mixer.mix(listOf(Ingredient(TestPalettes.ULTRAMARINE, 1.0), Ingredient(TestPalettes.WHITE, 1.0))).lab
        assertTrue(tint.l > blue.l + 10)
    }

    @Test
    fun `yellow and blue make green, not grey`() {
        val green = mixer.mix(listOf(Ingredient(TestPalettes.YELLOW, 1.0), Ingredient(TestPalettes.PHTHALO, 1.0))).lab
        assertTrue(green.a < -10, "expected green hue, got $green")
        assertTrue(hypot(green.a, green.b) > 15, "expected a saturated mix, got $green")
    }
}
