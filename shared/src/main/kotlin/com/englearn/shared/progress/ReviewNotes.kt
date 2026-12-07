package com.englearn.shared.progress

import com.englearn.shared.content.Day
import com.englearn.shared.content.Exercise
import com.englearn.shared.content.GrammarRule
import com.englearn.shared.content.Word
import kotlinx.serialization.Serializable

/** The notes shown after a day, stored with their text so they can be reread. */
@Serializable
data class ReviewNotes(
    val lessonsDone: Int,
    val lessonsTotal: Int,
    val percentCorrect: Int,
    val practise: List<WordNote>,
    val mistakes: List<Mistake>,
    val examples: List<String>,
    val words: List<WordNote>,
    val rule: GrammarRule? = null,
)

@Serializable
data class WordNote(val text: String, val meaning: String)

@Serializable
data class Mistake(
    val question: String,
    /** Empty for a matching pair. */
    val yourAnswer: String,
    val rightAnswer: String,
)

/** The best first-try score of a finished lesson. */
data class LessonScore(val score: Int, val total: Int)

object ReviewNotesBuilder {
    const val EXAMPLES = 3

    /** [answers] are in the order they were given. */
    fun build(day: Day, answers: List<AnswerRow>, scores: List<LessonScore>): ReviewNotes {
        val wrong = answers.filterNot { it.correct }
        val missedWords = wrong.map { it.wordId }.toSet()
        val practise = day.words.filter { it.id in missedWords }
        val total = scores.sumOf { it.total }
        return ReviewNotes(
            lessonsDone = scores.size,
            lessonsTotal = day.lessons.count { it.playable.isNotEmpty() },
            percentCorrect = if (total == 0) 0 else scores.sumOf { it.score } * 100 / total,
            practise = practise.map { it.note() },
            mistakes = mistakes(day, wrong),
            // Sentences with the missed words come first.
            examples = (practise + day.words).map { it.example }.distinct().take(EXAMPLES),
            words = day.words.map { it.note() },
            rule = day.notes.grammar,
        )
    }

    private fun Word.note() = WordNote(text, meaning)

    private fun mistakes(day: Day, wrong: List<AnswerRow>): List<Mistake> {
        val exercises = day.lessons.flatMap { it.exercises }.associateBy { it.id }
        // A second miss replaces the first, so each question is listed once.
        return wrong.associateBy { it.exerciseId to it.pair }.values.mapNotNull { row ->
            when (val e = exercises[row.exerciseId]) {
                is Exercise.MultipleChoice -> Mistake(e.prompt, row.given, e.options[e.answerIndex])
                is Exercise.Tap -> Mistake(e.prompt, row.given, e.correctOrder.joinToString(" "))
                is Exercise.Typing -> Mistake(e.prompt, row.given, e.acceptedAnswers.first())
                is Exercise.Speaking -> Mistake("Say this sentence", row.given, e.targetText)
                is Exercise.Matching -> e.pairs.getOrNull(row.pair ?: -1)?.let { Mistake(it.left, "", it.right) }
                is Exercise.ModelAnswerCard, null -> null
            }
        }.distinct()
    }
}
