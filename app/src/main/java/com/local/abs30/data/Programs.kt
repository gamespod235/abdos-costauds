package com.local.abs30.data

import kotlin.math.roundToInt

/** Builds the sessions of the three 30-day challenges. Exercise ids refer to assets/exercises.json. */
object Programs {
    const val DAYS = 30
    const val JUMPING_JACKS = 320
    const val COBRA = 210006
    const val CHILD_POSE = 1002
    const val PLANK = 458
    const val PLANK_STRAIGHT_ARMS = 210007
    private const val FLUTTER_KICKS = 235

    /** [base] is the advanced target: total reps over the two rounds, or seconds of each round. */
    private class Ex(val id: Int, val mode: Mode, val base: Int)

    private fun reps(id: Int, base: Int) = listOf(Ex(id, Mode.REPS, base))
    private fun time(id: Int, base: Int) = listOf(Ex(id, Mode.TIME, base))

    /**
     * Five blocks trained in turn. Two blocks in a row have no exercise in common, so consecutive sessions never share
     * a main exercise; only the forearm plank comes back, in two blocks far apart. Inside a block, exercises go from easy to hard; left/right or clockwise/counter-clockwise pairs stay together.
     */
    private val BLOCKS: List<List<List<Ex>>> = listOf(
        // Abdos hauts
        listOf(
            reps(167, 36), reps(100186, 30), time(458, 45), reps(100831, 30), reps(100000, 26), reps(210001, 24), reps(1476, 26),
            reps(591, 28), reps(100283, 28), reps(100178, 22), reps(100365, 18), reps(2689, 20),
        ),
        // Cardio et jambes
        listOf(
            time(983, 40), reps(1312, 36), reps(265, 34), time(996, 40), reps(1324, 28), time(1285, 40), reps(100191, 24),
            time(100268, 40), reps(1740, 24), reps(100405, 28), reps(100281, 22), reps(100620, 20), reps(100393, 16), reps(100733, 18),
        ),
        // Abdos bas
        listOf(
            reps(1772, 30), time(PLANK_STRAIGHT_ARMS, 40), reps(100415, 28), listOf(Ex(210004, Mode.REPS, 18), Ex(210005, Mode.REPS, 18)), reps(100078, 28),
            reps(210002, 40), reps(377, 26), reps(545, 40), reps(1105, 28), reps(100098, 24), reps(100106, 24), time(297, 35),
        ),
        // Haut du corps et gainage
        listOf(
            reps(1551, 24), reps(1091, 36), time(PLANK, 45), reps(636, 28), reps(957, 24), reps(100334, 12), reps(1964, 22), reps(100728, 28),
            reps(1086, 20), reps(100306, 20), reps(583, 18), reps(2684, 18), reps(454, 18), reps(314, 14),
        ),
        // Obliques et rotations
        listOf(
            reps(1411, 44), reps(100616, 40), listOf(Ex(580, Mode.TIME, 35), Ex(1019, Mode.TIME, 35)), reps(100181, 32), reps(1412, 40),
            reps(210003, 26), reps(100255, 30), reps(100481, 28), reps(607, 26), reps(100666, 24), reps(1572, 24), reps(576, 26),
        ),
    )

    private val LEVEL_FACTOR = doubleArrayOf(0.5, 0.75, 1.0)
    /** Main exercises of the first session, and the number reached at the end. */
    private val COUNT = listOf(6 to 8, 8 to 11, 12 to 14)
    private val WARMUP_SEC = intArrayOf(30, 45, 60)

    fun isRestDay(day: Int) = day % 4 == 0

    /** Session of [day] (1..30) of a challenge, warm-up and cool-down included; empty on rest days. */
    fun day(level: Int, day: Int, programId: Long = 0): List<DayItem> {
        if (isRestDay(day)) return emptyList()
        val session = day - 1 - (day - 1) / 4 // training sessions before this one
        val block = BLOCKS[session % BLOCKS.size]
        val cycle = session / BLOCKS.size

        val (from, to) = COUNT[level]
        val wanted = (from + (to - from) * session / 22.0).roundToInt()
        // Each time a block comes back, it starts one exercise further: new mix, harder on average.
        val window = if (level == 2) block.size else block.size - 2 + level
        val rotated = List(window) { block[(it + cycle) % window] }
        val picked = ArrayList<Ex>()
        for (unit in rotated) if (picked.size + unit.size <= wanted) picked += unit

        val repFactor = LEVEL_FACTOR[level] * (1 + 0.04 * session)
        val timeFactor = LEVEL_FACTOR[level] * (1 + 0.03 * session)
        val out = ArrayList<DayItem>()
        fun add(id: Int, mode: Mode, target: Int, section: Int) {
            out += DayItem(programId = programId, day = day, position = out.size, exerciseId = id, mode = mode, target = target, section = section)
        }
        add(JUMPING_JACKS, Mode.TIME, WARMUP_SEC[level], Section.WARMUP)
        for (e in picked) add(e.id, e.mode, Progression.roundTarget(e.mode, e.base * if (e.mode == Mode.TIME) timeFactor else repFactor), Section.MAIN)
        coolDown(30).forEach { add(it.exerciseId, it.mode, it.target, Section.COOLDOWN) }
        return out
    }

    fun allDays(level: Int, programId: Long): List<DayItem> = (1..DAYS).flatMap { day(level, it, programId) }

    /** Exercises taken out of the sessions: equipment needed (v3.1), or no picture with clear rights (v3.4). */
    private val NEEDS_EQUIPMENT = setOf(FLUTTER_KICKS, 100647, 100480, 1479, 1080)

    /**
     * Same day of a challenge without the exercises that need equipment and with the new planks. Everything else,
     * including the targets already adjusted, is kept as it is.
     */
    fun withoutEquipment(level: Int, day: Int, items: List<DayItem>): List<DayItem> {
        val fresh = day(level, day)
        val out = items.mapNotNull {
            when {
                it.exerciseId == FLUTTER_KICKS && items.none { o -> o.exerciseId == PLANK_STRAIGHT_ARMS } ->
                    it.copy(exerciseId = PLANK_STRAIGHT_ARMS, mode = Mode.TIME, target = if (it.mode == Mode.TIME) it.target else 30)
                it.exerciseId in NEEDS_EQUIPMENT -> null
                else -> it
            }
        }.toMutableList()
        val plank = fresh.firstOrNull { it.exerciseId == PLANK }
        if (plank != null && out.isNotEmpty() && out.none { it.exerciseId == PLANK }) {
            val firstMain = out.indexOfFirst { it.section == Section.MAIN }
            val at = if (firstMain < 0) out.size else minOf(firstMain + 2, out.indexOfLast { it.section == Section.MAIN } + 1)
            out.add(at, plank.copy(id = 0, programId = out.first().programId))
        }
        return out
    }

    fun warmUp(seconds: Int) =
        DayItem(programId = 0, day = 1, position = 0, exerciseId = JUMPING_JACKS, mode = Mode.TIME, target = seconds, section = Section.WARMUP)

    fun coolDown(seconds: Int) = listOf(COBRA, CHILD_POSE).map {
        DayItem(programId = 0, day = 1, position = 0, exerciseId = it, mode = Mode.TIME, target = seconds, section = Section.COOLDOWN)
    }
}
