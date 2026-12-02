package app.colormaker.ui.recipe

import app.colormaker.data.StarterPalettes
import app.colormaker.engine.Ingredient
import app.colormaker.engine.mixing.PaintMixer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MixingTipsTest {
    private val mixer = PaintMixer(StarterPalettes.all().first { it.name == "Full range" }.palette)
    private fun tips(vararg ingredients: Ingredient) = MixingTips.forRecipe(ingredients.toList()) { mixer.mix(it).lab }

    private val white = 1L
    private val yellow = 4L
    private val black = 2L
    private val phthalo = 11L

    @Test
    fun `starts with the largest share`() {
        assertEquals(MixingTip.StartWith(white), tips(Ingredient(white, 10.0), Ingredient(yellow, 3.0)).first())
    }

    @Test
    fun `a touch of a dark paint is added slowly`() {
        val result = tips(Ingredient(white, 20.0), Ingredient(phthalo, 1.0))
        assertTrue(MixingTip.AddSlowly(phthalo) in result)
    }

    @Test
    fun `an even mix of similar paints needs no warning`() {
        val result = tips(Ingredient(yellow, 1.0), Ingredient(4L, 1.0).copy(paintId = 5L))
        assertTrue(result.none { it is MixingTip.AddSlowly })
    }

    @Test
    fun `a single paint needs no tips`() {
        assertTrue(tips(Ingredient(black, 1.0)).isEmpty())
    }
}
