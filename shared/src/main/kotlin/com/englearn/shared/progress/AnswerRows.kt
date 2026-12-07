package com.englearn.shared.progress

import com.englearn.shared.content.Exercise

/** The exercise type, kept so a missed word can come back in the right form. */
enum class ExerciseKind { MULTIPLE_CHOICE, MATCHING, TAP, TYPING, SPEAKING, MODEL_ANSWER }

/** One answer about one word. An exercise with several words gives several rows. */
data class AnswerRow(
    val exerciseId: String,
    /** Empty when the exercise tests no word. */
    val wordId: String,
    val correct: Boolean,
    val kind: ExerciseKind,
    /** Which matching pair, or null for the other types. */
    val pair: Int? = null,
    /** What the learner chose, typed or said. */
    val given: String = "",
    val isRepeat: Boolean = false,
)

private val Exercise.kind
    get() = when (this) {
        is Exercise.MultipleChoice -> ExerciseKind.MULTIPLE_CHOICE
        is Exercise.Matching -> ExerciseKind.MATCHING
        is Exercise.Tap -> ExerciseKind.TAP
        is Exercise.Typing -> ExerciseKind.TYPING
        is Exercise.Speaking -> ExerciseKind.SPEAKING
        is Exercise.ModelAnswerCard -> ExerciseKind.MODEL_ANSWER
    }

/** Matching is marked pair by pair; the other types mark all their words alike. */
fun answerRows(
    exercise: Exercise,
    correct: Boolean,
    given: String = "",
    missedPairs: Set<Int> = emptySet(),
    isRepeat: Boolean = false,
): List<AnswerRow> =
    if (exercise is Exercise.Matching) {
        // wordIds are in the same order as pairs.
        exercise.pairs.indices.map {
            AnswerRow(
                exercise.id, exercise.wordIds.getOrNull(it).orEmpty(), it !in missedPairs,
                ExerciseKind.MATCHING, pair = it, isRepeat = isRepeat,
            )
        }
    } else {
        exercise.wordIds.ifEmpty { listOf("") }.map {
            AnswerRow(exercise.id, it, correct, exercise.kind, given = given, isRepeat = isRepeat)
        }
    }
