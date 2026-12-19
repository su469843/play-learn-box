package xyz.doaluan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import xyz.doaluan.growth.GrowthRules
import xyz.doaluan.growth.GrowthStats

class GrowthRulesTest {

    @Test
    fun totalXp_addsAllSources() {
        val s = GrowthStats(
            dictationItems = 10,
            quizCorrect = 4,
            reviewReps = 5,
            focusMinutes = 25,
            todosDone = 2,
            checkinDays = 3,
            memoryCount = 1,
        )
        // 20 + 12 + 10 + 25 + 10 + 24 + 5 = 106
        assertEquals(106, GrowthRules.totalXp(s))
        assertEquals(106, s.totalXp)
        assertEquals(2, s.level)
        assertEquals(6, s.xpInLevel)
        assertEquals(100, s.xpForNext)
        assertEquals("渐入佳境", s.levelTitle)
    }

    @Test
    fun level_startsAtOneAndGrowsEveryHundredXp() {
        assertEquals(1, GrowthRules.levelOf(0))
        assertEquals(1, GrowthRules.levelOf(99))
        assertEquals(2, GrowthRules.levelOf(100))
        assertEquals(3, GrowthRules.levelOf(250))
        assertEquals("新手上路", GrowthRules.levelTitle(1))
        assertEquals("学神之路", GrowthRules.levelTitle(12))
    }

    @Test
    fun achievementStates_trackProgressAndUnlock() {
        val s = GrowthStats(
            checkinDays = 4,
            bestStreak = 3,
            dictationItems = 100,
            quizSessions = 1,
            perfectQuizzes = 1,
            bookCount = 5,
            reviewReps = 10,
        )
        val states = s.achievementStates.associateBy { it.def.id }
        assertTrue(states.getValue("first_checkin").unlocked)
        assertTrue(states.getValue("streak_3").unlocked)
        assertFalse(states.getValue("streak_7").unlocked)
        assertEquals(3, states.getValue("streak_7").progress)
        assertTrue(states.getValue("dictation_20").unlocked)
        assertTrue(states.getValue("dictation_100").unlocked)
        assertTrue(states.getValue("quiz_first").unlocked)
        assertTrue(states.getValue("quiz_perfect").unlocked)
        assertTrue(states.getValue("library_5").unlocked)
        val review = states.getValue("review_30")
        assertFalse(review.unlocked)
        assertEquals(10, review.progress)
        assertEquals("10 / 30", review.progressLabel)
        assertEquals(7, s.unlockedCount)
    }

    @Test
    fun allAchievementIdsAreUniqueAndHaveIcons() {
        val ids = GrowthRules.achievements.map { it.id }
        assertEquals(ids.size, ids.distinct().size)
        assertTrue(GrowthRules.achievements.all { it.iconKey.isNotBlank() && it.target > 0 })
        assertEquals(14, GrowthRules.achievements.size)
    }
}
