package xyz.doaluan.util

import xyz.doaluan.data.model.ReviewStateEntity

/**
 * 艾宾浩斯间隔复习调度。
 * stage 表示下一次间隔的档位：0=刚遗忘(5 分钟)，1=30 分钟 … 8=30 天。
 */
object Ebbinghaus {
    val intervalsMs: LongArray = longArrayOf(
        5 * 60_000L,            // 0: 5 分钟
        30 * 60_000L,           // 1: 30 分钟
        12 * 3600_000L,         // 2: 12 小时
        24 * 3600_000L,         // 3: 1 天
        2 * 24 * 3600_000L,     // 4: 2 天
        4 * 24 * 3600_000L,     // 5: 4 天
        7 * 24 * 3600_000L,     // 6: 7 天
        15 * 24 * 3600_000L,    // 7: 15 天
        30 * 24 * 3600_000L,    // 8: 30 天
    )
    val labels: List<String> = listOf("5 分钟", "30 分钟", "12 小时", "1 天", "2 天", "4 天", "7 天", "15 天", "30 天")
    const val MAX_STAGE = 8

    fun schedule(itemId: Long, current: ReviewStateEntity?, remembered: Boolean, now: Long): ReviewStateEntity {
        val reps = (current?.reps ?: 0) + 1
        val lapses = (current?.lapses ?: 0) + if (remembered) 0 else 1
        return if (remembered) {
            val nextStage = if (current == null) 1 else (current.stage + 1).coerceAtMost(MAX_STAGE)
            ReviewStateEntity(
                itemId = itemId,
                stage = nextStage,
                dueAt = now + intervalsMs[nextStage.coerceIn(0, MAX_STAGE)],
                lastReviewedAt = now,
                reps = reps,
                lapses = lapses,
            )
        } else {
            ReviewStateEntity(
                itemId = itemId,
                stage = 0,
                dueAt = now + intervalsMs[0],
                lastReviewedAt = now,
                reps = reps,
                lapses = lapses,
            )
        }
    }

    fun isDue(state: ReviewStateEntity, now: Long = System.currentTimeMillis()): Boolean = state.dueAt <= now

    fun isMastered(state: ReviewStateEntity): Boolean = state.stage >= MAX_STAGE
}
