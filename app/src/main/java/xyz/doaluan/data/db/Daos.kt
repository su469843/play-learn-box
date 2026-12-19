package xyz.doaluan.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import xyz.doaluan.data.model.BookEntity
import xyz.doaluan.data.model.BookWithCount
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

@Dao
interface BookDao {
    @Query("SELECT * FROM books ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BookEntity>>

    @Query("SELECT books.*, (SELECT COUNT(*) FROM items WHERE items.bookId = books.id) AS itemCount FROM books ORDER BY createdAt DESC")
    fun observeBooksWithCount(): Flow<List<BookWithCount>>

    @Query("SELECT * FROM books WHERE kind = :kind ORDER BY createdAt ASC")
    fun observeByKind(kind: String): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE id = :id")
    fun observeBook(id: Long): Flow<BookEntity?>

    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun getBook(id: Long): BookEntity?

    @Query("SELECT * FROM books WHERE kind = :kind")
    suspend fun getByKind(kind: String): List<BookEntity>

    @Query("SELECT * FROM books ORDER BY id ASC")
    suspend fun getAllBooks(): List<BookEntity>

    @Insert
    suspend fun insertBook(book: BookEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooks(books: List<BookEntity>)

    @Update
    suspend fun updateBook(book: BookEntity)

    @Delete
    suspend fun deleteBook(book: BookEntity)

    @Query("DELETE FROM books")
    suspend fun clearBooks()

    @Query("UPDATE books SET updatedAt = :ts WHERE id = :bookId")
    suspend fun touchBook(bookId: Long, ts: Long)

    @Query("SELECT * FROM items WHERE bookId = :bookId ORDER BY id ASC")
    fun observeItems(bookId: Long): Flow<List<WordItemEntity>>

    @Query("SELECT * FROM items WHERE bookId = :bookId ORDER BY id ASC")
    suspend fun getItems(bookId: Long): List<WordItemEntity>

    @Query("SELECT * FROM items ORDER BY id ASC")
    suspend fun getAllItems(): List<WordItemEntity>

    @Query("SELECT * FROM items WHERE id = :id")
    suspend fun getItem(id: Long): WordItemEntity?

    @Query("SELECT * FROM items WHERE bookId = :bookId AND term = :term AND meaning = :meaning LIMIT 1")
    suspend fun findDuplicate(bookId: Long, term: String, meaning: String): WordItemEntity?

    @Insert
    suspend fun insertItem(item: WordItemEntity): Long

    @Insert
    suspend fun insertItems(items: List<WordItemEntity>): List<Long>

    @Update
    suspend fun updateItem(item: WordItemEntity)

    @Update
    suspend fun updateItems(items: List<WordItemEntity>)

    @Delete
    suspend fun deleteItem(item: WordItemEntity)

    @Query("DELETE FROM items WHERE bookId = :bookId")
    suspend fun deleteItemsOfBook(bookId: Long)

    @Query("DELETE FROM items")
    suspend fun clearItems()
}

@Dao
interface ReviewDao {
    @Query("SELECT * FROM review_states")
    fun observeAll(): Flow<List<ReviewStateEntity>>

    @Query("SELECT * FROM review_states")
    suspend fun getAll(): List<ReviewStateEntity>

    @Query("SELECT * FROM review_states WHERE itemId = :itemId")
    suspend fun get(itemId: Long): ReviewStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: ReviewStateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(states: List<ReviewStateEntity>)

    @Query("DELETE FROM review_states")
    suspend fun clear()
}

@Dao
interface DictationDao {
    @Insert
    suspend fun insertSession(session: DictationSessionEntity): Long

    @Update
    suspend fun updateSession(session: DictationSessionEntity)

    @Insert
    suspend fun insertResults(results: List<DictationResultEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<DictationSessionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResultsReplace(results: List<DictationResultEntity>)

    @Query("SELECT * FROM dictation_sessions ORDER BY startedAt DESC")
    fun observeSessions(): Flow<List<DictationSessionEntity>>

    @Query("SELECT * FROM dictation_sessions")
    suspend fun getAllSessions(): List<DictationSessionEntity>

    @Query("SELECT * FROM dictation_results")
    suspend fun getAllResults(): List<DictationResultEntity>

    @Query("SELECT * FROM dictation_results WHERE sessionId = :sessionId ORDER BY id ASC")
    suspend fun resultsOf(sessionId: Long): List<DictationResultEntity>

    @Query("DELETE FROM dictation_sessions")
    suspend fun clearSessions()
}

@Dao
interface QuizDao {
    @Insert
    suspend fun insertSession(session: QuizSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<QuizSessionEntity>)

    @Update
    suspend fun updateSession(session: QuizSessionEntity)

    @Query("SELECT * FROM quiz_sessions WHERE id = :id")
    fun observeSession(id: Long): Flow<QuizSessionEntity?>

    @Query("SELECT * FROM quiz_sessions WHERE id = :id")
    suspend fun getSession(id: Long): QuizSessionEntity?

    @Query("SELECT * FROM quiz_sessions")
    suspend fun getAllSessions(): List<QuizSessionEntity>

    @Query("SELECT * FROM quiz_sessions ORDER BY startedAt DESC LIMIT 10")
    fun observeRecentSessions(): Flow<List<QuizSessionEntity>>

    @Query("SELECT * FROM quiz_sessions ORDER BY startedAt DESC")
    fun observeAllSessions(): Flow<List<QuizSessionEntity>>

    @Insert
    suspend fun insertQuestions(questions: List<QuizQuestionEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestionsReplace(questions: List<QuizQuestionEntity>)

    @Update
    suspend fun updateQuestion(question: QuizQuestionEntity)

    @Query("SELECT * FROM quiz_questions WHERE sessionId = :sessionId ORDER BY orderIndex ASC")
    fun observeQuestions(sessionId: Long): Flow<List<QuizQuestionEntity>>

    @Query("SELECT * FROM quiz_questions WHERE sessionId = :sessionId ORDER BY orderIndex ASC")
    suspend fun getQuestions(sessionId: Long): List<QuizQuestionEntity>

    @Query("SELECT * FROM quiz_questions")
    suspend fun getAllQuestions(): List<QuizQuestionEntity>

    @Query("DELETE FROM quiz_sessions")
    suspend fun clearSessions()
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memory_entries ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<MemoryEntryEntity>>

    @Query("SELECT * FROM memory_entries ORDER BY createdAt DESC")
    suspend fun getAll(): List<MemoryEntryEntity>

    @Query("SELECT * FROM memory_entries WHERE id = :id")
    suspend fun get(id: Long): MemoryEntryEntity?

    @Insert
    suspend fun insert(entry: MemoryEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<MemoryEntryEntity>)

    @Delete
    suspend fun delete(entry: MemoryEntryEntity)

    @Query("DELETE FROM memory_entries")
    suspend fun clear()
}

@Dao
interface UsageDao {
    @Insert
    suspend fun insert(usage: TokenUsageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<TokenUsageEntity>)

    @Query("SELECT * FROM token_usage ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<TokenUsageEntity>>

    @Query("SELECT * FROM token_usage")
    suspend fun getAll(): List<TokenUsageEntity>

    @Query("DELETE FROM token_usage")
    suspend fun clear()
}

@Dao
interface CheckInDao {
    @Query("SELECT * FROM checkins ORDER BY date DESC")
    fun observeAll(): Flow<List<CheckInEntity>>

    @Query("SELECT * FROM checkins")
    suspend fun getAll(): List<CheckInEntity>

    @Query("SELECT * FROM checkins WHERE date = :date")
    suspend fun get(date: String): CheckInEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CheckInEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(list: List<CheckInEntity>)

    @Query("DELETE FROM checkins")
    suspend fun clear()
}

@Dao
interface FocusDao {
    @Insert
    suspend fun insert(session: FocusSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<FocusSessionEntity>)

    @Query("SELECT * FROM focus_sessions ORDER BY startedAt DESC")
    fun observeAll(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions")
    suspend fun getAll(): List<FocusSessionEntity>

    @Query("DELETE FROM focus_sessions")
    suspend fun clear()
}

@Dao
interface TodoDao {
    @Query("SELECT * FROM todos ORDER BY done ASC, id DESC")
    fun observeAll(): Flow<List<TodoEntity>>

    @Query("SELECT * FROM todos")
    suspend fun getAll(): List<TodoEntity>

    @Insert
    suspend fun insert(todo: TodoEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<TodoEntity>)

    @Update
    suspend fun update(todo: TodoEntity)

    @Delete
    suspend fun delete(todo: TodoEntity)

    @Query("DELETE FROM todos")
    suspend fun clear()
}
