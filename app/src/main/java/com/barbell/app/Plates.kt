package com.barbell.app

import kotlin.math.floor

/** Plate sizes to choose from in Settings, heaviest first. All are multiples of the smallest. */
val PLATE_SIZES_KG = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)
private const val PLATE_UNIT_KG = 1.25

/** Plates for one side, heaviest first, and what the bar then weighs in total. */
data class PlateLoad(val perSide: List<Double>, val totalKg: Double)

/**
 * The fewest plates that make [weightKg], or the closest weight below it that [plates] can make.
 * Returns null if the bar alone is already heavier.
 */
fun platesFor(weightKg: Double, barKg: Double, plates: Collection<Double>): PlateLoad? {
    if (weightKg < barKg) return null
    val target = floor((weightKg - barKg) / 2 / PLATE_UNIT_KG + 1e-6).toInt()

    // best[n] holds the fewest plates that add up to exactly n units, or null if that's impossible.
    val best = arrayOfNulls<List<Double>>(target + 1)
    best[0] = emptyList()
    for (n in 1..target) {
        for (plate in plates.sortedDescending()) {
            val rest = best.getOrNull(n - (plate / PLATE_UNIT_KG).toInt()) ?: continue
            if (rest.size + 1 < (best[n]?.size ?: Int.MAX_VALUE)) best[n] = rest + plate
        }
    }
    val perSide = best.last { it != null }!!.sortedDescending()
    return PlateLoad(perSide, barKg + 2 * perSide.sum())
}

fun plateText(weightKg: Double, barKg: Double, plates: Collection<Double>): String {
    val load = platesFor(weightKg, barKg, plates)
        ?: return "Lighter than the ${formatWeight(barKg)} kg bar"
    val text = if (load.perSide.isEmpty()) {
        "Bar only"
    } else {
        "Per side: " + load.perSide.joinToString(" + ", transform = ::formatWeight)
    }
    val exact = weightKg - load.totalKg < 0.001
    return if (exact) text else "$text (makes ${formatWeight(load.totalKg)} kg)"
}
