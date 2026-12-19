package xyz.doaluan.ai

import android.util.Base64
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import xyz.doaluan.data.prefs.AiEndpoint
import xyz.doaluan.data.prefs.Providers
import xyz.doaluan.data.repo.UsageRepository
import xyz.doaluan.util.TextUtils
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class AiException(message: String) : Exception(message)

object AiJson {
    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = false
    }
}

fun providerLabel(id: String): String = Providers.label(id)

private data class HttpResult(
    val code: Int,
    val body: String,
    val bytes: ByteArray? = null,
    val contentType: String? = null,
)

class AiClient(
    private val usageRepository: UsageRepository,
    private val http: OkHttpClient = defaultHttpClient(),
) {
    companion object {
        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .readTimeout(180, TimeUnit.SECONDS)
            .callTimeout(300, TimeUnit.SECONDS)
            .build()
    }

    private suspend fun call(request: Request): HttpResult = suspendCancellableCoroutine { cont ->
        val call = http.newCall(request)
        cont.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (!cont.isActive) return
                val msg = when (e) {
                    is SocketTimeoutException -> "请求超时，请检查网络后重试"
                    else -> "网络请求失败：${e.message ?: e.javaClass.simpleName}"
                }
                cont.resumeWithException(AiException(msg))
            }

            override fun onResponse(call: Call, response: Response) {
                try {
                    response.use { r ->
                        val ct = r.header("Content-Type")
                        val result = if (ct != null && ct.startsWith("audio/")) {
                            HttpResult(r.code, "", r.body?.bytes() ?: ByteArray(0), ct)
                        } else {
                            HttpResult(r.code, r.body?.string() ?: "", null, ct)
                        }
                        if (cont.isActive) cont.resume(result)
                    }
                } catch (e: Exception) {
                    if (cont.isActive) cont.resumeWithException(AiException("读取响应失败：${e.message}"))
                }
            }
        })
    }

    private fun errorMessage(code: Int, body: String): String {
        val detail = runCatching {
            val root = AiJson.json.parseToJsonElement(body).jsonObject
            when (val err = root["error"]) {
                is JsonPrimitive -> err.contentOrNull
                is JsonObject -> err["message"]?.jsonPrimitive?.contentOrNull
                else -> root["message"]?.jsonPrimitive?.contentOrNull
            }
        }.getOrNull()
        val hint = when (code) {
            400 -> "请求参数有误"
            401 -> "API Key 无效或已过期"
            403 -> "没有权限访问该模型"
            404 -> "接口地址或模型不存在"
            429 -> "请求太频繁或额度不足"
            in 500..599 -> "服务端错误"
            else -> "请求失败"
        }
        val suffix = if (!detail.isNullOrBlank()) "：${detail.take(200)}" else ""
        return "$hint（HTTP $code）$suffix"
    }

    private suspend fun recordUsage(capability: String, endpoint: AiEndpoint, root: JsonObject) {
        val usage = root["usage"] as? JsonObject ?: return
        val prompt = usage["prompt_tokens"]?.jsonPrimitive?.longOrNull ?: 0L
        val completion = usage["completion_tokens"]?.jsonPrimitive?.longOrNull ?: 0L
        val total = usage["total_tokens"]?.jsonPrimitive?.longOrNull ?: (prompt + completion)
        if (prompt == 0L && completion == 0L && total == 0L) return
        usageRepository.record(
            capability = capability,
            provider = providerLabel(endpoint.provider),
            model = endpoint.model,
            prompt = prompt,
            completion = completion,
            total = total,
        )
    }

    private fun checkEndpoint(endpoint: AiEndpoint, purpose: String) {
        if (endpoint.baseUrl.isBlank()) throw AiException("请先在设置中配置「$purpose」的接口地址")
        if (endpoint.apiKey.isBlank()) throw AiException("请先在设置中配置「$purpose」的 API Key")
        if (endpoint.model.isBlank()) throw AiException("请先在设置中配置「$purpose」的模型名称")
    }

    private fun parseChatContent(root: JsonObject): String {
        val choices = root["choices"] as? JsonArray ?: throw AiException("AI 返回格式异常：缺少 choices")
        val message = (choices.firstOrNull() as? JsonObject)?.get("message") as? JsonObject
            ?: throw AiException("AI 返回格式异常：缺少 message")
        return when (val content = message["content"]) {
            null -> throw AiException("AI 返回了空内容")
            is JsonPrimitive -> content.contentOrNull ?: ""
            is JsonArray -> content.joinToString("") { el ->
                ((el as? JsonObject)?.get("text") as? JsonPrimitive)?.contentOrNull ?: ""
            }
            else -> content.toString()
        }.trim()
    }

    /** 拉取 OpenAI 兼容接口的模型列表：GET {base}/models（部分服务 /v1/models 不存在时回退到 /models）。 */
    suspend fun listModels(baseUrl: String, apiKey: String): List<String> {
        if (baseUrl.isBlank()) throw AiException("先填写接口地址 Base URL")
        val base = baseUrl.trim().trimEnd('/')
        fun requestFor(root: String): Request = Request.Builder()
            .url("$root/models")
            .header("Content-Type", "application/json")
            .apply { if (apiKey.isNotBlank()) header("Authorization", "Bearer ${apiKey.trim()}") }
            .get()
            .build()
        var res = call(requestFor(base))
        if (res.code == 404 && base.endsWith("/v1")) {
            res = call(requestFor(base.removeSuffix("/v1")))
        }
        if (res.code !in 200..299) throw AiException(errorMessage(res.code, res.body))
        val root = runCatching { AiJson.json.parseToJsonElement(res.body).jsonObject }
            .getOrElse { throw AiException("模型列表返回内容无法解析") }
        val data = (root["data"] as? JsonArray) ?: (root["models"] as? JsonArray)
        val ids = data?.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            (obj["id"] as? JsonPrimitive)?.contentOrNull ?: (obj["name"] as? JsonPrimitive)?.contentOrNull
        }.orEmpty().filter { it.isNotBlank() }.distinct().sorted()
        if (ids.isEmpty()) throw AiException("没有获取到可用模型，请检查接口地址与 Key，或直接手动填写模型名称")
        return ids
    }

    suspend fun chat(
        endpoint: AiEndpoint,
        capability: String,
        messages: List<JsonObject>,
        temperature: Double = 0.4,
        maxTokens: Int? = null,
    ): String {
        checkEndpoint(endpoint, if (capability == "vision") "视觉模型" else "文本模型")
        val base = endpoint.baseUrl.trim().trimEnd('/')
        val body = buildJsonObject {
            put("model", endpoint.model)
            putJsonArray("messages") { messages.forEach { add(it) } }
            put("temperature", temperature)
            put("stream", false)
            if (maxTokens != null) put("max_tokens", maxTokens)
        }
        val request = Request.Builder()
            .url("$base/chat/completions")
            .header("Authorization", "Bearer ${endpoint.apiKey.trim()}")
            .header("Content-Type", "application/json")
            .post(body.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        val res = call(request)
        if (res.code !in 200..299) throw AiException(errorMessage(res.code, res.body))
        val root = runCatching { AiJson.json.parseToJsonElement(res.body).jsonObject }
            .getOrElse { throw AiException("AI 返回内容无法解析") }
        recordUsage(capability, endpoint, root)
        val content = parseChatContent(root)
        if (content.isBlank()) throw AiException("AI 返回了空内容")
        return content
    }

    // ---------- 语音识别 ASR ----------

    suspend fun transcribeOpenAi(
        baseUrl: String,
        apiKey: String,
        model: String,
        wav: ByteArray,
        language: String? = null,
    ): String {
        if (baseUrl.isBlank()) throw AiException("请先配置语音识别的接口地址")
        if (apiKey.isBlank()) throw AiException("请先配置语音识别的 API Key")
        if (model.isBlank()) throw AiException("请先配置语音识别模型")
        val base = baseUrl.trim().trimEnd('/')
        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", "audio.wav", wav.toRequestBody("audio/wav".toMediaType()))
            .addFormDataPart("model", model)
            .addFormDataPart("response_format", "json")
        if (!language.isNullOrBlank() && language != "auto") {
            multipart.addFormDataPart("language", language)
        }
        val request = Request.Builder()
            .url("$base/audio/transcriptions")
            .header("Authorization", "Bearer ${apiKey.trim()}")
            .post(multipart.build())
            .build()
        val res = call(request)
        if (res.code !in 200..299) throw AiException(errorMessage(res.code, res.body))
        val text = runCatching {
            AiJson.json.parseToJsonElement(res.body).jsonObject["text"]?.jsonPrimitive?.contentOrNull
        }.getOrNull() ?: res.body.trim()
        return TextUtils.cleanAsrText(text)
    }

    /** 阿里云百炼格式：兼容模式 chat/completions + input_audio（如 qwen3-asr-flash / qwen-audio-asr）。 */
    suspend fun transcribeBailian(
        baseUrl: String,
        apiKey: String,
        model: String,
        wav: ByteArray,
        language: String? = null,
    ): String {
        if (baseUrl.isBlank()) throw AiException("请先配置语音识别的接口地址")
        if (apiKey.isBlank()) throw AiException("请先配置语音识别的 API Key")
        if (model.isBlank()) throw AiException("请先配置语音识别模型")
        val base = baseUrl.trim().trimEnd('/')
        val b64 = Base64.encodeToString(wav, Base64.NO_WRAP)
        val body = buildJsonObject {
            put("model", model)
            putJsonArray("messages") {
                addJsonObject {
                    put("role", "user")
                    putJsonArray("content") {
                        addJsonObject {
                            put("type", "input_audio")
                            putJsonObject("input_audio") {
                                put("data", "data:audio/wav;base64,$b64")
                            }
                        }
                    }
                }
            }
            put("stream", false)
            putJsonObject("asr_options") {
                if (!language.isNullOrBlank() && language != "auto") put("language", language)
                put("enable_itn", true)
            }
        }
        val request = Request.Builder()
            .url("$base/chat/completions")
            .header("Authorization", "Bearer ${apiKey.trim()}")
            .header("Content-Type", "application/json")
            .post(body.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        val res = call(request)
        if (res.code !in 200..299) throw AiException(errorMessage(res.code, res.body))
        val root = runCatching { AiJson.json.parseToJsonElement(res.body).jsonObject }
            .getOrElse { throw AiException("语音识别返回内容无法解析") }
        recordUsage(
            "asr",
            AiEndpoint(provider = Providers.BAILIAN, baseUrl = base, apiKey = apiKey, model = model),
            root,
        )
        return TextUtils.cleanAsrText(parseChatContent(root))
    }

    /** DeepSeek 官方语音识别：POST {base}/v1/tools/asr，multipart 字段 file（16 位 PCM WAV，≤120 秒，自动识别语种）。 */
    suspend fun transcribeDeepSeek(baseUrl: String, apiKey: String, wav: ByteArray): String {
        if (baseUrl.isBlank()) throw AiException("请先配置语音识别的接口地址")
        if (apiKey.isBlank()) throw AiException("请先配置语音识别的 API Key")
        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", "audio.wav", wav.toRequestBody("audio/wav".toMediaType()))
            .build()
        val request = Request.Builder()
            .url(deepSeekToolsUrl(baseUrl, "asr"))
            .header("Authorization", "Bearer ${apiKey.trim()}")
            .post(multipart)
            .build()
        val res = call(request)
        if (res.code !in 200..299) throw AiException(errorMessage(res.code, res.body))
        val text = runCatching {
            AiJson.json.parseToJsonElement(res.body).jsonObject["text"]?.jsonPrimitive?.contentOrNull
        }.getOrNull() ?: res.body.trim()
        return TextUtils.cleanAsrText(text)
    }

    private fun deepSeekToolsUrl(baseUrl: String, tool: String): String {
        val base = baseUrl.trim().trimEnd('/')
        return when {
            base.endsWith("/v1") -> "$base/tools/$tool"
            base.endsWith("/v1/tools") -> "$base/$tool"
            base.contains("/v1/") -> base.substringBefore("/v1/") + "/v1/tools/$tool"
            else -> "$base/v1/tools/$tool"
        }
    }

    // ---------- 语音朗读 TTS ----------

    /** DeepSeek 官方语音合成：POST {base}/v1/tools/tts，返回 WAV 音频字节。音色：stella 海星（女声）/ tide 暗潮（男声）。 */
    suspend fun speechDeepSeek(baseUrl: String, apiKey: String, voice: String, text: String): ByteArray {
        if (baseUrl.isBlank()) throw AiException("请先配置语音朗读的接口地址")
        if (apiKey.isBlank()) throw AiException("请先配置语音朗读的 API Key")
        val voiceId = when (voice.trim().lowercase()) {
            "", "海星", "stella" -> "stella"
            "暗潮", "tide" -> "tide"
            else -> voice.trim()
        }
        val body = buildJsonObject {
            put("text", text)
            put("voice_id", voiceId)
            put("format", "wav")
            put("filter_markdown", true)
        }
        val request = Request.Builder()
            .url(deepSeekToolsUrl(baseUrl, "tts"))
            .header("Authorization", "Bearer ${apiKey.trim()}")
            .header("Content-Type", "application/json")
            .post(body.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        val res = call(request)
        if (res.code !in 200..299) throw AiException(errorMessage(res.code, res.body))
        val bytes = res.bytes ?: res.body.toByteArray()
        if (bytes.isEmpty()) throw AiException("语音合成返回了空音频")
        return bytes
    }

    /** OpenAI 格式：POST /audio/speech 返回 mp3 字节。 */
    suspend fun speechOpenAi(baseUrl: String, apiKey: String, model: String, voice: String, text: String): ByteArray {
        if (baseUrl.isBlank()) throw AiException("请先配置语音朗读的接口地址")
        if (apiKey.isBlank()) throw AiException("请先配置语音朗读的 API Key")
        val base = baseUrl.trim().trimEnd('/')
        val body = buildJsonObject {
            put("model", model.ifBlank { "tts-1" })
            put("input", text)
            put("voice", voice.ifBlank { "alloy" })
            put("response_format", "mp3")
        }
        val request = Request.Builder()
            .url("$base/audio/speech")
            .header("Authorization", "Bearer ${apiKey.trim()}")
            .header("Content-Type", "application/json")
            .post(body.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        val res = call(request)
        if (res.code !in 200..299) throw AiException(errorMessage(res.code, res.body))
        return res.bytes ?: res.body.toByteArray()
    }

    /** 阿里云百炼格式：DashScope multimodal-generation（qwen-tts），返回音频字节。 */
    suspend fun speechBailian(baseUrl: String, apiKey: String, model: String, voice: String, text: String): ByteArray {
        if (baseUrl.isBlank()) throw AiException("请先配置语音朗读的接口地址")
        if (apiKey.isBlank()) throw AiException("请先配置语音朗读的 API Key")
        val base = baseUrl.trim().trimEnd('/')
        val url = when {
            base.endsWith("/api/v1") -> "$base/services/aigc/multimodal-generation/generation"
            base.contains("/compatible-mode/v1") ->
                base.substringBefore("/compatible-mode/v1") + "/api/v1/services/aigc/multimodal-generation/generation"
            base.contains("/api/v1/") ->
                base.substringBefore("/api/v1/") + "/api/v1/services/aigc/multimodal-generation/generation"
            else -> "$base/api/v1/services/aigc/multimodal-generation/generation"
        }
        val body = buildJsonObject {
            put("model", model.ifBlank { "qwen-tts" })
            putJsonObject("input") {
                put("text", text)
                put("voice", voice.ifBlank { "Cherry" })
                put("language_type", "Auto")
            }
        }
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer ${apiKey.trim()}")
            .header("Content-Type", "application/json")
            .post(body.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        val res = call(request)
        if (res.code !in 200..299) throw AiException(errorMessage(res.code, res.body))
        val root = runCatching { AiJson.json.parseToJsonElement(res.body).jsonObject }
            .getOrElse { throw AiException("语音朗读返回内容无法解析") }
        val audio = (root["output"] as? JsonObject)?.get("audio") as? JsonObject
            ?: throw AiException("语音朗读返回异常：缺少 audio 字段")
        val data = audio["data"]?.jsonPrimitive?.contentOrNull
        if (!data.isNullOrBlank()) {
            return Base64.decode(data, Base64.DEFAULT)
        }
        val audioUrl = audio["url"]?.jsonPrimitive?.contentOrNull
            ?: throw AiException("语音朗读返回异常：缺少音频地址")
        val audioRes = call(Request.Builder().url(audioUrl).get().build())
        if (audioRes.code !in 200..299) throw AiException("下载语音失败（HTTP ${audioRes.code}）")
        return audioRes.bytes ?: audioRes.body.toByteArray()
    }
}
