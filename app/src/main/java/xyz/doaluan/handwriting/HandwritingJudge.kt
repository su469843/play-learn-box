package xyz.doaluan.handwriting

import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.digitalink.DigitalInkRecognition
import com.google.mlkit.vision.digitalink.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.DigitalInkRecognitionModelIdentifier
import com.google.mlkit.vision.digitalink.DigitalInkRecognizer
import com.google.mlkit.vision.digitalink.DigitalInkRecognizerOptions
import com.google.mlkit.vision.digitalink.Ink
import kotlinx.coroutines.suspendCancellableCoroutine
import xyz.doaluan.data.model.Subjects
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class InkPointData(val x: Float, val y: Float, val t: Long)

data class InkStrokeData(val points: List<InkPointData>)

/**
 * 屏幕手写的本地识别（实验性）：ML Kit 数字墨水识别。
 * 首次使用需要联网下载对应语言的识别模型；下载失败时调用方应回退到 AI 视觉判断。
 */
class HandwritingJudge {
    private val recognizers = mutableMapOf<String, DigitalInkRecognizer>()
    private val readyModels = mutableSetOf<String>()
    @Volatile
    private var modelDownloadFailed = false

    fun modelIdForSubject(subject: String): String? = when (subject) {
        Subjects.ENGLISH -> "en-US"
        Subjects.CHINESE -> "zh-Hans"
        else -> null
    }

    suspend fun recognize(modelId: String, strokes: List<InkStrokeData>): List<String> {
        if (modelDownloadFailed) throw IllegalStateException("本地手写识别模型不可用")
        val identifier = try {
            DigitalInkRecognitionModelIdentifier.fromLanguageTag(modelId)
                ?: throw IllegalStateException("不支持的手写识别语言：$modelId")
        } catch (e: IllegalStateException) {
            throw e
        } catch (e: Exception) {
            throw IllegalStateException("不支持的手写识别语言：$modelId")
        }
        val model = DigitalInkRecognitionModel.builder(identifier).build()
        if (!readyModels.contains(modelId)) {
            val manager = RemoteModelManager.getInstance()
            val downloaded = try {
                await(manager.isModelDownloaded(model))
            } catch (e: Exception) {
                false
            }
            if (!downloaded) {
                try {
                    await(manager.download(model, DownloadConditions.Builder().build()))
                } catch (e: Exception) {
                    modelDownloadFailed = true
                    throw IllegalStateException("下载手写识别模型失败：${e.message ?: "网络不可用"}")
                }
            }
            readyModels.add(modelId)
        }
        val recognizer = recognizers.getOrPut(modelId) {
            DigitalInkRecognition.getClient(DigitalInkRecognizerOptions.builder(model).build())
        }
        val inkBuilder = Ink.builder()
        var fallbackTime = 0L
        strokes.forEach { stroke ->
            val sb = Ink.Stroke.builder()
            stroke.points.forEach { p ->
                fallbackTime += 16
                sb.addPoint(Ink.Point.create(p.x, p.y, if (p.t > 0) p.t else fallbackTime))
            }
            inkBuilder.addStroke(sb.build())
        }
        val result = await(recognizer.recognize(inkBuilder.build()))
        return result.candidates.map { it.text }
    }

    private suspend fun <T> await(task: Task<T>): T = suspendCancellableCoroutine { cont ->
        task.addOnSuccessListener { value -> if (cont.isActive) cont.resume(value) }
            .addOnFailureListener { e -> if (cont.isActive) cont.resumeWithException(e) }
    }
}
