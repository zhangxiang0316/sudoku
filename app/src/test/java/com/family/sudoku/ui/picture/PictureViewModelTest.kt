package com.family.sudoku.ui.picture

import com.family.sudoku.game.PictureSets
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PictureViewModelTest {

    private fun started(): PictureViewModel {
        val vm = PictureViewModel(Dispatchers.Unconfined)
        vm.start(PictureSets.FRUIT)
        return vm
    }

    @Test
    fun startingLoadsA4x4PictureBoard() {
        val state = started().state.value
        assertFalse("generation is synchronous in tests", state.isGenerating)
        assertEquals(16, state.board.size)
        assertEquals(16, state.solution.size)
        assertEquals(PictureSets.FRUIT, state.pictureSet)
    }

    @Test
    fun givenCellsCannotBeSelected() {
        val vm = started()
        val given = vm.state.value.puzzle.indexOfFirst { it != 0 }
        // Starting the game pre-selects the first empty cell, so the given must not take over.
        val preselected = vm.state.value.selectedCell
        vm.selectCell(given)
        assertEquals("the given must not become the selection", preselected, vm.state.value.selectedCell)
        assertNotEquals("and it must never be the given cell itself", given, vm.state.value.selectedCell)
    }

    @Test
    fun aWrongPictureIsNotWrittenToTheBoard() {
        val vm = started()
        val empty = vm.state.value.puzzle.indexOfFirst { it == 0 }
        val correct = vm.state.value.solution[empty]
        val wrong = (1..4).first { it != correct }

        vm.selectCell(empty)
        vm.place(wrong)

        val state = vm.state.value
        assertEquals("a wrong picture must not stick", 0, state.board[empty])
        assertEquals(1, state.mistakes)
        assertNotNull("the child is told to try again", state.feedback)
    }

    @Test
    fun aCorrectPictureFillsTheCell() {
        val vm = started()
        val empty = vm.state.value.puzzle.indexOfFirst { it == 0 }
        val correct = vm.state.value.solution[empty]

        vm.selectCell(empty)
        vm.place(correct)

        assertEquals(correct, vm.state.value.board[empty])
        assertEquals("correct answers do not count as mistakes", 0, vm.state.value.mistakes)
    }

    @Test
    fun finishingEveryCellCompletesTheBoard() {
        val vm = started()
        var guard = 0
        while (!vm.state.value.isComplete && guard < 40) {
            guard++
            val state = vm.state.value
            val empty = state.puzzle.indices.firstOrNull { state.puzzle[it] == 0 && state.board[it] == 0 }
                ?: break
            vm.selectCell(empty)
            vm.place(state.solution[empty])
        }
        assertTrue("filling every hole must finish the puzzle", vm.state.value.isComplete)
    }

    @Test
    fun switchingPictureSetKeepsTheBoardPlayable() {
        val vm = started()
        vm.selectSet(PictureSets.ANIMALS)
        assertEquals(PictureSets.ANIMALS, vm.state.value.pictureSet)
        assertEquals(16, vm.state.value.board.size)
    }
}
