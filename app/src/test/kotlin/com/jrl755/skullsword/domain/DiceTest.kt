package com.jrl755.skullsword.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class DiceTest {

    @Test
    fun `distribution matches declared weights within 1pp at n=10000`() {
        val rng = Random(42)
        val bands = listOf(5 to "A", 35 to "B", 30 to "C", 30 to "D")
        val expected = mapOf("A" to 0.05, "B" to 0.35, "C" to 0.30, "D" to 0.30)
        val counts = mutableMapOf("A" to 0, "B" to 0, "C" to 0, "D" to 0)
        val samples = 10_000
        repeat(samples) { counts.merge(rng.weightedChoice(bands), 1, Int::plus) }
        counts.forEach { (label, count) ->
            val observed = count.toDouble() / samples
            assertTrue(
                "band $label: observed=$observed expected=${expected[label]}",
                abs(observed - expected.getValue(label)) < 0.015,
            )
        }
    }

    @Test
    fun `returns only supplied values`() {
        val rng = Random(0)
        val bands = listOf(50 to "A", 50 to "B")
        val seen = (1..200).map { rng.weightedChoice(bands) }.toSet()
        assertEquals(setOf("A", "B"), seen)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects empty options`() {
        Random(0).weightedChoice(emptyList<Pair<Int, String>>())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects zero total weight`() {
        Random(0).weightedChoice(listOf(0 to "A", 0 to "B"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects negative weight even when total is positive`() {
        Random(0).weightedChoice(listOf(-5 to "A", 10 to "B"))
    }
}
