package xyz.doaluan.ui.discipline

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import xyz.doaluan.data.model.FocusSessionEntity
import xyz.doaluan.data.model.TodoEntity
import xyz.doaluan.di.AppContainer
import xyz.doaluan.pomodoro.PomodoroMode
import xyz.doaluan.pomodoro.PomodoroState
import xyz.doaluan.ui.appContainer
import xyz.doaluan.ui.components.EmptyState
import xyz.doaluan.ui.components.NoticeBanner
import xyz.doaluan.ui.components.PillChip
import xyz.doaluan.ui.components.PrimaryButton
import xyz.doaluan.ui.components.SecondaryButton
import xyz.doaluan.ui.components.SectionLabel
import xyz.doaluan.ui.components.ToolCard
import xyz.doaluan.ui.components.ToolScreen
import xyz.doaluan.ui.components.ToolTextField
import xyz.doaluan.ui.components.ToolTopBar
import xyz.doaluan.ui.components.formatClock
import xyz.doaluan.ui.growth.ConfettiBurst
import xyz.doaluan.ui.icons.ToolIcons
import xyz.doaluan.ui.theme.ToolTheme
import kotlin.math.cos
import kotlin.math.sin

data class DisciplineUiState(
    val pomodoro: PomodoroState = PomodoroState(),
    val todos: List<TodoEntity> = emptyList(),
    val focusSessions: List<FocusSessionEntity> = emptyList(),
)

class DisciplineViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(DisciplineUiState())
    val state: StateFlow<DisciplineUiState> = _state

    init {
        viewModelScope.launch {
            container.pomodoroController.state.collect { p -> _state.update { it.copy(pomodoro = p) } }
        }
        viewModelScope.launch {
            container.disciplineRepository.todos.collect { list -> _state.update { it.copy(todos = list) } }
        }
        viewModelScope.launch {
            container.disciplineRepository.focusSessions.collect { list -> _state.update { it.copy(focusSessions = list) } }
        }
    }

    fun refresh() = container.pomodoroController.refreshToday()
    fun selectMode(mode: PomodoroMode) = container.pomodoroController.selectMode(mode)
    fun toggle() = container.pomodoroController.toggle()
    fun reset() = container.pomodoroController.reset()
    fun consumeFinished() = container.pomodoroController.consumeFinished()

    fun addTodo(title: String) {
        viewModelScope.launch { container.disciplineRepository.addTodo(title) }
    }

    fun setDone(todo: TodoEntity, done: Boolean) {
        viewModelScope.launch { container.disciplineRepository.setTodoDone(todo, done) }
    }

    fun delete(todo: TodoEntity) {
        viewModelScope.launch { container.disciplineRepository.deleteTodo(todo) }
    }
}

@Composable
fun DisciplineScreen() {
    val vm: DisciplineViewModel = viewModel(factory = viewModelFactory {
        initializer { DisciplineViewModel(appContainer()) }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    var tab by remember { mutableStateOf(0) }
    val pending = state.todos.count { !it.done }

    ToolScreen {
        ToolTopBar(title = "自律", subtitle = "番茄钟 · 待办清单 · 打卡")
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                PillChip("番茄钟", tab == 0, { tab = 0 })
                PillChip(if (pending > 0) "待办清单（$pending）" else "待办清单", tab == 1, { tab = 1 })
            }
            if (tab == 0) {
                PomodoroTab(state.pomodoro, vm)
            } else {
                TodoTab(state.todos, vm)
            }
        }
    }
}

@Composable
private fun PomodoroTab(p: PomodoroState, vm: DisciplineViewModel) {
    val c = ToolTheme.colors
    val transition = rememberInfiniteTransition(label = "ring")
    val breath by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.015f,
        animationSpec = infiniteRepeatable(animation = tween(1600, easing = FastOutSlowInEasing), repeatMode = RepeatMode.Reverse),
        label = "breath",
    )
    val scale = if (p.running) breath else 1f
    val progress = if (p.totalSeconds > 0) 1f - p.remainingSeconds.toFloat() / p.totalSeconds else 0f
    val animatedProgress by animateFloatAsState(progress.coerceIn(0f, 1f), animationSpec = tween(500), label = "progress")
    val trackColor = c.bgTertiary
    val accentColor = c.accent
    val dotColor = c.bg

    LaunchedEffect(p.justFinished) {
        if (p.justFinished) {
            delay(2600)
            vm.consumeFinished()
        }
    }

    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PomodoroMode.entries.forEach { mode ->
                PillChip(mode.label, p.mode == mode, { vm.selectMode(mode) }, enabled = !p.running)
            }
        }
        Spacer(Modifier.height(22.dp))
        Box(
            Modifier
                .size(270.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 14.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
                if (animatedProgress > 0.001f) {
                    drawArc(
                        color = accentColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                    val angleRad = Math.toRadians((-90f + 360f * animatedProgress).toDouble())
                    val radius = (size.width - stroke) / 2f
                    val cx = size.width / 2f + radius * cos(angleRad).toFloat()
                    val cy = size.height / 2f + radius * sin(angleRad).toFloat()
                    drawCircle(color = accentColor, radius = stroke * 0.62f, center = Offset(cx, cy))
                    drawCircle(color = dotColor, radius = stroke * 0.26f, center = Offset(cx, cy))
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AnimatedVisibility(
                    visible = p.justFinished,
                    enter = scaleIn(
                        initialScale = 0.5f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                    ),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(ToolIcons.CheckCircle, contentDescription = null, tint = c.accent, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("完成一轮！", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    }
                }
                if (p.justFinished) Spacer(Modifier.height(4.dp))
                Text(
                    formatClock(p.remainingSeconds),
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 52.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp),
                    color = c.textPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    if (p.mode.isFocus) "${p.mode.label}中" else "${p.mode.label}时间",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary,
                )
                Spacer(Modifier.height(2.dp))
                Text("今日已完成 ${p.completedToday} 个专注", style = MaterialTheme.typography.bodySmall, color = c.textTertiary)
            }
        }
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(
                text = if (p.running) "暂停" else if (p.mode.isFocus) "开始专注" else "开始休息",
                onClick = vm::toggle,
                modifier = Modifier.weight(1f),
                icon = if (p.running) ToolIcons.Pause else ToolIcons.Play,
            )
            SecondaryButton("重置", onClick = vm::reset, modifier = Modifier.weight(1f), icon = ToolIcons.Refresh)
        }
        Spacer(Modifier.height(14.dp))
        NoticeBanner("番茄工作法：专注 ${PomodoroMode.FOCUS.minutes} 分钟，短休 ${PomodoroMode.SHORT_BREAK.minutes} 分钟，长休 ${PomodoroMode.LONG_BREAK.minutes} 分钟。完成专注会自动记录打卡。")
        Spacer(Modifier.height(16.dp))
    }
    if (p.justFinished) {
        ConfettiBurst(Modifier.fillMaxSize())
    }
    }
}

@Composable
private fun TodoTab(todos: List<TodoEntity>, vm: DisciplineViewModel) {
    val c = ToolTheme.colors
    var input by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ToolTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = "添加一个待办，例如：背 20 个单词",
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (input.isBlank()) c.bgTertiary else c.primaryBtn)
                    .clickable(enabled = input.isNotBlank()) {
                        vm.addTodo(input)
                        input = ""
                        focusManager.clearFocus()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(ToolIcons.Plus, contentDescription = "添加待办", tint = if (input.isBlank()) c.textTertiary else c.onPrimaryBtn)
            }
        }
        Spacer(Modifier.height(14.dp))
        if (todos.isEmpty()) {
            EmptyState(
                icon = ToolIcons.Checklist,
                title = "还没有待办事项",
                subtitle = "把今天想完成的事写下来，做完之后划掉它。",
            )
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                val pending = todos.filter { !it.done }
                val done = todos.filter { it.done }
                pending.forEach { todo ->
                    TodoRow(todo, vm)
                    Spacer(Modifier.height(8.dp))
                }
                if (done.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    SectionLabel("已完成（${done.size}）")
                    done.forEach { todo ->
                        TodoRow(todo, vm)
                        Spacer(Modifier.height(8.dp))
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun TodoRow(todo: TodoEntity, vm: DisciplineViewModel) {
    val c = ToolTheme.colors
    val strike by animateFloatAsState(if (todo.done) 1f else 0f, animationSpec = tween(320), label = "strike")
    val checkScale by animateFloatAsState(
        if (todo.done) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "checkScale",
    )
    val textColor by animateColorAsState(if (todo.done) c.textTertiary else c.textPrimary, label = "todoColor")
    val bg by animateColorAsState(if (todo.done) c.bgSecondary else c.card, label = "todoBg")
    val strikeColor = c.textTertiary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, c.border, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (todo.done) c.accent else c.bg)
                .border(1.5.dp, if (todo.done) c.accent else c.border, RoundedCornerShape(8.dp))
                .clickable { vm.setDone(todo, !todo.done) },
            contentAlignment = Alignment.Center,
        ) {
            if (checkScale > 0.01f) {
                Icon(
                    ToolIcons.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer {
                            scaleX = checkScale
                            scaleY = checkScale
                        },
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            todo.title,
            style = MaterialTheme.typography.bodyLarge,
            color = textColor,
            modifier = Modifier
                .weight(1f)
                .drawWithContent {
                    drawContent()
                    if (strike > 0f) {
                        val y = size.height / 2f
                        drawLine(
                            color = strikeColor,
                            start = Offset(0f, y),
                            end = Offset(size.width * strike, y),
                            strokeWidth = 1.8.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                },
        )
        IconButton(onClick = { vm.delete(todo) }, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除待办", tint = c.textTertiary, modifier = Modifier.size(18.dp))
        }
    }
}
