package xyz.doaluan.ui.banks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import xyz.doaluan.data.model.BookEntity
import xyz.doaluan.data.model.BookKinds
import xyz.doaluan.data.model.ReviewStateEntity
import xyz.doaluan.data.model.Subjects
import xyz.doaluan.data.model.WordItemEntity
import xyz.doaluan.di.AppContainer
import xyz.doaluan.ui.appContainer
import xyz.doaluan.ui.components.ConfirmDialog
import xyz.doaluan.ui.components.ErrorBanner
import xyz.doaluan.ui.components.LoadingState
import xyz.doaluan.ui.components.NoticeBanner
import xyz.doaluan.ui.components.PrimaryButton
import xyz.doaluan.ui.components.SecondaryButton
import xyz.doaluan.ui.components.SectionLabel
import xyz.doaluan.ui.components.StatBlock
import xyz.doaluan.ui.components.Tag
import xyz.doaluan.ui.components.TagTone
import xyz.doaluan.ui.components.ToolCard
import xyz.doaluan.ui.components.ToolDialog
import xyz.doaluan.ui.components.ToolScreen
import xyz.doaluan.ui.components.ToolTextField
import xyz.doaluan.ui.components.ToolTopBar
import xyz.doaluan.ui.theme.ToolTheme
import xyz.doaluan.util.Ebbinghaus

data class BankDetailUiState(
    val loading: Boolean = true,
    val book: BookEntity? = null,
    val items: List<WordItemEntity> = emptyList(),
    val reviewStates: Map<Long, ReviewStateEntity> = emptyMap(),
    val error: String? = null,
)

class BankDetailViewModel(
    private val container: AppContainer,
    savedState: SavedStateHandle,
) : ViewModel() {
    val bankId: Long = savedState.get<Long>("bankId") ?: 0L
    private val _state = MutableStateFlow(BankDetailUiState())
    val state: StateFlow<BankDetailUiState> = _state

    init {
        viewModelScope.launch {
            container.bookRepository.observeBook(bankId).collect { book ->
                _state.update { it.copy(book = book, loading = false) }
            }
        }
        viewModelScope.launch {
            container.bookRepository.observeItems(bankId).collect { items ->
                _state.update { it.copy(items = items) }
            }
        }
        viewModelScope.launch {
            container.studyRepository.reviewStates.collect { states ->
                _state.update { it.copy(reviewStates = states.associateBy { s -> s.itemId }) }
            }
        }
    }

    fun addItem(term: String, meaning: String, hint: String) {
        if (term.isBlank()) return
        viewModelScope.launch {
            runCatching { container.bookRepository.addItem(bankId, term, meaning, hint) }
                .onFailure { e -> _state.update { it.copy(error = e.message ?: "添加失败") } }
        }
    }

    fun updateItem(item: WordItemEntity) {
        viewModelScope.launch {
            runCatching { container.bookRepository.updateItem(item) }
                .onFailure { e -> _state.update { it.copy(error = e.message ?: "保存失败") } }
        }
    }

    fun deleteItem(item: WordItemEntity) {
        viewModelScope.launch {
            runCatching { container.bookRepository.deleteItem(item) }
                .onFailure { e -> _state.update { it.copy(error = e.message ?: "删除失败") } }
        }
    }

    fun deleteBook(onDeleted: () -> Unit) {
        viewModelScope.launch {
            try {
                _state.value.book?.let { container.bookRepository.deleteBook(it) }
                onDeleted()
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: "删除失败") }
            }
        }
    }

    fun clearError() = _state.update { it.copy(error = null) }
}

@Composable
fun BankDetailScreen(
    onBack: () -> Unit,
    onDictation: (Long) -> Unit,
    onRecite: (Long) -> Unit,
    onQuiz: (Long) -> Unit,
    onEditBook: (Long) -> Unit,
    onPhotoImport: (String, Long) -> Unit,
) {
    val vm: BankDetailViewModel = viewModel(factory = viewModelFactory {
        initializer { BankDetailViewModel(appContainer(), createSavedStateHandle()) }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    val c = ToolTheme.colors
    var menuOpen by remember { mutableStateOf(false) }
    var showDeleteBook by remember { mutableStateOf(false) }
    var showItemDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<WordItemEntity?>(null) }
    val book = state.book
    val now = remember(state.reviewStates, state.items) { System.currentTimeMillis() }
    val mastered = state.items.count { state.reviewStates[it.id]?.let { st -> Ebbinghaus.isMastered(st) } == true }
    val due = state.items.count { state.reviewStates[it.id]?.let { st -> st.dueAt <= now } == true }
    val weak = state.items.count { it.lastResult == "WRONG" }

    ToolScreen {
        ToolTopBar(
            title = book?.name ?: "词库",
            subtitle = book?.let { Subjects.label(it.subject) + if (it.kind == BookKinds.MISTAKE_BOOK) " · 错题本" else "" },
            onBack = onBack,
            actions = {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "更多", tint = c.textPrimary)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("编辑词库信息") },
                        onClick = {
                            menuOpen = false
                            onEditBook(vm.bankId)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("删除", color = c.error) },
                        onClick = {
                            menuOpen = false
                            showDeleteBook = true
                        },
                    )
                }
            },
        )
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            when {
                state.loading -> LoadingState("加载中…", Modifier.padding(top = 20.dp))
                book == null -> NoticeBanner("词库不存在或已被删除。", Modifier.padding(top = 12.dp))
                else -> {
                    if (state.error != null) {
                        NoticeBanner(state.error ?: "", Modifier.padding(bottom = 10.dp), background = c.warningContainer, contentColor = c.warning)
                    }
                    ToolCard(padding = 16.dp) {
                        Row(Modifier.fillMaxWidth()) {
                            StatBlock("${state.items.size}", "词条", Modifier.weight(1f))
                            StatBlock("$mastered", "已掌握", Modifier.weight(1f))
                            StatBlock("$due", "待复习", Modifier.weight(1f))
                            StatBlock("$weak", "易错", Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(
                        text = "开始听写",
                        onClick = { onDictation(vm.bankId) },
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecondaryButton("背单词", onClick = { onRecite(vm.bankId) }, modifier = Modifier.weight(1f), icon = Icons.Rounded.Style)
                        SecondaryButton("AI 检验", onClick = { onQuiz(vm.bankId) }, modifier = Modifier.weight(1f), icon = Icons.Rounded.Quiz)
                    }
                    if (book.note.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        NoticeBanner(book.note)
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionLabel("词条（${state.items.size}）")
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { onPhotoImport(book.subject, vm.bankId) }) {
                            Text("拍照导入", color = c.accent, style = MaterialTheme.typography.labelLarge)
                        }
                        TextButton(onClick = {
                            editingItem = null
                            showItemDialog = true
                        }) {
                            Text("+ 添加", color = c.accent, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    if (state.items.isEmpty()) {
                        ToolCard(padding = 18.dp) {
                            Text("这个词库还没有词条", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                            Spacer(Modifier.height(4.dp))
                            Text("可以拍一张照片让 AI 自动整理，或者手动添加词条。", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PrimaryButton(
                                    text = "拍照导入",
                                    onClick = { onPhotoImport(book.subject, vm.bankId) },
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Rounded.PhotoCamera,
                                )
                                SecondaryButton(
                                    text = "手动添加",
                                    onClick = {
                                        editingItem = null
                                        showItemDialog = true
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    } else {
                        ToolCard(padding = 4.dp) {
                            state.items.forEachIndexed { index, item ->
                                val st = state.reviewStates[item.id]
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            editingItem = item
                                            showItemDialog = true
                                        }
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(item.term, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                        if (item.meaning.isNotBlank()) {
                                            Text(
                                                item.meaning,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = c.textSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        if (item.hint.isNotBlank()) {
                                            Text(
                                                item.hint,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = c.textTertiary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    when {
                                        item.lastResult == "WRONG" -> Tag("易错", tone = TagTone.WARN)
                                        st != null && Ebbinghaus.isMastered(st) -> Tag("已掌握", tone = TagTone.ACCENT)
                                        st != null && st.dueAt <= now -> Tag("待复习", tone = TagTone.ACCENT)
                                    }
                                }
                                if (index < state.items.size - 1) {
                                    HorizontalDivider(color = c.divider, modifier = Modifier.padding(horizontal = 10.dp))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDeleteBook && book != null) {
        ConfirmDialog(
            title = "删除「${book.name}」？",
            text = "里面的所有词条和复习记录都会一起删除，无法恢复。",
            confirmText = "删除",
            destructive = true,
            onConfirm = {
                showDeleteBook = false
                vm.deleteBook { onBack() }
            },
            onDismiss = { showDeleteBook = false },
        )
    }
    if (showItemDialog && book != null) {
        ItemEditDialog(
            item = editingItem,
            onDismiss = { showItemDialog = false },
            onSave = { term, meaning, hint ->
                val editing = editingItem
                if (editing == null) {
                    vm.addItem(term, meaning, hint)
                } else {
                    vm.updateItem(editing.copy(term = term, meaning = meaning, hint = hint))
                }
                showItemDialog = false
            },
            onDelete = {
                editingItem?.let { vm.deleteItem(it) }
                showItemDialog = false
            },
        )
    }
}

@Composable
private fun ItemEditDialog(
    item: WordItemEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit,
    onDelete: () -> Unit,
) {
    val c = ToolTheme.colors
    var term by remember(item) { mutableStateOf(item?.term ?: "") }
    var meaning by remember(item) { mutableStateOf(item?.meaning ?: "") }
    var hint by remember(item) { mutableStateOf(item?.hint ?: "") }
    ToolDialog(onDismiss = onDismiss) {
        Text(if (item == null) "添加词条" else "编辑词条", style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
        Spacer(Modifier.height(12.dp))
        ToolTextField(term, { term = it }, placeholder = "英语单词 / 词语 / 算式", label = "词条（题目面）", modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        ToolTextField(meaning, { meaning = it }, placeholder = "释义或答案", label = "释义 / 答案", modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        ToolTextField(hint, { hint = it }, placeholder = "音标、拼音、例句（可选）", label = "补充", modifier = Modifier.fillMaxWidth())
        if (item != null) {
            Spacer(Modifier.height(6.dp))
            TextButton(onClick = onDelete) { Text("删除这个词条", color = c.error) }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onDismiss) { Text("取消", color = c.textSecondary) }
            Spacer(Modifier.width(6.dp))
            Button(
                onClick = { if (term.isNotBlank()) onSave(term.trim(), meaning.trim(), hint.trim()) },
                enabled = term.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = c.primaryBtn, contentColor = c.onPrimaryBtn),
            ) { Text("保存") }
        }
    }
}
