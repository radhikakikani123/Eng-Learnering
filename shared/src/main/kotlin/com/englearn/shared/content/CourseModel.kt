package com.englearn.shared.content

import com.englearn.shared.CourseInfo
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The days that are written so far, one JSON file each. */
data class Course(val days: List<Day>)

@Serializable
data class Day(
    val day: Int,
    val notes: LessonNotes,
    val words: List<Word> = emptyList(),
    val lessons: List<Lesson>,
) {
    /** Follows from the day number, so a file cannot contradict it. */
    val isReviewDay: Boolean get() = CourseInfo.isReviewDay(day)
}

/** The authored part of the lesson notes. The word list comes from [Day.words]. */
@Serializable
data class LessonNotes(
    val goal: String,
    val grammar: GrammarRule? = null,
)

@Serializable
data class GrammarRule(
    val title: String,
    val explanation: String,
    val examples: List<String>,
)

@Serializable
data class Word(
    /** Stable and never reused: stored progress points at it. */
    val id: String,
    val text: String,
    val meaning: String,
    val example: String,
    val audioText: String,
    /** Reserved for a first-language hint. Empty for now. */
    @SerialName("hint_native") val hintNative: String = "",
)

@Serializable
data class Lesson(
    val id: String,
    val block: Block,
    val exercises: List<Exercise>,
) {
    /** The writing card has no screen yet, so it is left out. */
    val playable: List<Exercise> get() = exercises.filterNot { it is Exercise.ModelAnswerCard }
}

@Serializable
enum class Block { WARMUP, NEW, PRACTICE, SKILL, QUIZ }

/** In JSON the "type" field picks the subclass. */
@Serializable
sealed class Exercise {
    abstract val id: String

    /** Words this exercise tests, so a mistake maps back to them. May be empty. */
    abstract val wordIds: List<String>

    @Serializable
    @SerialName("multipleChoice")
    data class MultipleChoice(
        override val id: String,
        override val wordIds: List<String>,
        val prompt: String,
        val options: List<String>,
        val answerIndex: Int,
        val audioText: String? = null,
        val passage: String? = null,
    ) : Exercise()

    @Serializable
    @SerialName("matching")
    data class Matching(
        override val id: String,
        override val wordIds: List<String>,
        val pairs: List<MatchPair>,
    ) : Exercise()

    @Serializable
    @SerialName("tap")
    data class Tap(
        override val id: String,
        override val wordIds: List<String>,
        val prompt: String,
        val tiles: List<String>,
        val correctOrder: List<String>,
        val audioText: String? = null,
    ) : Exercise()

    @Serializable
    @SerialName("typing")
    data class Typing(
        override val id: String,
        override val wordIds: List<String>,
        val prompt: String,
        val acceptedAnswers: List<String>,
        val audioText: String? = null,
    ) : Exercise()

    @Serializable
    @SerialName("speaking")
    data class Speaking(
        override val id: String,
        override val wordIds: List<String>,
        val targetText: String,
    ) : Exercise()

    /** Writing self-check. */
    @Serializable
    @SerialName("modelAnswer")
    data class ModelAnswerCard(
        override val id: String,
        override val wordIds: List<String>,
        val prompt: String,
        val modelAnswer: String,
    ) : Exercise()
}

@Serializable
data class MatchPair(val left: String, val right: String)
