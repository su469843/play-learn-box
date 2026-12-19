package xyz.doaluan.ui.banks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import xyz.doaluan.data.model.Subjects
import xyz.doaluan.di.AppContainer
import xyz.doaluan.ui.appContainer
import xyz.doaluan.ui.components.ConfirmDialog
import xyz.doaluan.ui.components.ErrorBanner
import xyz.doaluan.ui.components.LoadingState
import xyz.doaluan.ui.components.PillChip
import xyz.doaluan.ui.components.PrimaryButton
import xyz.doaluan.ui.components.SecondaryButton
import xyz.doaluan.ui.components.SectionLabel
import xyz.doaluan.ui.components.ToolScreen
import xyz.doaluan.ui.components.ToolTextField
import xyz.doaluan.ui.components.ToolTopBar
import xyz.doaluan.ui.theme.ToolTheme

data class BookEditUiState(
    val loading: Boolean = true,
    val isNew: Boolean = true,
    val bookId: Long = 0L,
    val kind: String = BookKinds.WORD_BANK,
    val name: String = "",
    val subject: String = Subjects.ENGLISH,
    val note: String = "",
    val createdAt: Long = 0,
    val saving: Boolean = false,
    val error: String? = null,
)

class BookEditViewModel(
    private val container: AppContainer,
    savedState: SavedStateHandle,
) : ViewModel() {
    private val bookId: Long = savedState.get<Long>("bankId") ?: 0L
    private val kindArg: String = savedState.get<String>("kind") ?: BookKinds.WORD_BANK
    private val _state = MutableStateFlow(BookEditUiState(bookId = bookId, kind = kindArg, isNew = bookId == 0L))
    val state: StateFlow<BookEditUiState> = _state

    init {
        viewModelScope.launch {
            if (bookId > 0) {
                val book = container.bookRepository.getBook(bookId)
                if (book != null) {
                    _state.update {
                        it.copy(
                            loading = false,
                            isNew = false,
                            kind = book.kind,
                            name = book.name,
                            subject = book.subject,
                            note = book.note,
                            createdAt = book.createdAt,
                        )
                    }
                } else {
                    _state.update { it.copy(loading = false, error = "词库不存在或已被删除") }
                }
            } else {
                _state.update { it.copy(loading = false) }
            }
        }
    }

    fun setName(value: String) = _state.update { it.copy(name = value, error = null) }
    fun setSubject(value: String) = _state.update { it.copy(subject = value) }
    fun setNote(value: String) = _state.update { it.copy(note = value) }

    fun save(onSaved: (Long) -> Unit) {
        val s = _state.value
        if (s.saving) return
        if (s.name.isBlank()) {
            _state.update { it.copy(error = "请填写名称") }
            return
        }
        _state.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            try {
                val id = if (s.bookId > 0) {
                    val original = container.bookRepository.getBook(s.bookId)
                        ?: BookEntity(id = s.bookId, name = s.name, subject = s.subject, kind = s.kind, createdAt = s.createdAt)
                    container.bookRepository.updateBook(original.copy(name = s.name.trim(), subject = s.subject, note = s.note.trim()))
                    s.bookId
                } else {
                    container.bookRepository.createBook(s.name, s.subject, s.kind, s.note)
                }
                _state.update { it.copy(saving = false) }
                onSaved(id)
            } catch (e: Exception) {
                _state.update { it.copy(saving = false, error = e.message ?: "保存失败") }
            }
        }
    }

    fun delete(onDeleted: () -> Unit) {
        val s = _state.value
        if (s.bookId <= 0) {
            onDeleted()
            return
        }
        viewModelScope.launch {
            try {
                container.bookRepository.getBook(s.bookId)?.let { container.bookRepository.deleteBook(it) }
                onDeleted()
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: "删除失败") }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookEditScreen(onDone: () -> Unit) {
    val vm: BookEditViewModel = viewModel(factory = viewModelFactory {
        initializer { BookEditViewModel(appContainer(), createSavedStateHandle()) }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    val c = ToolTheme.colors
    var showDelete by remember { mutableStateOf(false) }
    val isMistake = state.kind == BookKinds.MISTAKE_BOOK
    val noun = if (isMistake) "错题本" else "词库"

    ToolScreen {
        ToolTopBar(
            title = if (state.isNew) "新建$noun" else "编辑$noun",
            onBack = onDone,
        )
        if (state.loading) {
            LoadingState("加载中…", Modifier.padding(20.dp))
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(Modifier.height(6.dp))
                SectionLabel("名称")
                ToolTextField(
                    value = state.name,
                    onValueChange = vm::setName,
                    placeholder = if (isMistake) "例如：物理错题本" else "例如：Unit 3 单词",
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(14.dp))
                SectionLabel("科目")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Subjects.all.forEach { subject ->
                        PillChip(Subjects.label(subject), state.subject == subject, { vm.setSubject(subject) })
                    }
                }
                Spacer(Modifier.height(14.dp))
                SectionLabel("备注（可选）")
                ToolTextField(
                    value = state.note,
                    onValueChange = vm::setNote,
                    placeholder = "随便记点什么，例如来源、进度",
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = false,
                    minLines = 2,
                )
                if (state.error != null) {
                    Spacer(Modifier.height(12.dp))
                    ErrorBanner(state.error ?: "")
                }
                Spacer(Modifier.height(20.dp))
                PrimaryButton(
                    text = "保存",
                    onClick = { vm.save { onDone() } },
                    loading = state.saving,
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Rounded.Check,
                )
                if (!state.isNew) {
                    Spacer(Modifier.height(10.dp))
                    SecondaryButton(
                        text = "删除$noun",
                        onClick = { showDelete = true },
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.Rounded.DeleteOutline,
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showDelete) {
        ConfirmDialog(
            title = "删除「${state.name}」？",
            text = "里面的所有词条和复习记录都会一起删除，无法恢复。",
            confirmText = "删除",
            destructive = true,
            onConfirm = {
                showDelete = false
                vm.delete { onDone() }
            },
            onDismiss = { showDelete = false },
        )
    }
}
