package xyz.doaluan.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import xyz.doaluan.data.model.TokenUsageEntity
import xyz.doaluan.di.AppContainer
import xyz.doaluan.ui.appContainer
import xyz.doaluan.ui.components.ConfirmDialog
import xyz.doaluan.ui.components.EmptyState
import xyz.doaluan.ui.components.NoticeBanner
import xyz.doaluan.ui.components.SecondaryButton
import xyz.doaluan.ui.components.SectionLabel
import xyz.doaluan.ui.components.StatBlock
import xyz.doaluan.ui.components.ToolCard
import xyz.doaluan.ui.components.ToolScreen
import xyz.doaluan.ui.components.ToolTopBar
import xyz.doaluan.ui.icons.ToolIcons
import xyz.doaluan.ui.theme.ToolTheme
import xyz.doaluan.util.DateUtils
import java.util.Locale

data class UsageUiState(
    val usage: List<TokenUsageEntity> = emptyList(),
    val loaded: Boolean = false,
)

class UsageViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(UsageUiState())
    val state: StateFlow<UsageUiState> = _state

    init {
        viewModelScope.launch {
            container.usageRepository.usage.collect { list -> _state.update { it.copy(usage = list, loaded = true) } }
        }
    }

    fun clear() {
        viewModelScope.launch { container.usageRepository.clear() }
    }
}

private fun capabilityLabel(capability: String): String = when (capability) {
    "chat" -> "对话"
    "vision" -> "视觉"
    "asr" -> "语音识别"
    "tts" -> "语音朗读"
    else -> capability
}

private fun formatTokens(value: Long): String = when {
    value >= 1_000_000 -> String.format(Locale.US, "%.2fM", value / 1_000_000.0)
    value >= 10_000 -> String.format(Locale.US, "%.1fK", value / 1000.0)
    else -> value.toString()
}

private data class UsageGroup(
    val capability: String,
    val provider: String,
    val model: String,
    val calls: Int,
    val prompt: Long,
    val completion: Long,
    val total: Long,
)

@Composable
fun UsageScreen(onBack: () -> Unit) {
    val vm: UsageViewModel = viewModel(factory = viewModelFactory {
        initializer { UsageViewModel(appContainer()) }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    val c = ToolTheme.colors
    var showClear by remember { mutableStateOf(false) }

    ToolScreen {
        ToolTopBar(title = "Token 用量", onBack = onBack)
        if (state.usage.isEmpty()) {
            EmptyState(
                icon = ToolIcons.Chart,
                title = "还没有用量记录",
                subtitle = "配置好 AI 模型并开始出题、识别、分析后，这里会统计消耗的 token。",
            )
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                val todayKey = DateUtils.dayKey()
                val monthPrefix = todayKey.take(7)
                val today = state.usage.filter { DateUtils.dayKey(it.createdAt) == todayKey }.sumOf { it.totalTokens }
                val month = state.usage.filter { DateUtils.dayKey(it.createdAt).startsWith(monthPrefix) }.sumOf { it.totalTokens }
                val total = state.usage.sumOf { it.totalTokens }
                ToolCard(padding = 16.dp) {
                    Row(Modifier.fillMaxWidth()) {
                        StatBlock(formatTokens(today), "今日 tokens", Modifier.weight(1f))
                        StatBlock(formatTokens(month), "本月 tokens", Modifier.weight(1f))
                        StatBlock(formatTokens(total), "累计 tokens", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("共 ${state.usage.size} 次调用", style = MaterialTheme.typography.bodySmall, color = c.textTertiary)
                }
                Spacer(Modifier.height(6.dp))
                SectionLabel("按模型统计")
                val groups = state.usage.groupBy { Triple(it.capability, it.provider, it.model) }
                    .map { (key, list) ->
                        UsageGroup(
                            capability = key.first,
                            provider = key.second,
                            model = key.third,
                            calls = list.size,
                            prompt = list.sumOf { it.promptTokens },
                            completion = list.sumOf { it.completionTokens },
                            total = list.sumOf { it.totalTokens },
                        )
                    }
                    .sortedByDescending { it.total }
                ToolCard(padding = 4.dp) {
                    groups.forEachIndexed { index, g ->
                        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${capabilityLabel(g.capability)} · ${g.provider}", style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
                                Spacer(Modifier.weight(1f))
                                Text("${formatTokens(g.total)} tokens", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "${g.model} · ${g.calls} 次 · 输入 ${formatTokens(g.prompt)} / 输出 ${formatTokens(g.completion)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary,
                            )
                        }
                        if (index < groups.size - 1) HorizontalDivider(color = c.divider, modifier = Modifier.padding(horizontal = 12.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                SectionLabel("最近记录")
                ToolCard(padding = 4.dp) {
                    val recent = state.usage.take(20)
                    recent.forEachIndexed { index, u ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(DateUtils.formatDateTime(u.createdAt), style = MaterialTheme.typography.bodySmall, color = c.textTertiary)
                            Spacer(Modifier.weight(1f))
                            Text("${capabilityLabel(u.capability)} · ${u.model}", style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 1)
                            Spacer(Modifier.height(0.dp))
                            Text("  ${formatTokens(u.totalTokens)}", style = MaterialTheme.typography.labelMedium, color = c.textPrimary)
                        }
                        if (index < recent.size - 1) HorizontalDivider(color = c.divider, modifier = Modifier.padding(horizontal = 12.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                NoticeBanner("统计包含返回了 token 用量的接口（对话、视觉、百炼语音识别）。OpenAI 的 Whisper 语音识别和 TTS 接口不返回 token 用量，因此不计入。")
                Spacer(Modifier.height(14.dp))
                SecondaryButton("清空用量统计", onClick = { showClear = true }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showClear) {
        ConfirmDialog(
            title = "清空用量统计？",
            text = "只会清空 token 统计记录，不影响词库和其他数据。",
            confirmText = "清空",
            destructive = true,
            onConfirm = {
                showClear = false
                vm.clear()
            },
            onDismiss = { showClear = false },
        )
    }
}
