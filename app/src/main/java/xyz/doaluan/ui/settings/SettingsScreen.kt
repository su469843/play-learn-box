package xyz.doaluan.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import xyz.doaluan.data.prefs.AppearanceSettings
import xyz.doaluan.data.prefs.AsrConfig
import xyz.doaluan.data.prefs.AsrEngines
import xyz.doaluan.data.prefs.Providers
import xyz.doaluan.data.prefs.StyleFamilies
import xyz.doaluan.data.prefs.ThemeModes
import xyz.doaluan.data.prefs.TtsConfig
import xyz.doaluan.data.prefs.TtsEngines
import xyz.doaluan.di.AppContainer
import xyz.doaluan.ui.appContainer
import xyz.doaluan.ui.components.PillChip
import xyz.doaluan.ui.components.SectionLabel
import xyz.doaluan.ui.components.ToolCard
import xyz.doaluan.ui.components.ToolScreen
import xyz.doaluan.ui.components.ToolTopBar
import xyz.doaluan.ui.icons.ToolIcons
import xyz.doaluan.ui.theme.ToolTheme
import xyz.doaluan.ui.theme.isDeepSeek

data class SettingsUiState(
    val llm: AiEndpoint = AiEndpoint(),
    val vision: AiEndpoint = AiEndpoint(),
    val asr: AsrConfig = AsrConfig(),
    val tts: TtsConfig = TtsConfig(),
    val appearance: AppearanceSettings = AppearanceSettings(),
    val memoryCount: Int = 0,
    val loaded: Boolean = false,
)

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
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
            container.settingsStore.appearance.collect { v -> _state.update { it.copy(appearance = v) } }
        }
        viewModelScope.launch {
            container.quizRepository.memory.collect { list -> _state.update { it.copy(memoryCount = list.size) } }
        }
    }

    fun setStyle(style: String) = updateAppearance { it.copy(style = style) }

    fun setMode(mode: String) = updateAppearance { it.copy(mode = mode) }

    private fun updateAppearance(transform: (AppearanceSettings) -> AppearanceSettings) {
        val next = transform(_state.value.appearance)
        _state.update { it.copy(appearance = next) }
        viewModelScope.launch { container.settingsStore.saveAppearance(next) }
    }
}

private fun aiSummary(state: SettingsUiState): String {
    val e = state.llm
    val parts = mutableListOf<String>()
    parts += Providers.label(e.provider)
    parts += e.model.ifBlank { "未选择模型" }
    if (e.apiKey.isBlank()) parts += "未填 API Key"
    parts += AsrEngines.label(state.asr.engine)
    parts += TtsEngines.label(state.tts.engine)
    return parts.joinToString(" · ")
}

@Composable
fun SettingsScreen(
    onOpenAiConfig: () -> Unit,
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

    ToolScreen {
        ToolTopBar(title = "设置")
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            SectionLabel("外观风格")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StyleFamilies.all.forEach { styleId ->
                    StylePreviewCard(
                        styleId = styleId,
                        selected = state.appearance.style == styleId,
                        onClick = { vm.setStyle(styleId) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            SectionLabel("白天 / 黑夜")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeModes.all.forEach { (id, label) ->
                    PillChip(label, state.appearance.mode == id, { vm.setMode(id) })
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "默认使用 OpenAI 极简（ChatGPT 风，与原版风格一致）；DeepSeek 深蓝沿用同一套布局，只换成蓝白大圆角配色。两套风格都提供白天与黑夜，切换后立即生效。",
                style = MaterialTheme.typography.bodySmall,
                color = c.textTertiary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
            Spacer(Modifier.height(8.dp))

            SectionLabel("AI 配置")
            ToolCard(padding = 4.dp) {
                SettingRow(
                    icon = ToolIcons.Sparkles,
                    title = "AI 模型与语音",
                    subtitle = aiSummary(state),
                    onClick = onOpenAiConfig,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "统一在一个页面里：选供应商 → 自动获取模型 → 选文本 / 视觉模型；语音识别与朗读也在这里选本地或云端。",
                style = MaterialTheme.typography.bodySmall,
                color = c.textTertiary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
            Spacer(Modifier.height(8.dp))

            SectionLabel("用量与数据")
            ToolCard(padding = 4.dp) {
                SettingRow(ToolIcons.Note, "全局记忆", "已保存 ${state.memoryCount} 篇分析报告，出题时会自动参考", onOpenMemory)
                RowDivider()
                SettingRow(ToolIcons.Chart, "Token 用量", "看看用了多少 token") { onOpenUsage() }
                RowDivider()
                SettingRow(ToolIcons.Transfer, "导出 / 导入", "全部数据打包成 ZIP，换手机一键迁移", onOpenBackup)
            }
            Spacer(Modifier.height(6.dp))
            SectionLabel("学习")
            ToolCard(padding = 4.dp) {
                SettingRow(ToolIcons.Calendar, "打卡记录", "连续天数与月历") { onOpenCheckin() }
            }
            Spacer(Modifier.height(6.dp))
            SectionLabel("关于")
            ToolCard(padding = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(c.accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(ToolIcons.Sprout, contentDescription = null, tint = c.onPrimaryBtn, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("捣乱的工具箱", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Text("版本 1.1.0 · 纯本地存储的学习工具箱", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "听写 · 检验 · 背诵复习 · 番茄钟 · 待办 · 打卡 · 成长成就 · 双主题 · AI 辅助",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textTertiary,
                )
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun StylePreviewCard(
    styleId: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = ToolTheme.colors
    val deep = styleId == StyleFamilies.DEEPSEEK
    val mockBg = if (deep) Color(0xFFF4F6FC) else Color(0xFFFFFFFF)
    val mockCard = if (deep) Color(0xFFFFFFFF) else Color(0xFFF7F7F8)
    val mockLine = if (deep) Color(0xFFDCE3F7) else Color(0xFFE5E5E5)
    val mockAccent = if (deep) Color(0xFF4D6BFE) else Color(0xFF10A37F)
    val mockBtn = if (deep) Color(0xFF4D6BFE) else Color(0xFF0D0D0D)
    val outerRadius = if (deep) 14.dp else 8.dp

    ToolCard(
        modifier = modifier,
        onClick = onClick,
        padding = 10.dp,
        borderColor = if (selected) c.accent else c.border,
        background = if (selected) c.accentContainer.copy(alpha = 0.35f) else c.card,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(mockBg)
                .border(1.dp, mockLine, RoundedCornerShape(12.dp))
                .padding(10.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(13.dp).clip(CircleShape).background(mockAccent))
                    Spacer(Modifier.width(6.dp))
                    Box(
                        Modifier
                            .height(6.dp)
                            .width(44.dp)
                            .clip(RoundedCornerShape(50))
                            .background(mockLine)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(17.dp)
                        .clip(RoundedCornerShape(outerRadius))
                        .background(mockCard)
                        .border(1.dp, mockLine, RoundedCornerShape(outerRadius))
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier
                        .height(5.dp)
                        .fillMaxWidth(0.7f)
                        .clip(RoundedCornerShape(50))
                        .background(mockLine)
                )
                Spacer(Modifier.height(7.dp))
                Box(
                    Modifier
                        .height(15.dp)
                        .fillMaxWidth(0.56f)
                        .clip(RoundedCornerShape(outerRadius))
                        .background(mockBtn)
                )
            }
            if (selected) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(c.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(ToolIcons.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(StyleFamilies.label(styleId), style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
        Text(
            if (deep) "同一套布局 · 蓝白大圆角" else "ChatGPT 风 · 黑白极简",
            style = MaterialTheme.typography.bodySmall,
            color = c.textSecondary,
        )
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
                .background(if (c.isDeepSeek) c.accentContainer else c.bgSecondary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = if (c.isDeepSeek) c.accent else c.textPrimary, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
            Spacer(Modifier.height(1.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
        }
        Icon(ToolIcons.ChevronRight, contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(18.dp))
    }
}
