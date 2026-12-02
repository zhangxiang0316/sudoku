package com.family.sudoku.ui

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.family.sudoku.data.GameRepository
import com.family.sudoku.feedback.NoFeedback
import com.family.sudoku.game.AppScreen
import com.family.sudoku.game.Levels
import com.family.sudoku.ui.levels.LevelProgressStore
import kotlinx.coroutines.Dispatchers
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * 闯关模式的串联逻辑：进入关卡、结算记星、解锁下一关、存档往返。
 * 这些规则写在 ViewModel 里而不是 UI 里，一旦回归孩子会直接卡关，所以单独覆盖。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LevelModeTest {

    private val computeDispatcher = Dispatchers.Unconfined
    private lateinit var application: Application
    private lateinit var repository: GameRepository
    private lateinit var viewModel: GameViewModel

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        repository = GameRepository(application)
        application.getSharedPreferences("sudoku_kids_prefs", 0).edit().clear().commit()
        viewModel = GameViewModel(application, computeDispatcher, NoFeedback)
    }

    @After
    fun tearDown() {
        viewModel.stopTimers()
    }

    @Test
    fun startingTheFirstLevelUsesTheLevelsFixedBoard() {
        viewModel.openLevels()
        assertEquals(AppScreen.LEVELS, viewModel.uiState.value.screen)
        assertTrue("the map must show every level", viewModel.uiState.value.levelProgress.size == Levels.total)

        viewModel.startLevel(1)
        shadowOf(Looper.getMainLooper()).idle()

        val state = viewModel.uiState.value
        val level = Levels.definition(1)!!
        assertEquals(AppScreen.GAME, state.screen)
        assertEquals(level.size, state.size)
        assertEquals(level.difficulty, state.difficulty)
        assertEquals(1, state.levelNumber)
        assertTrue(state.isLevelMode)
        assertEquals(level.number, state.levelProgress.first().levelNumber)
    }

    @Test
    fun aLockedLevelCannotBeStartedDirectly() {
        viewModel.startLevel(2)
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(
            "starting a locked level must not leave the home screen",
            AppScreen.HOME,
            viewModel.uiState.value.screen,
        )
        assertNull(viewModel.uiState.value.levelNumber)
    }

    @Test
    fun winningWithThreeStarsUnlocksTheNextLevel() {
        startLevelAndSolve(1, mistakes = 0, hints = 0)

        val result = viewModel.uiState.value.result
        assertNotNull(result)
        assertEquals("a clean clear is worth three stars", 3, result!!.stars)
        assertEquals(1, result.levelNumber)
        assertTrue("three stars must unlock level 2", result.unlockedNextLevel)
        assertEquals(3, result.levelBestStars)

        val progress = viewModel.uiState.value.levelProgress
        assertEquals(3, progress.first { it.levelNumber == 1 }.bestStars)
        assertTrue(LevelProgressStore(application).isUnlocked(2))
    }

    @Test
    fun winningWithPenaltiesDoesNotUnlockTheNextLevel() {
        // 一次失误就把 3 星打到 2 星，因此这一关需要重玩才能继续。
        startLevelAndSolve(1, mistakes = 1, hints = 0)

        val result = viewModel.uiState.value.result!!
        assertEquals(2, result.stars)
        assertFalse("two stars must not unlock the next level", result.unlockedNextLevel)
        assertFalse(LevelProgressStore(application).isUnlocked(2))
    }

    @Test
    fun playNextLevelMovesForwardOnlyWhenUnlocked() {
        startLevelAndSolve(1, mistakes = 0, hints = 0)
        viewModel.playNextLevel()
        shadowOf(Looper.getMainLooper()).idle()

        val state = viewModel.uiState.value
        assertEquals(AppScreen.GAME, state.screen)
        assertEquals(2, state.levelNumber)
        assertEquals(Levels.definition(2)!!.size, state.size)
    }

    @Test
    fun playNextLevelStopsAtTheEndOfTheMap() {
        // 把关卡链一路打通到最后一关，确认通关后不会出现"第 61 关"。
        val store = LevelProgressStore(application)
        (1 until Levels.total).forEach { store.recordStars(it, 3) }
        viewModel.startLevel(Levels.total)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(Levels.total, viewModel.uiState.value.levelNumber)
        solveCurrentBoard()

        viewModel.playNextLevel()
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(
            "the last level must not navigate past the map",
            Levels.total,
            viewModel.uiState.value.levelNumber,
        )
    }

    @Test
    fun replayingALevelKeepsTheSameBoard() {
        viewModel.startLevel(1)
        shadowOf(Looper.getMainLooper()).idle()
        val first = viewModel.uiState.value.puzzle.toList()

        viewModel.playAgain()
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals("a level replay must be the identical puzzle", first, viewModel.uiState.value.puzzle.toList())
        assertEquals(1, viewModel.uiState.value.levelNumber)
    }

    @Test
    fun theLevelNumberSurvivesSavingAndRestoring() {
        viewModel.startLevel(1)
        shadowOf(Looper.getMainLooper()).idle()
        viewModel.selectCell(viewModel.uiState.value.board.indexOfFirst { it == 0 })
        viewModel.inputDigit(viewModel.uiState.value.solution[viewModel.uiState.value.selectedCell!!])
        // 暂停会顺带存档，这是玩家真正会走的路径。
        viewModel.pauseGame()

        val restored = GameViewModel(application, computeDispatcher, NoFeedback)
        try {
            val preview = restored.uiState.value.savedPreview
            assertNotNull("the saved game must be offered on the home screen", preview)
            assertEquals(1, preview!!.levelNumber)

            restored.continueSavedGame()
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(1, restored.uiState.value.levelNumber)
            assertTrue(restored.uiState.value.isLevelMode)
        } finally {
            restored.stopTimers()
        }
    }

    @Test
    fun leavingTheMapGoesBackHome() {
        viewModel.openLevels()
        viewModel.closeLevels()
        assertEquals(AppScreen.HOME, viewModel.uiState.value.screen)
    }

    @Test
    fun freePlayIsNotLevelMode() {
        viewModel.startNewGame()
        shadowOf(Looper.getMainLooper()).idle()
        assertNull(viewModel.uiState.value.levelNumber)
        assertFalse(viewModel.uiState.value.isLevelMode)
    }

    /** 第 1 关本来就解锁；其余关卡由调用方先把前面的关卡打通。 */
    private fun startLevelAndSolve(levelNumber: Int, mistakes: Int, hints: Int) {
        viewModel.startLevel(levelNumber)
        shadowOf(Looper.getMainLooper()).idle()
        repeat(mistakes) { wrongMove() }
        repeat(hints) { viewModel.useHint(); viewModel.useHint(); viewModel.useHint() }
        solveCurrentBoard()
    }

    /** 故意填一个错数，制造一次失误（错数不会写进盘面）。 */
    private fun wrongMove() {
        val state = viewModel.uiState.value
        val index = state.board.indexOfFirst { it == 0 }
        viewModel.selectCell(index)
        val wrong = (1..state.cellCount).first { it != state.solution[index] }
        viewModel.inputDigit(wrong)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun solveCurrentBoard() {
        var state = viewModel.uiState.value
        for (index in state.board.indices) {
            if (state.puzzle[index] == 0) {
                viewModel.selectCell(index)
                viewModel.inputDigit(state.solution[index])
            }
            state = viewModel.uiState.value
        }
        assertTrue("board should be complete", viewModel.uiState.value.isComplete)
    }
}
