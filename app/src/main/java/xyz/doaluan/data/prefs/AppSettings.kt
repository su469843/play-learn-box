package xyz.doaluan.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

private val Context.toolboxDataStore: DataStore<Preferences> by preferencesDataStore(name = "toolbox_settings")

object StyleFamilies {
    const val OPENAI = "openai"
    const val DEEPSEEK = "deepseek"
    val all = listOf(OPENAI, DEEPSEEK)

    fun label(id: String): String = when (id) {
        OPENAI -> "OpenAI 极简"
        else -> "DeepSeek 深蓝"
    }
}

object ThemeModes {
    const val SYSTEM = "system"
    const val LIGHT = "light"
    const val DARK = "dark"
    val all: List<Pair<String, String>> = listOf(
        SYSTEM to "跟随系统",
        LIGHT to "白天",
        DARK to "黑夜",
    )
}

@Serializable
data class AppearanceSettings(
    val style: String = StyleFamilies.OPENAI,
    val mode: String = ThemeModes.SYSTEM,
)

data class GrowthStoreState(
    val initialized: Boolean = false,
    val seenIds: Set<String> = emptySet(),
    val lastLevel: Int = 1,
)

private val Context.toolboxDataStore: DataStore<Preferences> by preferencesDataStore(name = "toolbox_settings")

@Serializable
data class AiEndpoint(
    val provider: String = Providers.DEEPSEEK,
    val baseUrl: String = "",
    val apiKey: String = "",
    val model: String = "",
)

@Serializable
data class AsrConfig(
    val engine: String = AsrEngines.LOCAL,
    val provider: String = Providers.BAILIAN,
    val baseUrl: String = "https://dashscope.aliyuncs.com/compatible-mode/v1",
    val apiKey: String = "",
    val model: String = "qwen3-asr-flash",
    val localLanguage: String = "auto",
    val modelSourceUrl: String = DEFAULT_SENSEVOICE_URL,
)

@Serializable
data class TtsConfig(
    val engine: String = TtsEngines.SYSTEM,
    val provider: String = Providers.OPENAI,
    val baseUrl: String = "https://api.openai.com/v1",
    val apiKey: String = "",
    val model: String = "tts-1",
    val voice: String = "alloy",
)

@Serializable
data class SettingsSnapshot(
    val llm: AiEndpoint = AiEndpoint(),
    val vision: AiEndpoint = AiEndpoint(),
    val asr: AsrConfig = AsrConfig(),
    val tts: TtsConfig = TtsConfig(),
    val appearance: AppearanceSettings = AppearanceSettings(),
)

data class CloudPreset(
    val id: String,
    val label: String,
    val baseUrl: String,
    val model: String,
    val voice: String = "",
)

object Providers {
    const val OPENAI = "openai"
    const val BAILIAN = "bailian"
    const val DEEPSEEK = "deepseek"
    const val GLM = "glm"
    const val TOKEN_PLAN = "token_plan"
    const val KIMI = "kimi"
    const val SILICONFLOW = "siliconflow"
    const val CUSTOM = "custom"

    val chatPresets: List<CloudPreset> = listOf(
        CloudPreset(DEEPSEEK, "DeepSeek", "https://api.deepseek.com/v1", "deepseek-flash"),
        CloudPreset(BAILIAN, "阿里云百炼", "https://dashscope.aliyuncs.com/compatible-mode/v1", "qwen-plus"),
        CloudPreset(TOKEN_PLAN, "百炼 Token Plan", "https://token-plan.cn-beijing.maas.aliyuncs.com/compatible-mode/v1", ""),
        CloudPreset(GLM, "智谱 GLM", "https://open.bigmodel.cn/api/paas/v4", "glm-4-flash"),
        CloudPreset(OPENAI, "OpenAI", "https://api.openai.com/v1", "gpt-4o-mini"),
        CloudPreset(KIMI, "Kimi", "https://api.moonshot.cn/v1", ""),
        CloudPreset(SILICONFLOW, "硅基流动", "https://api.siliconflow.cn/v1", ""),
        CloudPreset(CUSTOM, "自定义 / 中转", "", ""),
    )

    fun preset(id: String): CloudPreset? = chatPresets.firstOrNull { it.id == id }

    fun label(id: String): String = preset(id)?.label ?: id

    fun isTokenPlan(id: String): Boolean = id == TOKEN_PLAN

    /** 是否为百炼系（按量 / Token Plan）接口，用于语音能力的地址推导。 */
    fun isBailianFamily(id: String): Boolean = id == BAILIAN || id == TOKEN_PLAN

    fun providerNote(id: String): String = when (id) {
        TOKEN_PLAN -> "Token Plan 需使用套餐专属 API Key（通常以 sk-sp- 开头）和专属 Base URL，与按量付费的百炼 Key 不可混用；可点「自动获取模型」查看当前套餐可用的模型（部分套餐含视觉、语音模型，以列表为准）。"
        BAILIAN -> "百炼兼容模式同时支持文本、视觉（qwen-vl 系列）与语音识别（qwen3-asr-flash）；语音朗读走 DashScope 原生 qwen-tts。"
        DEEPSEEK -> "DeepSeek 现已支持全家桶能力：deepseek-flash 原生支持图像理解（视觉），语音识别走 POST /v1/tools/asr，语音合成走 POST /v1/tools/tts（音色 stella 海星 / tide 暗潮），与对话共用同一把 API Key；deepseek-v4-pro 仅支持文本。"
        GLM -> "智谱 GLM 使用 OpenAI 兼容接口，视觉可选 glm-4v 系列模型。"
        OPENAI -> "OpenAI 官方接口，文本、视觉、语音识别、语音朗读均可用。"
        KIMI -> "Kimi（Moonshot）使用 OpenAI 兼容接口，建议自动获取模型后选择可用模型。"
        SILICONFLOW -> "硅基流动聚合了多种开源模型，通过 OpenAI 兼容接口调用，建议自动获取模型后选择。"
        else -> "任何 OpenAI 兼容接口都可以接入：中转站、自建网关、本地部署的模型都可以，填好 Base URL 和 API Key 后点「自动获取模型」。"
    }

    fun visionDefaultModel(id: String): String = when (id) {
        OPENAI -> "gpt-4o-mini"
        BAILIAN -> "qwen-vl-max"
        DEEPSEEK -> "deepseek-flash"
        GLM -> "glm-4v-flash"
        else -> ""
    }

    fun visionBaseUrl(id: String): String = preset(id)?.baseUrl ?: ""
}

object AsrEngines {
    const val LOCAL = "local"
    const val OPENAI = "openai"
    const val BAILIAN = "bailian"
    const val DEEPSEEK = "deepseek"

    fun label(id: String): String = when (id) {
        LOCAL -> "本地识别"
        DEEPSEEK -> "DeepSeek 识别"
        OPENAI -> "OpenAI 识别"
        BAILIAN -> "百炼识别"
        else -> "云端识别"
    }
}

object TtsEngines {
    const val SYSTEM = "system"
    const val OPENAI = "openai"
    const val BAILIAN = "bailian"
    const val DEEPSEEK = "deepseek"

    fun label(id: String): String = when (id) {
        SYSTEM -> "系统朗读"
        DEEPSEEK -> "DeepSeek 朗读"
        OPENAI -> "OpenAI 朗读"
        BAILIAN -> "百炼朗读"
        else -> "云端朗读"
    }
}

object CloudSpeechPresets {
    val asr: List<CloudPreset> = listOf(
        CloudPreset(Providers.OPENAI, "OpenAI 格式（Whisper）", "https://api.openai.com/v1", "whisper-1"),
        CloudPreset(Providers.BAILIAN, "阿里云百炼格式", "https://dashscope.aliyuncs.com/compatible-mode/v1", "qwen3-asr-flash"),
        CloudPreset(Providers.DEEPSEEK, "DeepSeek 格式（tools/asr）", "https://api.deepseek.com/v1", "deepseek-asr"),
    )
    val tts: List<CloudPreset> = listOf(
        CloudPreset(Providers.OPENAI, "OpenAI", "https://api.openai.com/v1", "tts-1", "alloy"),
        CloudPreset(Providers.BAILIAN, "阿里云百炼", "https://dashscope.aliyuncs.com/api/v1", "qwen-tts", "Cherry"),
        CloudPreset(Providers.DEEPSEEK, "DeepSeek（tools/tts）", "https://api.deepseek.com/v1", "deepseek-tts", "stella"),
    )

    fun asrPreset(id: String): CloudPreset = asr.firstOrNull { it.id == id } ?: asr.first()
    fun ttsPreset(id: String): CloudPreset = tts.firstOrNull { it.id == id } ?: tts.first()
}

const val DEFAULT_SENSEVOICE_URL =
    "https://hf-mirror.com/csukuangfj/sherpa-onnx-sense-voice-zh-en-ja-ko-yue-2024-07-17/resolve/main"

val DEFAULT_LLM = AiEndpoint(
    provider = Providers.DEEPSEEK,
    baseUrl = "https://api.deepseek.com/v1",
    apiKey = "",
    model = "deepseek-flash",
)

val DEFAULT_VISION = AiEndpoint(
    provider = Providers.BAILIAN,
    baseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1",
    apiKey = "",
    model = "qwen-vl-max",
)

class SettingsStore(private val context: Context) {

    private object K {
        val LLM_PROVIDER = stringPreferencesKey("llm_provider")
        val LLM_BASE = stringPreferencesKey("llm_base")
        val LLM_KEY = stringPreferencesKey("llm_key")
        val LLM_MODEL = stringPreferencesKey("llm_model")

        val VISION_PROVIDER = stringPreferencesKey("vision_provider")
        val VISION_BASE = stringPreferencesKey("vision_base")
        val VISION_KEY = stringPreferencesKey("vision_key")
        val VISION_MODEL = stringPreferencesKey("vision_model")

        val ASR_ENGINE = stringPreferencesKey("asr_engine")
        val ASR_PROVIDER = stringPreferencesKey("asr_provider")
        val ASR_BASE = stringPreferencesKey("asr_base")
        val ASR_KEY = stringPreferencesKey("asr_key")
        val ASR_MODEL = stringPreferencesKey("asr_model")
        val ASR_LANG = stringPreferencesKey("asr_lang")
        val ASR_MODEL_URL = stringPreferencesKey("asr_model_url")

        val TTS_ENGINE = stringPreferencesKey("tts_engine")
        val TTS_PROVIDER = stringPreferencesKey("tts_provider")
        val TTS_BASE = stringPreferencesKey("tts_base")
        val TTS_KEY = stringPreferencesKey("tts_key")
        val TTS_MODEL = stringPreferencesKey("tts_model")
        val TTS_VOICE = stringPreferencesKey("tts_voice")

        val APPEARANCE_STYLE = stringPreferencesKey("appearance_style")
        val APPEARANCE_MODE = stringPreferencesKey("appearance_mode")

        val GROWTH_SEEN = stringPreferencesKey("growth_seen_ids")
        val GROWTH_LEVEL = intPreferencesKey("growth_last_level")
        val GROWTH_INIT = booleanPreferencesKey("growth_initialized")
    }

    val appearance: Flow<AppearanceSettings> = context.toolboxDataStore.data.map { p ->
        AppearanceSettings(
            style = p[K.APPEARANCE_STYLE] ?: StyleFamilies.OPENAI,
            mode = p[K.APPEARANCE_MODE] ?: ThemeModes.SYSTEM,
        )
    }

    val llm: Flow<AiEndpoint> = context.toolboxDataStore.data.map { p ->
        AiEndpoint(
            provider = p[K.LLM_PROVIDER] ?: DEFAULT_LLM.provider,
            baseUrl = p[K.LLM_BASE] ?: DEFAULT_LLM.baseUrl,
            apiKey = p[K.LLM_KEY] ?: "",
            model = p[K.LLM_MODEL] ?: DEFAULT_LLM.model,
        )
    }

    val vision: Flow<AiEndpoint> = context.toolboxDataStore.data.map { p ->
        AiEndpoint(
            provider = p[K.VISION_PROVIDER] ?: DEFAULT_VISION.provider,
            baseUrl = p[K.VISION_BASE] ?: DEFAULT_VISION.baseUrl,
            apiKey = p[K.VISION_KEY] ?: "",
            model = p[K.VISION_MODEL] ?: DEFAULT_VISION.model,
        )
    }

    val asr: Flow<AsrConfig> = context.toolboxDataStore.data.map { p ->
        AsrConfig(
            engine = p[K.ASR_ENGINE] ?: AsrEngines.LOCAL,
            provider = p[K.ASR_PROVIDER] ?: Providers.BAILIAN,
            baseUrl = p[K.ASR_BASE] ?: "https://dashscope.aliyuncs.com/compatible-mode/v1",
            apiKey = p[K.ASR_KEY] ?: "",
            model = p[K.ASR_MODEL] ?: "qwen3-asr-flash",
            localLanguage = p[K.ASR_LANG] ?: "auto",
            modelSourceUrl = p[K.ASR_MODEL_URL] ?: DEFAULT_SENSEVOICE_URL,
        )
    }

    val tts: Flow<TtsConfig> = context.toolboxDataStore.data.map { p ->
        TtsConfig(
            engine = p[K.TTS_ENGINE] ?: TtsEngines.SYSTEM,
            provider = p[K.TTS_PROVIDER] ?: Providers.OPENAI,
            baseUrl = p[K.TTS_BASE] ?: "https://api.openai.com/v1",
            apiKey = p[K.TTS_KEY] ?: "",
            model = p[K.TTS_MODEL] ?: "tts-1",
            voice = p[K.TTS_VOICE] ?: "alloy",
        )
    }

    suspend fun saveLlm(c: AiEndpoint) {
        context.toolboxDataStore.edit { p ->
            p[K.LLM_PROVIDER] = c.provider
            p[K.LLM_BASE] = c.baseUrl
            p[K.LLM_KEY] = c.apiKey
            p[K.LLM_MODEL] = c.model
        }
    }

    suspend fun saveVision(c: AiEndpoint) {
        context.toolboxDataStore.edit { p ->
            p[K.VISION_PROVIDER] = c.provider
            p[K.VISION_BASE] = c.baseUrl
            p[K.VISION_KEY] = c.apiKey
            p[K.VISION_MODEL] = c.model
        }
    }

    suspend fun saveAsr(c: AsrConfig) {
        context.toolboxDataStore.edit { p ->
            p[K.ASR_ENGINE] = c.engine
            p[K.ASR_PROVIDER] = c.provider
            p[K.ASR_BASE] = c.baseUrl
            p[K.ASR_KEY] = c.apiKey
            p[K.ASR_MODEL] = c.model
            p[K.ASR_LANG] = c.localLanguage
            p[K.ASR_MODEL_URL] = c.modelSourceUrl
        }
    }

    suspend fun saveTts(c: TtsConfig) {
        context.toolboxDataStore.edit { p ->
            p[K.TTS_ENGINE] = c.engine
            p[K.TTS_PROVIDER] = c.provider
            p[K.TTS_BASE] = c.baseUrl
            p[K.TTS_KEY] = c.apiKey
            p[K.TTS_MODEL] = c.model
            p[K.TTS_VOICE] = c.voice
        }
    }

    suspend fun saveAppearance(a: AppearanceSettings) {
        context.toolboxDataStore.edit { p ->
            p[K.APPEARANCE_STYLE] = a.style
            p[K.APPEARANCE_MODE] = a.mode
        }
    }

    suspend fun growthState(): GrowthStoreState {
        val p = context.toolboxDataStore.data.first()
        return GrowthStoreState(
            initialized = p[K.GROWTH_INIT] ?: false,
            seenIds = (p[K.GROWTH_SEEN] ?: "").split(",").filter { it.isNotBlank() }.toSet(),
            lastLevel = p[K.GROWTH_LEVEL] ?: 1,
        )
    }

    suspend fun saveGrowthState(initialized: Boolean, seenIds: Set<String>, lastLevel: Int) {
        context.toolboxDataStore.edit { p ->
            p[K.GROWTH_INIT] = initialized
            p[K.GROWTH_SEEN] = seenIds.sorted().joinToString(",")
            p[K.GROWTH_LEVEL] = lastLevel
        }
    }

    suspend fun snapshot(): SettingsSnapshot = SettingsSnapshot(
        llm = llm.first(),
        vision = vision.first(),
        asr = asr.first(),
        tts = tts.first(),
        appearance = appearance.first(),
    )

    suspend fun restore(s: SettingsSnapshot) {
        saveLlm(s.llm)
        saveVision(s.vision)
        saveAsr(s.asr)
        saveTts(s.tts)
        saveAppearance(s.appearance)
    }
}
