package com.family.sudoku.game

import com.family.sudoku.data.BoardSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 关卡表是整个闯关模式的地基：关卡号必须连续、同一关永远出同一道题。
 * 这两条一旦被后续改动破坏，存档里的星级会和关卡对不上号。
 */
class LevelsTest {

    @Test
    fun theMapHasSixtyContiguousLevels() {
        assertEquals(60, Levels.total)
        assertEquals((1..60).toList(), Levels.all.map { it.number })
    }

    @Test
    fun levelsFollowTheIntendedDifficultyCurve() {
        // 前面的关卡必须是小盘面，否则第一次玩的孩子会被 9×9 直接劝退。
        assertTrue(
            "the first levels must be 4×4",
            Levels.all.take(5).all { it.size == BoardSize.FOUR },
        )
        assertEquals(
            "the last level should be the hardest board and difficulty",
            BoardSize.NINE,
            Levels.all.last().size,
        )
        // 盘面尺寸只增不减，保证难度曲线单调。
        val sizes = Levels.all.map { it.size }
        assertEquals(sizes.sortedBy { it }, sizes)
        assertEquals(15, Levels.all.count { it.size == BoardSize.FOUR })
        assertEquals(20, Levels.all.count { it.size == BoardSize.SIX })
        assertEquals(25, Levels.all.count { it.size == BoardSize.NINE })
    }

    @Test
    fun outOfRangeLevelNumbersResolveToNothing() {
        assertNull(Levels.definition(0))
        assertNull(Levels.definition(-3))
        assertNull(Levels.definition(Levels.total + 1))
        assertEquals(1, Levels.definition(1)?.number)
        assertEquals(Levels.total, Levels.definition(Levels.total)?.number)
    }

    @Test
    fun everyLevelGeneratesTheSamePuzzleEveryTime() {
        // 采样前几关和最后一关，避免 60 关都跑一遍生成器拖慢测试。
        val sampled = listOf(1, 2, 17, 31, 45, Levels.total)
        for (number in sampled) {
            val level = Levels.definition(number)!!
            val clueTarget = level.difficulty.clueTargetFor(level.size)
            val first = SudokuGenerator.generate(level.size.spec, clueTarget, level.random())
            val second = SudokuGenerator.generate(level.size.spec, clueTarget, level.random())
            assertEquals("level $number must be reproducible", first.puzzle.toList(), second.puzzle.toList())
            assertEquals(
                "level $number must keep the requested clue count",
                clueTarget,
                first.puzzle.count { it != 0 },
            )
        }
    }

    @Test
    fun differentLevelsProduceDifferentPuzzles() {
        val first = Levels.definition(1)!!
        val second = Levels.definition(2)!!
        val a = SudokuGenerator.generate(first.size.spec, 9, first.random())
        val b = SudokuGenerator.generate(second.size.spec, 9, second.random())
        assertNotEquals(a.puzzle.toList(), b.puzzle.toList())
    }

    @Test
    fun onlyThreeStarsUnlockTheNextLevel() {
        assertEquals(false, LevelProgress(3, bestStars = 0).unlocksNext)
        assertEquals(false, LevelProgress(3, bestStars = 2).unlocksNext)
        assertEquals(true, LevelProgress(3, bestStars = 3).unlocksNext)
        assertEquals(false, LevelProgress(3, bestStars = 0).cleared)
        assertEquals(true, LevelProgress(3, bestStars = 1).cleared)
    }
}
