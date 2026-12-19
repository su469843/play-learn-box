package xyz.doaluan.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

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
    const val CUSTOM = "custom"

    val chatPresets: List<CloudPreset> = listOf(
        CloudPreset(OPENAI, "OpenAI", "https://api.openai.com/v1", "gpt-4o-mini"),
        CloudPreset(BAILIAN, "阿里云百炼", "https://dashscope.aliyuncs.com/compatible-mode/v1", "qwen-plus"),
        CloudPreset(DEEPSEEK, "DeepSeek", "https://api.deepseek.com/v1", "deepseek-chat"),
        CloudPreset(GLM, "智谱 GLM", "https://open.bigmodel.cn/api/paas/v4", "glm-4-flash"),
        CloudPreset(CUSTOM, "自定义", "", ""),
    )

    fun preset(id: String): CloudPreset? = chatPresets.firstOrNull { it.id == id }

    fun label(id: String): String = preset(id)?.label ?: id

    fun visionDefaultModel(id: String): String = when (id) {
        OPENAI -> "gpt-4o-mini"
        BAILIAN -> "qwen-vl-max"
        DEEPSEEK -> "deepseek-chat"
        GLM -> "glm-4v-flash"
        else -> ""
    }

    fun visionBaseUrl(id: String): String = preset(id)?.baseUrl ?: ""
}

object AsrEngines {
    const val LOCAL = "local"
    const val OPENAI = "openai"
    const val BAILIAN = "bailian"
}

object TtsEngines {
    const val SYSTEM = "system"
    const val OPENAI = "openai"
    const val BAILIAN = "bailian"
}

object CloudSpeechPresets {
    val asr: List<CloudPreset> = listOf(
        CloudPreset(Providers.OPENAI, "OpenAI 格式（Whisper）", "https://api.openai.com/v1", "whisper-1"),
        CloudPreset(Providers.BAILIAN, "阿里云百炼格式", "https://dashscope.aliyuncs.com/compatible-mode/v1", "qwen3-asr-flash"),
    )
    val tts: List<CloudPreset> = listOf(
        CloudPreset(Providers.OPENAI, "OpenAI", "https://api.openai.com/v1", "tts-1", "alloy"),
        CloudPreset(Providers.BAILIAN, "阿里云百炼", "https://dashscope.aliyuncs.com/api/v1", "qwen-tts", "Cherry"),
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
    model = "deepseek-chat",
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

    suspend fun snapshot(): SettingsSnapshot = SettingsSnapshot(
        llm = llm.first(),
        vision = vision.first(),
        asr = asr.first(),
        tts = tts.first(),
    )

    suspend fun restore(s: SettingsSnapshot) {
        saveLlm(s.llm)
        saveVision(s.vision)
        saveAsr(s.asr)
        saveTts(s.tts)
    }
}
