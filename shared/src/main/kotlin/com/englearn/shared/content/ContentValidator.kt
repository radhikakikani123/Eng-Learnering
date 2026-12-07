package com.englearn.shared.content

import com.englearn.shared.CourseInfo

object ContentValidator {
    const val WORDS_PER_CONTENT_DAY = 30
    const val LESSONS_PER_CONTENT_DAY = 7

    private val FILE_NAME = Regex("""day(\d\d)\.json""")

    /** Checks the content files, keyed by file name. Returns every problem found. */
    fun validateFiles(files: Map<String, String>): List<String> {
        val errors = mutableListOf<String>()
        val days = mutableListOf<Day>()
        for ((name, text) in files.toSortedMap()) {
            val number = FILE_NAME.matchEntire(name)?.groupValues?.get(1)?.toInt()
            if (number == null) {
                errors += "$name: file name must look like day01.json"
                continue
            }
            try {
                val day = ContentParser.parseDay(name, text)
                if (day.day != number) errors += "$name: file holds day ${day.day}"
                days += day
            } catch (e: ContentException) {
                errors += e.message.orEmpty()
            }
        }
        return errors + validate(Course(days))
    }

    /** Returns every problem found. An empty list means the course is usable. */
    fun validate(course: Course): List<String> {
        val errors = mutableListOf<String>()
        val days = course.days.sortedBy { it.day }

        errors.duplicates("day", days.map { it.day.toString() })
        errors.duplicates("word id", days.flatMap { d -> d.words.map { it.id } })
        errors.duplicates("lesson id", days.flatMap { d -> d.lessons.map { it.id } })
        errors.duplicates(
            "exercise id",
            days.flatMap { d -> d.lessons.flatMap { l -> l.exercises.map { it.id } } },
        )

        val taughtSoFar = mutableSetOf<String>()
        for (day in days) {
            val where = "day ${day.day}"
            if (day.day !in 1..CourseInfo.TOTAL_DAYS) {
                errors += "$where: day must be in 1..${CourseInfo.TOTAL_DAYS}"
                continue
            }
            taughtSoFar += day.words.map { it.id }
            errors.checkDay(where, day)
            for (lesson in day.lessons) {
                errors.required("$where: lesson id", lesson.id)
                if (lesson.exercises.isEmpty()) errors += "$where: lesson ${lesson.id} has no exercises"
                for (exercise in lesson.exercises) {
                    val at = "$where, exercise ${exercise.id}"
                    errors.required("$at: id", exercise.id)
                    exercise.wordIds.filterNot { it in taughtSoFar }.forEach {
                        errors += "$at: word id '$it' is not taught on this day or earlier"
                    }
                    errors.checkExercise(at, exercise)
                }
            }
        }
        return errors
    }

    private fun MutableList<String>.checkDay(where: String, day: Day) {
        if (day.isReviewDay) {
            if (day.words.isNotEmpty()) add("$where: a review day must have no new words")
            if (day.lessons.isEmpty()) add("$where: a review day needs lessons")
        } else {
            if (day.words.size != WORDS_PER_CONTENT_DAY) {
                add("$where: needs $WORDS_PER_CONTENT_DAY new words, has ${day.words.size}")
            }
            if (day.lessons.size != LESSONS_PER_CONTENT_DAY) {
                add("$where: needs $LESSONS_PER_CONTENT_DAY lessons, has ${day.lessons.size}")
            }
            if (day.notes.grammar == null) add("$where: needs a grammar rule")
        }

        required("$where: goal", day.notes.goal)
        day.notes.grammar?.let { rule ->
            required("$where: grammar title", rule.title)
            required("$where: grammar explanation", rule.explanation)
            requiredList("$where: grammar examples", rule.examples)
        }
        for (word in day.words) {
            val at = "$where, word ${word.id}"
            required("$at: id", word.id)
            required("$at: text", word.text)
            required("$at: meaning", word.meaning)
            required("$at: example", word.example)
            required("$at: audioText", word.audioText)
        }
    }

    private fun MutableList<String>.checkExercise(at: String, exercise: Exercise) {
        when (exercise) {
            is Exercise.MultipleChoice -> {
                required("$at: prompt", exercise.prompt)
                requiredList("$at: options", exercise.options)
                if (exercise.options.size < 2) add("$at: needs at least 2 options")
                // Case matters: the alphabet lessons offer "A" next to "a".
                if (exercise.options.map { it.trim() }.toSet().size != exercise.options.size) {
                    add("$at: options repeat, so there is not exactly one correct option")
                }
                if (exercise.answerIndex !in exercise.options.indices) {
                    add("$at: answerIndex ${exercise.answerIndex} points at no option")
                }
                optional("$at: audioText", exercise.audioText)
                optional("$at: passage", exercise.passage)
            }
            is Exercise.Matching -> {
                if (exercise.pairs.size < 2) add("$at: needs at least 2 pairs")
                val left = exercise.pairs.map { it.left.trim() }
                val right = exercise.pairs.map { it.right.trim() }
                if ((left + right).any { it.isEmpty() }) add("$at: a pair has an empty side")
                if (left.toSet().size != left.size || right.toSet().size != right.size) {
                    add("$at: a pair side repeats, so the match is ambiguous")
                }
            }
            is Exercise.Tap -> {
                required("$at: prompt", exercise.prompt)
                requiredList("$at: tiles", exercise.tiles)
                requiredList("$at: correctOrder", exercise.correctOrder)
                val spare = exercise.tiles.toMutableList()
                // remove() takes one copy, so a word used twice needs two tiles.
                if (!exercise.correctOrder.all { spare.remove(it) }) {
                    add("$at: tiles do not contain the correct order")
                }
                optional("$at: audioText", exercise.audioText)
            }
            is Exercise.Typing -> {
                required("$at: prompt", exercise.prompt)
                requiredList("$at: acceptedAnswers", exercise.acceptedAnswers)
                optional("$at: audioText", exercise.audioText)
            }
            is Exercise.Speaking -> required("$at: targetText", exercise.targetText)
            is Exercise.ModelAnswerCard -> {
                required("$at: prompt", exercise.prompt)
                required("$at: modelAnswer", exercise.modelAnswer)
            }
        }
    }

    private fun MutableList<String>.duplicates(kind: String, values: List<String>) {
        values.groupingBy { it }.eachCount().filterValues { it > 1 }.keys.forEach {
            add("duplicate $kind '$it'")
        }
    }

    private fun MutableList<String>.required(what: String, value: String) {
        if (value.isBlank()) add("$what is empty")
    }

    /** An optional field may be left out, but not written as blank. */
    private fun MutableList<String>.optional(what: String, value: String?) {
        if (value != null) required(what, value)
    }

    private fun MutableList<String>.requiredList(what: String, values: List<String>) {
        if (values.isEmpty() || values.any { it.isBlank() }) add("$what is empty or has an empty item")
    }
}
