package com.englearn.shared.progress

import com.englearn.shared.content.Block
import com.englearn.shared.content.Day
import com.englearn.shared.content.Exercise
import com.englearn.shared.content.GrammarRule
import com.englearn.shared.content.Lesson
import com.englearn.shared.content.LessonNotes
import com.englearn.shared.content.MatchPair
import com.englearn.shared.content.Word
import com.englearn.shared.lesson.LessonRun
import com.englearn.shared.lesson.MatchBoard
import org.junit.Assert.assertEquals
import org.junit.Test

class ProgressTest {
    private fun word(id: String) = Word(id, id, "meaning of $id", "A $id sentence.", id)

    private val matching = Exercise.Matching(
        "m", listOf("a", "b", "c"), listOf(MatchPair("a", "1"), MatchPair("b", "2"), MatchPair("c", "3")),
    )
    private val typing = Exercise.Typing("t", listOf("d"), "Type d", listOf("d", "dee"))
    private val choice = Exercise.MultipleChoice("c", emptyList(), "Pick", listOf("x", "y"), 1)

    private val day = Day(
        day = 1,
        notes = LessonNotes("Goal", GrammarRule("Rule", "Why", listOf("One."))),
        words = listOf("a", "b", "c", "d", "e").map(::word),
        lessons = listOf(
            Lesson("l1", Block.NEW, listOf(matching)),
            Lesson("l2", Block.NEW, listOf(typing, choice)),
            Lesson("l3", Block.QUIZ, listOf(Exercise.ModelAnswerCard("w", emptyList(), "Write", "Model"))),
        ),
    )

    @Test
    fun matchingMarksOnlyTheMissedPairs() {
        val rows = answerRows(matching, correct = false, missedPairs = setOf(0, 2))
        assertEquals(listOf("a", "b", "c"), rows.map { it.wordId })
        assertEquals(listOf(false, true, false), rows.map { it.correct })
        assertEquals(listOf(0, 1, 2), rows.map { it.pair })
    }

    @Test
    fun anExerciseWithoutWordsIsStillLogged() {
        val row = answerRows(choice, correct = false, given = "x").single()
        assertEquals("", row.wordId)
        assertEquals(ExerciseKind.MULTIPLE_CHOICE, row.kind)
    }

    @Test
    fun aWrongTryMissesBothPairs() {
        val board = MatchBoard().tapLeft(0).tapRight(2).tapLeft(1).tapRight(1)
        assertEquals(setOf(0, 2), board.missed)
    }

    @Test
    fun replayGoesToTheFirstUnansweredExercise() {
        val run = LessonRun.replay(listOf(typing, choice), "0")
        assertEquals(choice, run.current)
        assertEquals(listOf(typing, choice, typing), run.queue)
        assertEquals(0, run.score)
        assertEquals(true, LessonRun.replay(listOf(typing, choice), "011").finished)
        // Extra marks, as after a content edit, are ignored.
        assertEquals(true, LessonRun.replay(listOf(typing), "111").finished)
    }

    @Test
    fun theDayGoesNotesThenLessonsThenComplete() {
        val lessons = day.lessons.take(2)
        assertEquals(DayStep.ReadNotes, nextStep(false, lessons, emptySet()))
        assertEquals(DayStep.PlayLesson(0), nextStep(true, lessons, emptySet()))
        assertEquals(DayStep.PlayLesson(1), nextStep(true, lessons, setOf("l1")))
        assertEquals(DayStep.Complete, nextStep(true, lessons, setOf("l1", "l2")))
    }

    @Test
    fun minutesLeftFollowsTheDesignBudget() {
        val blocks = listOf(
            Block.WARMUP, Block.NEW, Block.NEW, Block.PRACTICE, Block.PRACTICE, Block.SKILL, Block.QUIZ,
        )
        val lessons = blocks.mapIndexed { i, block -> Lesson("l$i", block, listOf(typing)) }
        assertEquals(90, minutesLeft(lessons, emptySet()))
        assertEquals(50, minutesLeft(lessons, setOf("l0", "l1", "l2")))
    }

    @Test
    fun reviewNotesListWhatWasMissed() {
        val answers = answerRows(matching, correct = false, missedPairs = setOf(1)) +
            answerRows(typing, correct = false, given = "dd") +
            answerRows(choice, correct = true, given = "y") +
            answerRows(typing, correct = false, given = "ddd", isRepeat = true)
        val notes = ReviewNotesBuilder.build(day, answers, listOf(LessonScore(0, 1), LessonScore(1, 2)))
        assertEquals(listOf("b", "d"), notes.practise.map { it.text })
        assertEquals(listOf(Mistake("b", "", "2"), Mistake("Type d", "ddd", "d")), notes.mistakes)
        assertEquals(listOf("A b sentence.", "A d sentence.", "A a sentence."), notes.examples)
        assertEquals(33, notes.percentCorrect)
        assertEquals(2, notes.lessonsTotal)
        assertEquals(5, notes.words.size)
    }

    @Test
    fun aCleanDayStillHasThreeExamples() {
        val notes = ReviewNotesBuilder.build(day, emptyList(), emptyList())
        assertEquals(emptyList<WordNote>(), notes.practise)
        assertEquals(3, notes.examples.size)
    }
}
