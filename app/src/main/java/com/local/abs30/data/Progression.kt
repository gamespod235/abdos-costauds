package com.local.abs30.data

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object Progression {
    fun roundTarget(mode: Mode, value: Double): Int = when (mode) {
        Mode.REPS -> max(1, value.roundToInt())
        Mode.TIME -> min(600, max(5, ((value / 5.0).roundToInt() * 5)))
    }

    /**
     * New targets of the following days after a session:
     *  - target reached: the next occurrence becomes max(done, target) + progression %;
     *  - target missed: the next occurrence becomes what was really done;
     *  - exercise not done at all (skipped, session cut short): left as it is;
     *  - the global feeling then scales every following main exercise a little.
     * Warm-up and cool-down never change. Returns only the changed items.
     */
    fun adjust(results: List<ResultInput>, future: List<DayItem>, progressionPct: Int, feedback: Int): List<DayItem> {
        val updated = future.toMutableList()
        val pct = progressionPct / 100.0
        val usable = results.filter { it.item.section == Section.MAIN && it.planned > 0 && it.actual > 0 }
        for (r in usable.distinctBy { it.item.exerciseId to it.item.mode }) {
            val same = updated.indices.filter { updated[it].isMainOf(r.item) }
            val next = same.minByOrNull { updated[it].day }?.let { updated[it] } ?: continue
            // Results are totals over the rounds; targets are per slot.
            val ratio = r.actual.toDouble() / r.planned
            val desired = r.item.target * if (ratio >= 1) ratio * (1 + pct) else ratio
            val factor = (desired / next.target).coerceIn(0.5, 1.6)
            for (i in same) updated[i] = updated[i].copy(target = roundTarget(updated[i].mode, updated[i].target * factor))
        }
        val global = when (feedback) { 1 -> 1.08; -1 -> 0.9; else -> 1.0 }
        if (global != 1.0) for (i in updated.indices) if (updated[i].section == Section.MAIN) {
            updated[i] = updated[i].copy(target = roundTarget(updated[i].mode, updated[i].target * global))
        }
        return updated.filterIndexed { i, it -> it != future[i] }
    }

    private fun DayItem.isMainOf(o: DayItem) = section == Section.MAIN && exerciseId == o.exerciseId && mode == o.mode

    /**
     * Carries the edits of one day over to the [future] days of a challenge whose exercises rotate: changed targets
     * are scaled the same way, removed exercises are removed; added exercises stay on the edited day only.
     */
    fun propagate(before: List<DayItem>, after: List<DayItem>, future: List<DayItem>): List<DayItem> = future.mapNotNull { f ->
        val old = before.firstOrNull { it.exerciseId == f.exerciseId && it.section == f.section } ?: return@mapNotNull f
        val new = after.firstOrNull { it.exerciseId == f.exerciseId && it.section == f.section } ?: return@mapNotNull null
        when {
            new.mode != old.mode -> f.copy(mode = new.mode, target = new.target)
            new.target != old.target -> f.copy(target = roundTarget(f.mode, f.target * new.target.toDouble() / old.target))
            else -> f
        }
    }
}
