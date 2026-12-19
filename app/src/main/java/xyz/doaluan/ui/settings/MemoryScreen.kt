package xyz.doaluan.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import xyz.doaluan.data.model.MemoryEntryEntity
import xyz.doaluan.di.AppContainer
import xyz.doaluan.ui.appContainer
import xyz.doaluan.ui.components.ConfirmDialog
import xyz.doaluan.ui.components.EmptyState
import xyz.doaluan.ui.components.ErrorBanner
import xyz.doaluan.ui.components.LoadingState
import xyz.doaluan.ui.components.MarkdownText
import xyz.doaluan.ui.components.NoticeBanner
import xyz.doaluan.ui.components.SecondaryButton
import xyz.doaluan.ui.components.Tag
import xyz.doaluan.ui.components.TagTone
import xyz.doaluan.ui.components.ToolCard
import xyz.doaluan.ui.components.ToolScreen
import xyz.doaluan.ui.components.ToolTopBar
import xyz.doaluan.ui.icons.ToolIcons
import xyz.doaluan.ui.theme.ToolTheme
import xyz.doaluan.util.DateUtils

private fun previewOf(markdown: String): String = markdown
    .replace("#", "")
    .replace("*", "")
    .replace("`", "")
    .replace(">", "")
    .lines()
    .map { it.trim() }
    .filter { it.isNotBlank() && !it.startsWith("---") }
    .joinToString(" ")
    .take(140)

data class MemoryUiState(
    val list: List<MemoryEntryEntity> = emptyList(),
    val loaded: Boolean = false,
)

class MemoryViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(MemoryUiState())
    val state: StateFlow<MemoryUiState> = _state

    init {
        viewModelScope.launch {
            container.quizRepository.memory.collect { list -> _state.update { it.copy(list = list, loaded = true) } }
        }
    }

    fun delete(entry: MemoryEntryEntity) {
        viewModelScope.launch { container.quizRepository.deleteMemory(entry) }
    }
}

@Composable
fun MemoryScreen(onBack: () -> Unit, onOpen: (Long) -> Unit) {
    val vm: MemoryViewModel = viewModel(factory = viewModelFactory {
        initializer { MemoryViewModel(appContainer()) }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    val c = ToolTheme.colors
    var pendingDelete by remember { mutableStateOf<MemoryEntryEntity?>(null) }

    ToolScreen {
        ToolTopBar(title = "全局记忆", subtitle = "AI 检验的分析报告，下次出题会自动参考", onBack = onBack)
        if (!state.loaded) {
            LoadingState("加载中…", Modifier.padding(20.dp))
        } else if (state.list.isEmpty()) {
            EmptyState(
                icon = ToolIcons.Note,
                title = "还没有记忆",
                subtitle = "完成一次 AI 检验后，AI 生成的分析报告会自动保存到这里，并在下一次出题时作为参考。",
            )
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                state.list.forEach { entry ->
                    ToolCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpen(entry.id) }, padding = 16.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Tag("分析报告", tone = TagTone.ACCENT)
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = { pendingDelete = entry }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除", tint = c.textTertiary, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(entry.title, style = MaterialTheme.typography.titleMedium, color = c.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(4.dp))
                        Text(previewOf(entry.content), style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(6.dp))
                        Text(DateUtils.friendlyDate(entry.createdAt), style = MaterialTheme.typography.bodySmall, color = c.textTertiary)
                    }
                    Spacer(Modifier.height(10.dp))
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    pendingDelete?.let { entry ->
        ConfirmDialog(
            title = "删除这条记忆？",
            text = "删除后，下一次 AI 出题就不会再参考这份报告了。",
            confirmText = "删除",
            destructive = true,
            onConfirm = {
                vm.delete(entry)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

data class MemoryDetailUiState(
    val loading: Boolean = true,
    val entry: MemoryEntryEntity? = null,
    val error: String? = null,
)

class MemoryDetailViewModel(
    private val container: AppContainer,
    savedState: SavedStateHandle,
) : ViewModel() {
    private val memoryId: Long = savedState.get<Long>("memoryId") ?: 0L
    private val _state = MutableStateFlow(MemoryDetailUiState())
    val state: StateFlow<MemoryDetailUiState> = _state

    init {
        viewModelScope.launch {
            val entry = runCatching { container.quizRepository.getMemoryById(memoryId) }.getOrNull()
            _state.update {
                it.copy(loading = false, entry = entry, error = if (entry == null) "这条记忆不存在或已被删除" else null)
            }
        }
    }

    fun delete(onDeleted: () -> Unit) {
        val entry = _state.value.entry ?: run {
            onDeleted()
            return
        }
        viewModelScope.launch {
            runCatching { container.quizRepository.deleteMemory(entry) }
            onDeleted()
        }
    }
}

@Composable
fun MemoryDetailScreen(onBack: () -> Unit) {
    val vm: MemoryDetailViewModel = viewModel(factory = viewModelFactory {
        initializer { MemoryDetailViewModel(appContainer(), createSavedStateHandle()) }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    val c = ToolTheme.colors
    var showDelete by remember { mutableStateOf(false) }

    ToolScreen {
        ToolTopBar(
            title = "记忆详情",
            onBack = onBack,
            actions = {
                if (state.entry != null) {
                    TextButton(onClick = { showDelete = true }) {
                        Text("删除", color = c.error, style = MaterialTheme.typography.labelLarge)
                    }
                }
            },
        )
        when {
            state.loading -> LoadingState("加载中…", Modifier.padding(20.dp))
            state.entry == null -> Column(Modifier.padding(20.dp)) {
                ErrorBanner(state.error ?: "内容不存在")
                Spacer(Modifier.height(12.dp))
                SecondaryButton("返回", onBack, Modifier.fillMaxWidth())
            }
            else -> {
                val entry = state.entry
                if (entry != null) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(entry.title, style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(DateUtils.formatDateTime(entry.createdAt), style = MaterialTheme.typography.bodySmall, color = c.textTertiary)
                        Spacer(Modifier.height(12.dp))
                        ToolCard(padding = 18.dp) {
                            MarkdownText(entry.content)
                        }
                        Spacer(Modifier.height(12.dp))
                        NoticeBanner("这份报告保存在全局记忆里，下一次 AI 出题时会自动作为参考。")
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }
    }

    if (showDelete) {
        ConfirmDialog(
            title = "删除这条记忆？",
            text = "删除后，下一次 AI 出题就不会再参考这份报告了。",
            confirmText = "删除",
            destructive = true,
            onConfirm = {
                showDelete = false
                vm.delete { onBack() }
            },
            onDismiss = { showDelete = false },
        )
    }
}
