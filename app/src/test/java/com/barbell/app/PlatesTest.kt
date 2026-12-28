package com.barbell.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlatesTest {
    private fun text(kg: Double, bar: Double = 20.0, plates: List<Double> = PLATE_SIZES_KG) =
        plateText(kg, bar, plates)

    @Test
    fun showsThePlatesForOneSide() {
        assertEquals("Per side: 20", text(60.0))
        assertEquals("Per side: 20 + 1.25", text(62.5))
        assertEquals("Per side: 25 + 25 + 10 + 2.5 + 1.25", text(147.5))
        assertEquals("Per side: 20 + 2.5", text(60.0, bar = 15.0))
    }

    @Test
    fun handlesTheEmptyBar() {
        assertEquals("Bar only", text(20.0))
        assertEquals("Lighter than the 20 kg bar", text(17.5))
        assertNull(platesFor(17.5, 20.0, PLATE_SIZES_KG))
    }

    @Test
    fun usesOnlyTheChosenPlates() {
        assertEquals("Per side: 10 + 10", text(60.0, plates = listOf(10.0, 5.0)))
        // Taking the heaviest plate first would get stuck at 20 here.
        assertEquals("Per side: 15 + 15", text(80.0, plates = listOf(20.0, 15.0)))
    }

    @Test
    fun saysWhatTheBarWeighsIfTheWeightCannotBeMade() {
        assertEquals("Per side: 20 (makes 60 kg)", text(62.5, plates = listOf(20.0, 10.0)))
        assertEquals("Per side: 20 (makes 60 kg)", text(61.0))
        assertEquals("Bar only (makes 20 kg)", text(60.0, plates = emptyList()))
    }

    @Test
    fun everyStepUpToTheMaximumCanBeMade() {
        var kg = 20.0
        while (kg <= MAX_WEIGHT_KG) {
            assertEquals(kg, platesFor(kg, 20.0, PLATE_SIZES_KG)!!.totalKg, 0.0)
            kg += WEIGHT_STEP_KG
        }
    }
}
