package com.family.sudoku.ui.picture

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.family.sudoku.data.Difficulty
import com.family.sudoku.feedback.GameFeedback
import com.family.sudoku.feedback.NoFeedback
import com.family.sudoku.game.PictureSet
import com.family.sudoku.game.PictureSets
import com.family.sudoku.game.PictureSudoku
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * State for picture Sudoku. A wrong picture is never written to the board, matching the number
 * game, so the child has to reason instead of tapping symbols until one sticks.
 */
data class PictureUiState(
    val pictureSet: PictureSet = PictureSets.FRUIT,
    val difficulty: Difficulty = Difficulty.EASY,
    val board: List<Int> = emptyList(),
    val puzzle: List<Int> = emptyList(),
    val solution: List<Int> = emptyList(),
    val selectedCell: Int? = null,
    val isGenerating: Boolean = false,
    val isComplete: Boolean = false,
    val mistakes: Int = 0,
    val feedback: String? = null,
) {
    val cellCount: Int get() = board.size
}

class PictureViewModel(
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val feedback: GameFeedback = NoFeedback,
) : ViewModel() {

    private val _state = MutableStateFlow(PictureUiState())
    val state: StateFlow<PictureUiState> = _state.asStateFlow()

    fun start(
        pictureSet: PictureSet = _state.value.pictureSet,
        difficulty: Difficulty = _state.value.difficulty,
    ) {
        _state.update {
            it.copy(
                pictureSet = pictureSet,
                difficulty = difficulty,
                isGenerating = true,
                isComplete = false,
                mistakes = 0,
                feedback = null,
                selectedCell = null,
            )
        }
        viewModelScope.launch {
            val generated = withContext(computeDispatcher) {
                PictureSudoku.generate(pictureSet, difficulty)
            }
            _state.update {
                it.copy(
                    board = generated.puzzle.toList(),
                    puzzle = generated.puzzle.toList(),
                    solution = generated.solution.toList(),
                    selectedCell = generated.puzzle.indexOfFirst { value -> value == 0 }
                        .takeIf { index -> index >= 0 },
                    isGenerating = false,
                )
            }
        }
    }

    fun selectSet(pictureSet: PictureSet) {
        _state.update { it.copy(pictureSet = pictureSet) }
    }

    fun selectCell(index: Int) {
        val current = _state.value
        // Guard against a board that has not been generated yet: an empty puzzle would
        // otherwise make every cell look editable.
        if (current.isGenerating || current.puzzle.isEmpty()) return
        if (index !in current.puzzle.indices) return
        if (current.isComplete) return
        if (current.puzzle[index] != 0) return
        val previous = current.selectedCell
        _state.update { it.copy(selectedCell = if (previous == index) previous else index) }
    }

    fun place(digit: Int) {
        val current = _state.value
        val index = current.selectedCell ?: return
        if (digit !in 1..current.pictureSet.size) return
        if (current.puzzle.getOrNull(index) != 0) return
        if (current.board.getOrNull(index) != 0) return

        if (digit != current.solution[index]) {
            feedback.wrong()
            _state.update {
                it.copy(
                    mistakes = it.mistakes + 1,
                    feedback = "${current.pictureSet.symbolFor(digit)} 已经有啦，换一个试试",
                )
            }
            return
        }

        val next = current.board.toMutableList().also { it[index] = digit }
        feedback.correct()
        _state.update {
            it.copy(
                board = next,
                feedback = null,
                isComplete = next == current.solution,
                selectedCell = next.indexOfFirst { value -> value == 0 }
                    .takeIf { position -> position >= 0 },
            )
        }
    }

    fun erase() {
        val current = _state.value
        val index = current.selectedCell ?: return
        if (current.puzzle.getOrNull(index) != 0) return
        val next = current.board.toMutableList().also { it[index] = 0 }
        _state.update { it.copy(board = next) }
    }

    fun restart() = start()
}
