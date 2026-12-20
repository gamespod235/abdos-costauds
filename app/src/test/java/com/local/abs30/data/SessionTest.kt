package com.local.abs30.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionTest {
    private fun item(ex: Int, mode: Mode, target: Int, sets: Int = 1, perSide: Boolean = false, section: Int = Section.MAIN, day: Int = 1, id: Long = 0) =
        DayItem(id = id, programId = 1, day = day, position = 0, exerciseId = ex, mode = mode, target = target, sets = sets, perSide = perSide, section = section)

    @Test
    fun oddTargetGivesExtraRepToFirstRound() {
        assertEquals(13 to 13, splitInTwo(26))
        assertEquals(13 to 12, splitInTwo(25))
    }

    @Test
    fun circuitSplitsRepsAndKeepsFullDurations() {
        val items = listOf(item(1, Mode.REPS, 25), item(2, Mode.TIME, 40), item(3, Mode.REPS, 10))
        val steps = buildSteps(items, rounds = 2)
        assertEquals(listOf(1, 2, 3, 1, 2, 3), steps.map { it.item.exerciseId })
        assertEquals(listOf(13, 40, 5, 12, 40, 5), steps.map { it.target })
        assertEquals(listOf(25, 80, 10), plannedTotals(items, steps))
    }

    @Test
    fun warmUpAndCoolDownStayOutOfTheRounds() {
        val items = listOf(item(9, Mode.TIME, 30, section = Section.COOLDOWN), item(1, Mode.REPS, 20), item(8, Mode.TIME, 60, section = Section.WARMUP))
        val steps = buildSteps(items, rounds = 2)
        assertEquals(listOf(8, 1, 1, 9), steps.map { it.item.exerciseId })
        assertEquals(listOf("Échauffement", "Tour 1/2", "Tour 2/2", "Retour au calme"), steps.map { it.label() })
        assertEquals(listOf(30, 20, 60), plannedTotals(items, steps))
    }

    @Test
    fun targetOfOneIsNotSplitIntoAnEmptyStep() {
        assertEquals(1, buildSteps(listOf(item(1, Mode.REPS, 1)), rounds = 2).size)
    }

    @Test
    fun setsAndSidesForPlainPrograms() {
        val items = listOf(item(1, Mode.TIME, 30, sets = 3), item(2, Mode.TIME, 30, sets = 3, perSide = true), item(3, Mode.TIME, 300))
        val steps = buildSteps(items, rounds = 1)
        assertEquals(3 + 6 + 1, steps.size)
        assertEquals(listOf(90, 180, 300), plannedTotals(items, steps))
        assertEquals("Série 2/3 • côté droit", steps[6].label())
        assertEquals(null, steps.last().label())
    }

    // ------------------------------------------------ progression

    @Test
    fun timedTargetsAreAdjustedPerRoundNotOnTheTotal() {
        val today = item(2, Mode.TIME, 40)
        val future = listOf(item(2, Mode.TIME, 40, day = 6, id = 5))
        // 80 s done over two rounds as planned, +5 % → 42 s rounded to 40 s: never doubled.
        assertEquals(emptyList<DayItem>(), Progression.adjust(listOf(ResultInput(today, 80, 80)), future, 5, 0))
        assertEquals(20, Progression.adjust(listOf(ResultInput(today, 80, 40)), future, 5, 0).single().target)
    }

    @Test
    fun skippedExerciseAndCoolDownAreLeftAlone() {
        val main = item(1, Mode.REPS, 20)
        val cool = item(9, Mode.TIME, 30, section = Section.COOLDOWN)
        val future = listOf(item(1, Mode.REPS, 22, day = 6, id = 1), item(9, Mode.TIME, 30, section = Section.COOLDOWN, day = 6, id = 2))
        assertTrue(Progression.adjust(listOf(ResultInput(main, 20, 0), ResultInput(cool, 30, 5)), future, 10, 0).isEmpty())
        assertEquals(listOf(1L), Progression.adjust(emptyList(), future, 10, -1).map { it.id })
    }

    @Test
    fun editsOfAChallengeDoNotOverwriteItsRotation() {
        val before = listOf(item(1, Mode.REPS, 20), item(2, Mode.REPS, 10))
        val after = listOf(item(1, Mode.REPS, 30), item(7, Mode.REPS, 12)) // 1 raised by half, 2 removed, 7 added
        val future = listOf(item(1, Mode.REPS, 40, day = 6), item(2, Mode.REPS, 12, day = 6), item(5, Mode.REPS, 8, day = 7))
        assertEquals(listOf(1 to 60, 5 to 8), Progression.propagate(before, after, future).map { it.exerciseId to it.target })
    }

    // ------------------------------------------------ calories

    @Test
    fun kcalIsMetTimesWeightTimesHours() {
        assertEquals(525, Calories.kcal(7.5 * 3600, 70.0))
        assertEquals(0, Calories.kcal(0.0, 70.0))
    }

    @Test
    fun longRestAndForgottenPhoneStopCountingAsEffort() {
        assertEquals(Calories.SHORT_REST_MET, Calories.restMet(45), 0.0)
        assertEquals(Calories.IDLE_MET, Calories.restMet(46), 0.0)
        val step = buildSteps(listOf(item(1, Mode.REPS, 20)), 2).first()
        assertEquals(6.0, Calories.stepMet(step, 50, 6.0), 0.0)
        assertEquals(Calories.IDLE_MET, Calories.stepMet(step, 51, 6.0), 0.0)
    }
}
