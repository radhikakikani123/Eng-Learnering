package com.englearn.shared.lesson

/** A rough word-level comparison of what was heard with what should have been said. */
object SpeechMatch {
    const val PASS_PERCENT = 80

    private val notWord = Regex("[^\\p{L}\\p{N}']+")

    // The recognizer writes short or long forms as it likes, so both become long.
    private val shortForms = listOf("'m" to " am", "'re" to " are", "'s" to " is")

    private fun words(text: String): List<String> {
        var plain = text.lowercase().replace('’', '\'')
        shortForms.forEach { (short, long) -> plain = plain.replace(short, long) }
        return plain.replace("'", "").split(notWord).filter { it.isNotEmpty() }
    }

    /** How much of the target was heard, in order, from 0 to 100. */
    fun percent(target: String, heard: String): Int {
        val wanted = words(target)
        if (wanted.isEmpty()) return 0
        val got = words(heard)
        // Longest common subsequence, one row at a time.
        var row = IntArray(got.size + 1)
        for (word in wanted) {
            val next = IntArray(got.size + 1)
            for (i in got.indices) {
                next[i + 1] = if (word == got[i]) row[i] + 1 else maxOf(next[i], row[i + 1])
            }
            row = next
        }
        return row[got.size] * 100 / wanted.size
    }
}
