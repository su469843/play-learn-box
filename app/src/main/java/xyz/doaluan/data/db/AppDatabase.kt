package xyz.doaluan.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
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

@Database(
    entities = [
        BookEntity::class,
        WordItemEntity::class,
        ReviewStateEntity::class,
        DictationSessionEntity::class,
        DictationResultEntity::class,
        QuizSessionEntity::class,
        QuizQuestionEntity::class,
        MemoryEntryEntity::class,
        TokenUsageEntity::class,
        CheckInEntity::class,
        FocusSessionEntity::class,
        TodoEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
    abstract fun reviewDao(): ReviewDao
    abstract fun dictationDao(): DictationDao
    abstract fun quizDao(): QuizDao
    abstract fun memoryDao(): MemoryDao
    abstract fun usageDao(): UsageDao
    abstract fun checkInDao(): CheckInDao
    abstract fun focusDao(): FocusDao
    abstract fun todoDao(): TodoDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "toolbox.db",
                ).fallbackToDestructiveMigration().build().also { instance = it }
            }
    }
}
