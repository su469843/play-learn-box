package xyz.doaluan.pomodoro

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import xyz.doaluan.data.repo.DisciplineRepository

enum class PomodoroMode(val label: String, val minutes: Int, val isFocus: Boolean) {
    FOCUS("专注", 25, true),
    SHORT_BREAK("短休", 5, false),
    LONG_BREAK("长休", 15, false),
}

data class PomodoroState(
    val mode: PomodoroMode = PomodoroMode.FOCUS,
    val totalSeconds: Int = PomodoroMode.FOCUS.minutes * 60,
    val remainingSeconds: Int = PomodoroMode.FOCUS.minutes * 60,
    val running: Boolean = false,
    val completedToday: Int = 0,
    val justFinished: Boolean = false,
)

class PomodoroController(
    private val discipline: DisciplineRepository,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow(PomodoroState())
    val state: StateFlow<PomodoroState> = _state

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events

    private var job: Job? = null
    private var endAt = 0L
    private var startedAt = 0L

    init {
        refreshToday()
    }

    fun refreshToday() {
        scope.launch {
            val count = runCatching { discipline.completedFocusToday() }.getOrDefault(0)
            _state.value = _state.value.copy(completedToday = count)
        }
    }

    fun selectMode(mode: PomodoroMode) {
        if (_state.value.running) return
        job?.cancel()
        _state.value = _state.value.copy(
            mode = mode,
            totalSeconds = mode.minutes * 60,
            remainingSeconds = mode.minutes * 60,
            running = false,
            justFinished = false,
        )
    }

    fun toggle() {
        if (_state.value.running) pause() else start()
    }

    private fun start() {
        val s = _state.value
        if (s.running) return
        val remaining = if (s.remainingSeconds <= 0) s.totalSeconds else s.remainingSeconds
        if (s.remainingSeconds <= 0 || s.remainingSeconds == s.totalSeconds) {
            startedAt = System.currentTimeMillis()
        }
        endAt = System.currentTimeMillis() + remaining * 1000L
        _state.value = s.copy(remainingSeconds = remaining, running = true, justFinished = false)
        job?.cancel()
        job = scope.launch {
            while (true) {
                val cur = _state.value
                if (!cur.running) break
                val left = ((endAt - System.currentTimeMillis() + 999) / 1000).toInt().coerceAtLeast(0)
                if (left != cur.remainingSeconds) {
                    _state.value = cur.copy(remainingSeconds = left)
                }
                if (left <= 0) {
                    finish()
                    break
                }
                delay(200)
            }
        }
    }

    private fun pause() {
        job?.cancel()
        val cur = _state.value
        val left = ((endAt - System.currentTimeMillis() + 999) / 1000).toInt().coerceAtLeast(0)
        _state.value = cur.copy(running = false, remainingSeconds = left)
    }

    private fun finish() {
        val cur = _state.value
        job?.cancel()
        val mode = cur.mode
        val now = System.currentTimeMillis()
        _state.value = cur.copy(running = false, remainingSeconds = 0, justFinished = true)
        scope.launch {
            runCatching {
                discipline.recordFocus(
                    mode = mode.name,
                    plannedMinutes = mode.minutes,
                    startedAt = startedAt.takeIf { it > 0 } ?: (now - mode.minutes * 60_000L),
                    endedAt = now,
                    completed = true,
                )
            }
            refreshToday()
            _events.tryEmit(if (mode.isFocus) "专注完成，休息一下吧" else "休息结束，继续加油")
        }
    }

    fun reset() {
        job?.cancel()
        val cur = _state.value
        _state.value = cur.copy(running = false, remainingSeconds = cur.totalSeconds, justFinished = false)
    }

    fun consumeFinished() {
        if (_state.value.justFinished) {
            _state.value = _state.value.copy(justFinished = false)
        }
    }
}
