package xyz.doaluan.data.repo

import kotlinx.coroutines.flow.Flow
import xyz.doaluan.data.db.AppDatabase
import xyz.doaluan.data.model.ActivityTags
import xyz.doaluan.data.model.DictationResultEntity
import xyz.doaluan.data.model.DictationSessionEntity
import xyz.doaluan.data.model.JudgeTypes
import xyz.doaluan.data.model.ReviewStateEntity
import xyz.doaluan.data.model.WordItemEntity
import xyz.doaluan.util.Ebbinghaus

data class DictationRecord(
    val item: WordItemEntity,
    val correct: Boolean,
    val userAnswer: String = "",
    val judgedBy: String = JudgeTypes.SELF,
)

class StudyRepository(
    db: AppDatabase,
    private val discipline: DisciplineRepository,
) {
    private val bookDao = db.bookDao()
    private val reviewDao = db.reviewDao()
    private val dictationDao = db.dictationDao()

    val reviewStates: Flow<List<ReviewStateEntity>> = reviewDao.observeAll()

    // ---------- 听写 ----------

    suspend fun saveDictation(
        bookId: Long,
        bookName: String,
        subject: String,
        mode: String,
        records: List<DictationRecord>,
        startedAt: Long,
    ): Long {
        val now = System.currentTimeMillis()
        val right = records.count { it.correct }
        val sessionId = dictationDao.insertSession(
            DictationSessionEntity(
                bookId = bookId,
                bookName = bookName,
                subject = subject,
                mode = mode,
                total = records.size,
                right = right,
                wrong = records.size - right,
                startedAt = startedAt,
                finishedAt = now,
            )
        )
        dictationDao.insertResults(
            records.map { r ->
                DictationResultEntity(
                    sessionId = sessionId,
                    itemId = r.item.id,
                    term = r.item.term,
                    meaning = r.item.meaning,
                    userAnswer = r.userAnswer,
                    correct = r.correct,
                    judgedBy = r.judgedBy,
                )
            }
        )
        for (r in records) {
            val fresh = bookDao.getItem(r.item.id) ?: continue
            bookDao.updateItem(
                fresh.copy(
                    dictationRight = fresh.dictationRight + if (r.correct) 1 else 0,
                    dictationWrong = fresh.dictationWrong + if (r.correct) 0 else 1,
                    lastResult = if (r.correct) "RIGHT" else "WRONG",
                )
            )
            if (!r.correct) {
                val current = reviewDao.get(r.item.id)
                reviewDao.upsert(Ebbinghaus.schedule(r.item.id, current, false, now).copy(dueAt = now))
            }
        }
        bookDao.touchBook(bookId, now)
        discipline.markActivity(ActivityTags.DICTATION, now)
        return sessionId
    }

    fun observeDictationSessions(): Flow<List<DictationSessionEntity>> = dictationDao.observeSessions()

    suspend fun getDictationResults(sessionId: Long): List<DictationResultEntity> = dictationDao.resultsOf(sessionId)

    // ---------- 背诵 / 艾宾浩斯 ----------

    suspend fun markRecited(itemId: Long, remembered: Boolean): ReviewStateEntity {
        val now = System.currentTimeMillis()
        val current = reviewDao.get(itemId)
        val next = Ebbinghaus.schedule(itemId, current, remembered, now)
        reviewDao.upsert(next)
        bookDao.getItem(itemId)?.let { item ->
            bookDao.updateItem(item.copy(lastResult = if (remembered) "RIGHT" else "WRONG"))
        }
        discipline.markActivity(ActivityTags.RECITE, now)
        return next
    }

    suspend fun scheduleImmediateReview(itemId: Long, now: Long = System.currentTimeMillis()) {
        val current = reviewDao.get(itemId)
        reviewDao.upsert(Ebbinghaus.schedule(itemId, current, false, now).copy(dueAt = now))
    }

    suspend fun dueReviewStates(now: Long = System.currentTimeMillis()): List<ReviewStateEntity> =
        reviewDao.getAll().filter { it.dueAt <= now }.sortedBy { it.dueAt }

    suspend fun reviewStateOf(itemId: Long): ReviewStateEntity? = reviewDao.get(itemId)

    suspend fun getAllReviewStates(): List<ReviewStateEntity> = reviewDao.getAll()
}
