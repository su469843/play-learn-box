package xyz.doaluan.growth

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import xyz.doaluan.data.db.AppDatabase
import xyz.doaluan.data.prefs.SettingsStore
import xyz.doaluan.util.DateUtils

class GrowthRepository(
    db: AppDatabase,
    private val settingsStore: SettingsStore,
    scope: CoroutineScope,
) {
    private data class CoreStats(
        val checkinDates: Set<String>,
        val currentStreak: Int,
        val bestStreak: Int,
        val dictationItems: Int,
        val dictationSessions: Int,
        val quizSessions: Int,
        val quizCorrect: Int,
        val perfectQuizzes: Int,
        val reviewReps: Int,
        val focusCompleted: Int,
        val focusMinutes: Int,
    )

    private data class ExtraStats(
        val todosDone: Int,
        val memoryCount: Int,
        val bookCount: Int,
        val itemCount: Int,
    )

    private val _events = MutableSharedFlow<GrowthEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<GrowthEvent> = _events

    val stats: Flow<GrowthStats> = combine(
        db.checkInDao().observeAll(),
        db.dictationDao().observeSessions(),
        db.quizDao().observeAllSessions(),
        db.focusDao().observeAll(),
        db.reviewDao().observeAll(),
    ) { checkins, dictations, quizzes, focuses, reviews ->
        val dates = checkins.map { it.date }.toSet()
        val doneQuizzes = quizzes.filter { it.status == "DONE" }
        CoreStats(
            checkinDates = dates,
            currentStreak = DateUtils.calcStreak(dates),
            bestStreak = DateUtils.bestStreak(dates),
            dictationItems = dictations.sumOf { it.total },
            dictationSessions = dictations.size,
            quizSessions = doneQuizzes.size,
            quizCorrect = doneQuizzes.sumOf { it.correctCount },
            perfectQuizzes = doneQuizzes.count { it.questionCount >= 5 && it.correctCount == it.questionCount },
            reviewReps = reviews.sumOf { it.reps },
            focusCompleted = focuses.count { it.completed && it.mode == "FOCUS" },
            focusMinutes = focuses.filter { it.completed && it.mode == "FOCUS" }.sumOf { it.plannedMinutes },
        )
    }.combine(
        combine(
            db.todoDao().observeAll(),
            db.memoryDao().observeAll(),
            db.bookDao().observeBooksWithCount(),
        ) { todos, memories, books ->
            ExtraStats(
                todosDone = todos.count { it.done },
                memoryCount = memories.size,
                bookCount = books.size,
                itemCount = books.sumOf { it.itemCount },
            )
        }
    ) { core, extra ->
        GrowthStats(
            checkinDays = core.checkinDates.size,
            currentStreak = core.currentStreak,
            bestStreak = core.bestStreak,
            dictationItems = core.dictationItems,
            dictationSessions = core.dictationSessions,
            quizSessions = core.quizSessions,
            quizCorrect = core.quizCorrect,
            perfectQuizzes = core.perfectQuizzes,
            reviewReps = core.reviewReps,
            focusCompleted = core.focusCompleted,
            focusMinutes = core.focusMinutes,
            todosDone = extra.todosDone,
            memoryCount = extra.memoryCount,
            bookCount = extra.bookCount,
            itemCount = extra.itemCount,
        )
    }.distinctUntilChanged()

    init {
        scope.launch {
            stats.collect { handle(it) }
        }
    }

    private suspend fun handle(s: GrowthStats) {
        val states = s.achievementStates
        val unlocked = states.filter { it.unlocked }.map { it.def.id }.toSet()
        val store = settingsStore.growthState()
        if (!store.initialized) {
            settingsStore.saveGrowthState(initialized = true, seenIds = unlocked, lastLevel = s.level)
            return
        }
        val fresh = unlocked - store.seenIds
        if (fresh.isNotEmpty()) {
            states.filter { it.unlocked && it.def.id in fresh }.forEach { st ->
                _events.tryEmit(GrowthEvent.AchievementUnlocked(st.def))
            }
        }
        if (s.level > store.lastLevel) {
            _events.tryEmit(GrowthEvent.LevelUp(s.level, GrowthRules.levelTitle(s.level)))
        }
        if (fresh.isNotEmpty() || s.level != store.lastLevel) {
            settingsStore.saveGrowthState(
                initialized = true,
                seenIds = store.seenIds + fresh,
                lastLevel = s.level,
            )
        }
    }
}
