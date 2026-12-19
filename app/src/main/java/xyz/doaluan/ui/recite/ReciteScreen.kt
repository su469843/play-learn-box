package xyz.doaluan.ui.recite

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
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
import xyz.doaluan.data.model.ReviewStateEntity
import xyz.doaluan.data.model.Subjects
import xyz.doaluan.data.model.WordItemEntity
import xyz.doaluan.di.AppContainer
import xyz.doaluan.ui.LocalAppContainer
import xyz.doaluan.ui.appContainer
import xyz.doaluan.ui.components.EmptyState
import xyz.doaluan.ui.components.ErrorBanner
import xyz.doaluan.ui.components.LoadingState
import xyz.doaluan.ui.components.NoticeBanner
import xyz.doaluan.ui.components.PrimaryButton
import xyz.doaluan.ui.components.SecondaryButton
import xyz.doaluan.ui.components.Tag
import xyz.doaluan.ui.components.TagTone
import xyz.doaluan.ui.components.ToolCard
import xyz.doaluan.ui.components.ToolScreen
import xyz.doaluan.ui.components.ToolTopBar
import xyz.doaluan.ui.icons.ToolIcons
import xyz.doaluan.ui.theme.ToolTheme
import xyz.doaluan.util.DateUtils

data class ReciteCard(
    val item: WordItemEntity,
    val bookName: String,
    val subject: String,
    val state: ReviewStateEntity?,
)

data class ReciteUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val blank: Boolean = false,
    val bankId: Long = 0L,
    val bankName: String = "",
    val queue: List<ReciteCard> = emptyList(),
    val index: Int = 0,
    val flipped: Boolean = false,
    val remembered: Int = 0,
    val forgotten: Int = 0,
    val done: Boolean = false,
    val nextDueHint: String? = null,
)

class ReciteViewModel(
    private val container: AppContainer,
    savedState: SavedStateHandle,
) : ViewModel() {
    private val bankId: Long = savedState.get<Long>("bankId") ?: -1L
    private val _state = MutableStateFlow(ReciteUiState(bankId = bankId))
    val state: StateFlow<ReciteUiState> = _state
    private var marking = false

    init {
        load(false)
    }

    private fun load(allOfBank: Boolean) {
        viewModelScope.launch {
            try {
                val now = System.currentTimeMillis()
                val books = container.bookRepository.getAllBooks().associateBy { it.id }
                val items = container.bookRepository.getAllItems().associateBy { it.id }
                val states = container.studyRepository.getAllReviewStates().associateBy { it.itemId }
                val cards: List<ReciteCard> = if (bankId > 0) {
                    val book = books[bankId]
                    val bookItems = items.values.filter { it.bookId == bankId && it.term.isNotBlank() }
                    if (allOfBank) {
                        bookItems.map { ReciteCard(it, book?.name ?: "", book?.subject ?: Subjects.OTHER, states[it.id]) }
                    } else {
                        val due = bookItems.filter { item -> states[item.id]?.let { it.dueAt <= now } == true }
                            .sortedBy { states[it.id]?.dueAt ?: 0L }
                        val fresh = bookItems.filter { states[it.id] == null }
                        (due + fresh).map { ReciteCard(it, book?.name ?: "", book?.subject ?: Subjects.OTHER, states[it.id]) }
                    }
                } else {
                    states.values.filter { it.dueAt <= now }.sortedBy { it.dueAt }.mapNotNull { st ->
                        items[st.itemId]?.let { item ->
                            val book = books[item.bookId]
                            ReciteCard(item, book?.name ?: "", book?.subject ?: Subjects.OTHER, st)
                        }
                    }
                }
                _state.update {
                    it.copy(
                        loading = false,
                        bankName = if (bankId > 0) books[bankId]?.name ?: "背单词" else "今日待复习",
                        queue = cards,
                        blank = cards.isEmpty(),
                        index = 0,
                        flipped = false,
                        remembered = 0,
                        forgotten = 0,
                        done = false,
                        nextDueHint = null,
                        error = null,
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.message ?: "加载失败") }
            }
        }
    }

    fun flip() = _state.update { it.copy(flipped = !it.flipped) }

    fun replay() {
        val card = _state.value.queue.getOrNull(_state.value.index) ?: return
        val lang = if (card.subject == Subjects.ENGLISH) "en" else "zh"
        container.ttsManager.speak(card.item.term, lang)
    }

    fun mark(remembered: Boolean) {
        val s = _state.value
        if (!s.flipped || marking) return
        val card = s.queue.getOrNull(s.index) ?: return
        marking = true
        viewModelScope.launch {
            val next = runCatching { container.studyRepository.markRecited(card.item.id, remembered) }.getOrNull()
            val idx = s.index + 1
            val done = idx >= s.queue.size
            _state.update {
                it.copy(
                    remembered = it.remembered + if (remembered) 1 else 0,
                    forgotten = it.forgotten + if (remembered) 0 else 1,
                    index = idx,
                    flipped = false,
                    done = done,
                    nextDueHint = if (done) next?.let { st -> DateUtils.dueLabel(st.dueAt) } else it.nextDueHint,
                )
            }
            marking = false
        }
    }

    fun reviewAllAgain() {
        _state.update { it.copy(loading = true, error = null) }
        load(true)
    }

    override fun onCleared() {
        super.onCleared()
        runCatching { container.ttsManager.stop() }
    }
}

@Composable
fun ReciteScreen(onExit: () -> Unit) {
    val container = LocalAppContainer.current
    val vm: ReciteViewModel = viewModel(factory = viewModelFactory {
        initializer { ReciteViewModel(appContainer(), createSavedStateHandle()) }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    val speaking by container.ttsManager.speaking.collectAsStateWithLifecycle()
    val c = ToolTheme.colors

    ToolScreen {
        ToolTopBar(
            title = state.bankName.ifBlank { "背单词" },
            subtitle = if (state.bankId > 0) "背诵 · 艾宾浩斯间隔复习" else "到期的复习词条",
            onBack = onExit,
        )
        when {
            state.loading -> LoadingState("加载中…", Modifier.padding(20.dp))
            state.error != null && state.queue.isEmpty() -> Column(Modifier.padding(20.dp)) {
                ErrorBanner(state.error ?: "加载失败")
                Spacer(Modifier.height(12.dp))
                SecondaryButton("返回", onExit, Modifier.fillMaxWidth())
            }
            state.blank -> Column(Modifier.fillMaxSize()) {
                EmptyState(
                    icon = ToolIcons.CheckCircle,
                    title = "今天没有要背的词",
                    subtitle = if (state.bankId > 0) "新词和到期的复习都清空啦。想再巩固可以重新过一遍全部词条。" else "所有到期的复习都完成了，明天再来看看。",
                )
                if (state.bankId > 0) {
                    PrimaryButton("重新过一遍全部词条", onClick = vm::reviewAllAgain, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
                    Spacer(Modifier.height(10.dp))
                    SecondaryButton("返回", onClick = onExit, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
                }
            }
            state.done -> Column(
                Modifier.fillMaxSize().padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(40.dp))
                Icon(ToolIcons.CheckCircle, contentDescription = null, tint = c.accent, modifier = Modifier.size(56.dp))
                Spacer(Modifier.height(14.dp))
                Text("本轮完成", style = MaterialTheme.typography.headlineSmall, color = c.textPrimary)
                Spacer(Modifier.height(6.dp))
                Text("记住 ${state.remembered} 个 · 没记住 ${state.forgotten} 个", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                if (state.nextDueHint != null) {
                    Spacer(Modifier.height(10.dp))
                    NoticeBanner("按艾宾浩斯安排，下次复习时间：${state.nextDueHint}。", background = c.accentContainer, contentColor = c.onAccentContainer)
                }
                Spacer(Modifier.height(20.dp))
                PrimaryButton("完成", onClick = onExit, modifier = Modifier.fillMaxWidth())
            }
            else -> Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${state.index + 1} / ${state.queue.size}", style = MaterialTheme.typography.labelLarge, color = c.textSecondary)
                    Spacer(Modifier.weight(1f))
                    Text("记住 ${state.remembered} · 没记住 ${state.forgotten}", style = MaterialTheme.typography.bodySmall, color = c.textTertiary)
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { if (state.queue.isEmpty()) 0f else state.index.toFloat() / state.queue.size },
                    modifier = Modifier.fillMaxWidth().height(3.dp),
                    color = c.accent,
                    trackColor = c.bgTertiary,
                )
                Spacer(Modifier.height(12.dp))
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    AnimatedContent(
                        targetState = state.index,
                        transitionSpec = {
                            (fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 10 }) togetherWith
                                (fadeOut(tween(140)) + slideOutHorizontally(tween(140)) { -it / 10 })
                        },
                        label = "reciteCard",
                    ) { idx ->
                        val card = state.queue.getOrNull(idx)
                        if (card != null) {
                            FlashCard(card = card, flipped = state.flipped, speaking = speaking, onSpeak = vm::replay)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (!state.flipped) {
                    PrimaryButton("显示释义", onClick = vm::flip, modifier = Modifier.fillMaxWidth())
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PrimaryButton("我记住了", onClick = { vm.mark(true) }, modifier = Modifier.weight(1f))
                        SecondaryButton("没记住", onClick = { vm.mark(false) }, modifier = Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun FlashCard(card: ReciteCard, flipped: Boolean, speaking: Boolean, onSpeak: () -> Unit) {
    val c = ToolTheme.colors
    ToolCard(modifier = Modifier.fillMaxWidth().fillMaxHeight(), padding = 20.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Tag(if (card.state == null) "新词" else "复习", tone = if (card.state == null) TagTone.ACCENT else TagTone.WARN)
            Spacer(Modifier.width(8.dp))
            Text(card.bookName, style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.weight(1f))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                card.item.term,
                style = MaterialTheme.typography.displaySmall,
                color = c.textPrimary,
                textAlign = TextAlign.Center,
            )
            if (card.item.hint.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(card.item.hint, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(14.dp))
            Box(
                Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(if (speaking) c.accentContainer else c.bgSecondary)
                    .clickable(onClick = onSpeak),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    ToolIcons.Wave,
                    contentDescription = "朗读",
                    tint = if (speaking) c.onAccentContainer else c.textPrimary,
                )
            }
            AnimatedVisibility(
                visible = flipped,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = c.divider)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        card.item.meaning.ifBlank { "（没有释义）" },
                        style = MaterialTheme.typography.titleLarge,
                        color = c.accent,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        Spacer(Modifier.weight(1f))
        if (!flipped) {
            Text(
                "先想一想它的意思，再点「显示释义」",
                style = MaterialTheme.typography.bodySmall,
                color = c.textTertiary,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}
