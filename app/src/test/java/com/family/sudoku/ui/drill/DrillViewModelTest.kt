package com.family.sudoku.ui.drill

import com.family.sudoku.data.BoardSize
import com.family.sudoku.game.DrillKind
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DrillViewModelTest {

    private fun started(kind: DrillKind): DrillViewModel {
        val vm = DrillViewModel(Dispatchers.Unconfined)
        vm.start(kind, BoardSize.FOUR)
        return vm
    }

    @Test
    fun startingADrillLoadsTheFirstQuestion() {
        val vm = started(DrillKind.MISSING)
        val state = vm.state.value
        assertTrue("generation must finish synchronously in tests", !state.isGenerating)
        assertNotNull(state.question)
        assertEquals(1, state.question!!.targets.size)
        assertEquals(1, state.questionIndex + 1)
    }

    @Test
    fun onlyTheQuestionChoicesCanBeSelected() {
        val vm = started(DrillKind.MISSING)
        val question = vm.state.value.question!!
        val target = question.targets.single()
        val other = (0 until 16).first { it !in question.choices }

        vm.selectCell(other)
        assertEquals("non-choice cells must not be selectable", target, vm.state.value.selectedCell)

        vm.selectCell(target)
        assertEquals(target, vm.state.value.selectedCell)
    }

    @Test
    fun uniquePlaceQuestionShowsDistractorCellsAndDigit() {
        val vm = started(DrillKind.ONLY_ONE)
        val question = vm.state.value.question!!
        assertEquals("one correct location and two distractors", 3, question.choices.size)
        assertEquals(1, question.targets.size)
        assertNotNull(question.focusDigit)
        assertEquals(null, vm.state.value.selectedCell)

        val wrongChoice = question.choices.first { it !in question.targets }
        vm.selectCell(wrongChoice)
        assertEquals(wrongChoice, vm.state.value.selectedCell)
        vm.answer(question.focusDigit!!)
        assertEquals("a distractor must not be accepted", null, vm.state.value.solvedFirstTry)
        assertEquals(0, vm.state.value.board[wrongChoice])
    }

    @Test
    fun findErrorQuestionLetsChildChooseAnyCell() {
        val vm = started(DrillKind.FIND_ERROR)
        val question = vm.state.value.question!!
        assertEquals(16, question.choices.size)
        assertEquals(null, vm.state.value.selectedCell)

        val wrongChoice = question.choices.first { it !in question.targets }
        vm.selectCell(wrongChoice)
        assertEquals("wrong location must not solve", null, vm.state.value.solvedFirstTry)
        assertTrue(vm.state.value.feedback!!.contains("再检查"))

        val target = question.targets.single()
        vm.selectCell(target)
        assertEquals("after first tapping a distractor, the error can still be found but is guided", false, vm.state.value.solvedFirstTry)
        assertEquals(question.solution[target], vm.state.value.board[target])
    }

    @Test
    fun aCorrectFirstAnswerCountsAsIndependent() {
        val vm = started(DrillKind.MISSING)
        val question = vm.state.value.question!!
        vm.selectCell(question.targets.single())
        vm.answer(question.answerOf(question.targets.single()))

        val state = vm.state.value
        assertEquals(true, state.solvedFirstTry)
        assertEquals(1, state.correctFirstTry)
        assertNotNull("a solved question explains why", state.feedback)
    }

    @Test
    fun aWrongAnswerIsRejectedAndMarksTheQuestionAsGuided() {
        val vm = started(DrillKind.MISSING)
        val question = vm.state.value.question!!
        val target = question.targets.single()
        val correct = question.answerOf(target)
        val wrong = (1..4).first { it != correct }

        vm.selectCell(target)
        vm.answer(wrong)
        assertEquals("a wrong digit must not fill the cell", 0, vm.state.value.board[target])
        assertEquals("no independent credit after a miss", 0, vm.state.value.correctFirstTry)

        vm.answer(correct)
        assertEquals("guided, not independent", false, vm.state.value.solvedFirstTry)
        assertEquals("still no credit", 0, vm.state.value.correctFirstTry)
    }

    @Test
    fun advancingThroughASetEndsInTheSummary() {
        val vm = started(DrillKind.MISSING)
        repeat(vm.state.value.total) {
            val question = vm.state.value.question ?: return@repeat
            val target = question.targets.single()
            vm.selectCell(target)
            vm.answer(question.answerOf(target))
            vm.nextQuestion()
        }
        assertTrue("the set must finish", vm.state.value.finished)
        assertEquals(vm.state.value.total, vm.state.value.correctFirstTry)
    }

    @Test
    fun switchingKindStartsAFreshSetOfThatKind() {
        val vm = started(DrillKind.MISSING)
        assertEquals(DrillKind.MISSING, vm.state.value.kind)

        vm.switchKind(DrillKind.FIND_ERROR)

        val state = vm.state.value
        assertEquals("the picker must actually change the exercise", DrillKind.FIND_ERROR, state.kind)
        assertEquals("a new set starts at the first question", 0, state.questionIndex)
        assertEquals(DrillKind.FIND_ERROR, state.question!!.kind)
        assertEquals("the error drill shows a full board", 0, state.board.count { it == 0 })
    }

    @Test
    fun uniquePlaceQuestionNeedsTheChildToChooseOneOfThreeCells() {
        val vm = started(DrillKind.ONLY_ONE)
        val question = vm.state.value.question!!
        assertEquals(3, question.choices.size)
        assertEquals(null, vm.state.value.selectedCell)
        val target = question.targets.single()
        val distractor = question.choices.first { it != target }

        vm.selectCell(distractor)
        assertEquals(distractor, vm.state.value.selectedCell)
        vm.answer(question.focusDigit!!)
        assertEquals(0, vm.state.value.board[distractor])
        assertEquals(null, vm.state.value.solvedFirstTry)

        vm.selectCell(target)
        vm.answer(question.focusDigit!!)
        assertEquals(question.focusDigit, vm.state.value.board[target])
        assertEquals(false, vm.state.value.solvedFirstTry)
    }

    @Test
    fun findErrorQuestionNeedsTheChildToTapTheBadCell() {
        val vm = started(DrillKind.FIND_ERROR)
        val question = vm.state.value.question!!
        assertEquals(16, question.choices.size)
        assertEquals(null, vm.state.value.selectedCell)
        val target = question.targets.single()
        val distractor = question.choices.first { it != target }

        vm.selectCell(distractor)
        assertEquals(null, vm.state.value.solvedFirstTry)
        assertTrue(vm.state.value.feedback!!.contains("再检查"))
        vm.selectCell(target)
        assertEquals(false, vm.state.value.solvedFirstTry)
        assertEquals(question.solution[target], vm.state.value.board[target])
    }

    @Test
    fun everyDrillKindProducesAnswerableQuestions() {
        for (kind in DrillKind.entries) {
            val vm = started(kind)
            val question = vm.state.value.question
            assertNotNull("$kind must generate a question", question)
            val target = question!!.targets.single()
            if (kind == DrillKind.FIND_ERROR) {
                vm.selectCell(target)
            } else {
                vm.selectCell(target)
                vm.answer(question.answerOf(target))
            }
            assertEquals("$kind answer must be accepted", true, vm.state.value.solvedFirstTry)
        }
    }
}
