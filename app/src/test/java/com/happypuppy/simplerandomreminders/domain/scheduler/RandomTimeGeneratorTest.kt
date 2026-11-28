package com.happypuppy.simplerandomreminders.domain.scheduler

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class RandomTimeGeneratorTest {

    private val start = 540 // 09:00
    private val end = 1260 // 21:00

    @Test
    fun `returns empty list when count is zero or negative`() {
        assertEquals(emptyList<Int>(), RandomTimeGenerator.generate(start, end, count = 0))
        assertEquals(emptyList<Int>(), RandomTimeGenerator.generate(start, end, count = -3))
    }

    @Test
    fun `returns empty list when window is empty or inverted`() {
        assertEquals(emptyList<Int>(), RandomTimeGenerator.generate(600, 600, count = 3))
        assertEquals(emptyList<Int>(), RandomTimeGenerator.generate(700, 600, count = 3))
    }

    @Test
    fun `returns exactly count values inside the half-open window`() {
        for (seed in 1..20) {
            val times = RandomTimeGenerator.generate(start, end, count = 9, random = Random(seed))
            assertEquals("seed $seed", 9, times.size)
            assertTrue("seed $seed: $times", times.all { it >= start && it < end })
        }
    }

    @Test
    fun `result is sorted ascending`() {
        for (seed in 1..20) {
            val times = RandomTimeGenerator.generate(start, end, count = 5, random = Random(seed))
            assertEquals("seed $seed", times.sorted(), times)
        }
    }

    @Test
    fun `values respect the minimum spacing when the window is large enough`() {
        val count = 5
        val minSpacing = ((end - start) / (count * 2)).coerceAtLeast(5)
        for (seed in 1..20) {
            val times = RandomTimeGenerator.generate(start, end, count, random = Random(seed))
            times.zipWithNext { a, b -> abs(b - a) }.forEach { gap ->
                assertTrue("seed $seed: gap $gap < $minSpacing in $times", gap >= minSpacing)
            }
        }
    }

    @Test
    fun `same seed produces the same schedule`() {
        val a = RandomTimeGenerator.generate(start, end, count = 4, random = Random(7))
        val b = RandomTimeGenerator.generate(start, end, count = 4, random = Random(7))
        assertEquals(a, b)
    }

    @Test
    fun `falls back to evenly spread times when window is too small for spacing`() {
        // 10-minute window, 5 slots: minSpacing is clamped to 5, so at most two spaced
        // random picks fit and the generator must fill the rest deterministically.
        for (seed in 1..20) {
            val times = RandomTimeGenerator.generate(0, 10, count = 5, random = Random(seed))
            assertEquals("seed $seed", 5, times.size)
            assertEquals("seed $seed produced duplicates: $times", 5, times.toSet().size)
            assertTrue("seed $seed: $times", times.all { it in 0 until 10 })
            assertEquals("seed $seed", times.sorted(), times)
        }
    }

    @Test
    fun `exact-fit small window returns all distinct minutes`() {
        for (seed in 1..10) {
            val times = RandomTimeGenerator.generate(60, 65, count = 5, random = Random(seed))
            assertEquals(listOf(60, 61, 62, 63, 64), times)
        }
    }

    @Test
    fun `single slot lands inside window`() {
        for (seed in 1..20) {
            val times = RandomTimeGenerator.generate(start, end, count = 1, random = Random(seed))
            assertEquals(1, times.size)
            assertTrue(times.single() in start until end)
        }
    }
}
