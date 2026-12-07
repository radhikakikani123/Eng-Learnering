package com.englearn.shared.lesson

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MatchBoardTest {
    @Test
    fun aRightPairLocksFromEitherSide() {
        val board = MatchBoard().tapLeft(0).tapRight(0).tapRight(1).tapLeft(1)
        assertEquals(setOf(0, 1), board.matched)
        assertEquals(0, board.mistakes)
        assertEquals(board, board.tapLeft(0).tapRight(1))
    }

    @Test
    fun aWrongPairIsCountedAndCleared() {
        val board = MatchBoard().tapLeft(0).tapRight(1)
        assertEquals(1, board.mistakes)
        assertEquals(0 to 1, board.wrong)
        assertNull(board.left)
        assertNull(board.tapLeft(0).wrong)
    }

    @Test
    fun anotherTapInTheSameColumnChangesThePick() {
        val board = MatchBoard().tapLeft(0).tapLeft(1)
        assertEquals(1, board.left)
        assertEquals(0, board.mistakes)
    }
}
