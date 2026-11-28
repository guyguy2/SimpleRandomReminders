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

        // If we couldn't find enough spaced times, fill remaining slots with evenly distributed
        // times without colliding with already-picked minutes whenever distinct minutes exist.
        if (times.size < count) {
            val used = times.toMutableSet()
            val spacing = windowSize / count
            for (i in times.size until count) {
                val target = (startMinutes + spacing * i + spacing / 2)
                    .coerceIn(startMinutes, endMinutes - 1)
                val chosen = findNearestUnusedMinute(
                    target = target,
                    startMinutes = startMinutes,
                    endMinutes = endMinutes,
                    used = used,
                ) ?: target
                times.add(chosen)
                used.add(chosen)
            }
        }

        return times.sorted()
    }

    private fun findNearestUnusedMinute(
        target: Int,
        startMinutes: Int,
        endMinutes: Int,
        used: Set<Int>,
    ): Int? {
        if (target !in used) return target
        val maxOffset = maxOf(target - startMinutes, endMinutes - 1 - target)
        for (offset in 1..maxOffset) {
            val up = target + offset
            if (up < endMinutes && up !in used) return up
            val down = target - offset
            if (down >= startMinutes && down !in used) return down
        }
        return null
    }
}
