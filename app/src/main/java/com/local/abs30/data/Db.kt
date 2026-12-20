package com.local.abs30.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

enum class Mode { REPS, TIME }

/** A training program: one of the built-in 30-day challenges or a user-made one. */
@Entity
data class Program(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val subtitle: String = "",
    /** 0 = débutant, 1 = intermédiaire, 2 = avancé, 3 = personnalisé, 4 = posture (quotidien). */
    val level: Int,
    val builtIn: Boolean,
    val totalDays: Int,
    /** % added to an exercise's future targets when its target is reached. */
    val progressionPct: Int = 10,
    /** When true, finishing a day rescales the following days from the results. */
    val autoAdjust: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    /** 2 = circuit: every exercise is split in two halves done in two rounds; 1 = plain sets. */
    @ColumnInfo(defaultValue = "2") val rounds: Int = 2,
    /** Daily program: the same session every day, tracked by date instead of by day number. */
    @ColumnInfo(defaultValue = "0") val daily: Boolean = false,
    /** ARGB colour chosen by the user; 0 = colour of the level. */
    @ColumnInfo(defaultValue = "0") val color: Int = 0,
    /** History entries up to this id belong to a previous run of the program. */
    @ColumnInfo(defaultValue = "0") val cycleLogId: Long = 0,
)

/** One exercise slot inside a day of a program. A day without slots is a rest day. */
@Entity(indices = [Index("programId", "day")])
data class DayItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val programId: Long,
    val day: Int,
    val position: Int,
    val exerciseId: Int,
    val mode: Mode,
    val target: Int,
    /** Number of sets (only used by programs with rounds = 1). */
    @ColumnInfo(defaultValue = "1") val sets: Int = 1,
    /** Each set is done once on the left side, then once on the right. */
    @ColumnInfo(defaultValue = "0") val perSide: Boolean = false,
    /** See [Section]: main part, warm-up or cool-down. */
    @ColumnInfo(defaultValue = "0") val section: Int = Section.MAIN,
)

@Entity(indices = [Index("programId"), Index("epochDay")])
data class WorkoutLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val programId: Long,
    val day: Int,
    val epochDay: Long,
    val finishedAt: Long,
    val durationSec: Int,
    val kcal: Int,
    val exercises: Int,
    /** -1 trop dur, 0 parfait, 1 trop facile; null for rest days. */
    val feedback: Int?,
    val programName: String,
    /** See [LogKind]: workout, rest day or posture. */
    @ColumnInfo(defaultValue = "0") val kind: Int = LogKind.WORKOUT,
    /** Colour of the program when the session was done (kept if the program is deleted); 0 = default. */
    @ColumnInfo(defaultValue = "0") val color: Int = 0,
)

@Entity(indices = [Index("logId")])
data class ExerciseResult(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val logId: Long,
    val exerciseId: Int,
    val mode: Mode,
    val target: Int,
    val actual: Int,
)

@Entity
data class WeightEntry(
    @PrimaryKey val epochDay: Long,
    val kg: Double,
)

@Dao
interface AppDao {
    // Programs
    @Query("SELECT * FROM Program ORDER BY builtIn DESC, level, createdAt")
    fun programs(): Flow<List<Program>>

    @Query("SELECT * FROM Program WHERE id = :id")
    fun program(id: Long): Flow<Program?>

    @Query("SELECT * FROM Program WHERE id = :id")
    suspend fun programNow(id: Long): Program?

    @Query("SELECT COUNT(*) FROM Program")
    suspend fun programCount(): Int

    @Insert
    suspend fun insertProgram(p: Program): Long

    @Update
    suspend fun updateProgram(p: Program)

    @Query("DELETE FROM Program WHERE id = :id")
    suspend fun deleteProgramRow(id: Long)

    // Day items
    @Query("SELECT * FROM DayItem WHERE programId = :programId ORDER BY day, position")
    fun items(programId: Long): Flow<List<DayItem>>

    @Query("SELECT * FROM DayItem WHERE programId = :programId ORDER BY day, position")
    suspend fun itemsNow(programId: Long): List<DayItem>

    @Query("SELECT * FROM DayItem WHERE programId = :programId AND day = :day ORDER BY position")
    fun dayItems(programId: Long, day: Int): Flow<List<DayItem>>

    @Query("SELECT * FROM DayItem WHERE programId = :programId AND day = :day ORDER BY position")
    suspend fun dayItemsNow(programId: Long, day: Int): List<DayItem>

    @Insert
    suspend fun insertItems(items: List<DayItem>)

    @Update
    suspend fun updateItems(items: List<DayItem>)

    @Query("UPDATE DayItem SET exerciseId = :to WHERE exerciseId = :from")
    suspend fun replaceExercise(from: Int, to: Int)

    @Query("DELETE FROM DayItem WHERE programId = :programId AND day = :day")
    suspend fun clearDay(programId: Long, day: Int)

    @Query("DELETE FROM DayItem WHERE programId = :programId")
    suspend fun clearProgramItems(programId: Long)

    @Query("DELETE FROM DayItem WHERE programId = :programId AND day > :lastDay")
    suspend fun trimDays(programId: Long, lastDay: Int)

    // Logs
    @Query("SELECT * FROM WorkoutLog ORDER BY finishedAt DESC")
    fun logs(): Flow<List<WorkoutLog>>

    @Query("SELECT * FROM WorkoutLog WHERE programId = :programId")
    fun logsFor(programId: Long): Flow<List<WorkoutLog>>

    @Insert
    suspend fun insertLog(log: WorkoutLog): Long

    @Insert
    suspend fun insertResults(results: List<ExerciseResult>)

    @Query("SELECT COALESCE(MAX(id), 0) FROM WorkoutLog")
    suspend fun lastLogId(): Long

    @Query("UPDATE Program SET cycleLogId = :logId WHERE id = :programId")
    suspend fun startCycle(programId: Long, logId: Long)

    @Query("SELECT * FROM WorkoutLog WHERE programId = :programId")
    suspend fun logsForNow(programId: Long): List<WorkoutLog>

    @Query("SELECT * FROM Program WHERE builtIn = 1 AND daily = 0")
    suspend fun challengesNow(): List<Program>

    @Query("SELECT * FROM ExerciseResult WHERE logId IN (:logIds)")
    suspend fun resultsFor(logIds: List<Long>): List<ExerciseResult>

    @Query("SELECT * FROM Program WHERE level = :level LIMIT 1")
    suspend fun programByLevel(level: Int): Program?

    @Query("SELECT * FROM Program WHERE level = :level LIMIT 1")
    fun programByLevelFlow(level: Int): Flow<Program?>

    @Query("DELETE FROM WorkoutLog WHERE id = :id")
    suspend fun deleteLogRow(id: Long)

    @Query("DELETE FROM ExerciseResult WHERE logId = :id")
    suspend fun deleteResults(id: Long)

    @Transaction
    suspend fun deleteLog(id: Long) {
        deleteResults(id)
        deleteLogRow(id)
    }

    // Weight
    @Query("SELECT * FROM WeightEntry ORDER BY epochDay")
    fun weights(): Flow<List<WeightEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeight(w: WeightEntry)

    @Query("SELECT kg FROM WeightEntry ORDER BY epochDay DESC LIMIT 1")
    suspend fun latestWeightOrNull(): Double?

    @Query("DELETE FROM WeightEntry WHERE epochDay = :epochDay")
    suspend fun deleteWeight(epochDay: Long)

    @Transaction
    suspend fun replaceDay(programId: Long, day: Int, items: List<DayItem>) {
        clearDay(programId, day)
        insertItems(items.mapIndexed { i, it -> it.copy(id = 0, programId = programId, day = day, position = i) })
    }

    // Backup and erase
    @Query("SELECT * FROM Program") suspend fun allPrograms(): List<Program>
    @Query("SELECT * FROM DayItem") suspend fun allItems(): List<DayItem>
    @Query("SELECT * FROM WorkoutLog") suspend fun allLogs(): List<WorkoutLog>
    @Query("SELECT * FROM ExerciseResult") suspend fun allResults(): List<ExerciseResult>
    @Query("SELECT * FROM WeightEntry") suspend fun allWeights(): List<WeightEntry>
    @Query("DELETE FROM Program") suspend fun clearPrograms()
    @Query("DELETE FROM DayItem") suspend fun clearItems()
    @Query("DELETE FROM WorkoutLog") suspend fun clearAllLogs()
    @Query("DELETE FROM ExerciseResult") suspend fun clearResults()
    @Query("DELETE FROM WeightEntry") suspend fun clearWeights()
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putPrograms(p: List<Program>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putItems(i: List<DayItem>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putLogs(l: List<WorkoutLog>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putResults(r: List<ExerciseResult>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putWeights(w: List<WeightEntry>)

    /** Replaces all the user's data at once: either everything is written, or nothing changes. */
    @Transaction
    suspend fun replaceAll(d: BackupData) {
        clearResults(); clearAllLogs(); clearItems(); clearPrograms(); clearWeights()
        putPrograms(d.programs); putItems(d.items); putLogs(d.logs); putResults(d.results); putWeights(d.weights)
    }

    @Transaction
    suspend fun replaceItems(programId: Long, days: List<Int>, items: List<DayItem>) {
        for (d in days) clearDay(programId, d)
        insertItems(items)
    }

    @Transaction
    suspend fun deleteProgram(id: Long) {
        clearProgramItems(id)
        deleteProgramRow(id)
    }
}

class Converters {
    @androidx.room.TypeConverter
    fun fromMode(m: Mode): String = m.name

    @androidx.room.TypeConverter
    fun toMode(s: String): Mode = Mode.valueOf(s)
}

@Database(
    entities = [Program::class, DayItem::class, WorkoutLog::class, ExerciseResult::class, WeightEntry::class],
    version = 3,
    exportSchema = true,
)
@androidx.room.TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): AppDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "abs30.db").addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()

        /** v2: circuit rounds and daily flag on programs, sets and per-side on day items. */
        private val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE Program ADD COLUMN rounds INTEGER NOT NULL DEFAULT 2")
                db.execSQL("ALTER TABLE Program ADD COLUMN daily INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE DayItem ADD COLUMN sets INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE DayItem ADD COLUMN perSide INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** v3: only adds columns, and fills the kind of the entries already there. */
        internal val V3_SQL = listOf(
            "ALTER TABLE Program ADD COLUMN color INTEGER NOT NULL DEFAULT 0",
            "ALTER TABLE Program ADD COLUMN cycleLogId INTEGER NOT NULL DEFAULT 0",
            "ALTER TABLE DayItem ADD COLUMN section INTEGER NOT NULL DEFAULT 0",
            "ALTER TABLE WorkoutLog ADD COLUMN kind INTEGER NOT NULL DEFAULT 0",
            "ALTER TABLE WorkoutLog ADD COLUMN color INTEGER NOT NULL DEFAULT 0",
            "UPDATE WorkoutLog SET kind = 1 WHERE durationSec = 0 AND exercises = 0",
            "UPDATE WorkoutLog SET kind = 2 WHERE programId IN (SELECT id FROM Program WHERE daily = 1)",
        )

        private val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) = V3_SQL.forEach { db.execSQL(it) }
        }
    }
}
