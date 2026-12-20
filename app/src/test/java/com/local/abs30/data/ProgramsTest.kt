package com.local.abs30.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ProgramsTest {
    /** id → MET read from the bundled catalog (org.json is not available in local tests). */
    private val mets: Map<Int, Double> by lazy {
        val text = File("src/main/assets/exercises.json").readText()
        Regex("\\{\"id\":(\\d+),.*?\"met\":([0-9.]+)").findAll(text).associate { it.groupValues[1].toInt() to it.groupValues[2].toDouble() }
    }
    private val hidden: Set<Int> by lazy {
        val text = File("src/main/assets/exercises.json").readText()
        text.split("{\"id\":").drop(1).filter { it.contains("\"hidden\":true") }.map { it.substringBefore(',').toInt() }.toSet()
    }

    private fun main(level: Int, day: Int) = Programs.day(level, day).filter { it.section == Section.MAIN }
    private val trainingDays = (1..30).filter { !Programs.isRestDay(it) }

    @Test
    fun everyExerciseExistsAndNeedsNoEquipment() {
        assertEquals(319, mets.size)
        for (level in 0..2) for (day in trainingDays) for (item in Programs.day(level, day)) {
            assertTrue("exercice ${item.exerciseId} absent", item.exerciseId in mets)
            assertTrue("exercice ${item.exerciseId} masqué", item.exerciseId !in hidden)
        }
    }

    @Test
    fun warmUpOnceFirstAndCoolDownOnceLast() {
        for (level in 0..2) for (day in trainingDays) {
            val steps = buildSteps(Programs.day(level, day), rounds = 2)
            assertEquals(Programs.JUMPING_JACKS, steps.first().item.exerciseId)
            assertEquals(1, steps.count { it.item.exerciseId == Programs.JUMPING_JACKS })
            assertEquals(listOf(Programs.COBRA, Programs.CHILD_POSE), steps.takeLast(2).map { it.item.exerciseId })
            assertEquals(1, steps.count { it.item.exerciseId == Programs.COBRA })
            assertEquals(1, steps.count { it.item.exerciseId == Programs.CHILD_POSE })
        }
    }

    @Test
    fun consecutiveSessionsShareNoMainExercise() {
        for (level in 0..2) trainingDays.zipWithNext { a, b ->
            val common = main(level, a).map { it.exerciseId }.intersect(main(level, b).map { it.exerciseId }.toSet())
            assertTrue("niveau $level jours $a-$b : $common", common.isEmpty())
        }
    }

    @Test
    fun noExerciseTwiceInASessionAndPairsStayTogether() {
        for (level in 0..2) for (day in trainingDays) {
            val ids = main(level, day).map { it.exerciseId }
            assertEquals(ids.size, ids.toSet().size)
            for ((a, b) in listOf(580 to 1019, 210004 to 210005)) assertEquals(a in ids, b in ids)
        }
    }

    @Test
    fun difficultyRises() {
        for (level in 0..2) {
            fun load(day: Int) = estimateSeconds(Programs.day(level, day), 30, 2)
            // Same block at the start and at the end (sessions 1, 6, 11, 16, 21).
            assertTrue(load(1) < load(13) && load(13) < load(26))
            assertTrue(main(level, 1).size < main(level, 30).size)
        }
        for (day in trainingDays) assertTrue(estimateSeconds(Programs.day(0, day), 30, 2) < estimateSeconds(Programs.day(1, day), 30, 2))
        for (day in trainingDays) assertTrue(estimateSeconds(Programs.day(1, day), 30, 2) < estimateSeconds(Programs.day(2, day), 30, 2))
    }

    @Test
    fun newExercisesAreUsed() {
        val used = trainingDays.flatMap { main(2, it) }.map { it.exerciseId }.toSet()
        assertTrue(used.containsAll(listOf(210001, 210002, 210003, 210004, 210005, 100616)))
    }

    @Test
    fun straightPlankComesBackInSomeSessions() {
        val planks = setOf(Programs.PLANK, Programs.PLANK_STRAIGHT_ARMS)
        for (level in 0..2) {
            val with = trainingDays.count { d -> main(level, d).any { it.exerciseId in planks } }
            println("PLANCHES niveau=$level séances=$with/${trainingDays.size}")
            assertTrue(with in 8..16)
        }
        assertTrue(trainingDays.none { d -> main(2, d).any { it.exerciseId == 235 } })
    }

    @Test
    fun removingEquipmentKeepsAdjustedTargets() {
        fun item(ex: Int, target: Int, mode: Mode = Mode.REPS, section: Int = Section.MAIN) =
            DayItem(id = ex.toLong(), programId = 3, day = 3, position = 0, exerciseId = ex, mode = mode, target = target, section = section)
        // Day 3 (lower abs): 235 becomes the straight-arm plank, bench exercise dropped, adjusted 37 reps kept.
        val lower = Programs.withoutEquipment(2, 3, listOf(item(320, 60, Mode.TIME, Section.WARMUP), item(1772, 37), item(235, 50, Mode.TIME), item(100647, 20), item(1002, 30, Mode.TIME, Section.COOLDOWN)))
        assertEquals(listOf(320 to 60, 1772 to 37, Programs.PLANK_STRAIGHT_ARMS to 50, 1002 to 30), lower.map { it.exerciseId to it.target })
        // Day 5 (upper body): the forearm plank is added inside the main part, for the right program.
        val upper = Programs.withoutEquipment(2, 5, listOf(item(320, 60, Mode.TIME, Section.WARMUP), item(1551, 30), item(1091, 40), item(636, 33), item(1002, 30, Mode.TIME, Section.COOLDOWN)))
        assertEquals(listOf(320, 1551, 1091, Programs.PLANK, 636, 1002), upper.map { it.exerciseId })
        assertTrue(upper.all { it.programId == 3L })
        // Running it again changes nothing.
        assertEquals(upper, Programs.withoutEquipment(2, 5, upper))
        assertEquals(lower, Programs.withoutEquipment(2, 3, lower))
    }

    @Test
    fun printCalories() {
        for (level in 0..2) for (day in listOf(1, 2, 3, 5, 9, 15, 21, 26, 29, 30)) {
            val items = Programs.day(level, day)
            val ms = Calories.plannedMetSeconds(items, 2, 30) { mets.getValue(it) }
            println("KCAL niveau=$level jour=$day exos=${items.size - 3} min=${estimateSeconds(items, 30, 2) / 60} 58kg=${Calories.kcal(ms, 58.0)} 70kg=${Calories.kcal(ms, 70.0)}")
        }
    }
}
