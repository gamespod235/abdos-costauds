package com.local.abs30.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/** What the bar chart of the report shows. */
enum class Metric(val label: String) { SESSIONS("Séances"), KCAL("kcal"), MINUTES("Minutes") }

/** Span of the bar chart: one bar per day for a week or a month, one per month for a year. */
enum class Period(val label: String) { WEEK("Semaine"), MONTH("Mois"), YEAR("Année") }

/** One bar: [label] under it, [title] when it is touched. */
data class Bar(val label: String, val title: String, val value: Int)

object Charts {
    private val fr = Locale.FRENCH

    /** First day of the period that contains [date]. */
    fun start(period: Period, date: LocalDate): LocalDate = when (period) {
        Period.WEEK -> Stats.monday(date)
        Period.MONTH -> date.withDayOfMonth(1)
        Period.YEAR -> date.withDayOfYear(1)
    }

    /** First day of the period [offset] periods before (negative) or after the one containing [date]. */
    fun shift(period: Period, date: LocalDate, offset: Int): LocalDate {
        val s = start(period, date)
        return when (period) {
            Period.WEEK -> s.plusWeeks(offset.toLong())
            Period.MONTH -> s.plusMonths(offset.toLong())
            Period.YEAR -> s.plusYears(offset.toLong())
        }
    }

    fun title(period: Period, start: LocalDate): String = when (period) {
        Period.WEEK -> "Semaine du ${start.dayOfMonth} ${start.month.getDisplayName(TextStyle.SHORT, fr)}" +
            if (start.year != start.plusDays(6).year || start.year != LocalDate.now().year) " ${start.year}" else ""
        Period.MONTH -> start.month.getDisplayName(TextStyle.FULL, fr).replaceFirstChar { it.uppercase() } + " ${start.year}"
        Period.YEAR -> "${start.year}"
    }

    /**
     * Bars of the period starting at [start]. Same rules as the monthly counters: posture included, rest days
     * and empty sessions left out, entries dated after [today] ignored.
     */
    fun bars(logs: List<WorkoutLog>, period: Period, start: LocalDate, metric: Metric, today: LocalDate): List<Bar> {
        val sessions = logs.filter { Stats.isSession(it) && it.epochDay <= today.toEpochDay() }
        fun value(of: List<WorkoutLog>) = when (metric) {
            Metric.SESSIONS -> of.size
            Metric.KCAL -> of.sumOf { it.kcal }
            Metric.MINUTES -> of.sumOf { it.durationSec } / 60
        }
        return when (period) {
            Period.WEEK, Period.MONTH -> {
                val days = if (period == Period.WEEK) 7 else YearMonth.from(start).lengthOfMonth()
                val byDay = sessions.groupBy { it.epochDay }
                (0 until days).map { i ->
                    val d = start.plusDays(i.toLong())
                    val label = if (period == Period.WEEK) d.dayOfWeek.getDisplayName(TextStyle.NARROW, fr) else "${d.dayOfMonth}"
                    Bar(label, "${d.dayOfWeek.getDisplayName(TextStyle.SHORT, fr)} ${d.dayOfMonth} ${d.month.getDisplayName(TextStyle.SHORT, fr)}", value(byDay[d.toEpochDay()].orEmpty()))
                }
            }
            Period.YEAR -> {
                val byMonth = sessions.groupBy { YearMonth.from(LocalDate.ofEpochDay(it.epochDay)) }
                (1..12).map { m ->
                    val ym = YearMonth.of(start.year, m)
                    Bar(ym.month.getDisplayName(TextStyle.NARROW, fr), ym.month.getDisplayName(TextStyle.FULL, fr), value(byMonth[ym].orEmpty()))
                }
            }
        }
    }
}
