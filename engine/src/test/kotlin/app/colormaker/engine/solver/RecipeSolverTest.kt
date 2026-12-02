package app.colormaker.engine.solver

import app.colormaker.engine.Ingredient
import app.colormaker.engine.Paint
import app.colormaker.engine.Palette
import app.colormaker.engine.TestPalettes
import app.colormaker.engine.TestPalettes.BLACK
import app.colormaker.engine.TestPalettes.CRIMSON
import app.colormaker.engine.TestPalettes.OCHRE
import app.colormaker.engine.TestPalettes.ULTRAMARINE
import app.colormaker.engine.TestPalettes.WHITE
import app.colormaker.engine.TestPalettes.YELLOW
import app.colormaker.engine.color.Srgb
import app.colormaker.engine.mixing.Medium
import app.colormaker.engine.mixing.PaintMixer
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.measureTime

class RecipeSolverTest {
    private val mixer = PaintMixer(TestPalettes.basicOils)
    private val solver = RecipeSolver(mixer)

    private fun mixOf(vararg ingredients: Pair<Long, Double>): Srgb =
        mixer.mix(ingredients.map { Ingredient(it.first, it.second) }).srgb

    @Test
    fun `finds a known two-paint recipe`() = runBlocking {
        val target = mixOf(ULTRAMARINE to 1.0, WHITE to 3.0)
        val best = solver.search(target, maxPaints = 2).last().first()

        assertTrue(best.deltaE < 0.5, "ΔE ${best.deltaE}")
        assertEquals(setOf(ULTRAMARINE, WHITE), best.ingredients.map { it.paintId }.toSet())
    }

    @Test
    fun `finds a close recipe for a three-paint mix`() = runBlocking {
        val target = mixOf(OCHRE to 2.0, WHITE to 3.0, CRIMSON to 1.0)
        val results = solver.search(target, maxPaints = 3).last()

        assertTrue(results.minOf { it.deltaE } < 1.0, "best ΔE ${results.minOf { it.deltaE }}")
    }

    @Test
    fun `emits results once per recipe size`() = runBlocking {
        val emissions = solver.search(Srgb.parseHex("#557799")!!, maxPaints = 3).toList()
        assertEquals(3, emissions.size)
        assertTrue(emissions.last().map { it.paintCount }.toSet().containsAll(listOf(1, 2, 3)))
    }

    @Test
    fun `rebalance restores the target after a locked change`() {
        val target = mixOf(YELLOW to 2.0, ULTRAMARINE to 1.0, WHITE to 2.0)
        val edited = listOf(Ingredient(YELLOW, 2.0), Ingredient(ULTRAMARINE, 3.0), Ingredient(WHITE, 2.0))
        val before = solver.evaluate(target, edited)

        val after = solver.rebalance(target, edited, lockedPaintIds = setOf(ULTRAMARINE))

        assertEquals(3.0, after.ingredients.first { it.paintId == ULTRAMARINE }.parts)
        assertTrue(after.deltaE < 0.5, "ΔE ${after.deltaE}")
        assertTrue(before.deltaE > after.deltaE)
    }

    @Test
    fun `rebalance with everything locked changes nothing`() {
        val ingredients = listOf(Ingredient(YELLOW, 1.0), Ingredient(BLACK, 1.0))
        val result = solver.rebalance(Srgb.parseHex("#808000")!!, ingredients, setOf(YELLOW, BLACK))
        assertEquals(ingredients, result.ingredients)
    }

    @Test
    fun `simplify finds small whole parts`() {
        val target = mixOf(ULTRAMARINE to 1.0, WHITE to 3.0)
        val exact = solver.evaluate(target, listOf(Ingredient(ULTRAMARINE, 0.2503), Ingredient(WHITE, 0.7497)))

        val simple = solver.simplify(target, exact)

        assertEquals(listOf(1.0, 3.0), simple.ingredients.map { it.parts })
    }

    @Test
    fun `searching a large palette is fast enough`() = runBlocking {
        val random = Random(7)
        val white = Paint(0, "White", Srgb(0.96, 0.96, 0.95))
        val paints = listOf(white) + (1L..29L).map {
            Paint(it, "Paint $it", Srgb(random.nextDouble(0.05, 0.95), random.nextDouble(0.05, 0.95), random.nextDouble(0.05, 0.95)))
        }
        val largeSolver = RecipeSolver(PaintMixer(Palette(Medium.ACRYLIC, paints, white.id)))

        val elapsed = measureTime { largeSolver.search(Srgb.parseHex("#6A8F4E")!!, maxPaints = 4).last() }
        println("30 paints, up to 4 per recipe: $elapsed")
        assertTrue(elapsed.inWholeMilliseconds < 3000)
    }
}
