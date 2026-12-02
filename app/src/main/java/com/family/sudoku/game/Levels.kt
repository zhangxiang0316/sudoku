package com.family.sudoku.game

import com.family.sudoku.data.BoardSize
import com.family.sudoku.data.Difficulty
import kotlin.random.Random

/**
 * 闯关模式的固定关卡表。
 *
 * "固定盘面"通过关卡序号派生稳定种子实现：同一关在任何设备、任何时间生成的题目都一样，
 * 这样孩子才能和家人说"我卡在第 12 关"，而不用解释是哪一局随机题。种子只影响出题，
 * 不影响游戏规则；解题仍然要求唯一解。
 */
data class LevelDefinition(
    /** 1-based，展示给玩家看的关卡号。 */
    val number: Int,
    val size: BoardSize,
    val difficulty: Difficulty,
) {
    val index: Int get() = number - 1

    /** 关卡固定种子。乘一个大奇数再偏移，避免相邻关卡的随机序列过于相似。 */
    fun random(): Random = Random(number * 1_000_003 + 17)
}

/** 单关通关后的成绩快照，只记录星级（闯关的解锁货币）。 */
data class LevelProgress(
    val levelNumber: Int,
    val bestStars: Int = 0,
) {
    val cleared: Boolean get() = bestStars > 0
    /** 三星才解锁下一关；这是刻意收紧的规则，让"再试一次拿满星"成为自然动力。 */
    val unlocksNext: Boolean get() = bestStars >= 3
}

object Levels {
    /**
     * 60 关，从 4×4 入门一路到 9×9 大师。顺序本身就是难度曲线：
     * 先换盘面给新鲜感，再在同盘面内提升难度，最后才把大盘面高难度放后面。
     */
    val all: List<LevelDefinition> = buildList {
        var n = 1
        fun add(size: BoardSize, difficulty: Difficulty, count: Int) {
            repeat(count) { add(LevelDefinition(n++, size, difficulty)) }
        }
        // 4×4：建立规则感，15 关。
        add(BoardSize.FOUR, Difficulty.EASY, 5)
        add(BoardSize.FOUR, Difficulty.MEDIUM, 5)
        add(BoardSize.FOUR, Difficulty.HARD, 3)
        add(BoardSize.FOUR, Difficulty.EXPERT, 2)
        // 6×6：引入非方形宫，20 关。
        add(BoardSize.SIX, Difficulty.EASY, 5)
        add(BoardSize.SIX, Difficulty.MEDIUM, 5)
        add(BoardSize.SIX, Difficulty.HARD, 5)
        add(BoardSize.SIX, Difficulty.EXPERT, 5)
        // 9×9：经典盘面，25 关。
        add(BoardSize.NINE, Difficulty.EASY, 5)
        add(BoardSize.NINE, Difficulty.MEDIUM, 8)
        add(BoardSize.NINE, Difficulty.HARD, 7)
        add(BoardSize.NINE, Difficulty.EXPERT, 5)
    }

    val total: Int = all.size

    fun definition(number: Int): LevelDefinition? = all.getOrNull(number - 1)

    init {
        check(total == 60) { "Level map is expected to have 60 levels, got $total" }
        check(all.map { it.number } == (1..total).toList()) { "Level numbers must be contiguous" }
    }
}
