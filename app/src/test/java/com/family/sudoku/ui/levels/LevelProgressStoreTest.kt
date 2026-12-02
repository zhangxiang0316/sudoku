package com.family.sudoku.ui.levels

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.family.sudoku.game.Levels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 解锁规则是闯关模式的"通行证"，必须只由星级推导：
 * 改动存储键或比较符号都会让孩子的进度凭空丢失或多开。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LevelProgressStoreTest {

    private lateinit var store: LevelProgressStore

    @Before
    fun setUp() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        application.getSharedPreferences("sudoku_kids_prefs", 0).edit().clear().commit()
        store = LevelProgressStore(application)
    }

    @Test
    fun theFirstLevelStartsUnlockedAndEverythingElseDoesNot() {
        assertTrue(store.isUnlocked(1))
        assertFalse(store.isUnlocked(2))
        assertFalse(store.isUnlocked(Levels.total))
        assertFalse("levels past the map must stay locked", store.isUnlocked(Levels.total + 1))
    }

    @Test
    fun twoStarsAreNotEnoughToUnlockTheNextLevel() {
        store.recordStars(1, 2)
        assertEquals(2, store.bestStars(1))
        assertTrue("a cleared level is playable again", store.isUnlocked(1))
        assertFalse(store.isUnlocked(2))
    }

    @Test
    fun threeStarsUnlockTheNextLevelOnly() {
        store.recordStars(1, 3)
        assertTrue(store.isUnlocked(2))
        assertFalse("unlocking level 2 must not unlock level 3", store.isUnlocked(3))
    }

    @Test
    fun replaysKeepTheBestStarCount() {
        store.recordStars(4, 3)
        assertEquals(3, store.bestStars(4))

        // 通关一次不代表每次都满星：更好的成绩覆盖旧值，更差的不能把记录冲掉。
        assertEquals("a worse replay must keep the old best", 3, store.recordStars(4, 1))
        assertEquals(3, store.bestStars(4))

        store.recordStars(5, 1)
        assertEquals(2, store.recordStars(5, 2))
        assertEquals(2, store.bestStars(5))
    }

    @Test
    fun starsAreClampedToTheLegalRange() {
        store.recordStars(2, 0)
        assertEquals("a win is worth at least one star", 1, store.bestStars(2))
        store.recordStars(2, 9)
        assertEquals("stars never exceed three", 3, store.bestStars(2))
    }

    @Test
    fun unlockedAndClearedCountsFollowTheStarRecords() {
        assertEquals(1, store.unlockedCount())
        assertEquals(0, store.clearedCount())

        store.recordStars(1, 3)
        store.recordStars(2, 1)
        assertEquals("two stars short of three still counts as cleared", 2, store.clearedCount())
        assertEquals(
            "the chain stops at the first level without three stars",
            2,
            store.unlockedCount(),
        )

        store.recordStars(2, 3)
        assertEquals(3, store.unlockedCount())
    }

    @Test
    fun allProgressCoversEveryLevelAndMirrorsStorage() {
        store.recordStars(7, 2)
        val progress = store.allProgress()
        assertEquals(Levels.total, progress.size)
        assertEquals((1..Levels.total).toList(), progress.map { it.levelNumber })
        assertEquals(2, progress.first { it.levelNumber == 7 }.bestStars)
        assertEquals(0, progress.first { it.levelNumber == 8 }.bestStars)
    }
}
