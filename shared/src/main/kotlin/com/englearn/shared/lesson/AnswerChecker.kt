package com.englearn.shared.lesson

/** Decides whether a typed answer is right. */
object AnswerChecker {
    private val ignoredMarks = Regex("[,.!?…]")
    private val spaces = Regex("[\\s\\u00A0]+")

    // Phone keyboards often type a curly apostrophe.
    private val curlyApostrophes = Regex("[‘’ʼ′]")

    /**
     * Capital letters, extra spaces, commas and end marks do not matter.
     * Apostrophes do: "Im" is not "I'm". Short forms count only where listed.
     */
    fun normalize(text: String): String = text
        .replace(curlyApostrophes, "'")
        .replace(ignoredMarks, " ")
        .replace(spaces, " ")
        .trim()
        .lowercase()

    fun isTypedCorrect(typed: String, accepted: List<String>): Boolean {
        val answer = normalize(typed)
        return answer.isNotEmpty() && accepted.any { normalize(it) == answer }
    }
}
