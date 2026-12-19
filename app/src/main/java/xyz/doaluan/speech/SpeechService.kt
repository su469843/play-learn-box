package xyz.doaluan.speech

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import xyz.doaluan.ai.AiClient
import xyz.doaluan.data.prefs.AsrEngines
import xyz.doaluan.data.prefs.SettingsStore

class SpeechService(
    private val settingsStore: SettingsStore,
    private val aiClient: AiClient,
    private val localAsr: LocalAsr,
) {
    /**
     * 识别一段录音：按设置选择本地 SenseVoice / OpenAI 格式 / 阿里云百炼格式。
     * languageOverride 传 "en"/"zh" 可强制语言，null 时使用设置里的语言。
     */
    suspend fun transcribe(wav: WavData, languageOverride: String? = null): String {
        val cfg = settingsStore.asr.first()
        return when (cfg.engine) {
            AsrEngines.LOCAL -> withContext(Dispatchers.Default) {
                localAsr.recognize(wav.samples, languageOverride ?: cfg.localLanguage)
            }
            AsrEngines.OPENAI -> aiClient.transcribeOpenAi(cfg.baseUrl, cfg.apiKey, cfg.model, wav.wav, languageOverride)
            AsrEngines.DEEPSEEK -> aiClient.transcribeDeepSeek(cfg.baseUrl, cfg.apiKey, wav.wav)
            else -> aiClient.transcribeBailian(cfg.baseUrl, cfg.apiKey, cfg.model, wav.wav, languageOverride)
        }
    }
}
