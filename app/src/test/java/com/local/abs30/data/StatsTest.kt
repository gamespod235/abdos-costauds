package com.local.abs30.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/** Simulated dates: coming back on the 15th, month change, missed day, long break, clock and time-zone changes. */
class StatsTest {
    private var nextId = 1L
    private fun d(s: String) = LocalDate.parse(s)
    private fun log(date: String, day: Int = 1, kind: Int = LogKind.WORKOUT, sec: Int = if (kind == LogKind.REST) 0 else 600, kcal: Int = 100, program: Long = 1) =
        WorkoutLog(
            id = nextId++, programId = program, day = day, epochDay = d(date).toEpochDay(), finishedAt = 0, durationSec = sec, kcal = kcal,
            exercises = if (kind == LogKind.REST) 0 else 5, feedback = 0, programName = "P", kind = kind,
        )

    @Test
    fun streakCountsConsecutiveDaysAndWaitsForTheEndOfToday() {
        val logs = listOf(log("2026-11-10"), log("2026-11-11"), log("2026-11-12"))
        assertEquals(3, Stats.streak(logs, d("2026-11-12")))
        assertEquals(3, Stats.streak(logs, d("2026-11-13"))) // not trained yet today
        assertEquals(0, Stats.streak(logs, d("2026-11-14"))) // the 13th was missed
    }

    @Test
    fun missedDayResetsThenRestartsAtOne() {
        val logs = listOf(log("2026-11-10"), log("2026-11-11"), log("2026-11-13"))
        assertEquals(1, Stats.streak(logs, d("2026-11-13")))
    }

    @Test
    fun validatedRestKeepsTheFlameWithoutFeedingIt() {
        val logs = listOf(log("2026-11-10"), log("2026-11-11"), log("2026-11-12"), log("2026-11-13", kind = LogKind.REST), log("2026-11-14"))
        assertEquals(3, Stats.streak(logs, d("2026-11-13")))
        assertEquals(4, Stats.streak(logs, d("2026-11-14")))
        assertEquals(0, Stats.streak(listOf(log("2026-11-14", kind = LogKind.REST)), d("2026-11-14")))
    }

    @Test
    fun postureFeedsNeitherFlameNorWeeklyGoalButCountsInTheMonth() {
        val logs = listOf(log("2026-11-24"), log("2026-11-25", kind = LogKind.POSTURE, sec = 840, kcal = 30))
        assertEquals(0, Stats.streak(logs, d("2026-11-26")))
        assertEquals(setOf(d("2026-11-24").toEpochDay()), Stats.weekDays(logs, d("2026-11-26")))
        assertEquals(MonthTotals(2, 130, 24), Stats.month(logs, YearMonth.of(2026, 11), d("2026-11-26")))
    }

    @Test
    fun emptySessionIsNotValid() {
        val logs = listOf(log("2026-11-24", sec = 0))
        assertEquals(0, Stats.streak(logs, d("2026-11-24")))
        assertEquals(MonthTotals(0, 0, 0), Stats.month(logs, YearMonth.of(2026, 11), d("2026-11-24")))
    }

    @Test
    fun twoSessionsTheSameDayCountOnceInTheFlameAndTwiceInTheMonth() {
        val logs = listOf(log("2026-11-24"), log("2026-11-24"))
        assertEquals(1, Stats.streak(logs, d("2026-11-24")))
        assertEquals(1, Stats.weekDays(logs, d("2026-11-24")).size)
        assertEquals(2, Stats.month(logs, YearMonth.of(2026, 11), d("2026-11-24")).sessions)
    }

    @Test
    fun comingBackOnThe15th() {
        // Days 1 to 3 done in September, nothing in October, back on 15 November.
        val logs = listOf(
            log("2026-09-01", 1), log("2026-09-02", 2), log("2026-09-03", 3),
            log("2026-11-15", 5), log("2026-11-16", 6),
        )
        val today = d("2026-11-16")
        assertEquals(setOf(1, 2, 3, 5, 6), Stats.doneDays(logs, 1, 0))
        assertEquals(2, Stats.streak(logs, today))
        assertEquals(1, Stats.weekDays(logs, today).size) // the 15th is a Sunday, the 16th a Monday
        assertEquals(MonthTotals(2, 200, 20), Stats.month(logs, YearMonth.of(2026, 11), today))
        assertEquals(MonthTotals(0, 0, 0), Stats.month(logs, YearMonth.of(2026, 10), today))
        assertEquals(MonthTotals(3, 300, 30), Stats.month(logs, YearMonth.of(2026, 9), today))
    }

    @Test
    fun monthChangeInTheMiddleOfAWeekOnlyResetsTheCounters() {
        // Monday 28 September to Friday 2 October 2026.
        val logs = listOf(log("2026-09-28", 1), log("2026-09-29", 2), log("2026-09-30", 3), log("2026-10-01", 5), log("2026-10-02", 6))
        val today = d("2026-10-02")
        assertEquals(5, Stats.streak(logs, today))
        assertEquals(5, Stats.weekDays(logs, today).size)
        assertEquals(setOf(1, 2, 3, 5, 6), Stats.doneDays(logs, 1, 0))
        assertEquals(2, Stats.month(logs, YearMonth.from(today), today).sessions)
        // First of the month, before any session: counters at zero, everything else intact.
        val first = d("2026-10-01")
        assertEquals(MonthTotals(0, 0, 0), Stats.month(logs.take(3), YearMonth.from(first), first))
        assertEquals(3, Stats.streak(logs.take(3), first))
        assertEquals(3, Stats.weekDays(logs.take(3), first).size)
    }

    @Test
    fun yearChange() {
        val logs = listOf(log("2026-12-30"), log("2026-12-31"), log("2027-01-01"))
        val today = d("2027-01-01")
        assertEquals(3, Stats.streak(logs, today))
        assertEquals(3, Stats.weekDays(logs, today).size)
        assertEquals(1, Stats.month(logs, YearMonth.from(today), today).sessions)
    }

    @Test
    fun newWeekStartsAtZeroOnMonday() {
        val logs = listOf(log("2026-11-22"))
        assertEquals(1, Stats.weekDays(logs, d("2026-11-22")).size)
        assertEquals(0, Stats.weekDays(logs, d("2026-11-23")).size)
    }

    @Test
    fun clockMovedBackIgnoresFutureEntriesAndLosesNothing() {
        val logs = listOf(log("2026-11-10", 1), log("2026-11-11", 2), log("2026-11-20", 3))
        val back = d("2026-11-11")
        assertEquals(2, Stats.streak(logs, back))
        assertEquals(2, Stats.month(logs, YearMonth.from(back), back).sessions)
        assertEquals(setOf(1, 2, 3), Stats.doneDays(logs, 1, 0))
        assertEquals(3, Stats.month(logs, YearMonth.of(2026, 11), d("2026-11-20")).sessions)
    }

    @Test
    fun restartingAProgramOnlyChangesItsProgress() {
        val logs = listOf(log("2026-11-10", 1), log("2026-11-11", 2), log("2026-11-12", 1))
        val cycle = logs[1].id
        assertEquals(setOf(1), Stats.doneDays(logs, 1, cycle))
        assertEquals(3, Stats.streak(logs, d("2026-11-12")))
        assertEquals(3, Stats.month(logs, YearMonth.of(2026, 11), d("2026-11-12")).sessions)
    }

    @Test
    fun weeklyGoalLeavesRestDaysOut() {
        assertEquals(5, Stats.weekGoal(23, 30))
        assertEquals(7, Stats.weekGoal(30, 30))
        assertEquals(3, Stats.weekGoal(15, 30))
        assertEquals(7, Stats.weekGoal(0, 0))
    }
}
