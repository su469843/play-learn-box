package xyz.doaluan.ui.quiz

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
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
import xyz.doaluan.data.model.BookKinds
import xyz.doaluan.data.model.BookWithCount
import xyz.doaluan.data.model.QuestionDraft
import xyz.doaluan.data.model.QuestionTemplates
import xyz.doaluan.data.model.QuizSessionEntity
import xyz.doaluan.data.model.WordItemEntity
import xyz.doaluan.di.AppContainer
import xyz.doaluan.ui.appContainer
import xyz.doaluan.ui.components.ErrorBanner
import xyz.doaluan.ui.components.LoadingState
import xyz.doaluan.ui.components.NoticeBanner
import xyz.doaluan.ui.components.PillChip
import xyz.doaluan.ui.components.PrimaryButton
import xyz.doaluan.ui.components.SecondaryButton
import xyz.doaluan.ui.components.SectionLabel
import xyz.doaluan.ui.components.Tag
import xyz.doaluan.ui.components.TagTone
import xyz.doaluan.ui.components.ToolCard
import xyz.doaluan.ui.components.ToolScreen
import xyz.doaluan.ui.components.ToolTopBar
import xyz.doaluan.ui.icons.ToolIcons
import xyz.doaluan.ui.theme.ToolTheme
import xyz.doaluan.util.DateUtils

data class QuizHubUiState(
    val loaded: Boolean = false,
    val banks: List<BookWithCount> = emptyList(),
    val selectedBankId: Long? = null,
    val countOption: Int = 10,
    val templates: Set<String> = QuestionTemplates.all.map { it.first }.toSet(),
    val generating: Boolean = false,
    val error: String? = null,
    val sessionReady: Long? = null,
    val recentSessions: List<QuizSessionEntity> = emptyList(),
)

class QuizHubViewModel(private val container: AppContainer, savedState: SavedStateHandle) : ViewModel() {
    private val requestedBankId: Long = savedState.get<Long>("bankId") ?: -1L
    private val _state = MutableStateFlow(QuizHubUiState())
    val state: StateFlow<QuizHubUiState> = _state

    init {
        viewModelScope.launch {
            container.bookRepository.booksWithCount.collect { all ->
                val usable = all.filter { it.itemCount > 0 }
                    .sortedBy { if (it.book.kind == BookKinds.WORD_BANK) 0 else 1 }
                _state.update { st ->
                    val selected = st.selectedBankId?.takeIf { id -> usable.any { it.book.id == id } }
                        ?: requestedBankId.takeIf { id -> usable.any { it.book.id == id } }
                        ?: usable.firstOrNull()?.book?.id
                    st.copy(banks = usable, selectedBankId = selected, loaded = true)
                }
            }
        }
        viewModelScope.launch {
            container.quizRepository.observeRecentSessions().collect { sessions ->
                _state.update { it.copy(recentSessions = sessions) }
            }
        }
    }

    fun selectBank(id: Long) = _state.update { it.copy(selectedBankId = id, error = null) }
    fun setCount(count: Int) = _state.update { it.copy(countOption = count) }

    fun toggleTemplate(id: String) = _state.update { st ->
        val next = if (id in st.templates) st.templates - id else st.templates + id
        st.copy(templates = next, error = null)
    }

    fun generate() {
        val s = _state.value
        if (s.generating) return
        val bankId = s.selectedBankId ?: run {
            _state.update { it.copy(error = "先选择一个词库") }
            return
        }
        if (s.templates.isEmpty()) {
            _state.update { it.copy(error = "至少选一种出题方式") }
            return
        }
        _state.update { it.copy(generating = true, error = null) }
        viewModelScope.launch {
            var sessionId: Long? = null
            try {
                val book = container.bookRepository.getBook(bankId) ?: throw IllegalStateException("词库不存在")
                val items = container.bookRepository.getItems(bankId).filter { it.term.isNotBlank() && it.meaning.isNotBlank() }
                if (items.isEmpty()) throw IllegalStateException("这个词库还没有同时包含词条和释义的内容，先用 AI 识别或补全词条吧")
                sessionId = container.quizRepository.createSession(bankId, book.name)
                val memory = container.quizRepository.getAllMemory()
                val drafts = container.aiService.generateQuiz(book, items, s.countOption, s.templates.toList(), memory)
                val sourceIds = drafts.map { matchItemId(it, items) }
                container.quizRepository.saveQuestions(sessionId, drafts, sourceIds)
                _state.update { it.copy(generating = false, sessionReady = sessionId) }
            } catch (e: Exception) {
                sessionId?.let { runCatching { container.quizRepository.markGenerateFailed(it) } }
                _state.update { it.copy(generating = false, error = e.message ?: "出题失败") }
            }
        }
    }

    private fun matchItemId(draft: QuestionDraft, items: List<WordItemEntity>): Long? {
        if (draft.speak.isNotBlank()) {
            items.firstOrNull { it.term.trim().equals(draft.speak.trim(), ignoreCase = true) }?.let { return it.id }
        }
        items.firstOrNull {
            it.term.trim().equals(draft.answer.trim(), ignoreCase = true) ||
                it.meaning.trim().equals(draft.answer.trim(), ignoreCase = true)
        }?.let { return it.id }
        return items.firstOrNull { it.term.isNotBlank() && draft.stem.contains(it.term.trim(), ignoreCase = true) }?.id
    }

    fun consumeSessionReady() = _state.update { it.copy(sessionReady = null) }
    fun clearError() = _state.update { it.copy(error = null) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizHubScreen(
    onOpenSession: (Long) -> Unit,
    onOpenReport: (Long) -> Unit,
    onGoBanks: () -> Unit,
) {
    val vm: QuizHubViewModel = viewModel(factory = viewModelFactory {
        initializer { QuizHubViewModel(appContainer(), createSavedStateHandle()) }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    val c = ToolTheme.colors

    LaunchedEffect(state.sessionReady) {
        state.sessionReady?.let { id ->
            vm.consumeSessionReady()
            onOpenSession(id)
        }
    }

    ToolScreen {
        ToolTopBar(title = "检验", subtitle = "AI 出题 · 针对薄弱点")
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            if (!state.loaded) {
                LoadingState("加载词库…", Modifier.padding(top = 20.dp))
            } else if (state.banks.isEmpty()) {
                NoticeBanner("还没有可检验的词库。先去「词库」里拍张照片或手动建一个吧。")
                Spacer(Modifier.height(12.dp))
                PrimaryButton("去词库", onClick = onGoBanks, modifier = Modifier.fillMaxWidth())
            } else {
                SectionLabel("选择题库")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.banks.forEach { bank ->
                        PillChip(
                            text = "${bank.book.name}（${bank.itemCount}）",
                            selected = state.selectedBankId == bank.book.id,
                            onClick = { vm.selectBank(bank.book.id) },
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                SectionLabel("题目数量")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 20).forEach { n ->
                        PillChip("$n 题", state.countOption == n, { vm.setCount(n) })
                    }
                }
                Spacer(Modifier.height(14.dp))
                SectionLabel("出题方式（AI 会自由搭配、改造题目）")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuestionTemplates.all.forEach { (id, label) ->
                        PillChip(label, id in state.templates, { vm.toggleTemplate(id) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "每题由 AI 决定是「选择作答」还是「输入作答」，输入题支持语音作答。",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textTertiary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                if (state.error != null) {
                    Spacer(Modifier.height(12.dp))
                    ErrorBanner(state.error ?: "")
                }
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    text = if (state.generating) "AI 正在出题…" else "让 AI 出题",
                    onClick = vm::generate,
                    loading = state.generating,
                    enabled = state.selectedBankId != null && state.templates.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                    icon = ToolIcons.Sparkles,
                )
                Spacer(Modifier.height(10.dp))
                NoticeBanner("出题时会带上「全局记忆」里的历史分析报告，越用越懂你的薄弱点。答完后 AI 会生成详细分析报告。")
            }

            if (state.recentSessions.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                SectionLabel("最近检验")
                state.recentSessions.forEach { session ->
                    ToolCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            when (session.status) {
                                "DONE" -> onOpenReport(session.id)
                                "IN_PROGRESS" -> onOpenSession(session.id)
                                else -> Unit
                            }
                        },
                        padding = 14.dp,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    session.bookName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = c.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    DateUtils.friendlyDate(session.startedAt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textSecondary,
                                )
                            }
                            when (session.status) {
                                "DONE" -> Tag("${session.correctCount} / ${session.questionCount}", tone = TagTone.ACCENT)
                                "IN_PROGRESS" -> Tag("进行中", tone = TagTone.WARN)
                                "GENERATING" -> Tag("生成中", tone = TagTone.NEUTRAL)
                                else -> Tag("未完成", tone = TagTone.NEUTRAL)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
