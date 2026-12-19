package xyz.doaluan.ui.banks

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import xyz.doaluan.data.model.OcrItem
import xyz.doaluan.data.model.Subjects
import xyz.doaluan.di.AppContainer
import xyz.doaluan.ui.appContainer
import xyz.doaluan.ui.components.ErrorBanner
import xyz.doaluan.ui.components.PillChip
import xyz.doaluan.ui.components.PrimaryButton
import xyz.doaluan.ui.components.SecondaryButton
import xyz.doaluan.ui.components.SectionLabel
import xyz.doaluan.ui.components.ToolCard
import xyz.doaluan.ui.components.ToolDialog
import xyz.doaluan.ui.components.ToolScreen
import xyz.doaluan.ui.components.ToolTextField
import xyz.doaluan.ui.components.ToolTopBar
import xyz.doaluan.ui.icons.ToolIcons
import xyz.doaluan.ui.theme.ToolTheme
import xyz.doaluan.util.ImageUtils
import java.io.File

data class PhotoImportUiState(
    val subject: String = Subjects.ENGLISH,
    val bookId: Long = 0L,
    val bookName: String = "",
    val bitmap: Bitmap? = null,
    val previewBytes: ByteArray? = null,
    val hint: String = "",
    val recognizing: Boolean = false,
    val items: List<OcrItem> = emptyList(),
    val bankName: String = "",
    val error: String? = null,
    val saving: Boolean = false,
    val savedEvent: Long? = null,
    val savedToExisting: Boolean = false,
)

class PhotoImportViewModel(
    private val container: AppContainer,
    savedState: SavedStateHandle,
) : ViewModel() {
    private val _state = MutableStateFlow(
        PhotoImportUiState(
            subject = savedState.get<String>("subject") ?: Subjects.ENGLISH,
            bookId = savedState.get<Long>("bookId") ?: 0L,
        )
    )
    val state: StateFlow<PhotoImportUiState> = _state

    init {
        viewModelScope.launch {
            if (_state.value.bookId > 0) {
                container.bookRepository.getBook(_state.value.bookId)?.let { b ->
                    _state.update { it.copy(subject = b.subject, bookName = b.name) }
                }
            }
        }
    }

    fun setSubject(value: String) = _state.update { it.copy(subject = value, items = emptyList(), error = null) }
    fun setHint(value: String) = _state.update { it.copy(hint = value) }
    fun setBankName(value: String) = _state.update { it.copy(bankName = value, error = null) }

    fun setImage(context: Context, uri: Uri) {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) { ImageUtils.loadScaledBitmap(context, uri, 1600) }
            if (bitmap == null) {
                _state.update { it.copy(error = "图片读取失败，请换一张试试") }
                return@launch
            }
            val bytes = withContext(Dispatchers.IO) { ImageUtils.bitmapToJpeg(bitmap, 82) }
            _state.update { it.copy(bitmap = bitmap, previewBytes = bytes, items = emptyList(), error = null) }
        }
    }

    fun recognize() {
        val s = _state.value
        if (s.recognizing || s.previewBytes == null) return
        _state.update { it.copy(recognizing = true, error = null) }
        viewModelScope.launch {
            try {
                val items = container.aiService.ocrToItems(s.previewBytes, s.subject, s.hint)
                _state.update { it.copy(recognizing = false, items = items) }
            } catch (e: Exception) {
                _state.update { it.copy(recognizing = false, error = e.message ?: "识别失败") }
            }
        }
    }

    fun updateItem(index: Int, item: OcrItem) {
        _state.update { st ->
            val list = st.items.toMutableList()
            if (index in list.indices) {
                list[index] = item
                st.copy(items = list, error = null)
            } else {
                st
            }
        }
    }

    fun deleteItem(index: Int) {
        _state.update { st -> st.copy(items = st.items.filterIndexed { i, _ -> i != index }) }
    }

    fun save() {
        val s = _state.value
        if (s.saving) return
        if (s.items.isEmpty()) return
        if (s.bookId <= 0 && s.bankName.isBlank()) {
            _state.update { it.copy(error = "先给词库起个名字") }
            return
        }
        if (s.bookId > 0 && s.bookName.isBlank()) {
            _state.update { it.copy(error = "目标词库不存在") }
            return
        }
        _state.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            try {
                if (s.bookId > 0) {
                    container.bookRepository.addToBooks(listOf(s.bookId), s.items)
                    _state.update { it.copy(saving = false, savedEvent = s.bookId, savedToExisting = true) }
                } else {
                    val id = container.bookRepository.createBook(s.bankName, s.subject)
                    container.bookRepository.addItems(id, s.items)
                    _state.update { it.copy(saving = false, savedEvent = id, savedToExisting = false) }
                }
            } catch (e: Exception) {
                _state.update { it.copy(saving = false, error = e.message ?: "保存失败") }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhotoImportScreen(onBack: () -> Unit, onSaved: (Long, Boolean) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val vm: PhotoImportViewModel = viewModel(factory = viewModelFactory {
        initializer { PhotoImportViewModel(appContainer(), createSavedStateHandle()) }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    val c = ToolTheme.colors
    var editingIndex by remember { mutableStateOf<Int?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val pickLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.setImage(context, uri)
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) pendingCameraUri?.let { vm.setImage(context, it) }
    }

    LaunchedEffect(state.savedEvent) {
        state.savedEvent?.let { id -> onSaved(id, state.savedToExisting) }
    }

    fun launchCamera() {
        try {
            val file = File(context.cacheDir, "capture_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } catch (_: Exception) {
        }
    }

    ToolScreen {
        ToolTopBar(
            title = if (state.bookId > 0) "拍照导入词条" else "拍照建词库",
            subtitle = state.bookName.ifBlank { null },
            onBack = onBack,
        )
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            if (state.bookId <= 0) {
                SectionLabel("选择科目")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Subjects.all.forEach { subject ->
                        PillChip(Subjects.label(subject), state.subject == subject, { vm.setSubject(subject) })
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            ToolCard(padding = 14.dp) {
                val bitmap = state.bitmap
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "已选择的图片",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop,
                    )
                    Spacer(Modifier.height(10.dp))
                } else {
                    Text(
                        "拍一张单词表、词语表或算式表的照片，AI 会自动识别并整理成词条。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryButton("拍照", onClick = { launchCamera() }, modifier = Modifier.weight(1f), icon = ToolIcons.Camera)
                    SecondaryButton(
                        "从相册选",
                        onClick = {
                            pickLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Image,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            ToolTextField(
                value = state.hint,
                onValueChange = vm::setHint,
                placeholder = "补充说明（可选），例如：只识别 Unit 3 的单词",
                label = "给 AI 的补充说明",
                modifier = Modifier.fillMaxWidth(),
                singleLine = false,
                minLines = 2,
            )
            if (state.error != null) {
                Spacer(Modifier.height(12.dp))
                ErrorBanner(state.error ?: "")
            }
            Spacer(Modifier.height(12.dp))
            PrimaryButton(
                text = if (state.recognizing) "AI 正在识别整理…" else "AI 识别生成词条",
                onClick = vm::recognize,
                enabled = state.previewBytes != null,
                loading = state.recognizing,
                modifier = Modifier.fillMaxWidth(),
                icon = ToolIcons.Sparkles,
            )
            if (state.items.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                SectionLabel("识别结果（${state.items.size} 条，点按可编辑）")
                state.items.forEachIndexed { index, item ->
                    ToolCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { editingIndex = index },
                        padding = 12.dp,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(item.term, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                if (item.meaning.isNotBlank()) {
                                    Text(item.meaning, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                                }
                                if (item.hint.isNotBlank()) {
                                    Text(item.hint, style = MaterialTheme.typography.bodySmall, color = c.textTertiary)
                                }
                            }
                            IconButton(onClick = { vm.deleteItem(index) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除", tint = c.textTertiary)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                if (state.bookId <= 0) {
                    Spacer(Modifier.height(6.dp))
                    SectionLabel("词库名称")
                    ToolTextField(
                        value = state.bankName,
                        onValueChange = vm::setBankName,
                        placeholder = "例如：Unit 3 单词 / 三年级古诗",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                }
                PrimaryButton(
                    text = if (state.bookId > 0) "保存到当前词库" else "保存到本地词库",
                    onClick = vm::save,
                    loading = state.saving,
                    enabled = state.items.isNotEmpty() && (state.bookId > 0 || state.bankName.isNotBlank()),
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Rounded.Save,
                )
            } else if (state.previewBytes != null && !state.recognizing) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "选好图片后点上面的按钮，让 AI 识别整理成词条。",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textTertiary,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    editingIndex?.let { idx ->
        val item = state.items.getOrNull(idx)
        if (item != null) {
            var term by remember(idx, item) { mutableStateOf(item.term) }
            var meaning by remember(idx, item) { mutableStateOf(item.meaning) }
            var hint by remember(idx, item) { mutableStateOf(item.hint) }
            ToolDialog(onDismiss = { editingIndex = null }) {
                Text("编辑词条", style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
                Spacer(Modifier.height(12.dp))
                ToolTextField(term, { term = it }, placeholder = "词条（题目面）", modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                ToolTextField(meaning, { meaning = it }, placeholder = "释义 / 答案", modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                ToolTextField(hint, { hint = it }, placeholder = "补充（可选）", modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = {
                        vm.deleteItem(idx)
                        editingIndex = null
                    }) { Text("删除", color = c.error) }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { editingIndex = null }) { Text("取消", color = c.textSecondary) }
                    Spacer(Modifier.width(6.dp))
                    Button(
                        onClick = {
                            if (term.isNotBlank()) {
                                vm.updateItem(idx, OcrItem(term.trim(), meaning.trim(), hint.trim()))
                                editingIndex = null
                            }
                        },
                        enabled = term.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = c.primaryBtn, contentColor = c.onPrimaryBtn),
                    ) { Text("保存") }
                }
            }
        }
    }
}
