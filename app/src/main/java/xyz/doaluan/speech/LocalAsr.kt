package xyz.doaluan.speech

import android.content.Context
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineSenseVoiceModelConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import xyz.doaluan.ai.AiException
import xyz.doaluan.util.TextUtils
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/**
 * 本地离线语音识别：阿里开源 SenseVoiceSmall（sherpa-onnx）。
 * 模型文件放在 filesDir/sensevoice/ 下（model.int8.onnx + tokens.txt），可在设置里下载。
 */
class LocalAsr(
    private val context: Context,
    private val http: OkHttpClient,
) {
    private var recognizer: OfflineRecognizer? = null
    private var recognizerLang: String? = null

    fun modelDir(): File = File(context.filesDir, "sensevoice")
    fun modelFile(): File = File(modelDir(), "model.int8.onnx")
    fun tokensFile(): File = File(modelDir(), "tokens.txt")

    fun isModelReady(): Boolean {
        val m = modelFile()
        val t = tokensFile()
        return m.exists() && m.length() > 1_000_000 && t.exists() && t.length() > 100
    }

    fun modelSizeBytes(): Long =
        (if (modelFile().exists()) modelFile().length() else 0) + (if (tokensFile().exists()) tokensFile().length() else 0)

    @Synchronized
    private fun ensureRecognizer(language: String): OfflineRecognizer {
        val cached = recognizer
        if (cached != null && recognizerLang == language) return cached
        if (!isModelReady()) throw AiException("本地语音模型尚未下载，请到「设置 → 语音识别」里下载 SenseVoice 模型")
        val lang = if (language in listOf("auto", "zh", "en", "ja", "ko", "yue")) language else "auto"
        return try {
            val config = OfflineRecognizerConfig.builder()
                .setFeatureConfig(
                    FeatureConfig.builder()
                        .setSampleRate(16000)
                        .setFeatureDim(80)
                        .build()
                )
                .setOfflineModelConfig(
                    OfflineModelConfig.builder()
                        .setSenseVoice(
                            OfflineSenseVoiceModelConfig.builder()
                                .setModel(modelFile().absolutePath)
                                .setLanguage(lang)
                                .setInverseTextNormalization(true)
                                .build()
                        )
                        .setTokens(tokensFile().absolutePath)
                        .setNumThreads(2)
                        .setDebug(false)
                        .setProvider("cpu")
                        .build()
                )
                .build()
            val created = OfflineRecognizer(config)
            runCatching { cached?.release() }
            recognizer = created
            recognizerLang = language
            created
        } catch (t: Throwable) {
            throw AiException("本地语音识别引擎不可用（当前设备架构可能不受支持）：${t.message ?: t.javaClass.simpleName}")
        }
    }

    @Synchronized
    fun recognize(samples: FloatArray, language: String = "auto"): String {
        if (samples.isEmpty()) return ""
        val rec = ensureRecognizer(language)
        return try {
            val stream = rec.createStream()
            stream.acceptWaveform(samples, 16000)
            rec.decode(stream)
            val text = rec.getResult(stream).text
            stream.release()
            TextUtils.cleanAsrText(text)
        } catch (t: Throwable) {
            if (t is AiException) throw t
            throw AiException("本地语音识别失败：${t.message ?: t.javaClass.simpleName}")
        }
    }

    suspend fun downloadModel(sourceUrl: String, onProgress: (Float) -> Unit) = withContext(Dispatchers.IO) {
        val base = sourceUrl.trim().trimEnd('/')
        if (base.isBlank()) throw AiException("请填写 SenseVoice 模型下载地址")
        val dir = modelDir()
        if (!dir.exists() && !dir.mkdirs()) throw AiException("无法创建模型目录")
        val downloader = http.newBuilder()
            .callTimeout(0, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .build()

        val modelPart = File(dir, "model.int8.onnx.part")
        downloadTo(downloader, "$base/model.int8.onnx", modelPart) { p -> onProgress(p * 0.96f) }
        if (modelFile().exists()) modelFile().delete()
        if (!modelPart.renameTo(modelFile())) throw AiException("保存模型文件失败")

        val tokensPart = File(dir, "tokens.txt.part")
        downloadTo(downloader, "$base/tokens.txt", tokensPart) { p -> onProgress(0.96f + p * 0.04f) }
        if (tokensFile().exists()) tokensFile().delete()
        if (!tokensPart.renameTo(tokensFile())) throw AiException("保存词表文件失败")
        onProgress(1f)
        runCatching { modelPart.delete(); tokensPart.delete() }
    }

    private fun downloadTo(client: OkHttpClient, url: String, target: File, onProgress: (Float) -> Unit) {
        val response = try {
            client.newCall(Request.Builder().url(url).build()).execute()
        } catch (e: Exception) {
            throw AiException("下载失败：${e.message ?: "网络错误"}")
        }
        response.use { res ->
            if (!res.isSuccessful) throw AiException("下载失败（HTTP ${res.code}）")
            val body = res.body ?: throw AiException("下载失败：响应为空")
            val total = body.contentLength()
            var read = 0L
            var lastTick = 0L
            body.byteStream().use { input ->
                FileOutputStream(target).use { output ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        output.write(buf, 0, n)
                        read += n
                        val now = System.currentTimeMillis()
                        if (total > 0 && now - lastTick > 120) {
                            lastTick = now
                            onProgress((read.toFloat() / total).coerceIn(0f, 1f))
                        }
                    }
                }
            }
        }
    }

    @Synchronized
    fun release() {
        runCatching { recognizer?.release() }
        recognizer = null
        recognizerLang = null
    }
}
