package xyz.doaluan.speech

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

data class WavData(
    val wav: ByteArray,
    val samples: FloatArray,
    val durationMs: Long,
)

/** 用 AudioRecord 录制 16kHz 单声道 PCM16，输出 WAV 字节与浮点采样（云端 ASR 与本地 SenseVoice 共用）。 */
class WavRecorder {
    val amplitude = MutableStateFlow(0f)

    @Volatile
    private var recording = false
    private var thread: Thread? = null
    private var record: AudioRecord? = null
    private var startAt = 0L
    private val pcm = ByteArrayOutputStream()

    fun isRecording(): Boolean = recording

    @SuppressLint("MissingPermission")
    fun start() {
        if (recording) return
        val minBuf = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (minBuf <= 0) throw IllegalStateException("当前设备不支持录音")
        val rec = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuf * 4,
        )
        if (rec.state != AudioRecord.STATE_INITIALIZED) {
            rec.release()
            throw IllegalStateException("麦克风不可用，请检查录音权限")
        }
        synchronized(pcm) { pcm.reset() }
        recording = true
        record = rec
        startAt = System.currentTimeMillis()
        try {
            rec.startRecording()
        } catch (e: Exception) {
            recording = false
            runCatching { rec.release() }
            record = null
            throw IllegalStateException("无法开始录音：${e.message}")
        }
        thread = Thread {
            val buf = ShortArray(maxOf(minBuf / 2, 1024))
            while (recording) {
                val n = rec.read(buf, 0, buf.size)
                if (n > 0) {
                    val bytes = ByteArray(n * 2)
                    var peak = 0
                    for (i in 0 until n) {
                        val s = buf[i].toInt()
                        bytes[i * 2] = (s and 0xFF).toByte()
                        bytes[i * 2 + 1] = ((s shr 8) and 0xFF).toByte()
                        val a = abs(s)
                        if (a > peak) peak = a
                    }
                    synchronized(pcm) { pcm.write(bytes) }
                    amplitude.value = (peak / 32768f).coerceIn(0f, 1f)
                }
            }
        }.also { it.start() }
    }

    fun stop(): WavData? {
        if (!recording) return null
        recording = false
        runCatching { record?.stop() }
        runCatching { record?.release() }
        record = null
        runCatching { thread?.join(600) }
        thread = null
        amplitude.value = 0f
        val data = synchronized(pcm) { pcm.toByteArray() }
        if (data.isEmpty()) return null
        val durationMs = System.currentTimeMillis() - startAt
        val sampleCount = data.size / 2
        val samples = FloatArray(sampleCount)
        val bb = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until sampleCount) samples[i] = bb.short / 32768f
        return WavData(buildWav(data), samples, durationMs)
    }

    fun cancel() {
        if (!recording) return
        recording = false
        runCatching { record?.stop() }
        runCatching { record?.release() }
        record = null
        runCatching { thread?.join(400) }
        thread = null
        amplitude.value = 0f
        synchronized(pcm) { pcm.reset() }
    }

    companion object {
        const val SAMPLE_RATE = 16000

        fun buildWav(pcm16: ByteArray, sampleRate: Int = SAMPLE_RATE): ByteArray {
            val totalLen = pcm16.size
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            header.put("RIFF".toByteArray(Charsets.US_ASCII))
            header.putInt(36 + totalLen)
            header.put("WAVE".toByteArray(Charsets.US_ASCII))
            header.put("fmt ".toByteArray(Charsets.US_ASCII))
            header.putInt(16)
            header.putShort(1)
            header.putShort(1)
            header.putInt(sampleRate)
            header.putInt(sampleRate * 2)
            header.putShort(2)
            header.putShort(16)
            header.put("data".toByteArray(Charsets.US_ASCII))
            header.putInt(totalLen)
            return header.array() + pcm16
        }
    }
}
