package xyz.doaluan.ui.quiz

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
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
import xyz.doaluan.data.model.BookEntity
import xyz.doaluan.data.model.BookKinds
import xyz.doaluan.data.model.MemoryEntryEntity
import xyz.doaluan.data.model.OcrItem
import xyz.doaluan.data.model.QuestionTemplates
import xyz.doaluan.data.model.QuizQuestionEntity
import xyz.doaluan.data.model.QuizSessionEntity
import xyz.doaluan.data.model.Subjects
import xyz.doaluan.di.AppContainer
import xyz.doaluan.ui.appContainer
import xyz.doaluan.ui.components.ErrorBanner
import xyz.doaluan.ui.components.LoadingState
import xyz.doaluan.ui.components.MarkdownText
import xyz.doaluan.ui.components.NoticeBanner
import xyz.doaluan.ui.components.PrimaryButton
import xyz.doaluan.ui.components.SecondaryButton
import xyz.doaluan.ui.components.SectionLabel
import xyz.doaluan.ui.components.Tag
import xyz.doaluan.ui.components.TagTone
import xyz.doaluan.ui.components.ToolCard
import xyz.doaluan.ui.components.ToolScreen
import xyz.doaluan.ui.components.ToolTopBar
import xyz.doaluan.ui.theme.ToolTheme
import xyz.doaluan.util.DateUtils

data class QuizReportUiState(
    val loading: Boolean = true,
    val session: QuizSessionEntity? = null,
    val questions: List<QuizQuestionEntity> = emptyList(),
    val report: MemoryEntryEntity? = null,
    val mistakeBooks: List<BookEntity> = emptyList(),
)

class QuizReportViewModel(
    private val container: AppContainer,
    savedState: SavedStateHandle,
) : ViewModel() {
    private val sessionId: Long = savedState.get<Long>("sessionId") ?: 0L
    private val _state = MutableStateFlow(QuizReportUiState())
    val state: StateFlow<QuizReportUiState> = _state

    init {
        viewModelScope.launch {
            container.quizRepository.observeSession(sessionId).collect { session ->
                _state.update { it.copy(session = session) }
                val reportId = session?.reportId
                if (reportId != null) {
                    val report = container.quizRepository.getMemoryById(reportId)
                    _state.update { it.copy(report = report, loading = false) }
                } else {
                    _state.update { it.copy(loading = false) }
                }
            }
        }
        viewModelScope.launch {
            container.quizRepository.observeQuestions(sessionId).collect { questions ->
                _state.update { it.copy(questions = questions) }
            }
        }
        viewModelScope.launch {
            container.bookRepository.mistakeBooks.collect { books ->
                _state.update { it.copy(mistakeBooks = books) }
            }
        }
    }

    suspend fun addWrongTo(bookIds: List<Long>): Int {
        val wrong = _state.value.questions.filter { it.correct != true }
        val entries = wrong.map { q ->
            val item = q.sourceItemId?.let { container.bookRepository.getItem(it) }
            if (item != null) OcrItem(item.term, item.meaning, item.hint) else OcrItem(q.stem, q.answer, q.explanation)
        }
        return container.bookRepository.addToBooks(bookIds, entries)
    }
}

@Composable
fun QuizReportScreen(onBack: () -> Unit) {
    val vm: QuizReportViewModel = viewModel(factory = viewModelFactory {
        initializer { QuizReportViewModel(appContainer(), createSavedStateHandle()) }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    val c = ToolTheme.colors
    val scope = rememberCoroutineScope()
    var selectedBooks by remember { mutableStateOf(setOf<Long>()) }
    var adding by remember { mutableStateOf(false) }
    var addedMessage by remember { mutableStateOf<String?>(null) }
    var addError by remember { mutableStateOf<String?>(null) }

    ToolScreen {
        ToolTopBar(title = "检验报告", subtitle = state.session?.bookName, onBack = onBack)
        if (state.loading) {
            LoadingState("加载报告…", Modifier.padding(20.dp))
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                val total = state.questions.size
                val right = state.questions.count { it.correct == true }
                val wrong = state.questions.filter { it.correct != true }

                ToolCard(padding = 18.dp) {
                    Text(state.session?.bookName ?: "检验", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("$right", style = MaterialTheme.typography.displaySmall, color = c.textPrimary)
                        Text(
                            " / $total 正确",
                            style = MaterialTheme.typography.titleMedium,
                            color = c.textSecondary,
                            modifier = Modifier.padding(start = 6.dp, top = 8.dp),
                        )
                        Spacer(Modifier.weight(1f))
                        val pct = if (total > 0) right * 100 / total else 0
                        Tag("正确率 $pct%", tone = if (pct >= 80) TagTone.ACCENT else TagTone.WARN)
                    }
                    state.session?.let { s ->
                        Text(
                            DateUtils.formatDateTime(if (s.finishedAt > 0) s.finishedAt else s.startedAt),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textTertiary,
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                SectionLabel("作答回顾")
                if (wrong.isEmpty()) {
                    NoticeBanner("全部答对，漂亮！", background = c.accentContainer, contentColor = c.onAccentContainer)
                } else {
                    wrong.forEach { q ->
                        ToolCard(padding = 14.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Tag(QuestionTemplates.label(q.template))
                                Spacer(Modifier.weight(1f))
                                Tag("答错", tone = TagTone.DANGER)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("${q.orderIndex + 1}. ${q.stem}", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                            Spacer(Modifier.height(6.dp))
                            Text("你的作答：${q.userAnswer.ifBlank { "（未作答）" }}", style = MaterialTheme.typography.bodyMedium, color = c.error)
                            Text("正确答案：${q.answer}", style = MaterialTheme.typography.bodyMedium, color = c.accent)
                            if (q.explanation.isNotBlank()) {
                                Text("解析：${q.explanation}", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }

                Spacer(Modifier.height(10.dp))
                SectionLabel("AI 分析报告")
                ToolCard(padding = 18.dp) {
                    val report = state.report
                    if (report == null) {
                        NoticeBanner("这次没有找到报告内容。")
                    } else {
                        Text(report.title, style = MaterialTheme.typography.labelMedium, color = c.textTertiary)
                        Spacer(Modifier.height(8.dp))
                        MarkdownText(report.content)
                        Spacer(Modifier.height(10.dp))
                        NoticeBanner("报告已保存到「全局记忆」，下一次 AI 出题会自动参考。")
                    }
                }

                if (wrong.isNotEmpty() && state.mistakeBooks.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    SectionLabel("把错题加入错题本（可多选）")
                    ToolCard(padding = 8.dp) {
                        state.mistakeBooks.forEach { book ->
                            val checked = book.id in selectedBooks
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = !adding) {
                                        selectedBooks = if (checked) selectedBooks - book.id else selectedBooks + book.id
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { on -> selectedBooks = if (on) selectedBooks + book.id else selectedBooks - book.id },
                                    enabled = !adding,
                                    colors = CheckboxDefaults.colors(checkedColor = c.accent, uncheckedColor = c.border),
                                )
                                Column(Modifier.weight(1f).padding(start = 6.dp)) {
                                    Text(book.name, style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
                                    Text(
                                        "${Subjects.label(book.subject)} · ${if (book.kind == BookKinds.MISTAKE_BOOK) "错题本" else "词库"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                    if (addError != null) {
                        Spacer(Modifier.height(8.dp))
                        ErrorBanner(addError ?: "")
                    }
                    if (addedMessage != null) {
                        Spacer(Modifier.height(8.dp))
                        NoticeBanner(addedMessage ?: "", background = c.accentContainer, contentColor = c.onAccentContainer)
                    }
                    Spacer(Modifier.height(10.dp))
                    PrimaryButton(
                        text = "加入所选错题本（${selectedBooks.size}）",
                        onClick = {
                            if (selectedBooks.isEmpty() || adding) return@PrimaryButton
                            adding = true
                            addError = null
                            addedMessage = null
                            scope.launch {
                                try {
                                    val n = vm.addWrongTo(selectedBooks.toList())
                                    addedMessage = "已加入 $n 条错题（重复的会自动跳过）"
                                } catch (e: Exception) {
                                    addError = e.message ?: "加入失败"
                                }
                                adding = false
                            }
                        },
                        enabled = selectedBooks.isNotEmpty() && !adding,
                        loading = adding,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(Modifier.height(16.dp))
                SecondaryButton("完成", onBack, Modifier.fillMaxWidth())
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
