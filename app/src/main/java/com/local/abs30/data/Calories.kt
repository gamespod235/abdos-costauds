package com.local.abs30.data

import kotlin.math.roundToInt

/**
 * kcal = MET × weight (kg) × duration (h), added up block by block.
 *
 * Each exercise has its own MET (assets/exercises.json), from the 2024 Compendium of Physical Activities:
 * 11.0 (02214 explosive intervals), 7.5 (02020 vigorous calisthenics), 6.0 (02032 body-weight circuit),
 * 3.8 (02022 moderate calisthenics), 2.3 (02101 stretching).
 *
 * A short rest between two exercises is part of the circuit. The Compendium gives 6.0 for a whole body-weight
 * circuit, rests included; with about as much work (7.5) as rest, that leaves 4.5 for the rests.
 */
object Calories {
    const val SHORT_REST_MET = 4.5
    /** Beyond this, the body is back to standing still. */
    const val SHORT_REST_SEC = 45
    const val IDLE_MET = 1.5
    const val DEFAULT_MET = 3.8
    const val DEFAULT_KG = 70.0

    /** A counted exercise left open (phone put down) stops counting as effort after this many seconds per rep. */
    private const val MAX_SECONDS_PER_REP = 5

    /** MET of the second number [second] (from 1) of a rest. */
    fun restMet(second: Int): Double = if (second <= SHORT_REST_SEC) SHORT_REST_MET else IDLE_MET

    /** MET of the second number [second] (from 1) spent on [step]. */
    fun stepMet(step: Step, second: Int, exerciseMet: Double): Double {
        if (step.item.mode == Mode.TIME) return exerciseMet
        return if (second <= maxOf(15, step.target * MAX_SECONDS_PER_REP)) exerciseMet else IDLE_MET
    }

    fun kcal(metSeconds: Double, kg: Double): Int = (metSeconds / 3600.0 * kg).roundToInt()

    /** Estimated MET-seconds of a full session done as planned. */
    fun plannedMetSeconds(items: List<DayItem>, rounds: Int, restSec: Int, met: (Int) -> Double): Double {
        val steps = buildSteps(items, rounds)
        val work = steps.sumOf { it.seconds() * met(it.item.exerciseId) }
        val rest = (1..restSec).sumOf { restMet(it) } * (steps.size - 1).coerceAtLeast(0)
        return work + rest
    }
}
