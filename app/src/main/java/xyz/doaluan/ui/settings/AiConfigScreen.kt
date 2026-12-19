package xyz.doaluan.ui.settings

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import xyz.doaluan.ui.components.ToolDialog
import xyz.doaluan.ui.components.ToolScreen
import xyz.doaluan.ui.components.ToolTextField
import xyz.doaluan.ui.components.ToolTopBar
import xyz.doaluan.ui.icons.ToolIcons
import xyz.doaluan.ui.theme.ToolTheme
import xyz.doaluan.util.DateUtils

data class AiConfigUiState(
    val loading: Boolean = true,
    val provider: String = Providers.DEEPSEEK,
    val baseUrl: String = "",
    val apiKey: String = "",
    val textModel: String = "",
    val visionFollowText: Boolean = true,
    val visionModel: String = "",
    val asrEngine: String = AsrEngines.LOCAL,
    val asrModel: String = "qwen3-asr-flash",
    val localLanguage: String = "auto",
    val modelSourceUrl: String = DEFAULT_SENSEVOICE_URL,
    val ttsEngine: String = TtsEngines.SYSTEM,
    val ttsModel: String = "tts-1",
    val ttsVoice: String = "alloy",
    val localModelReady: Boolean = false,
    val localModelSize: Long = 0L,
    val downloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val fetchingModels: Boolean = false,
    val models: List<String> = emptyList(),
    val modelsFetched: Boolean = false,
    val pickerTarget: String? = null,
    val pickerQuery: String = "",
    val pickerVisionOnly: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
)

class AiConfigViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(AiConfigUiState())
    val state: StateFlow<AiConfigUiState> = _state

    init {
        viewModelScope.launch {
            val llm = container.settingsStore.llm.first()
            val vision = container.settingsStore.vision.first()
            val asr = container.settingsStore.asr.first()
            val tts = container.settingsStore.tts.first()
            val follow = vision.apiKey.isBlank() || vision.model.isBlank() || vision.model == llm.model
            _state.update {
                it.copy(
                    loading = false,
                    provider = llm.provider,
                    baseUrl = llm.baseUrl,
                    apiKey = llm.apiKey,
                    textModel = llm.model,
                    visionFollowText = follow,
                    visionModel = if (follow) llm.model else vision.model,
                    asrEngine = asr.engine,
                    asrModel = asr.model,
                    localLanguage = asr.localLanguage,
                    modelSourceUrl = asr.modelSourceUrl,
                    ttsEngine = tts.engine,
                    ttsModel = tts.model,
                    ttsVoice = tts.voice,
                    localModelReady = container.localAsr.isModelReady(),
                    localModelSize = container.localAsr.modelSizeBytes(),
                )
            }
        }
    }

    fun selectProvider(id: String) {
        val preset = Providers.preset(id) ?: return
        _state.update { st ->
            if (id == Providers.CUSTOM) {
                st.copy(provider = id, models = emptyList(), modelsFetched = false, error = null, notice = null)
            } else {
                st.copy(
                    provider = id,
                    baseUrl = preset.baseUrl,
                    textModel = preset.model,
                    visionModel = if (st.visionFollowText) preset.model else st.visionModel,
                    models = emptyList(),
                    modelsFetched = false,
                    error = null,
                    notice = null,
                    pickerTarget = null,
                )
            }
        }
    }

    fun setBaseUrl(value: String) = _state.update {
        it.copy(baseUrl = value, models = emptyList(), modelsFetched = false, error = null, notice = null)
    }

    fun setApiKey(value: String) = _state.update { it.copy(apiKey = value, error = null, notice = null) }

    fun setTextModel(value: String) = _state.update { st ->
        st.copy(textModel = value, visionModel = if (st.visionFollowText) value else st.visionModel, error = null)
    }

    fun setVisionModel(value: String) = _state.update { it.copy(visionModel = value, error = null) }

    fun setVisionFollowText(follow: Boolean) = _state.update { st ->
        st.copy(visionFollowText = follow, visionModel = if (follow) st.textModel else st.visionModel, error = null)
    }

    fun openPicker(target: String) = _state.update {
        it.copy(pickerTarget = target, pickerQuery = "", pickerVisionOnly = false, error = null)
    }

    fun closePicker() = _state.update { it.copy(pickerTarget = null, pickerQuery = "") }

    fun setPickerQuery(value: String) = _state.update { it.copy(pickerQuery = value) }

    fun setPickerVisionOnly(value: Boolean) = _state.update { it.copy(pickerVisionOnly = value) }

    fun pickModel(model: String) {
        _state.update { st ->
            when (st.pickerTarget) {
                "vision" -> st.copy(visionModel = model, visionFollowText = false, pickerTarget = null, pickerQuery = "", notice = "视觉模型已选择：$model")
                else -> st.copy(
                    textModel = model,
                    visionModel = if (st.visionFollowText) model else st.visionModel,
                    pickerTarget = null,
                    pickerQuery = "",
                    notice = "文本模型已选择：$model",
                )
            }
        }
    }

    fun fetchModels() {
        val s = _state.value
        if (s.fetchingModels) return
        if (s.baseUrl.isBlank()) {
            _state.update { it.copy(error = "先填写接口地址 Base URL") }
            return
        }
        _state.update { it.copy(fetchingModels = true, error = null, notice = null) }
        viewModelScope.launch {
            try {
                val list = container.aiClient.listModels(s.baseUrl, s.apiKey)
                _state.update { st ->
                    st.copy(
                        fetchingModels = false,
                        models = list,
                        modelsFetched = true,
                        notice = "已获取 ${list.size} 个模型，点「选择」挑一个吧",
                        pickerTarget = if (st.textModel.isBlank()) "text" else st.pickerTarget,
                        pickerQuery = if (st.textModel.isBlank()) "" else st.pickerQuery,
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(fetchingModels = false, error = e.message ?: "获取模型列表失败") }
            }
        }
    }

    fun setAsrEngine(engineId: String) = _state.update { st ->
        st.copy(
            asrEngine = engineId,
            asrModel = when (engineId) {
                AsrEngines.OPENAI -> if (st.asrEngine == AsrEngines.OPENAI) st.asrModel else "whisper-1"
                AsrEngines.BAILIAN -> if (st.asrEngine == AsrEngines.BAILIAN) st.asrModel else "qwen3-asr-flash"
                AsrEngines.DEEPSEEK -> "deepseek-asr"
                else -> st.asrModel
            },
            error = null,
            notice = null,
        )
    }

    fun setAsrModel(value: String) = _state.update { it.copy(asrModel = value, error = null) }

    fun setLocalLanguage(value: String) = _state.update { it.copy(localLanguage = value) }

    fun setModelSourceUrl(value: String) = _state.update { it.copy(modelSourceUrl = value) }

    fun setTtsEngine(engineId: String) = _state.update { st ->
        st.copy(
            ttsEngine = engineId,
            ttsModel = when (engineId) {
                TtsEngines.OPENAI -> if (st.ttsEngine == TtsEngines.OPENAI) st.ttsModel else "tts-1"
                TtsEngines.BAILIAN -> if (st.ttsEngine == TtsEngines.BAILIAN) st.ttsModel else "qwen-tts"
                TtsEngines.DEEPSEEK -> "deepseek-tts"
                else -> st.ttsModel
            },
            ttsVoice = when (engineId) {
                TtsEngines.OPENAI -> if (st.ttsEngine == TtsEngines.OPENAI) st.ttsVoice else "alloy"
                TtsEngines.BAILIAN -> if (st.ttsEngine == TtsEngines.BAILIAN) st.ttsVoice else "Cherry"
                TtsEngines.DEEPSEEK -> if (st.ttsEngine == TtsEngines.DEEPSEEK) st.ttsVoice else "stella"
                else -> st.ttsVoice
            },
            error = null,
            notice = null,
        )
    }

    fun setTtsModel(value: String) = _state.update { it.copy(ttsModel = value, error = null) }

    fun setTtsVoice(value: String) = _state.update { it.copy(ttsVoice = value, error = null) }

    private fun buildConfigs(s: AiConfigUiState): Quad {
        val base = s.baseUrl.trim()
        val key = s.apiKey.trim()
        val text = s.textModel.trim()
        val vision = if (s.visionFollowText) text else s.visionModel.trim().ifBlank { text }
        val llm = AiEndpoint(provider = s.provider, baseUrl = base, apiKey = key, model = text)
        val visionEndpoint = AiEndpoint(provider = s.provider, baseUrl = base, apiKey = key, model = vision)
        val asr = AsrConfig(
            engine = s.asrEngine,
            provider = when (s.asrEngine) {
                AsrEngines.OPENAI -> Providers.OPENAI
                AsrEngines.BAILIAN -> Providers.BAILIAN
                AsrEngines.DEEPSEEK -> Providers.DEEPSEEK
                else -> Providers.BAILIAN
            },
            baseUrl = if (s.asrEngine == AsrEngines.LOCAL) AsrConfig().baseUrl else base,
            apiKey = if (s.asrEngine == AsrEngines.LOCAL) "" else key,
            model = when (s.asrEngine) {
                AsrEngines.LOCAL -> s.asrModel
                AsrEngines.DEEPSEEK -> "deepseek-asr"
                else -> s.asrModel.trim().ifBlank { if (s.asrEngine == AsrEngines.OPENAI) "whisper-1" else "qwen3-asr-flash" }
            },
            localLanguage = s.localLanguage,
            modelSourceUrl = s.modelSourceUrl.trim().ifBlank { DEFAULT_SENSEVOICE_URL },
        )
        val tts = TtsConfig(
            engine = s.ttsEngine,
            provider = when (s.ttsEngine) {
                TtsEngines.OPENAI -> Providers.OPENAI
                TtsEngines.BAILIAN -> Providers.BAILIAN
                TtsEngines.DEEPSEEK -> Providers.DEEPSEEK
                else -> Providers.OPENAI
            },
            baseUrl = base,
            apiKey = key,
            model = when (s.ttsEngine) {
                TtsEngines.SYSTEM -> s.ttsModel
                TtsEngines.OPENAI -> s.ttsModel.trim().ifBlank { "tts-1" }
                TtsEngines.DEEPSEEK -> "deepseek-tts"
                else -> s.ttsModel.trim().ifBlank { "qwen-tts" }
            },
            voice = when (s.ttsEngine) {
                TtsEngines.SYSTEM -> s.ttsVoice
                TtsEngines.OPENAI -> s.ttsVoice.trim().ifBlank { "alloy" }
                TtsEngines.DEEPSEEK -> s.ttsVoice.trim().ifBlank { "stella" }
                else -> s.ttsVoice.trim().ifBlank { "Cherry" }
            },
        )
        return Quad(llm, visionEndpoint, asr, tts)
    }

    private data class Quad(val llm: AiEndpoint, val vision: AiEndpoint, val asr: AsrConfig, val tts: TtsConfig)

    fun save() {
        val s = _state.value
        if (s.baseUrl.isBlank()) {
            _state.update { it.copy(error = "先填写接口地址 Base URL") }
            return
        }
        if (s.textModel.isBlank()) {
            _state.update { it.copy(error = "请先选择或填写文本模型") }
            return
        }
        val cfg = buildConfigs(s)
        viewModelScope.launch {
            try {
                container.settingsStore.saveLlm(cfg.llm)
                container.settingsStore.saveVision(cfg.vision)
                container.settingsStore.saveAsr(cfg.asr)
                container.settingsStore.saveTts(cfg.tts)
                _state.update { it.copy(notice = "已保存，可以正常使用 AI 了", error = null) }
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: "保存失败", notice = null) }
            }
        }
    }

    fun testVoice() {
        val cfg = buildConfigs(_state.value)
        viewModelScope.launch {
            runCatching { container.settingsStore.saveTts(cfg.tts) }
            _state.update { it.copy(notice = "已保存朗读设置，正在试听…", error = null) }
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
                container.localAsr.downloadModel(s.modelSourceUrl.ifBlank { DEFAULT_SENSEVOICE_URL }) { p ->
                    _state.update { it.copy(downloadProgress = p) }
                }
                _state.update {
                    it.copy(
                        downloading = false,
                        localModelReady = container.localAsr.isModelReady(),
                        localModelSize = container.localAsr.modelSizeBytes(),
                        notice = "SenseVoice 模型下载完成，可以离线识别了",
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(downloading = false, error = e.message ?: "下载失败") }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiConfigScreen(onBack: () -> Unit) {
    val vm: AiConfigViewModel = viewModel(factory = viewModelFactory {
        initializer { AiConfigViewModel(appContainer()) }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    val c = ToolTheme.colors

    ToolScreen {
        ToolTopBar(title = "AI 模型与语音", subtitle = "选供应商 · 自动获取模型 · 一处搞定", onBack = onBack)
        if (state.loading) {
            LoadingState("加载配置…", Modifier.padding(20.dp))
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                NoticeBanner("先选供应商、填 API Key，再点「自动获取模型」，从列表里挑文本模型和视觉模型；语音识别与朗读也在本页下方，可按需选本地或云端（DeepSeek 也支持视觉、语音识别与合成）。")

                Spacer(Modifier.height(14.dp))
                SectionLabel("模型供应商")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Providers.chatPresets.forEach { preset ->
                        PillChip(preset.label, state.provider == preset.id, { vm.selectProvider(preset.id) })
                    }
                }
                Spacer(Modifier.height(10.dp))
                NoticeBanner(
                    Providers.providerNote(state.provider),
                    background = if (Providers.isTokenPlan(state.provider) || state.provider == Providers.BAILIAN) c.accentContainer else null,
                    contentColor = if (Providers.isTokenPlan(state.provider) || state.provider == Providers.BAILIAN) c.onAccentContainer else null,
                )
                Spacer(Modifier.height(12.dp))
                ToolTextField(
                    value = state.baseUrl,
                    onValueChange = vm::setBaseUrl,
                    label = "接口地址 Base URL",
                    placeholder = "例如 https://api.deepseek.com/v1",
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                ToolTextField(
                    value = state.apiKey,
                    onValueChange = vm::setApiKey,
                    label = "API Key",
                    placeholder = if (Providers.isTokenPlan(state.provider)) "sk-sp-…（Token Plan 专属 Key）" else "sk-…（留空表示未配置）",
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = PasswordVisualTransformation(),
                )
                Spacer(Modifier.height(12.dp))
                SecondaryButton(
                    text = when {
                        state.fetchingModels -> "正在获取模型列表…"
                        state.modelsFetched -> "重新获取模型（已拿到 ${state.models.size} 个）"
                        else -> "自动获取模型"
                    },
                    onClick = vm::fetchModels,
                    enabled = !state.fetchingModels,
                    modifier = Modifier.fillMaxWidth(),
                    icon = ToolIcons.Refresh,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "会请求 {Base URL}/models 拉取当前 Key 可用的模型；个别服务不支持时，直接手动填写模型名称也可以。",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textTertiary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )

                Spacer(Modifier.height(10.dp))
                SectionLabel("文本模型")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ToolTextField(
                        value = state.textModel,
                        onValueChange = vm::setTextModel,
                        label = "文本模型",
                        placeholder = "例如 deepseek-flash / qwen-plus",
                        modifier = Modifier.weight(1f),
                    )
                    if (state.modelsFetched) {
                        Spacer(Modifier.width(8.dp))
                        SecondaryButton("选择", onClick = { vm.openPicker("text") }, modifier = Modifier.width(84.dp))
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "用于 AI 出题、阅卷、分析报告和整理内容。",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textTertiary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )

                Spacer(Modifier.height(12.dp))
                SectionLabel("视觉模型（拍照识别 / 手写作答）")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillChip("跟随文本模型", state.visionFollowText, { vm.setVisionFollowText(true) })
                    PillChip("单独指定", !state.visionFollowText, { vm.setVisionFollowText(false) })
                }
                Spacer(Modifier.height(8.dp))
                if (state.visionFollowText) {
                    NoticeBanner(
                        if (state.textModel.isBlank()) "视觉识别会使用文本模型；如果文本模型不支持图片，建议选「单独指定」。"
                        else "视觉识别会使用 ${state.textModel}。DeepSeek 的 deepseek-flash、百炼的 qwen-vl 系列、智谱的 glm-4v 系列都支持图像理解；如果当前文本模型不支持图片（例如 DeepSeek 的 deepseek-v4-pro），请选「单独指定」。"
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ToolTextField(
                            value = state.visionModel,
                            onValueChange = vm::setVisionModel,
                            label = "视觉模型",
                            placeholder = "例如 qwen-vl-max / gpt-4o-mini",
                            modifier = Modifier.weight(1f),
                        )
                        if (state.modelsFetched) {
                            Spacer(Modifier.width(8.dp))
                            SecondaryButton("选择", onClick = { vm.openPicker("vision") }, modifier = Modifier.width(84.dp))
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "需要支持图片输入的模型；若当前供应商列表里没有，可以把供应商切到阿里云百炼选 qwen-vl 系列。",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textTertiary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }

                Spacer(Modifier.height(14.dp))
                SectionLabel("语音识别（检验模块语音作答）")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillChip("本地 SenseVoice（离线）", state.asrEngine == AsrEngines.LOCAL, { vm.setAsrEngine(AsrEngines.LOCAL) })
                    PillChip("云端 OpenAI 格式", state.asrEngine == AsrEngines.OPENAI, { vm.setAsrEngine(AsrEngines.OPENAI) })
                    PillChip("云端百炼格式", state.asrEngine == AsrEngines.BAILIAN, { vm.setAsrEngine(AsrEngines.BAILIAN) })
                    PillChip("云端 DeepSeek 格式", state.asrEngine == AsrEngines.DEEPSEEK, { vm.setAsrEngine(AsrEngines.DEEPSEEK) })
                }
                Spacer(Modifier.height(10.dp))
                if (state.asrEngine == AsrEngines.LOCAL) {
                    ToolCard(padding = 14.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("SenseVoiceSmall 离线模型", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    if (state.localModelReady) "已下载 · ${DateUtils.sizeLabel(state.localModelSize)}，可离线识别" else "尚未下载（约 230 MB，建议在 WiFi 下下载）",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (state.localModelReady) c.accent else c.textSecondary,
                                )
                            }
                            if (state.localModelReady) {
                                Icon(ToolIcons.CheckCircle, contentDescription = null, tint = c.accent, modifier = Modifier.size(24.dp))
                            }
                        }
                        if (state.downloading) {
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { state.downloadProgress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(4.dp),
                                color = c.accent,
                                trackColor = c.bgTertiary,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text("正在下载 ${(state.downloadProgress * 100).toInt()}%…请保持网络畅通", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        }
                        Spacer(Modifier.height(10.dp))
                        SecondaryButton(
                            text = if (state.downloading) "下载中…" else if (state.localModelReady) "重新下载模型" else "下载离线模型",
                            onClick = vm::downloadModel,
                            enabled = !state.downloading,
                            modifier = Modifier.fillMaxWidth(),
                            icon = ToolIcons.Transfer,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("识别语言", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("auto" to "自动", "zh" to "中文", "en" to "英文", "yue" to "粤语", "ja" to "日语", "ko" to "韩语").forEach { (id, label) ->
                                PillChip(label, state.localLanguage == id, { vm.setLocalLanguage(id) })
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        ToolTextField(
                            value = state.modelSourceUrl,
                            onValueChange = vm::setModelSourceUrl,
                            label = "模型下载地址（可换镜像）",
                            placeholder = DEFAULT_SENSEVOICE_URL,
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = false,
                            minLines = 2,
                        )
                    }
                } else if (state.asrEngine == AsrEngines.DEEPSEEK) {
                    NoticeBanner("DeepSeek 语音识别会复用上面的接口地址与 API Key，调用 POST /v1/tools/asr：16 位 PCM WAV、单条不超过 120 秒，自动识别语种，无需填写模型名。")
                } else {
                    NoticeBanner("云端识别会复用上面的接口地址和 API Key：OpenAI 格式走 /audio/transcriptions，百炼格式走兼容模式。")
                    Spacer(Modifier.height(8.dp))
                    ToolTextField(
                        value = state.asrModel,
                        onValueChange = vm::setAsrModel,
                        label = "识别模型",
                        placeholder = if (state.asrEngine == AsrEngines.OPENAI) "例如 whisper-1" else "例如 qwen3-asr-flash",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(Modifier.height(14.dp))
                SectionLabel("语音朗读（听写读题 / 背诵 / 听音写词）")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillChip("系统语音（离线）", state.ttsEngine == TtsEngines.SYSTEM, { vm.setTtsEngine(TtsEngines.SYSTEM) })
                    PillChip("云端 OpenAI 格式", state.ttsEngine == TtsEngines.OPENAI, { vm.setTtsEngine(TtsEngines.OPENAI) })
                    PillChip("云端百炼格式", state.ttsEngine == TtsEngines.BAILIAN, { vm.setTtsEngine(TtsEngines.BAILIAN) })
                    PillChip("云端 DeepSeek 格式", state.ttsEngine == TtsEngines.DEEPSEEK, { vm.setTtsEngine(TtsEngines.DEEPSEEK) })
                }
                Spacer(Modifier.height(10.dp))
                if (state.ttsEngine == TtsEngines.SYSTEM) {
                    NoticeBanner("使用手机自带的 TTS 引擎，不消耗额度；如果英文或中文读不出来，可以在系统设置的「文字转语音」里安装对应语音包。")
                } else if (state.ttsEngine == TtsEngines.DEEPSEEK) {
                    NoticeBanner("DeepSeek 语音合成会复用上面的接口地址与 API Key，调用 POST /v1/tools/tts，返回 WAV 音频；失败时会自动改用系统朗读。")
                    Spacer(Modifier.height(8.dp))
                    ToolTextField(
                        value = state.ttsVoice,
                        onValueChange = vm::setTtsVoice,
                        label = "音色 Voice",
                        placeholder = "stella（海星，女声，默认）/ tide（暗潮，男声）",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "海星 stella 女声（默认） · 暗潮 tide 男声；语种由文本自动识别，无需填写模型名。",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textTertiary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                } else {
                    NoticeBanner("云端朗读会复用上面的接口地址和 API Key；失败时会自动改用系统朗读。")
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ToolTextField(
                            value = state.ttsModel,
                            onValueChange = vm::setTtsModel,
                            label = "朗读模型",
                            placeholder = if (state.ttsEngine == TtsEngines.OPENAI) "tts-1 / gpt-4o-mini-tts" else "qwen-tts",
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        ToolTextField(
                            value = state.ttsVoice,
                            onValueChange = vm::setTtsVoice,
                            label = "音色",
                            placeholder = if (state.ttsEngine == TtsEngines.OPENAI) "alloy" else "Cherry",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                SecondaryButton("保存并试听一下朗读", onClick = vm::testVoice, modifier = Modifier.fillMaxWidth(), icon = ToolIcons.Wave)

                if (state.error != null) {
                    Spacer(Modifier.height(12.dp))
                    ErrorBanner(state.error ?: "")
                }
                if (state.notice != null) {
                    Spacer(Modifier.height(12.dp))
                    NoticeBanner(state.notice ?: "", background = c.accentContainer, contentColor = c.onAccentContainer)
                }
                Spacer(Modifier.height(16.dp))
                PrimaryButton("保存配置", onClick = vm::save, modifier = Modifier.fillMaxWidth(), icon = ToolIcons.Check)
                Spacer(Modifier.height(28.dp))
            }
        }
    }

    val target = state.pickerTarget
    if (target != null) {
        ModelPickerDialog(
            title = if (target == "vision") "选择视觉模型" else "选择文本模型",
            models = state.models,
            query = state.pickerQuery,
            onQueryChange = vm::setPickerQuery,
            visionOnly = state.pickerVisionOnly,
            onVisionOnlyChange = vm::setPickerVisionOnly,
            onPick = vm::pickModel,
            onDismiss = vm::closePicker,
        )
    }
}

private fun looksLikeVisionModel(id: String): Boolean {
    val s = id.lowercase()
    val keys = listOf(
        "vl", "vision", "4o", "4v", "omni", "gemini", "claude", "gpt-5", "qvq",
        "internvl", "llava", "minicpm-v", "deepseek-flash", "v4.1-flash",
        "glm-5.4", "glm-4.1v", "glm-4.5v", "qwen3.8-max", "qwen3.7-plus", "qwen3.6-flash",
    )
    return keys.any { s.contains(it) }
}

@Composable
private fun ModelPickerDialog(
    title: String,
    models: List<String>,
    query: String,
    onQueryChange: (String) -> Unit,
    visionOnly: Boolean,
    onVisionOnlyChange: (Boolean) -> Unit,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = ToolTheme.colors
    val filtered = remember(models, query, visionOnly) {
        models.filter { m ->
            (query.isBlank() || m.contains(query.trim(), ignoreCase = true)) &&
                (!visionOnly || looksLikeVisionModel(m))
        }
    }
    ToolDialog(onDismiss = onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = c.textPrimary, modifier = Modifier.weight(1f))
            IconButton(onClick = onDismiss) {
                Icon(ToolIcons.Close, contentDescription = "关闭", tint = c.textSecondary, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        ToolTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = "搜索模型名称",
            modifier = Modifier.fillMaxWidth(),
        )
        if (title.contains("视觉")) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillChip("全部模型", !visionOnly, { onVisionOnlyChange(false) })
                PillChip("只看可识图", visionOnly, { onVisionOnlyChange(true) })
            }
        }
        Spacer(Modifier.height(6.dp))
        if (filtered.isEmpty()) {
            Text(
                "没有匹配的模型。可以关掉弹窗直接手动填写模型名称，或换一个关键词。",
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary,
                modifier = Modifier.padding(vertical = 16.dp),
            )
        } else {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 340.dp)) {
                items(filtered) { model ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(model) }
                            .padding(horizontal = 4.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                model,
                                style = MaterialTheme.typography.bodyLarge,
                                color = c.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (looksLikeVisionModel(model)) {
                                Text("可识图", style = MaterialTheme.typography.labelSmall, color = c.accent)
                            }
                        }
                        Icon(ToolIcons.ChevronRight, contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(16.dp))
                    }
                    HorizontalDivider(color = c.divider)
                }
            }
        }
    }
}
