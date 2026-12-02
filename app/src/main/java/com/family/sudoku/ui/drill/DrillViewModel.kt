package com.family.sudoku.ui.drill

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.family.sudoku.data.BoardSize
import com.family.sudoku.feedback.GameFeedback
import com.family.sudoku.feedback.NoFeedback
import com.family.sudoku.game.DrillGenerator
import com.family.sudoku.game.DrillKind
import com.family.sudoku.game.DrillQuestion
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One practice set: five short questions plus a running score. */
data class DrillUiState(
    val kind: DrillKind = DrillKind.MISSING,
    val size: BoardSize = BoardSize.FOUR,
    val questionIndex: Int = 0,
    val total: Int = DrillGenerator.QUESTIONS_PER_SET,
    val question: DrillQuestion? = null,
    val board: List<Int> = emptyList(),
    val selectedCell: Int? = null,
    val isGenerating: Boolean = false,
    /** Whether the first answer to the current question was correct without a retry. */
    val solvedFirstTry: Boolean? = null,
    val feedback: String? = null,
    val correctFirstTry: Int = 0,
    val finished: Boolean = false,
) {
    val cellCount: Int get() = size.cellCount
    val progressLabel: String get() = "${questionIndex + 1}/$total"
}

class DrillViewModel(
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val feedback: GameFeedback = NoFeedback,
) : ViewModel() {

    private val _state = MutableStateFlow(DrillUiState())
    val state: StateFlow<DrillUiState> = _state.asStateFlow()

    private var questions: List<DrillQuestion> = emptyList()
    private var wrongThisQuestion = false

    /** Switches to another drill kind and starts a fresh set of questions. */
    fun switchKind(kind: DrillKind) {
        start(kind, _state.value.size)
    }

    fun start(kind: DrillKind, size: BoardSize = BoardSize.FOUR) {
        _state.value = DrillUiState(kind = kind, size = size, isGenerating = true)
        viewModelScope.launch {
            val generated = withContext(computeDispatcher) {
                DrillGenerator.generateSet(size.spec, kind)
            }
            questions = generated
            val first = generated.firstOrNull()
            wrongThisQuestion = false
            _state.update {
                it.copy(
                    isGenerating = false,
                    total = generated.size.coerceAtLeast(1),
                    question = first,
                    board = first?.board?.toList().orEmpty(),
                    selectedCell = first?.takeIf { q -> q.kind == DrillKind.MISSING }?.targets?.firstOrNull(),
                    questionIndex = 0,
                    correctFirstTry = 0,
                    solvedFirstTry = null,
                    feedback = null,
                    finished = generated.isEmpty(),
                )
            }
        }
    }

    fun selectCell(index: Int) {
        val current = _state.value
        val question = current.question ?: return
        if (current.solvedFirstTry != null || index !in question.choices) return

        if (question.kind == DrillKind.FIND_ERROR) {
            if (index != question.targets.single()) {
                wrongThisQuestion = true
                feedback.wrong()
                _state.update { it.copy(selectedCell = index, feedback = "再检查一下这一行、这一列和这一宫") }
                return
            }
            val firstTry = !wrongThisQuestion
            val corrected = current.board.toMutableList().also { it[index] = question.solution[index] }
            feedback.correct()
            _state.update {
                it.copy(
                    board = corrected,
                    selectedCell = index,
                    solvedFirstTry = firstTry,
                    feedback = question.explanation,
                    correctFirstTry = it.correctFirstTry + if (firstTry) 1 else 0,
                )
            }
            return
        }
        _state.update { it.copy(selectedCell = index) }
    }

    fun answer(digit: Int) {
        val current = _state.value
        val question = current.question ?: return
        if (question.kind == DrillKind.FIND_ERROR) return
        val index = current.selectedCell ?: return
        if (digit !in 1..current.size.size) return
        if (index !in question.targets) {
            wrongThisQuestion = true
            feedback.wrong()
            _state.update { it.copy(feedback = "这个位置不能放 ${question.focusDigit ?: digit}，再看看提示的那一行（列、宫）") }
            return
        }

        val correct = digit == question.answerOf(index)
        if (!correct) {
            wrongThisQuestion = true
            feedback.wrong()
            _state.update {
                it.copy(feedback = "还不对哦，看看这一${question.explanation.substringBefore("里")}")
            }
            return
        }

        // Count the question as "solved first try" only when no wrong digit was tried.
        val firstTry = !wrongThisQuestion
        val nextBoard = current.board.toMutableList().also { it[index] = digit }
        feedback.correct()
        _state.update {
            it.copy(
                board = nextBoard,
                solvedFirstTry = firstTry,
                feedback = question.explanation,
                correctFirstTry = it.correctFirstTry + if (firstTry) 1 else 0,
            )
        }
    }

    fun nextQuestion() {
        val current = _state.value
        val nextIndex = current.questionIndex + 1
        if (nextIndex >= questions.size) {
            _state.update { it.copy(finished = true, feedback = null) }
            return
        }
        wrongThisQuestion = false
        val question = questions[nextIndex]
        _state.update {
            it.copy(
                questionIndex = nextIndex,
                question = question,
                board = question.board.toList(),
                selectedCell = if (question.kind == DrillKind.MISSING) question.targets.firstOrNull() else null,
                solvedFirstTry = null,
                feedback = null,
            )
        }
    }

    /** Restarts the same kind, used by "再来一组". */
    fun restart() = start(_state.value.kind, _state.value.size)

    fun clearFeedback() {
        _state.update { it.copy(feedback = null) }
    }
}
