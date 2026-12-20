package com.local.abs30.data

import org.json.JSONArray
import org.json.JSONObject

/** Everything the user created: what an export file holds and what an import puts back. */
data class BackupData(
    val programs: List<Program>,
    val items: List<DayItem>,
    val logs: List<WorkoutLog>,
    val results: List<ExerciseResult>,
    val weights: List<WeightEntry>,
    /** Settings and plan version, as stored in the preferences. */
    val prefs: Map<String, Any>,
)

class BackupException(message: String) : Exception(message)

/**
 * Plain JSON file, readable by a person, that this app can load back. Fields unknown to an older version are
 * ignored; fields missing in an older file take their default value.
 */
object Backup {
    /** Kept from the first name of the app, so that older backups still load. */
    const val APP = "abdos30"
    const val FORMAT = 1
    /** A real backup is a few hundred kB; anything far bigger is refused before being read. */
    const val MAX_BYTES = 20L * 1024 * 1024
    private const val MAX_ROWS = 200_000

    fun toJson(d: BackupData, exportedAt: Long): String = JSONObject()
        .put("app", APP).put("format", FORMAT).put("exportedAt", exportedAt)
        .put("settings", JSONObject(d.prefs))
        .put("programs", JSONArray(d.programs.map { p ->
            JSONObject().put("id", p.id).put("name", p.name).put("subtitle", p.subtitle).put("level", p.level).put("builtIn", p.builtIn)
                .put("totalDays", p.totalDays).put("progressionPct", p.progressionPct).put("autoAdjust", p.autoAdjust)
                .put("createdAt", p.createdAt).put("rounds", p.rounds).put("daily", p.daily).put("color", p.color).put("cycleLogId", p.cycleLogId)
        }))
        .put("dayItems", JSONArray(d.items.map { i ->
            JSONObject().put("id", i.id).put("programId", i.programId).put("day", i.day).put("position", i.position).put("exerciseId", i.exerciseId)
                .put("mode", i.mode.name).put("target", i.target).put("sets", i.sets).put("perSide", i.perSide).put("section", i.section)
        }))
        .put("sessions", JSONArray(d.logs.map { l ->
            JSONObject().put("id", l.id).put("programId", l.programId).put("day", l.day).put("epochDay", l.epochDay).put("finishedAt", l.finishedAt)
                .put("durationSec", l.durationSec).put("kcal", l.kcal).put("exercises", l.exercises).put("feedback", l.feedback ?: JSONObject.NULL)
                .put("programName", l.programName).put("kind", l.kind).put("color", l.color)
        }))
        .put("results", JSONArray(d.results.map { r ->
            JSONObject().put("id", r.id).put("logId", r.logId).put("exerciseId", r.exerciseId).put("mode", r.mode.name).put("target", r.target).put("actual", r.actual)
        }))
        .put("weights", JSONArray(d.weights.map { w -> JSONObject().put("epochDay", w.epochDay).put("kg", w.kg) }))
        .toString(2)

    /** Reads a file made by [toJson]; throws [BackupException] with a message for the user when it is not one. */
    fun fromJson(text: String): BackupData {
        val o = try { JSONObject(text) } catch (e: Exception) { throw BackupException("Ce fichier n'est pas une sauvegarde lisible (JSON invalide).") }
        if (o.optString("app") != APP) throw BackupException("Ce fichier n'est pas une sauvegarde d'Abdos Costauds.")
        if (o.optInt("format", 0) > FORMAT) throw BackupException("Cette sauvegarde vient d'une version plus récente de l'app : mets l'app à jour d'abord.")
        try {
            fun list(key: String) = o.optJSONArray(key) ?: JSONArray()
            fun <T> map(key: String, f: (JSONObject) -> T) = list(key).let { a -> (0 until a.length()).map { f(a.getJSONObject(it)) } }
            val programs = map("programs") { p ->
                Program(
                    id = p.getLong("id"), name = p.getString("name"), subtitle = p.optString("subtitle"), level = p.getInt("level"), builtIn = p.getBoolean("builtIn"),
                    totalDays = p.getInt("totalDays"), progressionPct = p.optInt("progressionPct", 10), autoAdjust = p.optBoolean("autoAdjust", true),
                    createdAt = p.optLong("createdAt"), rounds = p.optInt("rounds", 2), daily = p.optBoolean("daily"), color = p.optInt("color"), cycleLogId = p.optLong("cycleLogId"),
                )
            }
            val items = map("dayItems") { i ->
                DayItem(
                    id = i.getLong("id"), programId = i.getLong("programId"), day = i.getInt("day"), position = i.optInt("position"), exerciseId = i.getInt("exerciseId"),
                    mode = Mode.valueOf(i.getString("mode")), target = i.getInt("target"), sets = i.optInt("sets", 1), perSide = i.optBoolean("perSide"), section = i.optInt("section"),
                )
            }
            val logs = map("sessions") { l ->
                WorkoutLog(
                    id = l.getLong("id"), programId = l.getLong("programId"), day = l.getInt("day"), epochDay = l.getLong("epochDay"), finishedAt = l.optLong("finishedAt"),
                    durationSec = l.getInt("durationSec"), kcal = l.optInt("kcal"), exercises = l.optInt("exercises"),
                    feedback = if (l.isNull("feedback")) null else l.optInt("feedback"), programName = l.optString("programName"), kind = l.optInt("kind"), color = l.optInt("color"),
                )
            }
            val results = map("results") { r ->
                ExerciseResult(id = r.getLong("id"), logId = r.getLong("logId"), exerciseId = r.getInt("exerciseId"), mode = Mode.valueOf(r.getString("mode")), target = r.getInt("target"), actual = r.getInt("actual"))
            }
            val weights = map("weights") { w -> WeightEntry(w.getLong("epochDay"), w.getDouble("kg")) }
            val s = o.optJSONObject("settings") ?: JSONObject()
            val prefs = s.keys().asSequence().associateWith { s.get(it) }

            check(programs, items, logs, results, weights)
            val programIds = programs.map { it.id }.toSet()
            if (items.any { it.programId !in programIds }) throw BackupException("Sauvegarde incomplète : des exercices renvoient à un programme absent.")
            val logIds = logs.map { it.id }.toSet()
            return BackupData(programs, items, logs, results.filter { it.logId in logIds }, weights, prefs)
        } catch (e: BackupException) {
            throw e
        } catch (e: Exception) {
            throw BackupException("Sauvegarde abîmée ou incomplète : ${e.message}")
        }
    }

    /**
     * A backup file can come from anywhere: every value is checked against what the app can produce, so that a
     * damaged or crafted file is refused instead of loading data that would freeze or crash the app.
     */
    private fun check(programs: List<Program>, items: List<DayItem>, logs: List<WorkoutLog>, results: List<ExerciseResult>, weights: List<WeightEntry>) {
        fun need(ok: Boolean, what: String) { if (!ok) throw BackupException("Sauvegarde refusée : $what hors limites.") }
        need(programs.size + items.size + logs.size + results.size + weights.size <= MAX_ROWS, "nombre d'éléments")
        val days = 0L..73_000L // 1970 to 2169
        for (p in programs) {
            need(p.id > 0 && p.name.length <= 100 && p.subtitle.length <= 100, "programme")
            need(p.level in 0..4 && p.totalDays in 1..365 && p.progressionPct in 0..100 && p.rounds in 1..2 && p.cycleLogId >= 0, "programme « ${p.name.take(30)} »")
        }
        need(programs.map { it.id }.distinct().size == programs.size, "identifiants de programmes")
        for (i in items) need(i.id > 0 && i.day in 1..365 && i.target in 1..36_000 && i.sets in 1..50 && i.section in 0..2 && i.position in 0..1_000, "exercice de programme")
        for (l in logs) {
            need(l.id > 0 && l.day in 1..365 && l.epochDay in days && l.durationSec in 0..86_400 && l.kcal in 0..50_000, "séance")
            need(l.exercises in 0..1_000 && l.kind in 0..2 && l.programName.length <= 100 && (l.feedback == null || l.feedback in -1..1), "séance")
        }
        for (r in results) need(r.target in 0..360_000 && r.actual in 0..360_000, "résultat d'exercice")
        for (w in weights) need(w.epochDay in days && w.kg in 20.0..400.0, "poids")
    }
}
