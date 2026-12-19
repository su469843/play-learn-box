package xyz.doaluan.speech

import android.content.Context
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import xyz.doaluan.ai.AiClient
import xyz.doaluan.data.prefs.SettingsStore
import xyz.doaluan.data.prefs.TtsEngines
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * 语音朗读：支持系统 TTS、OpenAI 格式、阿里云百炼格式；云端失败自动回退系统朗读。
 */
class TtsManager(
    private val context: Context,
    private val settingsStore: SettingsStore,
    private val aiClient: AiClient,
    private val scope: CoroutineScope,
) {
    private val _speaking = MutableStateFlow(false)
    val speaking: StateFlow<Boolean> = _speaking

    private val _notices = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val notices: SharedFlow<String> = _notices

    private var systemTts: TextToSpeech? = null
    private var systemReady = false
    private var pending: PendingSpeech? = null
    private var player: MediaPlayer? = null
    private var speakJob: Job? = null
    private val utteranceCallbacks = ConcurrentHashMap<String, () -> Unit>()

    private data class PendingSpeech(val text: String, val lang: String, val onDone: (() -> Unit)?)

    private fun ensureSystemTts() {
        if (systemTts != null) return
        systemTts = TextToSpeech(context.applicationContext) { status ->
            systemReady = status == TextToSpeech.SUCCESS
            if (systemReady) {
                systemTts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _speaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        _speaking.value = false
                        utteranceId?.let { id -> utteranceCallbacks.remove(id)?.invoke() }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _speaking.value = false
                        utteranceId?.let { id -> utteranceCallbacks.remove(id)?.invoke() }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        _speaking.value = false
                        utteranceId?.let { id -> utteranceCallbacks.remove(id)?.invoke() }
                    }
                })
                val p = pending
                pending = null
                if (p != null) speakSystem(p.text, p.lang, p.onDone)
            } else {
                pending = null
                _notices.tryEmit("系统语音朗读初始化失败")
            }
        }
    }

    private fun speakSystem(text: String, lang: String, onDone: (() -> Unit)?) {
        ensureSystemTts()
        if (!systemReady) {
            pending = PendingSpeech(text, lang, onDone)
            return
        }
        val engine = systemTts ?: return
        val locale = when (lang) {
            "en" -> Locale.US
            "zh" -> Locale.SIMPLIFIED_CHINESE
            else -> Locale.getDefault()
        }
        val result = engine.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.getDefault())
        }
        engine.setSpeechRate(0.95f)
        val id = "utt_${System.nanoTime()}"
        if (onDone != null) utteranceCallbacks[id] = onDone
        _speaking.value = true
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
    }

    fun speak(text: String, lang: String = "auto", onDone: (() -> Unit)? = null) {
        val clean = text.trim()
        if (clean.isBlank()) {
            onDone?.invoke()
            return
        }
        speakJob?.cancel()
        stopPlaybackOnly()
        runCatching { systemTts?.stop() }
        speakJob = scope.launch {
            val cfg = settingsStore.tts.first()
            when (cfg.engine) {
                TtsEngines.OPENAI -> try {
                    val bytes = aiClient.speechOpenAi(cfg.baseUrl, cfg.apiKey, cfg.model, cfg.voice, clean)
                    playCloud(bytes, "mp3", lang, clean, onDone)
                } catch (e: Exception) {
                    _notices.tryEmit("云端朗读失败，已改用系统朗读：${e.message}")
                    speakSystem(clean, lang, onDone)
                }
                TtsEngines.BAILIAN -> try {
                    val bytes = aiClient.speechBailian(cfg.baseUrl, cfg.apiKey, cfg.model, cfg.voice, clean)
                    playCloud(bytes, "wav", lang, clean, onDone)
                } catch (e: Exception) {
                    _notices.tryEmit("云端朗读失败，已改用系统朗读：${e.message}")
                    speakSystem(clean, lang, onDone)
                }
                TtsEngines.DEEPSEEK -> try {
                    val bytes = aiClient.speechDeepSeek(cfg.baseUrl, cfg.apiKey, cfg.voice, clean)
                    playCloud(bytes, "wav", lang, clean, onDone)
                } catch (e: Exception) {
                    _notices.tryEmit("DeepSeek 朗读失败，已改用系统朗读：${e.message}")
                    speakSystem(clean, lang, onDone)
                }
                else -> speakSystem(clean, lang, onDone)
            }
        }
    }

    private suspend fun playCloud(bytes: ByteArray, ext: String, lang: String, text: String, onDone: (() -> Unit)?) {
        if (bytes.isEmpty()) throw IllegalStateException("云端朗读返回了空音频")
        val file = File(context.cacheDir, "tts_${System.currentTimeMillis()}.$ext")
        withContext(Dispatchers.IO) { file.writeBytes(bytes) }
        stopPlaybackOnly()
        val mp = MediaPlayer()
        try {
            mp.setDataSource(file.absolutePath)
            mp.setOnCompletionListener {
                _speaking.value = false
                onDone?.invoke()
                runCatching { mp.release() }
                file.delete()
            }
            mp.setOnErrorListener { _, _, _ ->
                _speaking.value = false
                runCatching { mp.release() }
                file.delete()
                true
            }
            mp.prepare()
            player = mp
            _speaking.value = true
            mp.start()
        } catch (e: Exception) {
            runCatching { mp.release() }
            file.delete()
            throw e
        }
    }

    fun stop() {
        speakJob?.cancel()
        stopPlaybackOnly()
        runCatching { systemTts?.stop() }
        _speaking.value = false
    }

    private fun stopPlaybackOnly() {
        val p = player
        player = null
        if (p != null) {
            runCatching { p.stop() }
            runCatching { p.release() }
        }
    }
}
