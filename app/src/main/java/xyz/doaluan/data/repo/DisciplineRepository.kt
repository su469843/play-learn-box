package xyz.doaluan.data.repo

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import xyz.doaluan.data.db.AppDatabase
import xyz.doaluan.data.model.ActivityTags
import xyz.doaluan.data.model.CheckInEntity
import xyz.doaluan.data.model.FocusSessionEntity
import xyz.doaluan.data.model.TodoEntity
import xyz.doaluan.util.DateUtils

class DisciplineRepository(db: AppDatabase) {
    private val checkInDao = db.checkInDao()
    private val todoDao = db.todoDao()
    private val focusDao = db.focusDao()

    val checkIns: Flow<List<CheckInEntity>> = checkInDao.observeAll()
    val todos: Flow<List<TodoEntity>> = todoDao.observeAll()
    val focusSessions: Flow<List<FocusSessionEntity>> = focusDao.observeAll()

    suspend fun markActivity(tag: String, ts: Long = System.currentTimeMillis()) {
        val key = DateUtils.dayKey(ts)
        val current = checkInDao.get(key)
        if (current == null) {
            checkInDao.upsert(CheckInEntity(date = key, firstAt = ts, activities = tag, count = 1))
        } else {
            val tags = current.activities.split(",").filter { it.isNotBlank() }.toMutableSet()
            if (tags.add(tag)) {
                checkInDao.upsert(current.copy(activities = tags.joinToString(","), count = tags.size))
            }
        }
    }

    suspend fun addTodo(title: String) {
        val clean = title.trim()
        if (clean.isBlank()) return
        todoDao.insert(TodoEntity(title = clean, createdAt = System.currentTimeMillis()))
    }

    suspend fun setTodoDone(todo: TodoEntity, done: Boolean) {
        if (done && !todo.done) markActivity(ActivityTags.TODO)
        todoDao.update(todo.copy(done = done, doneAt = if (done) System.currentTimeMillis() else null))
    }

    suspend fun deleteTodo(todo: TodoEntity) {
        todoDao.delete(todo)
    }

    suspend fun recordFocus(mode: String, plannedMinutes: Int, startedAt: Long, endedAt: Long, completed: Boolean) {
        focusDao.insert(
            FocusSessionEntity(
                mode = mode,
                plannedMinutes = plannedMinutes,
                startedAt = startedAt,
                endedAt = endedAt,
                completed = completed,
            )
        )
        if (completed && mode == "FOCUS") markActivity(ActivityTags.POMODORO, endedAt)
    }

    suspend fun completedFocusToday(): Int {
        val key = DateUtils.dayKey()
        return focusDao.getAll().count { it.completed && it.mode == "FOCUS" && DateUtils.dayKey(it.endedAt) == key }
    }

    suspend fun checkedToday(): Boolean = checkInDao.get(DateUtils.dayKey()) != null

    suspend fun todayActivities(): List<String> {
        val c = checkInDao.get(DateUtils.dayKey()) ?: return emptyList()
        return c.activities.split(",").filter { it.isNotBlank() }
    }
}
