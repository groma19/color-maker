package app.colormaker.ui.recipe

import app.colormaker.data.EaselUnit
import app.colormaker.data.MixingAmount
import app.colormaker.data.Scale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuantitiesTest {
    @Test
    fun `amounts add up to the total`() {
        val amounts = Quantities.split(listOf(1.0, 1.0, 1.0), total = 100.0, step = 1.0)
        assertEquals(100.0, amounts.sum(), 1e-9)
        assertEquals(listOf(34.0, 33.0, 33.0), amounts.sortedDescending())
    }

    @Test
    fun `parts are shown as parts`() {
        assertNull(Quantities.portions(listOf(1.0, 3.0), MixingAmount(easelUnit = EaselUnit.PARTS)))
    }

    @Test
    fun `grams are split to a tenth of a gram`() {
        val portions = Quantities.portions(listOf(1.0, 3.0), MixingAmount(easelUnit = EaselUnit.GRAMS, grams = 10.0))!!
        assertEquals(listOf(2.5, 7.5), portions.map { it.amount })
        assertTrue(portions.all { it.unit == QuantityUnit.GRAMS })
    }

    @Test
    fun `wall amounts are in practical millilitre steps`() {
        val portions = Quantities.portions(listOf(6.0, 1.0, 2.0), MixingAmount(scale = Scale.WALL, litres = 2.5))!!
        assertEquals(2500.0, portions.sumOf { it.amount }, 1e-9)
        assertTrue(portions.all { it.amount % 10.0 == 0.0 })
        assertEquals(QuantityUnit.MILLILITRES, portions.first().unit)
    }

    @Test
    fun `a share too small to measure is flagged`() {
        val portions = Quantities.portions(listOf(60.0, 1.0), MixingAmount(easelUnit = EaselUnit.DROPS, drops = 20))!!
        assertFalse(portions[0].tooSmall)
        assertTrue(portions[1].tooSmall)
        assertEquals(20.0, portions[0].amount, 1e-9)
    }
}
