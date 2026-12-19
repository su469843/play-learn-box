package xyz.doaluan.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

object Subjects {
    const val ENGLISH = "ENGLISH"
    const val CHINESE = "CHINESE"
    const val MATH = "MATH"
    const val OTHER = "OTHER"
    val all = listOf(ENGLISH, CHINESE, MATH, OTHER)

    fun label(s: String): String = when (s) {
        ENGLISH -> "英语"
        CHINESE -> "语文"
        MATH -> "数学"
        else -> "其他"
    }

    fun defaultMistakeBookName(s: String): String = label(s) + "错题本"
}

object BookKinds {
    const val WORD_BANK = "WORD_BANK"
    const val MISTAKE_BOOK = "MISTAKE_BOOK"
}

object SessionModes {
    const val PAPER = "PAPER"
    const val SCREEN = "SCREEN"
}

object JudgeTypes {
    const val SELF = "SELF"
    const val LOCAL = "LOCAL"
    const val AI = "AI"
}

object QuestionTypes {
    const val CHOICE = "choice"
    const val INPUT = "input"
}

object QuestionTemplates {
    const val CHOICE_MEANING = "choice_meaning"
    const val CHOICE_TERM = "choice_term"
    const val INPUT_MEANING = "input_meaning"
    const val INPUT_TERM = "input_term"
    const val LISTEN_TERM = "listen_term"
    const val JUDGE = "judge"
    val all: List<Pair<String, String>> = listOf(
        CHOICE_MEANING to "看词选义",
        CHOICE_TERM to "看义选词",
        INPUT_MEANING to "看词写义",
        INPUT_TERM to "看义写词",
        LISTEN_TERM to "听音写词",
        JUDGE to "判断正误",
    )

    fun label(id: String): String = all.toMap()[id] ?: id
}

object MemoryKinds {
    const val ANALYSIS_REPORT = "ANALYSIS_REPORT"
}

object ActivityTags {
    const val DICTATION = "DICTATION"
    const val QUIZ = "QUIZ"
    const val RECITE = "RECITE"
    const val POMODORO = "POMODORO"
    const val TODO = "TODO"
    const val MANUAL = "MANUAL"

    fun label(tag: String): String = when (tag) {
        DICTATION -> "听写"
        QUIZ -> "检验"
        RECITE -> "背诵"
        POMODORO -> "番茄专注"
        TODO -> "完成待办"
        MANUAL -> "手动打卡"
        else -> tag
    }
}

@Serializable
@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val subject: String = Subjects.ENGLISH,
    val kind: String = BookKinds.WORD_BANK,
    val note: String = "",
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
)

data class BookWithCount(
    @androidx.room.Embedded val book: BookEntity,
    val itemCount: Int,
)

@Serializable
@Entity(
    tableName = "items",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("bookId")],
)
data class WordItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val term: String,
    val meaning: String,
    val hint: String = "",
    val createdAt: Long = 0,
    val dictationRight: Int = 0,
    val dictationWrong: Int = 0,
    val quizRight: Int = 0,
    val quizWrong: Int = 0,
    val lastResult: String? = null,
    val archived: Boolean = false,
)

@Serializable
@Entity(
    tableName = "review_states",
    foreignKeys = [
        ForeignKey(
            entity = WordItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
)
data class ReviewStateEntity(
    @PrimaryKey val itemId: Long,
    val stage: Int = 0,
    val dueAt: Long = 0,
    val lastReviewedAt: Long = 0,
    val reps: Int = 0,
    val lapses: Int = 0,
)

@Serializable
@Entity(tableName = "dictation_sessions")
data class DictationSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val bookName: String,
    val subject: String,
    val mode: String,
    val total: Int,
    val right: Int,
    val wrong: Int,
    val startedAt: Long,
    val finishedAt: Long = 0,
)

@Serializable
@Entity(tableName = "dictation_results", indices = [Index("sessionId")])
data class DictationResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val itemId: Long,
    val term: String,
    val meaning: String,
    val userAnswer: String = "",
    val correct: Boolean,
    val judgedBy: String = JudgeTypes.SELF,
)

@Serializable
@Entity(tableName = "quiz_sessions")
data class QuizSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val bookName: String,
    val questionCount: Int = 0,
    val correctCount: Int = 0,
    val status: String = "GENERATING",
    val startedAt: Long = 0,
    val finishedAt: Long = 0,
    val reportId: Long? = null,
)

@Serializable
@Entity(tableName = "quiz_questions", indices = [Index("sessionId")])
data class QuizQuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val orderIndex: Int,
    val template: String,
    val type: String,
    val stem: String,
    val optionsJson: String = "[]",
    val answer: String,
    val explanation: String = "",
    val speak: String = "",
    val sourceItemId: Long? = null,
    val userAnswer: String = "",
    val correct: Boolean? = null,
    val judgedBy: String = "",
    val answeredAt: Long = 0,
)

@Serializable
@Entity(tableName = "memory_entries")
data class MemoryEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String = MemoryKinds.ANALYSIS_REPORT,
    val title: String,
    val content: String,
    val sourceBook: String = "",
    val createdAt: Long = 0,
)

@Serializable
@Entity(tableName = "token_usage")
data class TokenUsageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long = 0,
    val capability: String,
    val provider: String,
    val model: String,
    val promptTokens: Long = 0,
    val completionTokens: Long = 0,
    val totalTokens: Long = 0,
)

@Serializable
@Entity(tableName = "checkins")
data class CheckInEntity(
    @PrimaryKey val date: String,
    val firstAt: Long = 0,
    val activities: String = "",
    val count: Int = 1,
)

@Serializable
@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mode: String,
    val plannedMinutes: Int,
    val startedAt: Long,
    val endedAt: Long = 0,
    val completed: Boolean = false,
)

@Serializable
@Entity(tableName = "todos")
data class TodoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val done: Boolean = false,
    val createdAt: Long = 0,
    val doneAt: Long? = null,
)

// ---- 非持久化 DTO ----

data class OcrItem(val term: String, val meaning: String, val hint: String = "")

data class QuestionDraft(
    val template: String,
    val type: String,
    val stem: String,
    val options: List<String>,
    val answer: String,
    val explanation: String,
    val speak: String,
)

data class HandwritingVerdict(
    val correct: Boolean,
    val recognized: String,
    val reason: String,
)
