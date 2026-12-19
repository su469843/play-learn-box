package xyz.doaluan.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.ImportExport
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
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
import xyz.doaluan.data.prefs.AiEndpoint
import xyz.doaluan.data.prefs.AsrConfig
import xyz.doaluan.data.prefs.AsrEngines
import xyz.doaluan.data.prefs.Providers
import xyz.doaluan.data.prefs.TtsConfig
import xyz.doaluan.data.prefs.TtsEngines
import xyz.doaluan.di.AppContainer
import xyz.doaluan.ui.appContainer
import xyz.doaluan.ui.components.SectionLabel
import xyz.doaluan.ui.components.ToolCard
import xyz.doaluan.ui.components.ToolScreen
import xyz.doaluan.ui.components.ToolTopBar
import xyz.doaluan.ui.theme.ToolTheme

data class SettingsUiState(
    val llm: AiEndpoint = AiEndpoint(),
    val vision: AiEndpoint = AiEndpoint(),
    val asr: AsrConfig = AsrConfig(),
    val tts: TtsConfig = TtsConfig(),
    val memoryCount: Int = 0,
    val loaded: Boolean = false,
)

class SettingsViewModel(container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state

    init {
        viewModelScope.launch {
            container.settingsStore.llm.collect { v -> _state.update { it.copy(llm = v, loaded = true) } }
        }
        viewModelScope.launch {
            container.settingsStore.vision.collect { v -> _state.update { it.copy(vision = v) } }
        }
        viewModelScope.launch {
            container.settingsStore.asr.collect { v -> _state.update { it.copy(asr = v) } }
        }
        viewModelScope.launch {
            container.settingsStore.tts.collect { v -> _state.update { it.copy(tts = v) } }
        }
        viewModelScope.launch {
            container.quizRepository.memory.collect { list -> _state.update { it.copy(memoryCount = list.size) } }
        }
    }
}

private fun endpointSummary(e: AiEndpoint): String {
    val base = "${Providers.label(e.provider)} · ${e.model.ifBlank { "未设置模型" }}"
    return if (e.apiKey.isBlank()) "$base · 未填 API Key" else base
}

private fun asrSummary(a: AsrConfig): String = when (a.engine) {
    AsrEngines.LOCAL -> "本地 SenseVoice（离线）"
    AsrEngines.OPENAI -> "OpenAI 格式 · ${a.model}" + if (a.apiKey.isBlank()) " · 未填 Key" else ""
    else -> "阿里云百炼 · ${a.model}" + if (a.apiKey.isBlank()) " · 未填 Key" else ""
}

private fun ttsSummary(t: TtsConfig): String = when (t.engine) {
    TtsEngines.SYSTEM -> "系统语音（离线）"
    TtsEngines.OPENAI -> "OpenAI · ${t.model} / ${t.voice}" + if (t.apiKey.isBlank()) " · 未填 Key" else ""
    else -> "阿里云百炼 · ${t.model} / ${t.voice}" + if (t.apiKey.isBlank()) " · 未填 Key" else ""
}

@Composable
fun SettingsScreen(
    onOpenAiConfig: (String) -> Unit,
    onOpenMemory: () -> Unit,
    onOpenUsage: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenCheckin: () -> Unit,
) {
    val vm: SettingsViewModel = viewModel(factory = viewModelFactory {
        initializer { SettingsViewModel(appContainer()) }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    val c = ToolTheme.colors
    val visionSummary = if (state.vision.apiKey.isBlank()) {
        "跟随文本模型（${Providers.label(state.llm.provider)} · ${state.llm.model}）"
    } else {
        endpointSummary(state.vision)
    }

    ToolScreen {
        ToolTopBar(title = "设置")
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            SectionLabel("AI 配置")
            ToolCard(padding = 4.dp) {
                SettingRow(Icons.Rounded.ChatBubbleOutline, "文本模型", endpointSummary(state.llm)) { onOpenAiConfig("llm") }
                RowDivider()
                SettingRow(Icons.Rounded.Visibility, "视觉模型（拍照识别）", visionSummary) { onOpenAiConfig("vision") }
                RowDivider()
                SettingRow(Icons.Rounded.Mic, "语音识别", asrSummary(state.asr)) { onOpenAiConfig("asr") }
                RowDivider()
                SettingRow(Icons.AutoMirrored.Rounded.VolumeUp, "语音朗读", ttsSummary(state.tts)) { onOpenAiConfig("tts") }
            }
            Spacer(Modifier.height(6.dp))
            SectionLabel("用量与数据")
            ToolCard(padding = 4.dp) {
                SettingRow(Icons.Rounded.Psychology, "全局记忆", "已保存 ${state.memoryCount} 篇分析报告，出题时会自动参考") { onOpenMemory() }
                RowDivider()
                SettingRow(Icons.Rounded.DataUsage, "Token 用量", "看看用了多少 token") { onOpenUsage() }
                RowDivider()
                SettingRow(Icons.Rounded.ImportExport, "导出 / 导入", "全部数据打包成 ZIP，换手机一键迁移") { onOpenBackup() }
            }
            Spacer(Modifier.height(6.dp))
            SectionLabel("学习")
            ToolCard(padding = 4.dp) {
                SettingRow(Icons.Rounded.EventAvailable, "打卡记录", "连续天数与月历") { onOpenCheckin() }
            }
            Spacer(Modifier.height(6.dp))
            SectionLabel("关于")
            ToolCard(padding = 16.dp) {
                Text("捣乱的工具箱", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Spacer(Modifier.height(2.dp))
                Text("版本 1.0.0 · 纯本地存储的学习工具箱", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                Spacer(Modifier.height(6.dp))
                Text(
                    "听写 · 检验 · 背诵复习 · 番茄钟 · 待办 · 打卡 · AI 辅助",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textTertiary,
                )
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(color = ToolTheme.colors.divider, modifier = Modifier.padding(horizontal = 12.dp))
}

@Composable
private fun SettingRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val c = ToolTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(c.bgSecondary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = c.textPrimary, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
            Spacer(Modifier.height(1.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = c.textTertiary)
    }
}
