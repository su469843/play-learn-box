package xyz.doaluan.ui.dictation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import xyz.doaluan.data.model.SessionModes
import xyz.doaluan.data.model.Subjects
import xyz.doaluan.di.AppContainer
import xyz.doaluan.ui.appContainer
import xyz.doaluan.ui.components.NoticeBanner
import xyz.doaluan.ui.components.PillChip
import xyz.doaluan.ui.components.PrimaryButton
import xyz.doaluan.ui.components.SectionLabel
import xyz.doaluan.ui.components.Tag
import xyz.doaluan.ui.components.TagTone
import xyz.doaluan.ui.components.ToolCard
import xyz.doaluan.ui.components.ToolScreen
import xyz.doaluan.ui.components.ToolTopBar
import xyz.doaluan.ui.components.LoadingState
import xyz.doaluan.ui.theme.ToolTheme

data class DictationSetupUiState(
    val loading: Boolean = true,
    val book: BookEntity? = null,
    val itemCount: Int = 0,
    val mode: String = SessionModes.PAPER,
    val countOption: Int = 0,
    val shuffle: Boolean = true,
)

class DictationSetupViewModel(container: AppContainer, savedState: SavedStateHandle) : ViewModel() {
    private val bankId: Long = savedState.get<Long>("bankId") ?: 0L
    private val _state = MutableStateFlow(DictationSetupUiState())
    val state: StateFlow<DictationSetupUiState> = _state

    init {
        viewModelScope.launch {
            val book = container.bookRepository.getBook(bankId)
            val count = container.bookRepository.getItems(bankId).count { it.term.isNotBlank() }
            _state.update { it.copy(loading = false, book = book, itemCount = count) }
        }
    }

    fun setMode(mode: String) = _state.update { it.copy(mode = mode) }
    fun setCount(count: Int) = _state.update { it.copy(countOption = count) }
    fun setShuffle(shuffle: Boolean) = _state.update { it.copy(shuffle = shuffle) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DictationSetupScreen(onBack: () -> Unit, onStart: (bankId: Long, mode: String, count: Int, shuffle: Boolean) -> Unit) {
    val vm: DictationSetupViewModel = viewModel(factory = viewModelFactory {
        initializer { DictationSetupViewModel(appContainer(), createSavedStateHandle()) }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    val c = ToolTheme.colors
    ToolScreen {
        ToolTopBar(
            title = "听写设置",
            subtitle = state.book?.let { "${Subjects.label(it.subject)} · ${it.name}" },
            onBack = onBack,
        )
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            if (state.loading) {
                LoadingState("加载词库…", Modifier.padding(top = 24.dp))
            } else {
                SectionLabel("作答方式")
                ModeOptionCard(
                    title = "本子上写",
                    subtitle = "推荐：App 朗读题目，你在本子上写，然后自己核对答案批改对错。",
                    selected = state.mode == SessionModes.PAPER,
                    tag = "推荐",
                    onClick = { vm.setMode(SessionModes.PAPER) },
                )
                Spacer(Modifier.height(8.dp))
                ModeOptionCard(
                    title = "屏幕手写",
                    subtitle = "实验性：在屏幕上手写，横屏竖屏都支持。先本地识别对比，不像的交给 AI 视觉判断，手写判定可能有误差。",
                    selected = state.mode == SessionModes.SCREEN,
                    tag = "实验性",
                    onClick = { vm.setMode(SessionModes.SCREEN) },
                )
                Spacer(Modifier.height(16.dp))
                SectionLabel("题目数量")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillChip("全部（${state.itemCount}）", state.countOption == 0, { vm.setCount(0) })
                    listOf(10, 20, 30, 50).filter { it < state.itemCount }.forEach { n ->
                        PillChip("$n 个", state.countOption == n, { vm.setCount(n) })
                    }
                }
                Spacer(Modifier.height(16.dp))
                SectionLabel("出题顺序")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillChip("随机", state.shuffle, { vm.setShuffle(true) })
                    PillChip("按词库顺序", !state.shuffle, { vm.setShuffle(false) })
                }
                Spacer(Modifier.height(16.dp))
                NoticeBanner("共 ${state.itemCount} 个词条可听写。题目会用「设置 → 语音朗读」里的引擎播放；如果当前没配好云端朗读，会自动使用系统语音。")
                Spacer(Modifier.height(20.dp))
                PrimaryButton(
                    text = "开始听写",
                    onClick = { onStart(state.book?.id ?: 0L, state.mode, state.countOption, state.shuffle) },
                    enabled = state.itemCount > 0 && state.book != null,
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Rounded.PlayArrow,
                )
                if (state.itemCount == 0) {
                    Spacer(Modifier.height(10.dp))
                    NoticeBanner("这个词库还没有词条，先去添加或拍照识别一些吧。")
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ModeOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val c = ToolTheme.colors
    ToolCard(
        onClick = onClick,
        borderColor = if (selected) c.accent else c.border,
        padding = 14.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (selected) c.accent else c.bgSecondary)
                    .then(if (selected) Modifier else Modifier.border(1.dp, c.border, CircleShape)),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(c.onPrimaryBtn))
                }
            }
            Spacer(Modifier.width(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
            Spacer(Modifier.width(8.dp))
            Tag(tag, tone = if (selected) TagTone.ACCENT else TagTone.NEUTRAL)
        }
        Spacer(Modifier.height(6.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary, modifier = Modifier.padding(start = 30.dp))
    }
}
