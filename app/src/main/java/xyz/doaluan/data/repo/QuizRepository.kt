package xyz.doaluan.data.repo

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import xyz.doaluan.ai.AiJson
import xyz.doaluan.data.db.AppDatabase
import xyz.doaluan.data.model.ActivityTags
import xyz.doaluan.data.model.MemoryEntryEntity
import xyz.doaluan.data.model.MemoryKinds
import xyz.doaluan.data.model.QuestionDraft
import xyz.doaluan.data.model.QuizQuestionEntity
import xyz.doaluan.data.model.QuizSessionEntity
import xyz.doaluan.util.Ebbinghaus

class QuizRepository(
    db: AppDatabase,
    private val discipline: DisciplineRepository,
) {
    private val quizDao = db.quizDao()
    private val memoryDao = db.memoryDao()
    private val bookDao = db.bookDao()
    private val reviewDao = db.reviewDao()
    private val stringListSerializer = ListSerializer(String.serializer())

    val memory: Flow<List<MemoryEntryEntity>> = memoryDao.observeAll()

    fun observeSession(id: Long): Flow<QuizSessionEntity?> = quizDao.observeSession(id)
    fun observeQuestions(sessionId: Long): Flow<List<QuizQuestionEntity>> = quizDao.observeQuestions(sessionId)
    fun observeRecentSessions(): Flow<List<QuizSessionEntity>> = quizDao.observeRecentSessions()

    suspend fun createSession(bookId: Long, bookName: String): Long =
        quizDao.insertSession(
            QuizSessionEntity(bookId = bookId, bookName = bookName, status = "GENERATING", startedAt = System.currentTimeMillis())
        )

    suspend fun saveQuestions(sessionId: Long, drafts: List<QuestionDraft>, sourceItemIds: List<Long?> = emptyList()) {
        val entities = drafts.mapIndexed { index, d ->
            QuizQuestionEntity(
                sessionId = sessionId,
                orderIndex = index,
                template = d.template,
                type = d.type,
                stem = d.stem,
                optionsJson = AiJson.json.encodeToString(stringListSerializer, d.options),
                answer = d.answer,
                explanation = d.explanation,
                speak = d.speak,
                sourceItemId = sourceItemIds.getOrNull(index),
            )
        }
        quizDao.insertQuestions(entities)
        quizDao.getSession(sessionId)?.let {
            quizDao.updateSession(it.copy(status = "IN_PROGRESS", questionCount = drafts.size))
        }
    }

    suspend fun markGenerateFailed(sessionId: Long) {
        quizDao.getSession(sessionId)?.let { quizDao.updateSession(it.copy(status = "FAILED")) }
    }

    suspend fun answerQuestion(question: QuizQuestionEntity, userAnswer: String, correct: Boolean, judgedBy: String) {
        quizDao.updateQuestion(
            question.copy(
                userAnswer = userAnswer,
                correct = correct,
                judgedBy = judgedBy,
                answeredAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun finishSession(sessionId: Long) {
        val session = quizDao.getSession(sessionId) ?: return
        val questions = quizDao.getQuestions(sessionId)
        val correctCount = questions.count { it.correct == true }
        quizDao.updateSession(
            session.copy(
                status = "DONE",
                questionCount = questions.size,
                correctCount = correctCount,
                finishedAt = System.currentTimeMillis(),
            )
        )
        val now = System.currentTimeMillis()
        for (q in questions) {
            val itemId = q.sourceItemId ?: continue
            val item = bookDao.getItem(itemId) ?: continue
            val ok = q.correct == true
            bookDao.updateItem(
                item.copy(
                    quizRight = item.quizRight + if (ok) 1 else 0,
                    quizWrong = item.quizWrong + if (ok) 0 else 1,
                    lastResult = if (ok) "RIGHT" else "WRONG",
                )
            )
            if (!ok) {
                val current = reviewDao.get(itemId)
                reviewDao.upsert(Ebbinghaus.schedule(itemId, current, false, now).copy(dueAt = now))
            }
        }
        discipline.markActivity(ActivityTags.QUIZ, now)
    }

    suspend fun saveReport(sessionId: Long, title: String, content: String, sourceBook: String): Long {
        val id = memoryDao.insert(
            MemoryEntryEntity(
                kind = MemoryKinds.ANALYSIS_REPORT,
                title = title,
                content = content,
                sourceBook = sourceBook,
                createdAt = System.currentTimeMillis(),
            )
        )
        quizDao.getSession(sessionId)?.let { quizDao.updateSession(it.copy(reportId = id)) }
        return id
    }

    suspend fun getSession(id: Long): QuizSessionEntity? = quizDao.getSession(id)
    suspend fun getQuestions(sessionId: Long): List<QuizQuestionEntity> = quizDao.getQuestions(sessionId)
    suspend fun getAllMemory(): List<MemoryEntryEntity> = memoryDao.getAll()
    suspend fun getMemoryById(id: Long): MemoryEntryEntity? = memoryDao.get(id)
    suspend fun deleteMemory(entry: MemoryEntryEntity) = memoryDao.delete(entry)

    companion object {
        fun optionsOf(question: QuizQuestionEntity): List<String> =
            runCatching {
                AiJson.json.decodeFromString(ListSerializer(String.serializer()), question.optionsJson)
            }.getOrElse { emptyList() }
    }
}
