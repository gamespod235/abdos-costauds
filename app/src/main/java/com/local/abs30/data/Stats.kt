package com.local.abs30.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/** What a history entry is. Only [WORKOUT] feeds the flame and the weekly goal. */
object LogKind {
    const val WORKOUT = 0
    const val REST = 1
    const val POSTURE = 2
}

data class MonthTotals(val sessions: Int, val kcal: Int, val minutes: Int)

/**
 * Every follow-up figure is computed from the history and today's date, and nothing is ever reset or stored:
 * the monthly counters, the flame, the weekly goal and the program progress cannot affect each other.
 *
 * The date of a session is the local date when it was finished and never changes afterwards, so a time-zone
 * change does not move past sessions. Entries dated after today (phone clock moved back) are ignored until
 * their date comes.
 */
object Stats {

    /** A real training session; posture and rest days do not count. */
    fun isValid(log: WorkoutLog): Boolean = log.kind == LogKind.WORKOUT && log.durationSec > 0

    /** A session with some effort, posture included: what the counters and the calendar show. */
    fun isSession(log: WorkoutLog): Boolean = log.kind != LogKind.REST && log.durationSec > 0

    private fun past(logs: List<WorkoutLog>, today: LocalDate) = logs.filter { it.epochDay <= today.toEpochDay() }

    /**
     * Consecutive days with at least one valid session. A rest day planned by a program and validated keeps the
     * flame without adding to it. An unfinished today breaks nothing: a day is missed once it is over.
     */
    fun streak(logs: List<WorkoutLog>, today: LocalDate): Int {
        val known = past(logs, today)
        val trained = known.filter(::isValid).map { it.epochDay }.toSet()
        val rested = known.filter { it.kind == LogKind.REST }.map { it.epochDay }.toSet()
        var d = today.toEpochDay()
        if (d !in trained && d !in rested) d--
        var count = 0
        while (d in trained || d in rested) {
            if (d in trained) count++
            d--
        }
        return count
    }

    fun monday(today: LocalDate): LocalDate = today.with(DayOfWeek.MONDAY)

    /** Days of the current week (Monday to Sunday, across a month change too) with a valid session. */
    fun weekDays(logs: List<WorkoutLog>, today: LocalDate): Set<Long> {
        val first = monday(today).toEpochDay()
        return past(logs, today).filter { isValid(it) && it.epochDay in first..first + 6 }.map { it.epochDay }.toSet()
    }

    /** Sessions a week can always hold given the rest days of a program: 23 training days out of 30 → 5. */
    fun weekGoal(trainingDays: Int, totalDays: Int): Int =
        if (totalDays <= 0 || trainingDays <= 0) 7 else (7 * trainingDays / totalDays).coerceIn(1, 7)

    /** Totals of one calendar month only. A month without any session gives zeros. */
    fun month(logs: List<WorkoutLog>, month: YearMonth, today: LocalDate): MonthTotals {
        val inMonth = past(logs, today).filter { isSession(it) && YearMonth.from(LocalDate.ofEpochDay(it.epochDay)) == month }
        return MonthTotals(inMonth.size, inMonth.sumOf { it.kcal }, inMonth.sumOf { it.durationSec } / 60)
    }

    /**
     * Days already done in a program. Uses the order of the entries, not their dates, so a long break, a month
     * change or a clock change never moves the program. [cycleLogId] is set when the user restarts the program.
     */
    fun doneDays(logs: List<WorkoutLog>, programId: Long, cycleLogId: Long): Set<Int> =
        logs.filter { it.programId == programId && it.id > cycleLogId }.map { it.day }.toSet()
}
