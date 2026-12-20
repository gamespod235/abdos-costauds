package com.local.abs30.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

data class Settings(
    val restSec: Int = 30,
    val countdownSec: Int = 10,
    val heightCm: Int = 170,
    val sound: Boolean = true,
    val vibration: Boolean = true,
    /** 0 = suivre le système, 1 = clair, 2 = sombre. */
    val themeMode: Int = 0,
)

/** Result of one exercise as entered on the finish screen; [planned] and [actual] are totals over the rounds or sets. */
data class ResultInput(val item: DayItem, val planned: Int, val actual: Int)

class Repository(context: Context, private val dao: AppDao) {

    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<Settings> = _settings

    fun programs(): Flow<List<Program>> = dao.programs()
    fun program(id: Long) = dao.program(id)
    fun items(programId: Long) = dao.items(programId)
    fun dayItems(programId: Long, day: Int) = dao.dayItems(programId, day)
    fun logs() = dao.logs()
    fun logsFor(programId: Long) = dao.logsFor(programId)
    fun weights() = dao.weights()

    suspend fun dayItemsNow(programId: Long, day: Int) = dao.dayItemsNow(programId, day)
    suspend fun programNow(id: Long) = dao.programNow(id)

    // ---------------------------------------------------------------- settings

    private fun readSettings() = Settings(
        restSec = prefs.getInt("restSec", 30),
        countdownSec = prefs.getInt("countdownSec", 10),
        heightCm = prefs.getInt("heightCm", 170),
        sound = prefs.getBoolean("sound", true),
        vibration = prefs.getBoolean("vibration", true),
        themeMode = prefs.getInt("themeMode", 0),
    )

    // ---------------------------------------------------------------- first launch

    fun permissionsAsked(): Boolean = prefs.getBoolean("permissionsAsked", false)
    fun setPermissionsAsked() = prefs.edit().putBoolean("permissionsAsked", true).apply()

    // ---------------------------------------------------------------- reminder

    private val _reminder = MutableStateFlow(readReminder())
    val reminderFlow: StateFlow<ReminderSettings> = _reminder
    fun reminder(): ReminderSettings = _reminder.value

    private fun readReminder() = ReminderSettings(
        enabled = prefs.getBoolean("reminderOn", false),
        days = prefs.getInt("reminderDays", ReminderSettings().days),
        minuteOfDay = prefs.getInt("reminderMinute", ReminderSettings().minuteOfDay),
    )

    fun updateReminder(r: ReminderSettings) {
        prefs.edit().putBoolean("reminderOn", r.enabled).putInt("reminderDays", r.days).putInt("reminderMinute", r.minuteOfDay).apply()
        _reminder.value = r
    }

    // ---------------------------------------------------------------- backup

    /** Keys of the preferences saved with the data (settings, reminder and plan version). */
    private val savedPrefs = listOf(
        "restSec", "countdownSec", "heightCm", "sound", "vibration", "themeMode", "reminderOn", "reminderDays", "reminderMinute", "planVersion",
    )

    suspend fun exportJson(): String = Backup.toJson(
        BackupData(dao.allPrograms(), dao.allItems(), dao.allLogs(), dao.allResults(), dao.allWeights(), prefs.all.filterKeys { it in savedPrefs }.mapValues { it.value!! }),
        System.currentTimeMillis(),
    )

    /** Replaces every data of the app with the file's; the file is fully read and checked before anything is erased. */
    suspend fun importJson(text: String) {
        val data = Backup.fromJson(text)
        dao.replaceAll(data)
        val edit = prefs.edit().remove("planVersion")
        for ((k, v) in data.prefs) if (k in savedPrefs) when (v) {
            is Boolean -> edit.putBoolean(k, v)
            is Number -> edit.putInt(k, v.toInt())
        }
        edit.commit()
        reloadPrefs()
        // Brings an older file up to date: posture program, challenges, exercises replaced since.
        seedIfEmpty()
    }

    /** Erases history, weight, programs and progress, then puts back the built-in programs. Settings are kept. */
    suspend fun eraseAll() {
        dao.replaceAll(BackupData(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyMap()))
        prefs.edit().remove("planVersion").commit()
        seedIfEmpty()
    }

    private fun reloadPrefs() {
        _settings.value = readSettings()
        _reminder.value = readReminder()
    }

    fun updateSettings(s: Settings) {
        prefs.edit()
            .putInt("restSec", s.restSec)
            .putInt("countdownSec", s.countdownSec)
            .putInt("heightCm", s.heightCm)
            .putBoolean("sound", s.sound)
            .putBoolean("vibration", s.vibration)
            .putInt("themeMode", s.themeMode)
            .apply()
        _settings.value = s
    }

    // ---------------------------------------------------------------- seeding

    suspend fun seedIfEmpty() {
        val planVersion = prefs.getInt("planVersion", 0)
        val firstRunOfV3 = planVersion < 3
        ensurePostureProgram(firstRunOfV3)
        if (dao.challengesNow().isEmpty()) for (level in 0..2) createBuiltIn(level)
        else if (firstRunOfV3) upgradeChallenges()
        else if (planVersion < 5) removeEquipment()
        if (firstRunOfV3) for ((from, to) in REPLACED_EXERCISES) dao.replaceExercise(from, to)
        if (planVersion < PLAN_VERSION) prefs.edit().putInt("planVersion", PLAN_VERSION).apply()
    }

    /** New sessions for the days not done yet; finished days, history and personal programs are left alone. */
    private suspend fun upgradeChallenges() {
        for (p in dao.challengesNow()) {
            val done = Stats.doneDays(dao.logsForNow(p.id), p.id, p.cycleLogId)
            val days = (1..minOf(p.totalDays, Programs.DAYS)).filter { it !in done }
            dao.replaceItems(p.id, days, days.flatMap { Programs.day(p.level, it, p.id) })
        }
    }

    /** Days not done yet lose the exercises that need equipment; the other targets and edits are kept. */
    private suspend fun removeEquipment() {
        for (p in dao.challengesNow()) {
            val done = Stats.doneDays(dao.logsForNow(p.id), p.id, p.cycleLogId)
            for ((day, items) in dao.itemsNow(p.id).filter { it.day !in done && it.day <= Programs.DAYS }.groupBy { it.day }) {
                val updated = Programs.withoutEquipment(p.level, day, items)
                if (updated != items) dao.replaceDay(p.id, day, updated)
            }
        }
    }

    /** Daily "Correction de posture" program: plain timed sets, no circuit, no auto-adjust. */
    private suspend fun ensurePostureProgram(firstRunOfV3: Boolean) {
        val existing = dao.programByLevel(POSTURE_LEVEL)
        if (existing != null) {
            // Once: plans still on the very first defaults (3 × 30 s) move to the current ones; edited plans are kept.
            val items = dao.dayItemsNow(existing.id, 1)
            if (firstRunOfV3 && items.map { Triple(it.exerciseId, it.sets, it.target) } == OLD_POSTURE_DEFAULTS) resetPosture(existing.id)
            return
        }
        val id = dao.insertProgram(
            Program(
                name = "Correction de posture", subtitle = "Tous les jours", level = POSTURE_LEVEL, builtIn = true,
                totalDays = 1, progressionPct = 0, autoAdjust = false, rounds = 1, daily = true,
            )
        )
        resetPosture(id)
    }

    /** Puts the posture program back on its default sets and durations. */
    suspend fun resetPosture(programId: Long) {
        dao.replaceDay(programId, 1, POSTURE_ITEMS.map { (exerciseId, sets, sec, perSide) ->
            DayItem(programId = programId, day = 1, position = 0, exerciseId = exerciseId, mode = Mode.TIME, target = sec, sets = sets, perSide = perSide)
        })
    }

    fun postureProgram() = dao.programByLevelFlow(POSTURE_LEVEL)

    suspend fun resultsFor(logIds: List<Long>) = if (logIds.isEmpty()) emptyList() else dao.resultsFor(logIds)

    private suspend fun createBuiltIn(level: Int): Long {
        val (name, subtitle) = BUILT_IN_NAMES[level]
        val id = dao.insertProgram(
            Program(name = name, subtitle = subtitle, level = level, builtIn = true, totalDays = 30, progressionPct = 5)
        )
        dao.insertItems(Programs.allDays(level, id))
        return id
    }

    /** Restores the original plan of a built-in challenge (keeps the history). */
    suspend fun restoreBuiltIn(program: Program) {
        dao.clearProgramItems(program.id)
        dao.insertItems(Programs.allDays(program.level, program.id))
    }

    // ---------------------------------------------------------------- programs

    /**
     * Creates a custom program: [slots] are repeated on every training day,
     * a rest day is inserted every [restEvery] days (0 = never) and targets grow
     * by [rampPct] % per training day.
     */
    suspend fun createCustom(
        name: String,
        totalDays: Int,
        restEvery: Int,
        rampPct: Int,
        progressionPct: Int,
        autoAdjust: Boolean,
        color: Int,
        warmUpAndCoolDown: Boolean,
        slots: List<DayItem>,
    ): Long {
        val id = dao.insertProgram(
            Program(
                name = name.ifBlank { "Mon programme" }, subtitle = "Programme personnalisé", level = 3,
                builtIn = false, totalDays = totalDays, progressionPct = progressionPct, autoAdjust = autoAdjust,
                color = color,
            )
        )
        val all = if (warmUpAndCoolDown) listOf(Programs.warmUp(45)) + slots + Programs.coolDown(30) else slots
        dao.insertItems(generateDays(id, totalDays, restEvery, rampPct, all))
        return id
    }

    private fun generateDays(programId: Long, totalDays: Int, restEvery: Int, rampPct: Int, slots: List<DayItem>): List<DayItem> {
        val out = ArrayList<DayItem>()
        var workoutIndex = 0
        for (day in 1..totalDays) {
            if (restEvery > 0 && day % restEvery == 0) continue
            val ramp = 1.0 + rampPct / 100.0 * workoutIndex
            slots.forEachIndexed { pos, s ->
                out += s.copy(id = 0, programId = programId, day = day, position = pos, target = if (s.section == Section.MAIN) Progression.roundTarget(s.mode, s.target * ramp) else s.target)
            }
            workoutIndex++
        }
        return out
    }

    /** Copies any program (including its current, already refined plan) into a new custom one. */
    suspend fun duplicate(program: Program): Long {
        val id = dao.insertProgram(
            program.copy(id = 0, name = "${program.name} (copie)", subtitle = "Programme personnalisé", level = 3, builtIn = false, cycleLogId = 0, createdAt = System.currentTimeMillis())
        )
        dao.insertItems(dao.itemsNow(program.id).map { it.copy(id = 0, programId = id) })
        return id
    }

    suspend fun updateProgram(p: Program) = dao.updateProgram(p)

    /** Changes the length of a program; new days copy the last training day. */
    suspend fun setTotalDays(program: Program, totalDays: Int) {
        if (totalDays < program.totalDays) {
            dao.trimDays(program.id, totalDays)
        } else if (totalDays > program.totalDays) {
            val all = dao.itemsNow(program.id)
            val lastDay = all.maxOfOrNull { it.day }
            if (lastDay != null) {
                val template = all.filter { it.day == lastDay }
                val extra = ArrayList<DayItem>()
                for (day in program.totalDays + 1..totalDays) extra += template.map { it.copy(id = 0, day = day) }
                dao.insertItems(extra)
            }
        }
        dao.updateProgram(program.copy(totalDays = totalDays))
    }

    /** The sessions already done stay in the history, the calendar and the flame. */
    suspend fun deleteProgram(id: Long) = dao.deleteProgram(id)

    /** Starts the program again from day 1; the history is kept. */
    suspend fun resetProgress(programId: Long) = dao.startCycle(programId, dao.lastLogId())

    suspend fun saveDay(programId: Long, day: Int, items: List<DayItem>) = dao.replaceDay(programId, day, items)

    /** Applies the same list of exercises to every training day from [fromDay] on, keeping each day's targets when possible. */
    suspend fun applyDayToFollowing(program: Program, fromDay: Int, items: List<DayItem>) {
        val existing = dao.itemsNow(program.id)
        if (program.builtIn) {
            // The exercises of a challenge rotate: carry the changes over without overwriting the rotation.
            val future = Progression.propagate(existing.filter { it.day == fromDay }, items, existing.filter { it.day > fromDay })
            dao.replaceDay(program.id, fromDay, items)
            for (day in fromDay + 1..program.totalDays) dao.replaceDay(program.id, day, future.filter { it.day == day })
            return
        }
        for (day in fromDay..program.totalDays) {
            val old = existing.filter { it.day == day }
            if (day != fromDay && old.isEmpty()) continue // keep rest days
            val newItems = items.map { src ->
                val prev = old.firstOrNull { it.exerciseId == src.exerciseId && it.mode == src.mode }
                src.copy(target = if (day == fromDay || prev == null) src.target else prev.target)
            }
            dao.replaceDay(program.id, day, newItems)
        }
    }

    // ---------------------------------------------------------------- logging + progression

    suspend fun completeRestDay(program: Program, day: Int) {
        dao.insertLog(
            WorkoutLog(
                programId = program.id, day = day, epochDay = LocalDate.now().toEpochDay(),
                finishedAt = System.currentTimeMillis(), durationSec = 0, kcal = 0, exercises = 0,
                feedback = null, programName = program.name, kind = LogKind.REST, color = program.color,
            )
        )
    }

    suspend fun currentWeight(): Double = dao.latestWeightOrNull() ?: Calories.DEFAULT_KG

    /** Saves a finished workout and, if the program allows it, refines the following days (see [Progression.adjust]). */
    suspend fun finishWorkout(
        program: Program,
        day: Int,
        results: List<ResultInput>,
        durationSec: Int,
        kcal: Int,
        feedback: Int,
    ) {
        val done = results.filter { it.actual > 0 }
        if (done.isEmpty()) return
        val logId = dao.insertLog(
            WorkoutLog(
                programId = program.id, day = day, epochDay = LocalDate.now().toEpochDay(),
                finishedAt = System.currentTimeMillis(), durationSec = durationSec.coerceAtLeast(1), kcal = kcal,
                exercises = done.size, feedback = feedback, programName = program.name,
                kind = if (program.daily) LogKind.POSTURE else LogKind.WORKOUT, color = program.color,
            )
        )
        dao.insertResults(results.map {
            ExerciseResult(logId = logId, exerciseId = it.item.exerciseId, mode = it.item.mode, target = it.planned, actual = it.actual)
        })
        if (!program.autoAdjust) return
        val future = dao.itemsNow(program.id).filter { it.day > day }
        val changed = Progression.adjust(results, future, program.progressionPct, feedback)
        if (changed.isNotEmpty()) dao.updateItems(changed)
    }

    suspend fun deleteLog(id: Long) = dao.deleteLog(id)

    // ---------------------------------------------------------------- weight

    suspend fun saveWeight(epochDay: Long, kg: Double) = dao.upsertWeight(WeightEntry(epochDay, kg))
    suspend fun deleteWeight(epochDay: Long) = dao.deleteWeight(epochDay)

    companion object {
        /**
         * Version of the challenges' sessions: 3 = rotation of five blocks, 4 = no exercise with equipment, more planks,
         * 5 = no exercise without a picture with clear rights.
         */
        private const val PLAN_VERSION = 5

        const val POSTURE_LEVEL = 4

        private data class PostureSlot(val exerciseId: Int, val sets: Int, val sec: Int, val perSide: Boolean = false)

        /** Default plan, restored by the "Valeurs par défaut" button. */
        private val POSTURE_ITEMS = listOf(
            PostureSlot(200001, 1, 90),
            PostureSlot(200002, 1, 90),
            PostureSlot(200003, 1, 90),
            PostureSlot(200004, 1, 90, perSide = true),
            PostureSlot(200005, 1, 300),
        )

        /** First version's defaults (exercise, sets, seconds), used once to upgrade untouched plans. */
        private val OLD_POSTURE_DEFAULTS = listOf(
            Triple(200001, 3, 30), Triple(200002, 3, 30), Triple(200003, 3, 30), Triple(200004, 3, 30), Triple(200005, 1, 300),
        )

        /** Exercises of old plans that left the catalog. */
        private val REPLACED_EXERCISES = mapOf(1450 to Programs.COBRA, 100158 to Programs.CHILD_POSE)

        private val BUILT_IN_NAMES = listOf(
            "Débutant" to "Abdos • 30 jours",
            "Intermédiaire" to "Abdos • 30 jours",
            "Avancé" to "Abdos • 30 jours",
        )
    }
}
