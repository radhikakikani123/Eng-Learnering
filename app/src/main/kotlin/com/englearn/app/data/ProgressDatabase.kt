package com.englearn.app.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "word_progress")
data class WordProgress(
    @PrimaryKey val wordId: String,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val lastWrongDay: Int? = null,
)

@Entity(tableName = "lesson_progress")
data class LessonProgress(
    @PrimaryKey val lessonId: String,
    val day: Int,
    /** Finished at least once, whatever the score. */
    val done: Boolean = false,
    val bestScore: Int = 0,
    val total: Int = 0,
    val attempts: Int = 0,
    /** The current attempt, one character per answer: '1' right, '0' wrong. */
    val runAnswers: String = "",
    /** Pairs already missed in the matching exercise not yet finished, like "0,2". */
    val missedPairs: String = "",
    /** In a "Try again" that is not finished yet. */
    val retrying: Boolean = false,
)

@Entity(tableName = "day_progress")
data class DayProgress(
    @PrimaryKey val day: Int,
    val notesRead: Boolean = false,
    val completedAt: Long? = null,
    val secondsSpent: Long = 0,
    /** ReviewNotes as JSON, written when the last lesson ends. */
    val reviewNotes: String? = null,
)

@Entity(tableName = "answer_log")
data class AnswerLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayShown: Int,
    val lessonId: String,
    val exerciseId: String,
    val wordId: String,
    val correct: Boolean,
    /** An ExerciseKind name. */
    val kind: String,
    val pair: Int?,
    val given: String,
    val isRepeat: Boolean,
)

@Dao
interface ProgressDao {
    @Query("SELECT * FROM word_progress WHERE wordId = :wordId")
    suspend fun word(wordId: String): WordProgress?

    @Upsert
    suspend fun save(word: WordProgress)

    @Query("SELECT * FROM lesson_progress WHERE lessonId = :lessonId")
    suspend fun lesson(lessonId: String): LessonProgress?

    @Query("SELECT * FROM lesson_progress WHERE day = :day")
    suspend fun lessons(day: Int): List<LessonProgress>

    @Query("SELECT * FROM lesson_progress WHERE day = :day")
    fun lessonsFlow(day: Int): Flow<List<LessonProgress>>

    @Upsert
    suspend fun save(lesson: LessonProgress)

    @Query("SELECT * FROM day_progress WHERE day = :day")
    suspend fun day(day: Int): DayProgress?

    @Query("SELECT * FROM day_progress WHERE day = :day")
    fun dayFlow(day: Int): Flow<DayProgress?>

    @Upsert
    suspend fun save(day: DayProgress)

    @Insert
    suspend fun log(rows: List<AnswerLog>)

    @Query("SELECT * FROM answer_log WHERE dayShown = :day ORDER BY id")
    suspend fun answers(day: Int): List<AnswerLog>
}

// Raise the version for any change to a table, and add a migration and its test.
@Database(
    entities = [WordProgress::class, LessonProgress::class, DayProgress::class, AnswerLog::class],
    version = 1,
)
abstract class ProgressDatabase : RoomDatabase() {
    abstract fun progress(): ProgressDao
}
