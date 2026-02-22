package com.happypuppy.simplerandomreminders.domain.scheduler

import kotlin.random.Random

object RandomTimeGenerator {

    /**
     * Generate [count] random minute-of-day values within [startMinutes]..[endMinutes],
     * with a minimum spacing between each to prevent clustering.
     */
    fun generate(
        startMinutes: Int,
        endMinutes: Int,
        count: Int,
        random: Random = Random.Default,
    ): List<Int> {
        if (count <= 0 || endMinutes <= startMinutes) return emptyList()

        val windowSize = endMinutes - startMinutes
        val minSpacing = (windowSize / (count * 2)).coerceAtLeast(5)

        val times = mutableListOf<Int>()
        var attempts = 0
        val maxAttempts = count * 50

        while (times.size < count && attempts < maxAttempts) {
            val candidate = random.nextInt(startMinutes, endMinutes)
            val tooClose = times.any { kotlin.math.abs(it - candidate) < minSpacing }
            if (!tooClose) {
                times.add(candidate)
            }
            attempts++
        }

        // If we couldn't find enough spaced times, fill remaining with evenly distributed times
        if (times.size < count) {
            val spacing = windowSize / count
            for (i in times.size until count) {
                times.add(startMinutes + spacing * i + spacing / 2)
            }
        }

        return times.sorted()
    }
}
