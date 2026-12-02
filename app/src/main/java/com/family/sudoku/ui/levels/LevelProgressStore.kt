package com.family.sudoku.ui.levels

import android.content.Context
import com.family.sudoku.game.LevelProgress
import com.family.sudoku.game.Levels

/**
 * 闯关进度单独存储，不和自由模式的 best/leaderboard 混在一起。
 *
 * 只存"每关最好星级"，不存解锁列表：解锁是可由星级推导的状态（前一关三星即解锁下一关），
 * 避免出现"星级没到三星但解锁了"的脏数据。第一关永远解锁。
 */
class LevelProgressStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun bestStars(levelNumber: Int): Int =
        prefs.getInt(starsKey(levelNumber), 0).coerceIn(0, 3)

    fun isUnlocked(levelNumber: Int): Boolean {
        if (levelNumber <= 1) return true
        if (levelNumber > Levels.total) return false
        return bestStars(levelNumber - 1) >= 3
    }

    /** 返回该关刷新后的最好星级；若未刷新则返回原值。 */
    fun recordStars(levelNumber: Int, stars: Int): Int {
        val safeStars = stars.coerceIn(1, 3)
        val previous = bestStars(levelNumber)
        if (safeStars <= previous) return previous
        prefs.edit().putInt(starsKey(levelNumber), safeStars).apply()
        return safeStars
    }

    fun progress(levelNumber: Int): LevelProgress =
        LevelProgress(levelNumber = levelNumber, bestStars = bestStars(levelNumber))

    fun allProgress(): List<LevelProgress> =
        Levels.all.map { progress(it.number) }

    /** 已解锁关卡数，至少为 1。 */
    fun unlockedCount(): Int {
        var count = 1
        for (level in Levels.all.drop(1)) {
            if (bestStars(level.number - 1) >= 3) count++ else break
        }
        return count.coerceAtMost(Levels.total)
    }

    /** 通关数：至少拿过一颗星。 */
    fun clearedCount(): Int = Levels.all.count { bestStars(it.number) > 0 }

    private fun starsKey(levelNumber: Int): String = "level_stars_$levelNumber"

    companion object {
        private const val PREFS_NAME = "sudoku_kids_prefs"
    }
}
