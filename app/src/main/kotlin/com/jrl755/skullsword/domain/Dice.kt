package com.jrl755.skullsword.domain

import kotlin.random.Random

/**
 * Pick a value from a list of (weight, value) pairs. The roll is
 * Random.nextInt(1, totalWeight + 1); cumulative weights are scanned
 * left-to-right and the first band whose cumulative sum is >= roll
 * wins. Weights must be positive integers and need not sum to 100.
 *
 * Mirrors `dice.weighted_choice` in the Python reference.
 *
 * @throws IllegalArgumentException if weightedOptions is empty or
 *   total weight is non-positive.
 */
fun <T> Random.weightedChoice(weightedOptions: List<Pair<Int, T>>): T {
    require(weightedOptions.all { it.first >= 0 }) { "weightedOptions weights must be non-negative" }
    val total = weightedOptions.sumOf { it.first }
    require(total > 0) { "weightedOptions must contain positive weights" }
    val roll = nextInt(1, total + 1)
    var cumulative = 0
    for ((weight, value) in weightedOptions) {
        cumulative += weight
        if (roll <= cumulative) return value
    }
    error("unreachable: cumulative reached total without match")
}
