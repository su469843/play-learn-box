package xyz.doaluan.ui.settings

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import xyz.doaluan.di.AppContainer
import xyz.doaluan.ui.appContainer
import xyz.doaluan.ui.components.ConfirmDialog
import xyz.doaluan.ui.components.ErrorBanner
import xyz.doaluan.ui.components.NoticeBanner
import xyz.doaluan.ui.components.PrimaryButton
import xyz.doaluan.ui.components.SecondaryButton
import xyz.doaluan.ui.components.ToolCard
import xyz.doaluan.ui.components.ToolScreen
import xyz.doaluan.ui.components.ToolTopBar
import xyz.doaluan.ui.theme.ToolTheme
import xyz.doaluan.util.DateUtils

data class BackupUiState(
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

class BackupViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(BackupUiState())
    val state: StateFlow<BackupUiState> = _state

    fun export(context: Context, uri: Uri) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, message = null, error = null) }
        viewModelScope.launch {
            try {
                container.backupManager.exportTo(uri, context)
                _state.update { it.copy(busy = false, message = "导出成功！把这个 ZIP 文件传到新手机，再用「导入恢复」即可。") }
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, error = e.message ?: "导出失败") }
            }
        }
    }

    fun import(context: Context, uri: Uri) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, message = null, error = null) }
        viewModelScope.launch {
            try {
                val summary = container.backupManager.importFrom(uri, context)
                _state.update {
                    it.copy(
                        busy = false,
                        message = "导入成功：词库/错题本 ${summary.books} 个、词条 ${summary.items} 条、分析报告 ${summary.memory} 篇、打卡记录 ${summary.checkins} 天。",
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, error = e.message ?: "导入失败") }
            }
        }
    }
}

@Composable
fun BackupScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val vm: BackupViewModel = viewModel(factory = viewModelFactory {
        initializer { BackupViewModel(appContainer()) }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    val c = ToolTheme.colors
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) vm.export(context, uri)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingImportUri = uri
    }

    ToolScreen {
        ToolTopBar(title = "导出 / 导入", subtitle = "全部数据打包成 ZIP", onBack = onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            ToolCard(padding = 16.dp) {
                Text("导出备份", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    "把全部数据打包成一个 ZIP：词库、错题本、词条、听写与检验记录、分析报告（全局记忆）、打卡、专注记录、待办、Token 统计和 AI 配置。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary,
                )
                Spacer(Modifier.height(12.dp))
                PrimaryButton(
                    text = "导出为 ZIP",
                    onClick = { exportLauncher.launch("捣鼓工具箱备份_${DateUtils.dayKey()}.zip") },
                    enabled = !state.busy,
                    loading = state.busy && state.message == null,
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Rounded.Upload,
                )
            }
            Spacer(Modifier.height(12.dp))
            ToolCard(padding = 16.dp) {
                Text("导入恢复", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    "选择另一台手机导出的备份 ZIP。注意：导入会覆盖当前设备上的所有数据。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary,
                )
                Spacer(Modifier.height(12.dp))
                SecondaryButton(
                    text = "选择 ZIP 并导入",
                    onClick = { importLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Rounded.Download,
                )
            }
            if (state.message != null) {
                Spacer(Modifier.height(12.dp))
                NoticeBanner(state.message ?: "", background = c.accentContainer, contentColor = c.onAccentContainer)
            }
            if (state.error != null) {
                Spacer(Modifier.height(12.dp))
                ErrorBanner(state.error ?: "")
            }
            Spacer(Modifier.height(12.dp))
            NoticeBanner("提示：SenseVoice 语音模型体积较大（约 230 MB），不放进备份包里，新手机需要到「设置 → 语音识别」里重新下载；AI 配置会随备份一起迁移。")
            Spacer(Modifier.height(24.dp))
        }
    }

    pendingImportUri?.let { uri ->
        ConfirmDialog(
            title = "确认导入？",
            text = "导入会用备份文件里的数据覆盖当前设备上的全部数据，且无法撤销。",
            confirmText = "覆盖并导入",
            destructive = true,
            onConfirm = {
                pendingImportUri = null
                vm.import(context, uri)
            },
            onDismiss = { pendingImportUri = null },
        )
    }
}
