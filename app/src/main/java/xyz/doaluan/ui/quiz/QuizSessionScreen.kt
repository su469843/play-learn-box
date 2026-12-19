package xyz.doaluan.ui.quiz

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import xyz.doaluan.ai.JudgeItem
import xyz.doaluan.data.model.BookEntity
import xyz.doaluan.data.model.JudgeTypes
import xyz.doaluan.data.model.QuestionTemplates
import xyz.doaluan.data.model.QuestionTypes
import xyz.doaluan.data.model.QuizQuestionEntity
import xyz.doaluan.data.model.QuizSessionEntity
import xyz.doaluan.data.model.Subjects
import xyz.doaluan.data.repo.QuizRepository
import xyz.doaluan.di.AppContainer
import xyz.doaluan.ui.LocalAppContainer
import xyz.doaluan.ui.appContainer
import xyz.doaluan.ui.components.ErrorBanner
import xyz.doaluan.ui.components.LoadingState
import xyz.doaluan.ui.components.NoticeBanner
import xyz.doaluan.ui.components.PrimaryButton
import xyz.doaluan.ui.components.SecondaryButton
import xyz.doaluan.ui.components.Tag
import xyz.doaluan.ui.components.ToolCard
import xyz.doaluan.ui.components.ToolScreen
import xyz.doaluan.ui.components.ToolTextField
import xyz.doaluan.ui.icons.ToolIcons
import xyz.doaluan.ui.theme.ToolTheme
import xyz.doaluan.util.DateUtils
import xyz.doaluan.util.TextUtils

data class QuizSessionUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val session: QuizSessionEntity? = null,
    val book: BookEntity? = null,
    val questions: List<QuizQuestionEntity> = emptyList(),
    val index: Int = 0,
    val selectedOption: String? = null,
    val inputText: String = "",
    val submitting: Boolean = false,
    val recording: Boolean = false,
    val transcribing: Boolean = false,
    val analyzing: Boolean = false,
    val analyzingError: String? = null,
    val finished: Boolean = false,
)

class QuizSessionViewModel(
    private val container: AppContainer,
    savedState: SavedStateHandle,
) : ViewModel() {
    private val sessionId: Long = savedState.get<Long>("sessionId") ?: 0L
    private val _state = MutableStateFlow(QuizSessionUiState())
    val state: StateFlow<QuizSessionUiState> = _state
    private val ambiguous = mutableListOf<Pair<Long, String>>()

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            try {
                val session = container.quizRepository.getSession(sessionId) ?: throw IllegalStateException("检验记录不存在")
                val book = container.bookRepository.getBook(session.bookId)
                val questions = container.quizRepository.getQuestions(sessionId)
                if (questions.isEmpty()) throw IllegalStateException("这次检验没有题目")
                val firstUnanswered = questions.indexOfFirst { it.correct == null }.let { if (it < 0) questions.size - 1 else it }
                _state.update { it.copy(loading = false, session = session, book = book, questions = questions, index = firstUnanswered) }
                playSpeakFor(firstUnanswered)
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.message ?: "加载失败") }
            }
        }
    }

    private fun ttsLang(): String = if (_state.value.book?.subject == Subjects.CHINESE) "zh" else "en"

    private fun playSpeakFor(index: Int) {
        val q = _state.value.questions.getOrNull(index) ?: return
        if (q.template == QuestionTemplates.LISTEN_TERM && q.speak.isNotBlank()) {
            container.ttsManager.speak(q.speak, ttsLang())
        }
    }

    fun replayAudio() {
        val q = _state.value.questions.getOrNull(_state.value.index) ?: return
        if (q.speak.isNotBlank()) container.ttsManager.speak(q.speak, ttsLang())
    }

    fun selectOption(option: String) = _state.update { it.copy(selectedOption = option, error = null) }
    fun setInputText(text: String) = _state.update { it.copy(inputText = text, error = null) }
    fun clearError() = _state.update { it.copy(error = null) }

    private fun gradeLocally(q: QuizQuestionEntity, answer: String): Pair<Boolean?, String> {
        if (q.type == QuestionTypes.CHOICE) {
            return (TextUtils.normalizeBasic(q.answer) == TextUtils.normalizeBasic(answer)) to JudgeTypes.LOCAL
        }
        return TextUtils.gradeInput(q.answer, answer) to JudgeTypes.LOCAL
    }

    fun submitAnswer() {
        val s = _state.value
        if (s.submitting || s.analyzing || s.finished) return
        val q = s.questions.getOrNull(s.index) ?: return
        val isChoice = q.type == QuestionTypes.CHOICE
        val answer = (if (isChoice) s.selectedOption else s.inputText)?.trim().orEmpty()
        if (answer.isBlank()) {
            _state.update { it.copy(error = if (isChoice) "先选一个选项" else "先输入或说出你的答案") }
            return
        }
        val (localVerdict, judgedBy) = gradeLocally(q, answer)
        val correct = localVerdict ?: false
        _state.update { it.copy(submitting = true, error = null) }
        viewModelScope.launch {
            runCatching { container.quizRepository.answerQuestion(q, answer, correct, judgedBy) }
            if (localVerdict == null) ambiguous.add(q.id to answer)
            val updated = s.questions.map {
                if (it.id == q.id) it.copy(userAnswer = answer, correct = correct, judgedBy = judgedBy) else it
            }
            val next = s.index + 1
            if (next >= updated.size) {
                _state.update { it.copy(questions = updated) }
                finishAll()
            } else {
                _state.update {
                    it.copy(questions = updated, index = next, selectedOption = null, inputText = "", submitting = false)
                }
                playSpeakFor(next)
            }
        }
    }

    fun retryAnalyze() {
        if (_state.value.analyzing) return
        finishAll()
    }

    private fun finishAll() {
        _state.update { it.copy(submitting = true, analyzing = true, analyzingError = null, error = null) }
        viewModelScope.launch {
            try {
                if (ambiguous.isNotEmpty()) {
                    try {
                        val qs = _state.value.questions.associateBy { it.id }
                        val requests = ambiguous.mapIndexed { i, (qid, ans) ->
                            val q = qs[qid]
                            JudgeItem(id = i, question = q?.stem ?: "", reference = q?.answer ?: "", studentAnswer = ans)
                        }
                        val verdicts = container.aiService.judgeInputs(requests)
                        val updated = _state.value.questions.toMutableList()
                        ambiguous.forEachIndexed { i, (qid, ans) ->
                            val verdict = verdicts[i] ?: return@forEachIndexed
                            val idx = updated.indexOfFirst { it.id == qid }
                            if (idx >= 0) {
                                val q = updated[idx]
                                runCatching { container.quizRepository.answerQuestion(q, ans, verdict, JudgeTypes.AI) }
                                updated[idx] = q.copy(correct = verdict, judgedBy = JudgeTypes.AI)
                            }
                        }
                        _state.update { it.copy(questions = updated) }
                    } catch (_: Exception) {
                        // AI 复核不可用：保留本地判定（按错处理）
                    }
                    ambiguous.clear()
                }
                container.quizRepository.finishSession(sessionId)
                val session = container.quizRepository.getSession(sessionId)
                val questions = container.quizRepository.getQuestions(sessionId)
                val book = container.bookRepository.getBook(session?.bookId ?: 0L)
                    ?: BookEntity(id = 0, name = session?.bookName ?: "检验", subject = Subjects.OTHER)
                val memory = container.quizRepository.getAllMemory()
                val reportContent = try {
                    container.aiService.analyzeReport(book, questions, memory)
                } catch (e: Exception) {
                    container.aiService.buildFallbackReport(book, questions) +
                        "\n\n> AI 分析失败（${e.message ?: "未知错误"}），以上是本地生成的简版报告。"
                }
                val title = "检验报告 · ${book.name} · ${DateUtils.formatDateTime(System.currentTimeMillis())}"
                container.quizRepository.saveReport(sessionId, title, reportContent, book.name)
                _state.update {
                    it.copy(
                        submitting = false,
                        analyzing = false,
                        finished = true,
                        session = container.quizRepository.getSession(sessionId) ?: it.session,
                        questions = questions,
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(submitting = false, analyzing = false, analyzingError = e.message ?: "分析失败，请重试") }
            }
        }
    }

    // ---------- 语音作答 ----------

    fun toggleRecording() {
        val s = _state.value
        if (s.transcribing || s.submitting || s.analyzing) return
        if (s.recording) stopRecordingAndTranscribe() else startRecording()
    }

    private fun startRecording() {
        try {
            container.ttsManager.stop()
            container.wavRecorder.start()
            _state.update { it.copy(recording = true, error = null) }
        } catch (e: Exception) {
            _state.update { it.copy(error = e.message ?: "无法开始录音") }
        }
    }

    private fun stopRecordingAndTranscribe() {
        val wav = container.wavRecorder.stop()
        _state.update { it.copy(recording = false) }
        if (wav == null || wav.durationMs < 400) {
            _state.update { it.copy(error = "说的话太短了，再试一次") }
            return
        }
        _state.update { it.copy(transcribing = true, error = null) }
        viewModelScope.launch {
            try {
                val q = _state.value.questions.getOrNull(_state.value.index)
                val lang = if (q?.template == QuestionTemplates.INPUT_TERM || q?.template == QuestionTemplates.LISTEN_TERM) "en" else "zh"
                val text = container.speechService.transcribe(wav, lang)
                _state.update {
                    it.copy(
                        transcribing = false,
                        inputText = if (text.isBlank()) it.inputText else text,
                        error = if (text.isBlank()) "没听清，再说一次试试" else null,
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(transcribing = false, error = e.message ?: "语音识别失败") }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        if (_state.value.recording) runCatching { container.wavRecorder.cancel() }
        runCatching { container.ttsManager.stop() }
    }
}

@Composable
fun QuizSessionScreen(onExit: () -> Unit, onReportReady: (Long) -> Unit) {
    val container = LocalAppContainer.current
    val vm: QuizSessionViewModel = viewModel(factory = viewModelFactory {
        initializer { QuizSessionViewModel(appContainer(), createSavedStateHandle()) }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    val speaking by container.ttsManager.speaking.collectAsStateWithLifecycle()
    val amplitude by container.wavRecorder.amplitude.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val micPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.toggleRecording()
    }

    LaunchedEffect(state.finished) {
        if (state.finished) {
            state.session?.id?.let { onReportReady(it) }
        }
    }

    ToolScreen {
        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                LoadingState("加载题目…")
            }
            state.analyzing -> AnalyzingContent(state = state, onRetry = vm::retryAnalyze, onExit = onExit)
            state.questions.isEmpty() -> Column(Modifier.fillMaxSize().padding(20.dp)) {
                ErrorBanner(state.error ?: "题目加载失败")
                Spacer(Modifier.height(16.dp))
                SecondaryButton("返回", onExit, Modifier.fillMaxWidth())
            }
            else -> QuizQuestionContent(
                state = state,
                speaking = speaking,
                amplitude = amplitude,
                vm = vm,
                onExit = onExit,
                onMicClick = {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                    if (granted) vm.toggleRecording() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
            )
        }
    }
}

@Composable
private fun AnalyzingContent(state: QuizSessionUiState, onRetry: () -> Unit, onExit: () -> Unit) {
    val c = ToolTheme.colors
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (state.analyzingError == null) {
                CircularProgressIndicator(color = c.accent, strokeWidth = 3.dp, modifier = Modifier.size(44.dp))
                Spacer(Modifier.height(20.dp))
                Text("AI 正在分析你的错题", style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
                Spacer(Modifier.height(6.dp))
                Text(
                    "正在生成详细分析报告，需要一点时间，请稍候…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "报告会保存到全局记忆，下一次出题会参考它。",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textTertiary,
                    textAlign = TextAlign.Center,
                )
            } else {
                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = c.error, modifier = Modifier.size(40.dp))
                Spacer(Modifier.height(12.dp))
                Text("生成报告失败", style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
                Spacer(Modifier.height(10.dp))
                NoticeBanner(state.analyzingError ?: "", background = c.errorContainer, contentColor = c.error)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton("重试", onClick = onRetry, modifier = Modifier.weight(1f))
                    SecondaryButton("返回", onClick = onExit, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

private fun inputPlaceholder(template: String): String = when (template) {
    QuestionTemplates.INPUT_MEANING -> "输入中文释义"
    QuestionTemplates.INPUT_TERM, QuestionTemplates.LISTEN_TERM -> "输入英文单词"
    else -> "输入你的答案"
}

@Composable
private fun MicButton(recording: Boolean, transcribing: Boolean, amplitude: Float, onClick: () -> Unit) {
    val c = ToolTheme.colors
    val targetScale = if (recording) 1f + amplitude.coerceIn(0f, 1f) * 0.18f else 1f
    val scale by animateFloatAsState(targetValue = targetScale, label = "micScale")
    Box(
        modifier = Modifier
            .size(52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(if (recording) c.error else c.bgSecondary)
            .clickable(enabled = !transcribing, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (transcribing) {
            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = c.accent, strokeWidth = 2.dp)
        } else {
            Icon(Icons.Rounded.Mic, contentDescription = if (recording) "停止录音" else "语音作答", tint = if (recording) Color.White else c.textPrimary)
        }
    }
}

@Composable
private fun QuizQuestionContent(
    state: QuizSessionUiState,
    speaking: Boolean,
    amplitude: Float,
    vm: QuizSessionViewModel,
    onExit: () -> Unit,
    onMicClick: () -> Unit,
) {
    val c = ToolTheme.colors
    val q = state.questions.getOrNull(state.index) ?: return
    val options = remember(q.optionsJson) { QuizRepository.optionsOf(q) }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onExit) {
                Icon(Icons.Rounded.Close, contentDescription = "退出检验", tint = c.textPrimary)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    state.book?.name ?: state.session?.bookName ?: "检验",
                    style = MaterialTheme.typography.titleMedium,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text("第 ${state.index + 1} / ${state.questions.size} 题", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
            }
            Tag(QuestionTemplates.label(q.template), modifier = Modifier.padding(end = 10.dp))
        }
        LinearProgressIndicator(
            progress = { (state.index + 1f) / state.questions.size },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(3.dp),
            color = c.accent,
            trackColor = c.bgTertiary,
        )
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            ToolCard(padding = 18.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (q.type == QuestionTypes.CHOICE) "选择作答" else "输入作答",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.textTertiary,
                    )
                    Spacer(Modifier.weight(1f))
                    if (q.template == QuestionTemplates.LISTEN_TERM) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (speaking) c.accentContainer else c.bgSecondary)
                                .clickable { vm.replayAudio() }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                ToolIcons.Wave,
                                contentDescription = null,
                                tint = if (speaking) c.onAccentContainer else c.textPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("再听一遍", style = MaterialTheme.typography.labelMedium, color = if (speaking) c.onAccentContainer else c.textPrimary)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(q.stem, style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
            }
            Spacer(Modifier.height(14.dp))
            if (q.type == QuestionTypes.CHOICE) {
                options.forEach { option ->
                    val selected = state.selectedOption == option
                    ToolCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { vm.selectOption(option) },
                        borderColor = if (selected) c.accent else c.border,
                        padding = 14.dp,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) c.accent else c.bgSecondary),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) Box(Modifier.size(8.dp).clip(CircleShape).background(Color.White))
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(option, style = MaterialTheme.typography.bodyLarge, color = c.textPrimary)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            } else {
                ToolCard(padding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ToolTextField(
                            value = state.inputText,
                            onValueChange = vm::setInputText,
                            placeholder = inputPlaceholder(q.template),
                            modifier = Modifier.weight(1f),
                            enabled = !state.transcribing,
                        )
                        Spacer(Modifier.width(10.dp))
                        MicButton(recording = state.recording, transcribing = state.transcribing, amplitude = amplitude, onClick = onMicClick)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        when {
                            state.transcribing -> "正在识别你说的话…"
                            state.recording -> "正在录音，再点一下麦克风结束"
                            else -> "可以直接打字，也可以点麦克风用语音回答"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.recording) c.accent else c.textSecondary,
                    )
                }
            }
            if (state.error != null) {
                Spacer(Modifier.height(12.dp))
                NoticeBanner(state.error ?: "", background = c.warningContainer, contentColor = c.warning)
            }
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                text = if (state.index + 1 >= state.questions.size) "提交并生成分析报告" else "提交答案",
                onClick = vm::submitAnswer,
                loading = state.submitting,
                enabled = !state.recording && !state.transcribing,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
