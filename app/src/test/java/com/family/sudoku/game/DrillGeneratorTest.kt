package com.family.sudoku.game

import com.family.sudoku.data.BoardSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DrillGeneratorTest {

    private val four = BoardSize.FOUR.spec

    @Test
    fun `missing digit question leaves exactly one hole with a forced answer`() {
        val questions = DrillGenerator.generateSet(four, DrillKind.MISSING, count = 5, random = Random(7))

        assertTrue("should produce a full set", questions.size >= 5)
        for (question in questions) {
            assertEquals("a short drill fills one cell", 1, question.targets.size)
            val target = question.targets.single()
            assertEquals("the drilled cell starts empty", 0, question.board[target])
            val otherHoles = question.board.indices.count { it != target && question.board[it] == 0 }
            assertEquals("only one cell may be empty", 0, otherHoles)
            assertEquals(question.solution[target], question.answerOf(target))
        }
    }

    @Test
    fun `missing digit answer is the only digit absent from its unit`() {
        val question = DrillGenerator.generateSet(four, DrillKind.MISSING, count = 1, random = Random(3)).single()
        val target = question.targets.single()
        val spec = question.spec
        val answer = question.answerOf(target)

        val units = listOf(
            (0 until spec.size).map { spec.indexOf(spec.rowOf(target), it) },
            (0 until spec.size).map { spec.indexOf(it, spec.colOf(target)) },
            (0 until spec.cellCount).filter { spec.boxOf(it) == spec.boxOf(target) },
        )
        val forced = units.any { cells ->
            val present = cells.filter { it != target }.map { question.board[it] }.toSet()
            present == (1..spec.size).filter { it != answer }.toSet()
        }
        assertTrue("the answer must be forced by at least one unit", forced)
    }

    @Test
    fun `only one place question has distractor cells and one forced target`() {
        val questions = DrillGenerator.generateSet(four, DrillKind.ONLY_ONE, count = 5, random = Random(11))
        assertTrue(questions.isNotEmpty())
        for (question in questions) {
            assertEquals("one target and two distractors", 1, question.targets.size)
            assertEquals(3, question.choices.size)
            assertEquals(0, question.targets.count { question.board[it] != 0 })
            assertTrue("explanation should name a digit", question.explanation.any { it.isDigit() })
            val digit = question.focusDigit!!
            val unit = DrillGenerator.buildUnits(question.spec).first {
                question.targets.single() in it.cells && it.label == question.focusUnit
            }
            val possible = unit.cells.filter { cell ->
                question.board[cell] == 0 && digit in HintPlanner.candidates(question.board.toList(), question.spec, cell)
            }
            assertEquals("only one blank in the taught unit can take the target digit", question.targets, possible)
        }
    }

    @Test
    fun `find error question shows a wrong digit that breaks a rule`() {
        val question = DrillGenerator.generateSet(four, DrillKind.FIND_ERROR, count = 1, random = Random(5)).single()
        val target = question.targets.single()

        val wrongDigit = question.board[target]
        assertEquals("the error board is otherwise complete", 0, question.board.count { it == 0 })
        assertTrue("the shown digit must differ from the answer", wrongDigit != question.solution[target])
        assertTrue(
            "a wrong digit must break a row, column or box rule",
            question.spec.peersOf(target).any { question.board[it] == wrongDigit },
        )
    }

    @Test
    fun `drills work on 6x6 as well`() {
        val six = BoardSize.SIX.spec
        val questions = DrillGenerator.generateSet(six, DrillKind.MISSING, count = 3, random = Random(9))
        assertTrue("6x6 should produce drills", questions.isNotEmpty())
        for (question in questions) {
            assertEquals(1, question.targets.size)
            assertEquals(0, question.board[question.targets.single()])
        }
    }

    @Test
    fun `every generated question carries an explanation`() {
        for (kind in DrillKind.entries) {
            val questions = DrillGenerator.generateSet(four, kind, count = 3, random = Random(13))
            for (question in questions) {
                assertNotNull(question.explanation)
                assertTrue(question.explanation.isNotBlank())
                assertEquals(1, question.targets.size)
            }
        }
    }
}
