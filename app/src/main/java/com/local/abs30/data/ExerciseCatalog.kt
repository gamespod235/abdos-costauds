package com.local.abs30.data

import android.content.Context
import org.json.JSONArray

/** One exercise from the bundled catalog (wger + free-exercise-db, assets/exercises.json). */
data class Exercise(
    val id: Int,
    val name: String,
    val nameEn: String?,
    val description: String,
    val category: String,
    val muscles: List<String>,
    /** Asset file names: one picture, or start + end frames for the animated demo. */
    val images: List<String>,
    /** Who made the picture and under which licence, shown on the exercise page and in the credits. */
    val imageCredit: String,
    /** Where the instructions come from. */
    val textCredit: String,
    val author: String,
    /** Energy cost, see [Calories]. */
    val met: Double,
    /** Reps or duration proposed when the exercise is added to a session. */
    val defMode: Mode,
    val defTarget: Int,
    /** Needs equipment: kept for the sessions that already use it, but no longer proposed. */
    val hidden: Boolean,
    /** Time each frame stays on screen: 800 ms for a start/end pair, 100 ms for a 30-frame animation. */
    val frameMs: Int,
) {
    val categoryFr: String get() = CATEGORY_FR[category] ?: category
}

val CATEGORY_FR = mapOf(
    "Abs" to "Abdos",
    "Legs" to "Jambes",
    "Chest" to "Pectoraux",
    "Arms" to "Bras",
    "Shoulders" to "Épaules",
    "Calves" to "Mollets",
    "Back" to "Dos",
    "Cardio" to "Cardio",
    "Stretching" to "Étirements",
    "Posture" to "Posture",
)

/** Read-only exercise library loaded once from assets. Works entirely offline. */
object ExerciseCatalog {
    private var byId: Map<Int, Exercise> = emptyMap()
    var all: List<Exercise> = emptyList()
        private set

    fun load(context: Context) {
        if (all.isNotEmpty()) return
        val text = context.assets.open("exercises.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(text)
        val list = ArrayList<Exercise>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val nameFr = o.optStringOrNull("nameFr")
            val nameEn = o.optStringOrNull("nameEn")
            val muscles = o.optJSONArray("muscles")
            val images = o.optJSONArray("images")
            list += Exercise(
                id = o.getInt("id"),
                name = nameFr ?: nameEn ?: "Exercice ${o.getInt("id")}",
                nameEn = nameEn,
                description = o.optStringOrNull("descFr") ?: o.optStringOrNull("descEn") ?: "",
                category = o.optString("category"),
                muscles = (0 until (muscles?.length() ?: 0)).map { muscles!!.getString(it) }.distinct(),
                images = (0 until (images?.length() ?: 0)).map { images!!.getString(it) },
                imageCredit = o.optString("imageCredit"),
                textCredit = o.optString("textCredit"),
                author = o.optString("author"),
                met = o.optDouble("met", Calories.DEFAULT_MET),
                defMode = if (o.optString("defMode") == "TIME") Mode.TIME else Mode.REPS,
                defTarget = o.optInt("defTarget", 12),
                hidden = o.optBoolean("hidden", false),
                frameMs = o.optInt("frameMs", 800).coerceIn(40, 2_000),
            )
        }
        byId = list.associateBy { it.id }
        all = list.filterNot { it.hidden }.sortedBy { it.name.lowercase() }
    }

    operator fun get(id: Int): Exercise? = byId[id]

    fun met(id: Int): Double = byId[id]?.met ?: Calories.DEFAULT_MET

    /** Slot with the default reps or duration of an exercise. */
    fun newItem(id: Int, programId: Long, day: Int, position: Int): DayItem {
        val ex = byId[id]
        return DayItem(programId = programId, day = day, position = position, exerciseId = id, mode = ex?.defMode ?: Mode.REPS, target = ex?.defTarget ?: 12)
    }

    val categories: List<String> get() = all.map { it.category }.distinct().sortedBy { CATEGORY_FR[it] ?: it }
}

private fun org.json.JSONObject.optStringOrNull(key: String): String? =
    if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() }
