package xyz.doaluan.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import xyz.doaluan.ai.AiException
import xyz.doaluan.ai.AiJson
import xyz.doaluan.data.db.AppDatabase
import xyz.doaluan.data.model.BookEntity
import xyz.doaluan.data.model.CheckInEntity
import xyz.doaluan.data.model.DictationResultEntity
import xyz.doaluan.data.model.DictationSessionEntity
import xyz.doaluan.data.model.FocusSessionEntity
import xyz.doaluan.data.model.MemoryEntryEntity
import xyz.doaluan.data.model.QuizQuestionEntity
import xyz.doaluan.data.model.QuizSessionEntity
import xyz.doaluan.data.model.ReviewStateEntity
import xyz.doaluan.data.model.TodoEntity
import xyz.doaluan.data.model.TokenUsageEntity
import xyz.doaluan.data.model.WordItemEntity
import xyz.doaluan.data.prefs.SettingsSnapshot
import xyz.doaluan.data.prefs.SettingsStore
import java.io.BufferedOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Serializable
private data class BackupManifest(
    val app: String = "捣乱的工具箱",
    val format: Int = 1,
    val exportedAt: Long = 0,
)

class BackupManager(
    private val db: AppDatabase,
    private val settingsStore: SettingsStore,
) {
    data class ImportSummary(
        val books: Int,
        val items: Int,
        val memory: Int,
        val checkins: Int,
    )

    suspend fun exportTo(uri: Uri, context: Context) = withContext(Dispatchers.IO) {
        val out = context.contentResolver.openOutputStream(uri) ?: throw AiException("无法写入所选位置，请换个目录试试")
        out.use { writeZip(it) }
    }

    suspend fun exportToStream(out: OutputStream) = withContext(Dispatchers.IO) {
        writeZip(out)
    }

    private suspend fun writeZip(out: OutputStream) {
        val json = AiJson.json
        val entries = linkedMapOf(
            "manifest.json" to json.encodeToString(BackupManifest(exportedAt = System.currentTimeMillis())),
            "books.json" to json.encodeToString(ListSerializer(BookEntity.serializer()), db.bookDao().getAllBooks()),
            "items.json" to json.encodeToString(ListSerializer(WordItemEntity.serializer()), db.bookDao().getAllItems()),
            "review_states.json" to json.encodeToString(ListSerializer(ReviewStateEntity.serializer()), db.reviewDao().getAll()),
            "dictation_sessions.json" to json.encodeToString(ListSerializer(DictationSessionEntity.serializer()), db.dictationDao().getAllSessions()),
            "dictation_results.json" to json.encodeToString(ListSerializer(DictationResultEntity.serializer()), db.dictationDao().getAllResults()),
            "quiz_sessions.json" to json.encodeToString(ListSerializer(QuizSessionEntity.serializer()), db.quizDao().getAllSessions()),
            "quiz_questions.json" to json.encodeToString(ListSerializer(QuizQuestionEntity.serializer()), db.quizDao().getAllQuestions()),
            "memory_entries.json" to json.encodeToString(ListSerializer(MemoryEntryEntity.serializer()), db.memoryDao().getAll()),
            "token_usage.json" to json.encodeToString(ListSerializer(TokenUsageEntity.serializer()), db.usageDao().getAll()),
            "checkins.json" to json.encodeToString(ListSerializer(CheckInEntity.serializer()), db.checkInDao().getAll()),
            "focus_sessions.json" to json.encodeToString(ListSerializer(FocusSessionEntity.serializer()), db.focusDao().getAll()),
            "todos.json" to json.encodeToString(ListSerializer(TodoEntity.serializer()), db.todoDao().getAll()),
            "settings.json" to json.encodeToString(settingsStore.snapshot()),
        )
        val zip = ZipOutputStream(BufferedOutputStream(out))
        entries.forEach { (name, text) ->
            zip.putNextEntry(ZipEntry(name))
            zip.write(text.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        zip.finish()
        zip.flush()
    }

    suspend fun importFrom(uri: Uri, context: Context): ImportSummary = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(uri) ?: throw AiException("无法读取所选文件")
        val entries = input.use { readZip(it) }
        restoreFromEntries(entries)
    }

    suspend fun importFromStream(input: InputStream): ImportSummary = withContext(Dispatchers.IO) {
        restoreFromEntries(readZip(input))
    }

    private suspend fun restoreFromEntries(entries: Map<String, String>): ImportSummary {
        val json = AiJson.json
        val booksJson = entries["books.json"] ?: throw AiException("备份文件无效：缺少 books.json")
        val books = runCatching { json.decodeFromString(ListSerializer(BookEntity.serializer()), booksJson) }
            .getOrElse { throw AiException("备份文件损坏：词库数据无法解析") }
        val items = decodeOrEmpty(entries["items.json"], ListSerializer(WordItemEntity.serializer()))
        val reviews = decodeOrEmpty(entries["review_states.json"], ListSerializer(ReviewStateEntity.serializer()))
        val dictationSessions = decodeOrEmpty(entries["dictation_sessions.json"], ListSerializer(DictationSessionEntity.serializer()))
        val dictationResults = decodeOrEmpty(entries["dictation_results.json"], ListSerializer(DictationResultEntity.serializer()))
        val quizSessions = decodeOrEmpty(entries["quiz_sessions.json"], ListSerializer(QuizSessionEntity.serializer()))
        val quizQuestions = decodeOrEmpty(entries["quiz_questions.json"], ListSerializer(QuizQuestionEntity.serializer()))
        val memories = decodeOrEmpty(entries["memory_entries.json"], ListSerializer(MemoryEntryEntity.serializer()))
        val usage = decodeOrEmpty(entries["token_usage.json"], ListSerializer(TokenUsageEntity.serializer()))
        val checkins = decodeOrEmpty(entries["checkins.json"], ListSerializer(CheckInEntity.serializer()))
        val focus = decodeOrEmpty(entries["focus_sessions.json"], ListSerializer(FocusSessionEntity.serializer()))
        val todos = decodeOrEmpty(entries["todos.json"], ListSerializer(TodoEntity.serializer()))

        db.withTransaction {
            db.reviewDao().clear()
            db.bookDao().clearItems()
            db.quizDao().clearSessions()
            db.dictationDao().clearSessions()
            db.memoryDao().clear()
            db.usageDao().clear()
            db.checkInDao().clear()
            db.focusDao().clear()
            db.todoDao().clear()
            db.bookDao().clearBooks()

            if (books.isNotEmpty()) db.bookDao().insertBooks(books)
            if (items.isNotEmpty()) db.bookDao().insertItems(items)
            if (reviews.isNotEmpty()) db.reviewDao().upsertAll(reviews)
            if (dictationSessions.isNotEmpty()) db.dictationDao().insertSessions(dictationSessions)
            if (dictationResults.isNotEmpty()) db.dictationDao().insertResultsReplace(dictationResults)
            if (quizSessions.isNotEmpty()) db.quizDao().insertSessions(quizSessions)
            if (quizQuestions.isNotEmpty()) db.quizDao().insertQuestionsReplace(quizQuestions)
            if (memories.isNotEmpty()) db.memoryDao().insertAll(memories)
            if (usage.isNotEmpty()) db.usageDao().insertAll(usage)
            if (checkins.isNotEmpty()) db.checkInDao().upsertAll(checkins)
            if (focus.isNotEmpty()) db.focusDao().insertAll(focus)
            if (todos.isNotEmpty()) db.todoDao().insertAll(todos)
        }
        entries["settings.json"]?.let { text ->
            runCatching { settingsStore.restore(json.decodeFromString<SettingsSnapshot>(text)) }
        }
        return ImportSummary(books.size, items.size, memories.size, checkins.size)
    }

    private fun <T> decodeOrEmpty(text: String?, serializer: kotlinx.serialization.KSerializer<List<T>>): List<T> {
        if (text.isNullOrBlank()) return emptyList()
        return runCatching { AiJson.json.decodeFromString(serializer, text) }.getOrElse { emptyList() }
    }

    private fun readZip(input: InputStream): Map<String, String> {
        val map = mutableMapOf<String, String>()
        ZipInputStream(input).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                if (!entry.isDirectory && entry.name.endsWith(".json")) {
                    map[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                }
            }
        }
        return map
    }
}
