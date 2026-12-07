package com.englearn.shared.lesson

/**
 * The state of a matching exercise. Pairs are identified by their index in the
 * content, so left i belongs with right i, wherever the screen draws them.
 */
data class MatchBoard(
    val matched: Set<Int> = emptySet(),
    val left: Int? = null,
    val right: Int? = null,
    /** The last two that did not belong together, until the next tap. */
    val wrong: Pair<Int, Int>? = null,
    val mistakes: Int = 0,
    /** Every pair that was part of a wrong try, on either side. */
    val missed: Set<Int> = emptySet(),
) {
    fun tapLeft(pair: Int) = if (pair in matched) this else copy(left = pair, wrong = null).settle()

    fun tapRight(pair: Int) = if (pair in matched) this else copy(right = pair, wrong = null).settle()

    private fun settle(): MatchBoard {
        val l = left ?: return this
        val r = right ?: return this
        return if (l == r) {
            copy(matched = matched + l, left = null, right = null)
        } else {
            copy(left = null, right = null, wrong = l to r, mistakes = mistakes + 1, missed = missed + l + r)
        }
    }
}
