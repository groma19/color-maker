package app.colormaker.ui.recipe

import app.colormaker.data.StarterPalettes
import app.colormaker.engine.Ingredient
import app.colormaker.engine.mixing.PaintMixer
import app.colormaker.engine.solver.RecipeSolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeEditorTest {
    private val palette = StarterPalettes.all().first { it.name == "Full range" }.palette
    private val mixer = PaintMixer(palette)
    private val solver = RecipeSolver(mixer)

    private val white = 1L
    private val yellow = 4L
    private val ultramarine = 10L
    private val crimson = 7L

    private val recipe = listOf(Ingredient(yellow, 3.0), Ingredient(ultramarine, 1.0), Ingredient(white, 2.0))
    private val target = mixer.mix(recipe).srgb

    private fun editor() = RecipeEditor(target, palette, solver, recipe)

    private fun RecipeEditor.parts(paintId: Long) = draft.ingredients.first { it.paint.id == paintId }.parts

    @Test
    fun `free play changes only the edited paint`() {
        val editor = editor()
        editor.setParts(ultramarine, 3.0)

        assertEquals(3.0, editor.parts(ultramarine), 0.0)
        assertEquals(3.0, editor.parts(yellow), 0.0)
        assertTrue(editor.result.deltaE > 3)
        assertFalse(editor.draft.ingredients.any { it.locked })
    }

    @Test
    fun `keeping the target locks the edited paint and rebalances the others`() {
        val editor = editor()
        editor.setKeepTarget(true)
        editor.setParts(ultramarine, 2.0)

        assertEquals(2.0, editor.parts(ultramarine), 0.0)
        assertTrue(editor.draft.ingredients.first { it.paint.id == ultramarine }.locked)
        assertTrue("yellow should roughly double", editor.parts(yellow) in 5.0..7.0)
        assertTrue("ΔE ${editor.result.deltaE}", editor.result.deltaE < 0.5)
    }

    @Test
    fun `locked paints are not rebalanced`() {
        val editor = editor()
        editor.toggleLock(white)
        editor.setKeepTarget(true)
        editor.setParts(ultramarine, 2.0)

        assertEquals(2.0, editor.parts(white), 0.0)
    }

    @Test
    fun `nothing is rebalanced when everything is locked`() {
        val editor = editor()
        recipe.forEach { editor.toggleLock(it.paintId) }
        editor.setKeepTarget(true)
        editor.setParts(yellow, 5.0)

        assertTrue(editor.allLocked)
        assertEquals(2.0, editor.parts(white), 0.0)
    }

    @Test
    fun `undo and redo step through edits`() {
        val editor = editor()
        editor.setParts(yellow, 5.0)
        editor.setParts(yellow, 7.0)

        editor.undo()
        assertEquals(5.0, editor.parts(yellow), 0.0)
        editor.undo()
        assertEquals(3.0, editor.parts(yellow), 0.0)
        assertFalse(editor.canUndo)

        editor.redo()
        assertEquals(5.0, editor.parts(yellow), 0.0)
    }

    @Test
    fun `a new edit clears redo`() {
        val editor = editor()
        editor.setParts(yellow, 5.0)
        editor.undo()
        editor.setParts(white, 4.0)

        assertFalse(editor.canRedo)
    }

    @Test
    fun `swap replaces the paint and offers the old one again`() {
        val editor = editor()
        editor.swap(ultramarine, crimson)

        assertTrue(editor.draft.ingredients.any { it.paint.id == crimson })
        assertTrue(editor.availablePaints.any { it.id == ultramarine })
        assertFalse(editor.availablePaints.any { it.id == crimson })
    }

    @Test
    fun `adding a paint while keeping the target stays on target`() {
        val editor = editor()
        editor.setKeepTarget(true)
        editor.add(crimson)

        assertEquals(4, editor.draft.ingredients.size)
        assertTrue("ΔE ${editor.result.deltaE}", editor.result.deltaE < 1.0)
    }

    @Test
    fun `the last paint cannot be removed`() {
        val editor = RecipeEditor(target, palette, solver, listOf(Ingredient(yellow, 1.0)))
        editor.remove(yellow)

        assertEquals(1, editor.draft.ingredients.size)
        assertFalse(editor.canUndo)
    }

    @Test
    fun `rounding gives whole parts`() {
        val editor = editor()
        editor.setKeepTarget(true)
        editor.setParts(ultramarine, 1.3)
        editor.roundToWholeParts()

        assertTrue(editor.draft.ingredients.all { it.parts == Math.rint(it.parts) })
        assertTrue("ΔE ${editor.result.deltaE}", editor.result.deltaE < 1.0)
    }

    @Test
    fun `steps are half parts for small amounts and whole parts for large ones`() {
        val editor = editor()
        editor.increase(ultramarine)
        assertEquals(1.5, editor.parts(ultramarine), 0.0)

        editor.setParts(yellow, 6.3)
        editor.increase(yellow)
        assertEquals(7.0, editor.parts(yellow), 0.0)
        editor.decrease(yellow)
        assertEquals(6.0, editor.parts(yellow), 0.0)
    }

    @Test
    fun `decrease stops at half a part`() {
        val editor = editor()
        editor.decrease(ultramarine)
        editor.decrease(ultramarine)

        assertEquals(0.5, editor.parts(ultramarine), 0.0)
    }
}
