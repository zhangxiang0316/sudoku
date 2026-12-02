package com.family.sudoku.game

import com.family.sudoku.data.Difficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PictureSudokuTest {

    @Test
    fun `every picture set has exactly four distinct symbols`() {
        for (set in PictureSets.all) {
            assertEquals("4x4 needs four symbols", 4, set.size)
            assertEquals("symbols must be distinct", 4, set.symbols.toSet().size)
            assertTrue(set.title.isNotBlank())
        }
    }

    @Test
    fun `a picture puzzle is a normal unique-solution 4x4 puzzle`() {
        for (set in PictureSets.all) {
            for (difficulty in Difficulty.entries) {
                val puzzle = PictureSudoku.generate(set, difficulty, Random(21))
                assertEquals(16, puzzle.puzzle.size)
                assertEquals(16, puzzle.solution.size)
                assertTrue(
                    "picture boards must still have exactly one solution",
                    SudokuSolver.countSolutions(puzzle.puzzle, BoardSpec.FOUR, limit = 2) == 1,
                )
                assertTrue(
                    "the solution must be a valid 4x4 grid",
                    SudokuSolver.isSolved(puzzle.solution, BoardSpec.FOUR),
                )
                assertEquals(
                    "clue count follows the same difficulty table",
                    difficulty.clueTargetFor(com.family.sudoku.data.BoardSize.FOUR),
                    puzzle.clueCount,
                )
            }
        }
    }

    @Test
    fun `symbol lookup maps digits one to four`() {
        val set = PictureSets.FRUIT
        assertEquals("🍎", set.symbolFor(1))
        assertEquals("🍌", set.symbolFor(2))
        assertEquals("🍇", set.symbolFor(3))
        assertEquals("🍓", set.symbolFor(4))
        assertEquals("out-of-range digits must not crash", "?", set.symbolFor(9))
    }

    @Test
    fun `unknown picture set id falls back to fruit`() {
        assertEquals(PictureSets.FRUIT, PictureSets.byId("does-not-exist"))
        assertEquals(PictureSets.ANIMALS, PictureSets.byId("animals"))
    }

    @Test
    fun `picture candidates follow the same no-repeat rule`() {
        // Row 0 already has 1 and 4 in the first and last cell; the middle two are empty.
        val board = listOf(
            1, 0, 0, 4,
            0, 0, 0, 0,
            0, 0, 0, 0,
            4, 0, 0, 1,
        )
        val candidates = PictureSudoku.candidates(board, BoardSpec.FOUR, 1)
        assertEquals(listOf(2, 3), candidates)
    }
}
