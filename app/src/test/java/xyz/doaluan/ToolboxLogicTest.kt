package xyz.doaluan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import xyz.doaluan.data.model.ReviewStateEntity
import xyz.doaluan.util.DateUtils
import xyz.doaluan.util.Ebbinghaus
import xyz.doaluan.util.TextUtils
import java.time.LocalDate

class TextUtilsTest {

    @Test
    fun normalizeAnswer_stripsPosAndParentheses() {
        assertEquals("苹果", TextUtils.normalizeAnswer("n. 苹果"))
        assertEquals("苹果", TextUtils.normalizeAnswer("苹果（水果）"))
        assertEquals("苹果苹果", TextUtils.normalizeAnswer("苹果；n. 苹果"))
    }

    @Test
    fun gradeInput_acceptsExactAndContainedAnswers() {
        assertEquals(true, TextUtils.gradeInput("苹果；n. 苹果", "苹果"))
        assertEquals(true, TextUtils.gradeInput("apple", "Apple"))
        assertEquals(true, TextUtils.gradeInput("苹果", "苹 果"))
        assertEquals(true, TextUtils.gradeInput("苹果（水果）", "苹果"))
    }

    @Test
    fun gradeInput_rejectsClearlyWrongAnswers() {
        assertEquals(false, TextUtils.gradeInput("苹果", "香蕉"))
        assertEquals(false, TextUtils.gradeInput("apple", ""))
        assertEquals(false, TextUtils.gradeInput("apple", "banana"))
    }

    @Test
    fun gradeInput_returnsNullWhenUnsure() {
        assertNull(TextUtils.gradeInput("apple", "apxxe"))
    }

    @Test
    fun levenshteinAndSimilarity_work() {
        assertEquals(0, TextUtils.levenshtein("desert", "desert"))
        assertEquals(1, TextUtils.levenshtein("desert", "dessert"))
        assertTrue(TextUtils.similarity("desert", "dessert") > 0.8)
    }

    @Test
    fun extractJson_handlesCodeFencesAndBracesInStrings() {
        assertEquals("[1,2]", TextUtils.extractJsonArray("```json\n[1,2]\n```"))
        assertEquals("{\"a\":\"}\"}", TextUtils.extractJsonObject("结果：{\"a\":\"}\"} 完毕"))
        assertNull(TextUtils.extractJsonArray("没有 JSON"))
    }

    @Test
    fun cleanAsrText_removesSenseVoiceTags() {
        assertEquals("苹果", TextUtils.cleanAsrText("<|zh|><|NEUTRAL|><|Speech|><|withitn|>苹果"))
    }
}

class EbbinghausTest {

    @Test
    fun firstRemembered_schedulesSecondInterval() {
        val now = 1_000_000L
        val s = Ebbinghaus.schedule(1L, null, true, now)
        assertEquals(1, s.stage)
        assertEquals(now + Ebbinghaus.intervalsMs[1], s.dueAt)
        assertEquals(1, s.reps)
        assertEquals(0, s.lapses)
    }

    @Test
    fun forgot_resetsToStageZeroWithFiveMinutes() {
        val now = 1_000_000L
        val current = ReviewStateEntity(itemId = 1L, stage = 4, dueAt = now, reps = 3, lapses = 0)
        val s = Ebbinghaus.schedule(1L, current, false, now)
        assertEquals(0, s.stage)
        assertEquals(now + Ebbinghaus.intervalsMs[0], s.dueAt)
        assertEquals(4, s.reps)
        assertEquals(1, s.lapses)
        assertTrue(Ebbinghaus.isDue(s, s.dueAt + 1))
    }

    @Test
    fun mastered_capsAtMaxStage() {
        val now = 5_000L
        val current = ReviewStateEntity(itemId = 1L, stage = Ebbinghaus.MAX_STAGE, dueAt = now, reps = 10)
        val s = Ebbinghaus.schedule(1L, current, true, now)
        assertEquals(Ebbinghaus.MAX_STAGE, s.stage)
        assertEquals(now + Ebbinghaus.intervalsMs[Ebbinghaus.MAX_STAGE], s.dueAt)
        assertTrue(Ebbinghaus.isMastered(s))
    }
}

class DateUtilsTest {

    @Test
    fun streak_countsConsecutiveDaysIncludingToday() {
        val today = LocalDate.of(2026, 12, 19)
        val dates = setOf("2026-12-19", "2026-12-18", "2026-12-17", "2026-12-15")
        assertEquals(3, DateUtils.calcStreak(dates, today))
    }

    @Test
    fun streak_countsUpToYesterdayWhenTodayMissing() {
        val today = LocalDate.of(2026, 12, 19)
        val dates = setOf("2026-12-18", "2026-12-17")
        assertEquals(2, DateUtils.calcStreak(dates, today))
    }

    @Test
    fun streak_isZeroWhenBroken() {
        assertEquals(0, DateUtils.calcStreak(setOf("2026-12-16"), LocalDate.of(2026, 12, 19)))
        assertEquals(0, DateUtils.calcStreak(emptySet(), LocalDate.of(2026, 12, 19)))
    }

    @Test
    fun dayKey_formatsDate() {
        val ts = java.time.LocalDate.of(2026, 12, 19).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertEquals("2026-12-19", DateUtils.dayKey(ts))
    }

    @Test
    fun bestStreak_findsLongestHistoricalRun() {
        val dates = setOf("2026-12-01", "2026-12-02", "2026-12-03", "2026-12-04", "2026-12-10", "2026-12-11")
        assertEquals(4, DateUtils.bestStreak(dates))
        assertEquals(0, DateUtils.bestStreak(emptySet()))
        assertEquals(1, DateUtils.bestStreak(setOf("2026-12-19")))
    }
}
