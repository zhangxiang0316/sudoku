package com.family.sudoku.game

import com.family.sudoku.data.BoardSize
import com.family.sudoku.data.Difficulty

enum class AppScreen {
    HOME,
    GAME,
    LEADERBOARD,
    /** Short practice sets, chosen from the home screen. */
    DRILL,
    /** 4x4 board drawn with pictures instead of digits. */
    PICTURE,
    /** 闯关地图：固定关卡线，三星解锁下一关。 */
    LEVELS,
}

/** Identifies one specific combination of board size and difficulty. */
data class GameKey(
    val size: BoardSize,
    val difficulty: Difficulty,
)

data class GameResult(
    val seconds: Int,
    val mistakes: Int,
    val hints: Int,
    val stars: Int,
    val bestSeconds: Int,
    val isNewBest: Boolean,
    val rank: Int? = null,
    /** 当前关卡号；非闯关模式为 null。 */
    val levelNumber: Int? = null,
    /** 本关刷新后的最好星级，仅闯关模式有意义。 */
    val levelBestStars: Int? = null,
    /** 本次是否解锁了下一关（刚拿到三星且下一关此前未解锁）。 */
    val unlockedNextLevel: Boolean = false,
)

data class SavedGame(
    val size: BoardSize,
    val difficulty: Difficulty,
    val puzzle: List<Int>,
    val solution: List<Int>,
    val board: List<Int>,
    val notes: List<Int>,
    val seconds: Int,
    val mistakes: Int,
    val hints: Int,
    /** 闯关模式下的关卡号；自由模式为 null。 */
    val levelNumber: Int? = null,
)

data class SavedGamePreview(
    val size: BoardSize,
    val difficulty: Difficulty,
    val filledCount: Int,
    val totalCount: Int,
    val seconds: Int,
    /** 闯关模式下的关卡号；自由模式为 null。 */
    val levelNumber: Int? = null,
)

/**
 * One finished game as it appears on the leaderboard. Only the fields needed to explain the
 * result are kept, so the stored payload stays small.
 */
data class ScoreEntry(
    val seconds: Int,
    val stars: Int,
    val mistakes: Int,
    val hints: Int,
    val playedAt: Long,
)

data class WinRecord(
    val bestSeconds: Int,
    val isNewBest: Boolean,
    /** 1-based position on the leaderboard, or null when the result did not make the top list. */
    val rank: Int? = null,
)

data class PlayerStats(
    val totalWins: Int = 0,
    val totalStars: Int = 0,
    val bestTimes: Map<GameKey, Int> = emptyMap(),
) {
    fun bestTimeFor(size: BoardSize, difficulty: Difficulty): Int? = bestTimes[GameKey(size, difficulty)]
}
