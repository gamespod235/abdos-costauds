package com.local.abs30.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

class V32Test {
    private var nextId = 1L
    private fun log(date: String, kind: Int = LogKind.WORKOUT, sec: Int = 600, kcal: Int = 100) = WorkoutLog(
        id = nextId++, programId = 1, day = 1, epochDay = LocalDate.parse(date).toEpochDay(), finishedAt = 0, durationSec = sec, kcal = kcal,
        exercises = 5, feedback = 0, programName = "P", kind = kind,
    )

    // ------------------------------------------------ bar chart

    @Test
    fun weekBarsPerDayWithPostureButWithoutRestDays() {
        val logs = listOf(log("2026-11-30"), log("2026-11-30", kcal = 50), log("2026-12-02", LogKind.POSTURE, kcal = 20), log("2026-12-03", LogKind.REST, sec = 0))
        val today = LocalDate.parse("2026-12-06")
        val bars = Charts.bars(logs, Period.WEEK, Charts.start(Period.WEEK, today), Metric.KCAL, today)
        assertEquals(listOf(150, 0, 20, 0, 0, 0, 0), bars.map { it.value })
        assertEquals(listOf(2, 0, 1, 0, 0, 0, 0), Charts.bars(logs, Period.WEEK, Charts.start(Period.WEEK, today), Metric.SESSIONS, today).map { it.value })
    }

    @Test
    fun arrowsGoAcrossMonthsAndYears() {
        val today = LocalDate.parse("2026-12-06")
        assertEquals(LocalDate.parse("2026-11-23"), Charts.shift(Period.WEEK, today, -1))
        assertEquals(LocalDate.parse("2027-01-01"), Charts.shift(Period.MONTH, today, 1))
        assertEquals(LocalDate.parse("2025-01-01"), Charts.shift(Period.YEAR, today, -1))
        val feb = Charts.bars(emptyList(), Period.MONTH, LocalDate.parse("2028-02-01"), Metric.MINUTES, today)
        assertEquals(29, feb.size)
        assertEquals(12, Charts.bars(emptyList(), Period.YEAR, LocalDate.parse("2026-01-01"), Metric.MINUTES, today).size)
    }

    @Test
    fun yearBarsAddUpMinutesPerMonth() {
        val logs = listOf(log("2026-01-10", sec = 1800), log("2026-01-20", sec = 1200), log("2026-12-01", sec = 600), log("2025-12-31", sec = 900))
        val today = LocalDate.parse("2026-12-06")
        val bars = Charts.bars(logs, Period.YEAR, LocalDate.parse("2026-01-01"), Metric.MINUTES, today)
        assertEquals(50, bars[0].value)
        assertEquals(10, bars[11].value)
        assertEquals(60, bars.sumOf { it.value })
    }

    // ------------------------------------------------ reminder

    private val paris = ZoneId.of("Europe/Paris")
    private fun at(s: String) = ZonedDateTime.of(LocalDateTime.parse(s), paris)

    @Test
    fun reminderGoesToTheNextChosenDay() {
        // Monday, Wednesday, Friday at 18:00.
        val r = ReminderSettings(enabled = true, days = 0b0010101, minuteOfDay = 18 * 60)
        assertEquals(at("2026-12-07T18:00"), r.next(at("2026-12-06T20:00"))) // Sunday evening → Monday
        assertEquals(at("2026-12-09T18:00"), r.next(at("2026-12-07T18:00"))) // Monday 18:00 exactly → Wednesday
        assertEquals(at("2026-12-07T18:00"), r.next(at("2026-12-07T17:59")))
        assertTrue(r.isOn(DayOfWeek.FRIDAY) && !r.isOn(DayOfWeek.SUNDAY))
        assertTrue(r.toggle(DayOfWeek.SUNDAY).isOn(DayOfWeek.SUNDAY))
    }

    @Test
    fun reminderOffOrWithoutDayIsNotPlanned() {
        assertNull(ReminderSettings(enabled = false).next(at("2026-12-06T10:00")))
        assertNull(ReminderSettings(enabled = true, days = 0).next(at("2026-12-06T10:00")))
    }

    @Test
    fun reminderOnADaylightSavingNightStillRings() {
        // 29 March 2026, 02:30 does not exist in Paris: it rings at 03:30, once.
        val r = ReminderSettings(enabled = true, days = 0b1111111, minuteOfDay = 2 * 60 + 30)
        val next = r.next(at("2026-03-29T01:00"))!!
        assertEquals(LocalDateTime.parse("2026-03-29T03:30"), next.toLocalDateTime())
        assertEquals(LocalDate.parse("2026-03-30"), r.next(next)!!.toLocalDate())
    }

    // ------------------------------------------------ backup

    @Test
    fun backupGivesBackExactlyTheSameData() {
        val data = BackupData(
            programs = listOf(
                Program(id = 3, name = "Mon « programme »", subtitle = "Perso", level = 3, builtIn = false, totalDays = 21, color = 0xFF7B4DFF.toInt(), cycleLogId = 7, createdAt = 42),
                Program(id = 4, name = "Correction de posture", level = 4, builtIn = true, totalDays = 1, rounds = 1, daily = true),
            ),
            items = listOf(
                DayItem(id = 10, programId = 3, day = 1, position = 0, exerciseId = 320, mode = Mode.TIME, target = 45, section = Section.WARMUP),
                DayItem(id = 11, programId = 4, day = 1, position = 0, exerciseId = 200004, mode = Mode.TIME, target = 90, perSide = true, sets = 2),
            ),
            logs = listOf(
                WorkoutLog(id = 8, programId = 3, day = 1, epochDay = 20000, finishedAt = 123, durationSec = 900, kcal = 167, exercises = 12, feedback = null, programName = "Mon « programme »", kind = 0, color = -1),
                WorkoutLog(id = 9, programId = 3, day = 4, epochDay = 20003, finishedAt = 124, durationSec = 0, kcal = 0, exercises = 0, feedback = -1, programName = "P", kind = LogKind.REST),
            ),
            results = listOf(ExerciseResult(id = 1, logId = 8, exerciseId = 167, mode = Mode.REPS, target = 26, actual = 24)),
            weights = listOf(WeightEntry(20000, 58.4), WeightEntry(20007, 57.9)),
            prefs = mapOf("restSec" to 30, "sound" to true, "planVersion" to 4),
        )
        val back = Backup.fromJson(Backup.toJson(data, 0))
        assertEquals(data.copy(prefs = emptyMap()), back.copy(prefs = emptyMap()))
        assertEquals(data.prefs.keys, back.prefs.keys)
    }

    @Test
    fun wrongFilesAreRefusedWithAClearMessage() {
        fun refused(text: String): String = try { Backup.fromJson(text); "accepté" } catch (e: BackupException) { e.message!! }
        assertTrue(refused("pas du json").contains("JSON"))
        assertTrue(refused("""{"app":"autre"}""").contains("Abdos Costauds"))
        assertTrue(refused("""{"app":"abdos30","format":99}""").contains("plus récente"))
        assertTrue(refused("""{"app":"abdos30","format":1,"programs":[],"dayItems":[{"id":1,"programId":5,"day":1,"exerciseId":1,"mode":"REPS","target":3}]}""").contains("programme absent"))
        assertTrue(refused("""{"app":"abdos30","format":1,"programs":[{"id":1}]}""").contains("abîmée"))
        // Values the app could never write: refused instead of freezing or crashing the screens.
        val huge = """{"app":"abdos30","format":1,"programs":[{"id":1,"name":"X","level":3,"builtIn":false,"totalDays":999999999}]}"""
        assertTrue(refused(huge).contains("hors limites"))
        val weight = """{"app":"abdos30","format":1,"weights":[{"epochDay":20000,"kg":-5}]}"""
        assertTrue(refused(weight).contains("poids"))
    }
}
