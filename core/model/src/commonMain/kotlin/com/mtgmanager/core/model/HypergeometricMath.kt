package com.mtgmanager.core.model

import kotlin.math.exp
import kotlin.math.ln

/**
 * Numerically stable exact Hypergeometric Distribution mathematics for MTG deck analysis.
 *
 * Uses precomputed log-factorials so binomial coefficients up to N = 250 never overflow
 * `Long` or `Double`, while remaining 100% pure Kotlin Multiplatform with zero dependencies.
 */
object HypergeometricMath {
    private const val PRECOMPUTED_MAX_N = 256
    private val logFactorials: DoubleArray = DoubleArray(PRECOMPUTED_MAX_N + 1).also { arr ->
        arr[0] = 0.0
        for (i in 1..PRECOMPUTED_MAX_N) {
            arr[i] = arr[i - 1] + ln(i.toDouble())
        }
    }

    fun logFactorial(n: Int): Double {
        require(n >= 0) { "n must be non-negative, got $n" }
        if (n <= PRECOMPUTED_MAX_N) return logFactorials[n]
        var acc = logFactorials[PRECOMPUTED_MAX_N]
        for (i in (PRECOMPUTED_MAX_N + 1)..n) {
            acc += ln(i.toDouble())
        }
        return acc
    }

    fun logChoose(n: Int, k: Int): Double {
        if (k < 0 || k > n) return Double.NEGATIVE_INFINITY
        if (k == 0 || k == n) return 0.0
        return logFactorial(n) - logFactorial(k) - logFactorial(n - k)
    }

    /**
     * Exact probability P(X = observedSuccesses) when drawing [sampleSize] cards without replacement
     * from a library of [populationSize] cards containing [successesInPopulation] desired cards.
     */
    fun probabilityExactly(
        populationSize: Int,
        successesInPopulation: Int,
        sampleSize: Int,
        observedSuccesses: Int,
    ): Double {
        if (populationSize <= 0 || sampleSize < 0) return 0.0
        val pop = populationSize
        val succ = successesInPopulation.coerceIn(0, pop)
        val draw = sampleSize.coerceIn(0, pop)
        val k = observedSuccesses
        if (k < 0 || k > succ || k > draw) return 0.0
        val failures = pop - succ
        val neededFailures = draw - k
        if (neededFailures < 0 || neededFailures > failures) return 0.0

        val logP = logChoose(succ, k) + logChoose(failures, neededFailures) - logChoose(pop, draw)
        return exp(logP).coerceIn(0.0, 1.0)
    }

    /**
     * Exact probability P(X >= minSuccesses) when drawing [sampleSize] cards without replacement
     * from [populationSize] cards containing [successesInPopulation] successes.
     */
    fun probabilityAtLeast(
        populationSize: Int,
        successesInPopulation: Int,
        sampleSize: Int,
        minSuccesses: Int,
    ): Double {
        if (minSuccesses <= 0) return 1.0
        if (populationSize <= 0 || sampleSize <= 0) return 0.0
        val pop = populationSize
        val succ = successesInPopulation.coerceIn(0, pop)
        val draw = sampleSize.coerceIn(0, pop)
        if (minSuccesses > succ || minSuccesses > draw) return 0.0

        val upper = minOf(succ, draw)
        var sum = 0.0
        for (k in minSuccesses..upper) {
            sum += probabilityExactly(pop, succ, draw, k)
        }
        return sum.coerceIn(0.0, 1.0)
    }

    /**
     * Exact probability P(X <= maxSuccesses).
     */
    fun probabilityAtMost(
        populationSize: Int,
        successesInPopulation: Int,
        sampleSize: Int,
        maxSuccesses: Int,
    ): Double {
        if (maxSuccesses < 0) return 0.0
        if (maxSuccesses >= sampleSize || maxSuccesses >= successesInPopulation) return 1.0
        return (1.0 - probabilityAtLeast(populationSize, successesInPopulation, sampleSize, maxSuccesses + 1))
            .coerceIn(0.0, 1.0)
    }

    /**
     * Number of cards naturally seen by [turn] (opening hand of 7 + draws):
     * - [onTheDraw] = false (1v1 on the play): 7 + (turn - 1) = 6 + turn
     * - [onTheDraw] = true (1v1 on the draw, or 4-player Commander where everyone draws on T1): 7 + turn
     */
    fun cardsSeenByTurn(turn: Int, onTheDraw: Boolean = true): Int {
        val safeTurn = turn.coerceAtLeast(1)
        return if (onTheDraw) 7 + safeTurn else 6 + safeTurn
    }

    /**
     * Finds the minimum number of sources `K` in a library of [populationSize] needed to achieve
     * `P(X >= minSuccesses) >= targetProbability` within [sampleSize] cards seen.
     * Returns [populationSize] if even all cards cannot satisfy the threshold (e.g. minSuccesses > sampleSize).
     */
    fun minimumSourcesForProbability(
        populationSize: Int,
        sampleSize: Int,
        minSuccesses: Int,
        targetProbability: Double,
    ): Int {
        if (minSuccesses <= 0 || targetProbability <= 0.0) return 0
        if (populationSize <= 0 || sampleSize < minSuccesses) return populationSize.coerceAtLeast(0)
        val clampedTarget = targetProbability.coerceIn(0.0, 1.0)

        var low = minSuccesses
        var high = populationSize
        while (low < high) {
            val mid = (low + high) / 2
            val prob = probabilityAtLeast(populationSize, mid, sampleSize, minSuccesses)
            if (prob >= clampedTarget) {
                high = mid
            } else {
                low = mid + 1
            }
        }
        return low
    }
}
