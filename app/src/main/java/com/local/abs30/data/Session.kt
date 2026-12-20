package com.local.abs30.data

/** Where an exercise sits in a session. Warm-up and cool-down are played once, outside the rounds. */
object Section {
    const val MAIN = 0
    const val WARMUP = 1
    const val COOLDOWN = 2

    /** Sort key: warm-up, then main part, then cool-down. */
    fun order(section: Int): Int = when (section) { WARMUP -> 0; COOLDOWN -> 2; else -> 1 }
}

const val SECONDS_PER_REP = 3

/** One timed or counted block of a workout session, as played by the workout screen. */
data class Step(
    /** Index of the [DayItem] this step comes from. */
    val itemIndex: Int,
    val item: DayItem,
    /** Reps or seconds for this step only. */
    val target: Int,
    val round: Int,
    val rounds: Int,
    val set: Int,
    val sets: Int,
    /** 0 = no side, 1 = left, 2 = right. */
    val side: Int,
    /** 1-based position of the exercise inside its section, and number of exercises of that section. */
    val position: Int,
    val perRound: Int,
)

/** Splits a target in two halves; the extra unit of an odd number goes to the first round (25 → 13 + 12). */
fun splitInTwo(target: Int): Pair<Int, Int> = (target + 1) / 2 to target / 2

/**
 * Turns a day's exercises into the ordered list of steps to play.
 *  - warm-up exercises first and cool-down exercises last, once each, whatever the number of rounds;
 *  - rounds >= 2: circuit. The main exercises are played twice in the same order. Reps are split between
 *    the two rounds; timed exercises keep their full duration in each round (40 s → 40 s + 40 s);
 *  - rounds = 1: classic sets; each exercise is played [DayItem.sets] times (twice per set when per side).
 */
fun buildSteps(items: List<DayItem>, rounds: Int): List<Step> {
    val out = ArrayList<Step>()
    val indexed = items.withIndex().toList()
    fun once(section: Int) {
        val part = indexed.filter { it.value.section == section }
        part.forEachIndexed { pos, (i, item) -> out += Step(i, item, item.target, 1, 1, 1, 1, 0, pos + 1, part.size) }
    }
    val main = indexed.filter { it.value.section == Section.MAIN }

    once(Section.WARMUP)
    if (rounds >= 2) {
        for (round in 1..2) {
            main.forEachIndexed { pos, (i, item) ->
                val (first, second) = if (item.mode == Mode.TIME) item.target to item.target else splitInTwo(item.target)
                val t = if (round == 1) first else second
                if (t > 0) out += Step(i, item, t, round, 2, 1, 1, 0, pos + 1, main.size)
            }
        }
    } else {
        main.forEachIndexed { pos, (i, item) ->
            val sets = item.sets.coerceAtLeast(1)
            for (set in 1..sets) {
                val sides = if (item.perSide) listOf(1, 2) else listOf(0)
                for (side in sides) out += Step(i, item, item.target, 1, 1, set, sets, side, pos + 1, main.size)
            }
        }
    }
    once(Section.COOLDOWN)
    return out
}

/** Planned total per item over all its steps (what is saved as the target in the history). */
fun plannedTotals(items: List<DayItem>, steps: List<Step>): List<Int> =
    items.indices.map { i -> steps.filter { it.itemIndex == i }.sumOf { it.target } }

/** Estimated seconds of one step: its duration, or 3 s per rep. */
fun Step.seconds(): Int = if (item.mode == Mode.TIME) target else target * SECONDS_PER_REP

/** Estimated length of a session, with a rest between every step. */
fun estimateSeconds(items: List<DayItem>, restSec: Int, rounds: Int): Int {
    val steps = buildSteps(items, rounds)
    return steps.sumOf { it.seconds() } + restSec * (steps.size - 1).coerceAtLeast(0)
}

/** Short label shown during the session, e.g. "Échauffement", "Tour 1/2" or "Série 2/3 • côté gauche". */
fun Step.label(): String? = when {
    item.section == Section.WARMUP -> "Échauffement"
    item.section == Section.COOLDOWN -> "Retour au calme"
    rounds >= 2 -> "Tour $round/$rounds"
    sets > 1 || side != 0 -> buildString {
        if (sets > 1) append("Série $set/$sets")
        if (side != 0) {
            if (isNotEmpty()) append(" • ")
            append(if (side == 1) "côté gauche" else "côté droit")
        }
    }
    else -> null
}
