package xyz.doaluan.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import xyz.doaluan.data.prefs.AiEndpoint
import xyz.doaluan.data.prefs.AsrConfig
import xyz.doaluan.data.prefs.AsrEngines
import xyz.doaluan.data.prefs.CloudSpeechPresets
import xyz.doaluan.data.prefs.DEFAULT_SENSEVOICE_URL
import xyz.doaluan.data.prefs.Providers
import xyz.doaluan.data.prefs.TtsConfig
import xyz.doaluan.data.prefs.TtsEngines
import xyz.doaluan.di.AppContainer
import xyz.doaluan.ui.appContainer
import xyz.doaluan.ui.components.ErrorBanner
import xyz.doaluan.ui.components.LoadingState
import xyz.doaluan.ui.components.NoticeBanner
import xyz.doaluan.ui.components.PillChip
import xyz.doaluan.ui.components.PrimaryButton
import xyz.doaluan.ui.components.SecondaryButton
import xyz.doaluan.ui.components.SectionLabel
import xyz.doaluan.ui.components.ToolCard
import xyz.doaluan.ui.components.ToolScreen
import xyz.doaluan.ui.components.ToolTextField
import xyz.doaluan.ui.components.ToolTopBar
import xyz.doaluan.ui.theme.ToolTheme
import xyz.doaluan.util.DateUtils

data class AiConfigUiState(
    val loading: Boolean = true,
    val capability: String = "llm",
    val endpoint: AiEndpoint = AiEndpoint(),
    val asr: AsrConfig = AsrConfig(),
    val tts: TtsConfig = TtsConfig(),
    val localModelReady: Boolean = false,
    val localModelSize: Long = 0L,
    val downloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val error: String? = null,
    val notice: String? = null,
)

class AiConfigViewModel(
    private val container: AppContainer,
    savedState: SavedStateHandle,
) : ViewModel() {
    private val capability: String = savedState.get<String>("capability") ?: "llm"
    private val _state = MutableStateFlow(AiConfigUiState(capability = capability))
    val state: StateFlow<AiConfigUiState> = _state

    init {
        viewModelScope.launch {
            when (capability) {
                "llm" -> _state.update { it.copy(endpoint = container.settingsStore.llm.first()) }
                "vision" -> _state.update { it.copy(endpoint = container.settingsStore.vision.first()) }
                "asr" -> _state.update { it.copy(asr = container.settingsStore.asr.first()) }
                "tts" -> _state.update { it.copy(tts = container.settingsStore.tts.first()) }
            }
            refreshLocalModel()
            _state.update { it.copy(loading = false) }
        }
    }

    private fun refreshLocalModel() {
        _state.update { it.copy(localModelReady = container.localAsr.isModelReady(), localModelSize = container.localAsr.modelSizeBytes()) }
    }

    fun updateEndpoint(transform: (AiEndpoint) -> AiEndpoint) {
        _state.update { it.copy(endpoint = transform(it.endpoint), error = null, notice = null) }
    }

    fun selectChatProvider(providerId: String) {
        val preset = Providers.preset(providerId) ?: return
        _state.update { st ->
            val old = st.endpoint
            val next = if (providerId == Providers.CUSTOM) {
                old.copy(provider = providerId)
            } else {
                old.copy(provider = providerId, baseUrl = preset.baseUrl, model = preset.model)
            }
            st.copy(endpoint = next, error = null, notice = null)
        }
    }

    fun selectVisionProvider(providerId: String) {
        _state.update { st ->
            val old = st.endpoint
            val base = Providers.visionBaseUrl(providerId)
            val model = Providers.visionDefaultModel(providerId)
            val next = old.copy(
                provider = providerId,
                baseUrl = if (base.isNotBlank()) base else old.baseUrl,
                model = if (model.isNotBlank()) model else old.model,
            )
            st.copy(endpoint = next, error = null, notice = null)
        }
    }

    fun updateAsr(transform: (AsrConfig) -> AsrConfig) {
        _state.update { it.copy(asr = transform(it.asr), error = null, notice = null) }
    }

    fun selectAsrEngine(engineId: String) {
        _state.update { st ->
            val old = st.asr
            val next = when (engineId) {
                AsrEngines.LOCAL -> old.copy(engine = AsrEngines.LOCAL)
                else -> {
                    val preset = CloudSpeechPresets.asrPreset(engineId)
                    old.copy(engine = engineId, provider = preset.id, baseUrl = preset.baseUrl, model = preset.model)
                }
            }
            st.copy(asr = next, error = null, notice = null)
        }
    }

    fun updateTts(transform: (TtsConfig) -> TtsConfig) {
        _state.update { it.copy(tts = transform(it.tts), error = null, notice = null) }
    }

    fun selectTtsEngine(engineId: String) {
        _state.update { st ->
            val old = st.tts
            val next = when (engineId) {
                TtsEngines.SYSTEM -> old.copy(engine = TtsEngines.SYSTEM)
                else -> {
                    val preset = CloudSpeechPresets.ttsPreset(engineId)
                    old.copy(engine = engineId, provider = preset.id, baseUrl = preset.baseUrl, model = preset.model, voice = preset.voice)
                }
            }
            st.copy(tts = next, error = null, notice = null)
        }
    }

    fun save() {
        val s = _state.value
        viewModelScope.launch {
            try {
                when (capability) {
                    "llm" -> container.settingsStore.saveLlm(s.endpoint)
                    "vision" -> container.settingsStore.saveVision(s.endpoint)
                    "asr" -> container.settingsStore.saveAsr(s.asr)
                    "tts" -> container.settingsStore.saveTts(s.tts)
                }
                _state.update { it.copy(notice = "已保存", error = null) }
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: "保存失败", notice = null) }
            }
        }
    }

    fun testVoice() {
        val s = _state.value
        viewModelScope.launch {
            runCatching { container.settingsStore.saveTts(s.tts) }
            _state.update { it.copy(notice = "已保存，正在试听…", error = null) }
            container.ttsManager.stop()
            container.ttsManager.speak("你好，这是语音朗读测试。", "zh")
        }
    }

    fun downloadModel() {
        val s = _state.value
        if (s.downloading) return
        _state.update { it.copy(downloading = true, downloadProgress = 0f, error = null, notice = null) }
        viewModelScope.launch {
            try {
                container.localAsr.downloadModel(s.asr.modelSourceUrl) { p ->
                    _state.update { it.copy(downloadProgress = p) }
                }
                refreshLocalModel()
                _state.update { it.copy(downloading = false, notice = "SenseVoice 模型下载完成，可以离线识别了") }
            } catch (e: Exception) {
                _state.update { it.copy(downloading = false, error = e.message ?: "下载失败") }
            }
        }
    }
}

@Composable
fun AiConfigScreen(onBack: () -> Unit) {
    val vm: AiConfigViewModel = viewModel(factory = viewModelFactory {
        initializer { AiConfigViewModel(appContainer(), createSavedStateHandle()) }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    val c = ToolTheme.colors
    val title = when (state.capability) {
        "llm" -> "文本模型"
        "vision" -> "视觉模型"
        "asr" -> "语音识别"
        else -> "语音朗读"
    }

    ToolScreen {
        ToolTopBar(title = title, subtitle = "支持 OpenAI 兼容格式与阿里云百炼", onBack = onBack)
        if (state.loading) {
            LoadingState("加载配置…", Modifier.padding(20.dp))
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                when (state.capability) {
                    "llm" -> EndpointEditor(
                        endpoint = state.endpoint,
                        isVision = false,
                        onUpdate = vm::updateEndpoint,
                        onSelectProvider = vm::selectChatProvider,
                        tip = "用于 AI 出题、阅卷、分析报告和整理内容。AI 出题时会自动参考「全局记忆」里的历史报告。",
                    )
                    "vision" -> EndpointEditor(
                        endpoint = state.endpoint,
                        isVision = true,
                        onUpdate = vm::updateEndpoint,
                        onSelectProvider = vm::selectVisionProvider,
                        tip = "用于拍照识别建词库和屏幕手写批改，需要支持图片的视觉模型，例如 qwen-vl-max、gpt-4o-mini、glm-4v-flash。视觉模型留空 API Key 时会直接使用文本模型的配置。",
                    )
                    "asr" -> AsrEditor(
                        asr = state.asr,
                        localReady = state.localModelReady,
                        localSize = state.localModelSize,
                        downloading = state.downloading,
                        progress = state.downloadProgress,
                        onUpdate = vm::updateAsr,
                        onSelectEngine = vm::selectAsrEngine,
                        onDownload = vm::downloadModel,
                    )
                    else -> TtsEditor(
                        tts = state.tts,
                        onUpdate = vm::updateTts,
                        onSelectEngine = vm::selectTtsEngine,
                        onTest = vm::testVoice,
                    )
                }
                if (state.error != null) {
                    Spacer(Modifier.height(12.dp))
                    ErrorBanner(state.error ?: "")
                }
                if (state.notice != null) {
                    Spacer(Modifier.height(12.dp))
                    NoticeBanner(state.notice ?: "", background = c.accentContainer, contentColor = c.onAccentContainer)
                }
                Spacer(Modifier.height(16.dp))
                PrimaryButton("保存配置", onClick = vm::save, modifier = Modifier.fillMaxWidth(), icon = Icons.Rounded.Check)
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.EndpointEditor(
    endpoint: AiEndpoint,
    isVision: Boolean,
    onUpdate: ((AiEndpoint) -> AiEndpoint) -> Unit,
    onSelectProvider: (String) -> Unit,
    tip: String,
) {
    NoticeBanner(tip)
    Spacer(Modifier.height(14.dp))
    SectionLabel("服务商（OpenAI 兼容接口，可自定义）")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Providers.chatPresets.forEach { preset ->
            PillChip(preset.label, endpoint.provider == preset.id, { onSelectProvider(preset.id) })
        }
    }
    Spacer(Modifier.height(12.dp))
    ToolTextField(
        value = endpoint.baseUrl,
        onValueChange = { v -> onUpdate { it.copy(baseUrl = v) } },
        label = "接口地址 Base URL",
        placeholder = if (isVision) "例如 https://dashscope.aliyuncs.com/compatible-mode/v1" else "例如 https://api.deepseek.com/v1",
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(10.dp))
    ToolTextField(
        value = endpoint.apiKey,
        onValueChange = { v -> onUpdate { it.copy(apiKey = v) } },
        label = "API Key",
        placeholder = "留空表示未配置",
        modifier = Modifier.fillMaxWidth(),
        visualTransformation = PasswordVisualTransformation(),
    )
    Spacer(Modifier.height(10.dp))
    ToolTextField(
        value = endpoint.model,
        onValueChange = { v -> onUpdate { it.copy(model = v) } },
        label = "模型名称",
        placeholder = if (isVision) "例如 qwen-vl-max" else "例如 deepseek-chat",
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(10.dp))
    NoticeBanner("DeepSeek、智谱 GLM、通义千问（阿里云百炼）都提供 OpenAI 兼容接口，选预设会自动填好地址；也可以选「自定义」接任何兼容服务，包括本地部署的模型。")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.AsrEditor(
    asr: AsrConfig,
    localReady: Boolean,
    localSize: Long,
    downloading: Boolean,
    progress: Float,
    onUpdate: ((AsrConfig) -> AsrConfig) -> Unit,
    onSelectEngine: (String) -> Unit,
    onDownload: () -> Unit,
) {
    val c = ToolTheme.colors
    NoticeBanner("用于检验模块的语音作答。可选阿里开源 SenseVoiceSmall 离线模型（本地免费、无需 Key），或云端 OpenAI 格式 / 阿里云百炼格式。")
    Spacer(Modifier.height(14.dp))
    SectionLabel("识别引擎")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PillChip("本地 SenseVoice", asr.engine == AsrEngines.LOCAL, { onSelectEngine(AsrEngines.LOCAL) })
        PillChip("OpenAI 格式", asr.engine == AsrEngines.OPENAI, { onSelectEngine(AsrEngines.OPENAI) })
        PillChip("阿里云百炼格式", asr.engine == AsrEngines.BAILIAN, { onSelectEngine(AsrEngines.BAILIAN) })
    }
    Spacer(Modifier.height(12.dp))
    if (asr.engine == AsrEngines.LOCAL) {
        ToolCard(padding = 14.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("SenseVoiceSmall 离线模型", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (localReady) "已下载 · ${DateUtils.sizeLabel(localSize)}，可离线识别" else "尚未下载（约 230 MB，建议在 WiFi 下下载）",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (localReady) c.accent else c.textSecondary,
                    )
                }
                if (localReady) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = c.accent, modifier = Modifier.size(24.dp))
                }
            }
            if (downloading) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                    color = c.accent,
                    trackColor = c.bgTertiary,
                )
                Spacer(Modifier.height(6.dp))
                Text("正在下载 ${(progress * 100).toInt()}%…请保持网络畅通", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
            }
            Spacer(Modifier.height(10.dp))
            SecondaryButton(
                text = if (downloading) "下载中…" else if (localReady) "重新下载模型" else "下载模型",
                onClick = onDownload,
                enabled = !downloading,
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Rounded.Download,
            )
        }
        Spacer(Modifier.height(12.dp))
        SectionLabel("识别语言")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("auto" to "自动", "zh" to "中文", "en" to "英文", "yue" to "粤语", "ja" to "日语", "ko" to "韩语").forEach { (id, label) ->
                PillChip(label, asr.localLanguage == id, { onUpdate { it.copy(localLanguage = id) } })
            }
        }
        Spacer(Modifier.height(12.dp))
        ToolTextField(
            value = asr.modelSourceUrl,
            onValueChange = { v -> onUpdate { it.copy(modelSourceUrl = v) } },
            label = "模型下载地址",
            placeholder = DEFAULT_SENSEVOICE_URL,
            modifier = Modifier.fillMaxWidth(),
            singleLine = false,
            minLines = 2,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "默认使用国内可访问的 hf-mirror 镜像，也可以换成 HuggingFace 官方地址或其它同结构的镜像。",
            style = MaterialTheme.typography.bodySmall,
            color = c.textTertiary,
        )
    } else {
        SectionLabel("格式")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CloudSpeechPresets.asr.forEach { preset ->
                PillChip(preset.label, asr.provider == preset.id, { onSelectEngine(preset.id) })
            }
        }
        Spacer(Modifier.height(12.dp))
        ToolTextField(
            value = asr.baseUrl,
            onValueChange = { v -> onUpdate { it.copy(baseUrl = v) } },
            label = "接口地址 Base URL",
            placeholder = "例如 https://api.openai.com/v1",
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        ToolTextField(
            value = asr.apiKey,
            onValueChange = { v -> onUpdate { it.copy(apiKey = v) } },
            label = "API Key",
            placeholder = "留空表示未配置",
            modifier = Modifier.fillMaxWidth(),
            visualTransformation = PasswordVisualTransformation(),
        )
        Spacer(Modifier.height(10.dp))
        ToolTextField(
            value = asr.model,
            onValueChange = { v -> onUpdate { it.copy(model = v) } },
            label = "模型名称",
            placeholder = if (asr.provider == Providers.OPENAI) "whisper-1" else "qwen3-asr-flash",
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            if (asr.provider == Providers.OPENAI) {
                "OpenAI 格式：POST /audio/transcriptions（Whisper 等），任何兼容该格式的服务都可以用。"
            } else {
                "阿里云百炼格式：通过百炼兼容模式调用 qwen3-asr-flash、qwen-audio-asr 等语音识别模型。"
            },
            style = MaterialTheme.typography.bodySmall,
            color = c.textTertiary,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.TtsEditor(
    tts: TtsConfig,
    onUpdate: ((TtsConfig) -> TtsConfig) -> Unit,
    onSelectEngine: (String) -> Unit,
    onTest: () -> Unit,
) {
    val c = ToolTheme.colors
    NoticeBanner("用于听写读题、背单词朗读和听音写词。系统语音离线可用；也可以接入 OpenAI 格式或阿里云百炼的语音合成，云端失败会自动改用系统朗读。")
    Spacer(Modifier.height(14.dp))
    SectionLabel("朗读引擎")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PillChip("系统语音（离线）", tts.engine == TtsEngines.SYSTEM, { onSelectEngine(TtsEngines.SYSTEM) })
        PillChip("OpenAI 格式", tts.engine == TtsEngines.OPENAI, { onSelectEngine(TtsEngines.OPENAI) })
        PillChip("阿里云百炼格式", tts.engine == TtsEngines.BAILIAN, { onSelectEngine(TtsEngines.BAILIAN) })
    }
    Spacer(Modifier.height(12.dp))
    if (tts.engine == TtsEngines.SYSTEM) {
        NoticeBanner("使用手机自带的 TTS 引擎，不消耗额度。如果英文或中文读不出来，可以在系统设置的「文字转语音」里安装对应语音包。")
    } else {
        SectionLabel("服务商")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CloudSpeechPresets.tts.forEach { preset ->
                PillChip(preset.label, tts.provider == preset.id, { onSelectEngine(preset.id) })
            }
        }
        Spacer(Modifier.height(12.dp))
        ToolTextField(
            value = tts.baseUrl,
            onValueChange = { v -> onUpdate { it.copy(baseUrl = v) } },
            label = "接口地址 Base URL",
            placeholder = if (tts.provider == Providers.OPENAI) "https://api.openai.com/v1" else "https://dashscope.aliyuncs.com/api/v1",
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        ToolTextField(
            value = tts.apiKey,
            onValueChange = { v -> onUpdate { it.copy(apiKey = v) } },
            label = "API Key",
            placeholder = "留空表示未配置",
            modifier = Modifier.fillMaxWidth(),
            visualTransformation = PasswordVisualTransformation(),
        )
        Spacer(Modifier.height(10.dp))
        ToolTextField(
            value = tts.model,
            onValueChange = { v -> onUpdate { it.copy(model = v) } },
            label = "模型名称",
            placeholder = if (tts.provider == Providers.OPENAI) "tts-1 / gpt-4o-mini-tts" else "qwen-tts",
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        ToolTextField(
            value = tts.voice,
            onValueChange = { v -> onUpdate { it.copy(voice = v) } },
            label = "音色 Voice",
            placeholder = if (tts.provider == Providers.OPENAI) "alloy / nova / shimmer…" else "Cherry / Serena / Ethan…",
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            if (tts.provider == Providers.OPENAI) "OpenAI 格式：POST /audio/speech，返回 mp3。" else "阿里云百炼格式：DashScope 原生 multimodal-generation（qwen-tts），返回音频地址后自动下载播放。",
            style = MaterialTheme.typography.bodySmall,
            color = c.textTertiary,
        )
        Spacer(Modifier.height(12.dp))
        SecondaryButton("保存并试听一下", onClick = onTest, modifier = Modifier.fillMaxWidth(), icon = Icons.AutoMirrored.Rounded.VolumeUp)
    }
}
