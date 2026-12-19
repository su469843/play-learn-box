package xyz.doaluan.data.repo

import kotlinx.coroutines.flow.Flow
import xyz.doaluan.data.db.AppDatabase
import xyz.doaluan.data.model.BookEntity
import xyz.doaluan.data.model.BookKinds
import xyz.doaluan.data.model.BookWithCount
import xyz.doaluan.data.model.OcrItem
import xyz.doaluan.data.model.Subjects
import xyz.doaluan.data.model.WordItemEntity

class BookRepository(db: AppDatabase) {
    private val bookDao = db.bookDao()

    val books: Flow<List<BookEntity>> = bookDao.observeAll()
    val booksWithCount: Flow<List<BookWithCount>> = bookDao.observeBooksWithCount()
    val mistakeBooks: Flow<List<BookEntity>> = bookDao.observeByKind(BookKinds.MISTAKE_BOOK)
    val wordBanks: Flow<List<BookEntity>> = bookDao.observeByKind(BookKinds.WORD_BANK)

    suspend fun ensureDefaultMistakeBooks() {
        if (bookDao.getByKind(BookKinds.MISTAKE_BOOK).isEmpty()) {
            val now = System.currentTimeMillis()
            Subjects.all.forEachIndexed { index, subject ->
                bookDao.insertBook(
                    BookEntity(
                        name = Subjects.defaultMistakeBookName(subject),
                        subject = subject,
                        kind = BookKinds.MISTAKE_BOOK,
                        note = "检验和听写中答错的题目可以加入这里",
                        createdAt = now + index,
                        updatedAt = now + index,
                    )
                )
            }
        }
    }

    suspend fun getBook(id: Long): BookEntity? = bookDao.getBook(id)
    fun observeBook(id: Long): Flow<BookEntity?> = bookDao.observeBook(id)
    fun observeItems(bookId: Long): Flow<List<WordItemEntity>> = bookDao.observeItems(bookId)
    suspend fun getItems(bookId: Long): List<WordItemEntity> = bookDao.getItems(bookId)
    suspend fun getAllItems(): List<WordItemEntity> = bookDao.getAllItems()
    suspend fun getAllBooks(): List<BookEntity> = bookDao.getAllBooks()
    suspend fun getItem(id: Long): WordItemEntity? = bookDao.getItem(id)

    suspend fun createBook(name: String, subject: String, kind: String = BookKinds.WORD_BANK, note: String = ""): Long {
        val now = System.currentTimeMillis()
        return bookDao.insertBook(
            BookEntity(
                name = name.trim(),
                subject = subject,
                kind = kind,
                note = note.trim(),
                createdAt = now,
                updatedAt = now,
            )
        )
    }

    suspend fun updateBook(book: BookEntity) {
        bookDao.updateBook(book.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteBook(book: BookEntity) {
        bookDao.deleteBook(book)
    }

    /** 批量添加词条，自动跳过同一词库中完全重复的条目，返回实际新增数量。 */
    suspend fun addItems(bookId: Long, items: List<OcrItem>): Int {
        val now = System.currentTimeMillis()
        val existing = bookDao.getItems(bookId)
            .map { keyOf(it.term, it.meaning) }
            .toMutableSet()
        val toInsert = items.mapNotNull { item ->
            val term = item.term.trim()
            val meaning = item.meaning.trim()
            if (term.isBlank()) return@mapNotNull null
            val key = keyOf(term, meaning)
            if (existing.add(key)) {
                WordItemEntity(bookId = bookId, term = term, meaning = meaning, hint = item.hint.trim(), createdAt = now)
            } else {
                null
            }
        }
        if (toInsert.isNotEmpty()) {
            bookDao.insertItems(toInsert)
            bookDao.touchBook(bookId, now)
        }
        return toInsert.size
    }

    suspend fun addItem(bookId: Long, term: String, meaning: String, hint: String = ""): Long {
        val now = System.currentTimeMillis()
        val id = bookDao.insertItem(
            WordItemEntity(bookId = bookId, term = term.trim(), meaning = meaning.trim(), hint = hint.trim(), createdAt = now)
        )
        bookDao.touchBook(bookId, now)
        return id
    }

    suspend fun updateItem(item: WordItemEntity) {
        bookDao.updateItem(item)
        bookDao.touchBook(item.bookId, System.currentTimeMillis())
    }

    suspend fun deleteItem(item: WordItemEntity) {
        bookDao.deleteItem(item)
        bookDao.touchBook(item.bookId, System.currentTimeMillis())
    }

    /** 把条目（例如答错的题）加入一个或多个错题本 / 词库，自动去重；返回新增数量。 */
    suspend fun addToBooks(bookIds: List<Long>, entries: List<OcrItem>): Int {
        if (bookIds.isEmpty() || entries.isEmpty()) return 0
        val now = System.currentTimeMillis()
        var added = 0
        for (bookId in bookIds) {
            for (entry in entries) {
                val term = entry.term.trim()
                val meaning = entry.meaning.trim()
                if (term.isBlank()) continue
                if (bookDao.findDuplicate(bookId, term, meaning) == null) {
                    bookDao.insertItem(
                        WordItemEntity(bookId = bookId, term = term, meaning = meaning, hint = entry.hint.trim(), createdAt = now)
                    )
                    added++
                }
            }
            bookDao.touchBook(bookId, now)
        }
        return added
    }

    private fun keyOf(term: String, meaning: String): String =
        term.trim().lowercase() + "|" + meaning.trim().lowercase()
}
