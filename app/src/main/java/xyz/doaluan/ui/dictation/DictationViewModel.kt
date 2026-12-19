package xyz.doaluan.ui.dictation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import xyz.doaluan.ai.AiException
import xyz.doaluan.data.model.BookEntity
import xyz.doaluan.data.model.JudgeTypes
import xyz.doaluan.data.model.SessionModes
import xyz.doaluan.data.model.Subjects
import xyz.doaluan.data.model.WordItemEntity
import xyz.doaluan.data.repo.DictationRecord
import xyz.doaluan.di.AppContainer
import xyz.doaluan.handwriting.HandStroke
import xyz.doaluan.handwriting.strokesToInk
import xyz.doaluan.speech.TtsManager
import xyz.doaluan.util.ImageUtils
import xyz.doaluan.util.TextUtils

enum class DictationStage { QUESTION, FEEDBACK, RESULT }

data class ScreenFeedback(
    val correct: Boolean,
    val judgedBy: String,
    val expected: String,
    val recognized: String = "",
    val reason: String = "",
    val needSelfGrade: Boolean = false,
)

data class DictationUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val book: BookEntity? = null,
    val mode: String = SessionModes.PAPER,
    val items: List<WordItemEntity> = emptyList(),
    val index: Int = 0,
    val revealed: Boolean = false,
    val stage: DictationStage = DictationStage.QUESTION,
    val checking: Boolean = false,
    val feedback: ScreenFeedback? = null,
    val strokes: List<HandStroke> = emptyList(),
    val canvasAspect: Float = 0.6f,
    val records: List<DictationRecord> = emptyList(),
    val saving: Boolean = false,
    val saved: Boolean = false,
    val saveError: String? = null,
)

class DictationViewModel(
    private val container: AppContainer,
    savedState: SavedStateHandle,
) : ViewModel() {
    private val bankId: Long = savedState.get<Long>("bankId") ?: 0L
    private val mode: String = savedState.get<String>("mode") ?: SessionModes.PAPER
    private val count: Int = savedState.get<Int>("count") ?: 0
    private val shuffle: Boolean = savedState.get<Boolean>("shuffle") ?: true

    private val _state = MutableStateFlow(DictationUiState(mode = mode))
    val state: StateFlow<DictationUiState> = _state

    private val tts: TtsManager = container.ttsManager
    private var startedAt = System.currentTimeMillis()

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            try {
                val book = container.bookRepository.getBook(bankId) ?: throw IllegalStateException("词库不存在")
                var items = container.bookRepository.getItems(bankId).filter { it.term.isNotBlank() }
                if (shuffle) items = items.shuffled()
                if (count > 0) items = items.take(count)
                if (items.isEmpty()) throw IllegalStateException("这个词库还没有可听写的词条")
                _state.update { it.copy(loading = false, book = book, items = items) }
                startedAt = System.currentTimeMillis()
                playCurrent()
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.message ?: "加载失败") }
            }
        }
    }

    private fun currentItem(): WordItemEntity? = _state.value.items.getOrNull(_state.value.index)

    fun ttsLang(): String = if (_state.value.book?.subject == Subjects.ENGLISH) "en" else "zh"

    fun playCurrent() {
        val item = currentItem() ?: return
        tts.speak(item.term, ttsLang())
    }

    fun revealAnswer() {
        _state.update { it.copy(revealed = true) }
    }

    /** 本子模式：自评 对 / 错 */
    fun selfGrade(correct: Boolean) {
        val item = currentItem() ?: return
        val record = DictationRecord(item = item, correct = correct, judgedBy = JudgeTypes.SELF)
        advanceWith(record)
    }

    // ---------- 屏幕手写模式（实验性） ----------

    fun updateCanvasAspect(aspect: Float) {
        _state.update { it.copy(canvasAspect = aspect.coerceIn(0.25f, 4f)) }
    }

    fun addStroke(stroke: HandStroke) {
        _state.update { it.copy(strokes = it.strokes + stroke, error = null) }
    }

    fun undoStroke() {
        _state.update { it.copy(strokes = it.strokes.dropLast(1)) }
    }

    fun clearStrokes() {
        _state.update { it.copy(strokes = emptyList()) }
    }

    fun submitHandwriting() {
        val s = _state.value
        if (s.checking || s.stage != DictationStage.QUESTION) return
        val item = currentItem() ?: return
        if (s.strokes.isEmpty()) {
            _state.update { it.copy(error = "先在画板上写点什么再提交批改吧") }
            return
        }
        _state.update { it.copy(checking = true, error = null, feedback = null) }
        viewModelScope.launch {
            val subject = s.book?.subject ?: Subjects.ENGLISH
            var localRecognized: String? = null
            var localMatch = false
            val modelId = container.handwritingJudge.modelIdForSubject(subject)
            if (modelId != null) {
                try {
                    val candidates = container.handwritingJudge.recognize(modelId, strokesToInk(s.strokes, s.canvasAspect))
                    localRecognized = candidates.firstOrNull()
                    val expectedNorm = TextUtils.normalizeBasic(item.term)
                    localMatch = candidates.any { candidate ->
                        val cn = TextUtils.normalizeBasic(candidate)
                        cn.isNotEmpty() && (cn == expectedNorm || TextUtils.similarity(cn, expectedNorm) >= 0.78)
                    }
                } catch (_: Exception) {
                    // 本地手写模型不可用：直接交给 AI
                }
            }
            if (localMatch) {
                _state.update {
                    it.copy(
                        checking = false,
                        feedback = ScreenFeedback(
                            correct = true,
                            judgedBy = JudgeTypes.LOCAL,
                            expected = item.term,
                            recognized = localRecognized ?: "",
                            reason = "本地识别结果与答案一致",
                        ),
                    )
                }
                return@launch
            }
            // 本地对比不像 → 发给 AI 视觉判断
            try {
                val bitmap = ImageUtils.strokesToBitmap(s.strokes, s.canvasAspect) ?: throw AiException("笔迹为空")
                val verdict = container.aiService.judgeHandwriting(ImageUtils.bitmapToJpeg(bitmap, 85), item.term)
                _state.update {
                    it.copy(
                        checking = false,
                        feedback = ScreenFeedback(
                            correct = verdict.correct,
                            judgedBy = JudgeTypes.AI,
                            expected = item.term,
                            recognized = verdict.recognized,
                            reason = verdict.reason,
                        ),
                    )
                }
            } catch (e: Exception) {
                val localHint = if (!localRecognized.isNullOrBlank()) "本地识别结果：「$localRecognized」。" else ""
                _state.update {
                    it.copy(
                        checking = false,
                        feedback = ScreenFeedback(
                            correct = false,
                            judgedBy = JudgeTypes.SELF,
                            expected = item.term,
                            recognized = localRecognized ?: "",
                            reason = "${localHint}AI 暂时无法批改（${e.message ?: "未知错误"}），请对照答案自己判断。",
                            needSelfGrade = true,
                        ),
                    )
                }
            }
        }
    }

    /** 屏幕模式：确认结果并进入下一题。needSelfGrade 时由用户点选对错。 */
    fun continueFromFeedback(selfCorrect: Boolean? = null) {
        val s = _state.value
        val item = currentItem() ?: return
        val fb = s.feedback ?: return
        val correct = if (fb.needSelfGrade && selfCorrect != null) selfCorrect else fb.correct
        val judgedBy = if (fb.needSelfGrade) JudgeTypes.SELF else fb.judgedBy
        val record = DictationRecord(item = item, correct = correct, userAnswer = fb.recognized, judgedBy = judgedBy)
        advanceWith(record)
    }

    private fun advanceWith(record: DictationRecord) {
        val s = _state.value
        val records = s.records + record
        val nextIndex = s.index + 1
        if (nextIndex >= s.items.size) {
            _state.update {
                it.copy(
                    records = records,
                    stage = DictationStage.RESULT,
                    revealed = false,
                    feedback = null,
                    strokes = emptyList(),
                    checking = false,
                    error = null,
                )
            }
            saveIfNeeded()
        } else {
            _state.update {
                it.copy(
                    records = records,
                    index = nextIndex,
                    revealed = false,
                    stage = DictationStage.QUESTION,
                    feedback = null,
                    strokes = emptyList(),
                    checking = false,
                    error = null,
                )
            }
            playCurrent()
        }
    }

    private fun saveIfNeeded() {
        val s = _state.value
        if (s.saved || s.saving) return
        val book = s.book ?: return
        _state.update { it.copy(saving = true, saveError = null) }
        viewModelScope.launch {
            try {
                container.studyRepository.saveDictation(book.id, book.name, book.subject, s.mode, s.records, startedAt)
                _state.update { it.copy(saving = false, saved = true) }
            } catch (e: Exception) {
                _state.update { it.copy(saving = false, saveError = e.message ?: "保存失败") }
            }
        }
    }

    fun retrySave() {
        saveIfNeeded()
    }

    fun retryWrongOnly() {
        val wrongItems = _state.value.records.filter { !it.correct }.map { it.item }
        if (wrongItems.isEmpty()) return
        _state.update {
            it.copy(
                items = wrongItems,
                index = 0,
                revealed = false,
                stage = DictationStage.QUESTION,
                feedback = null,
                strokes = emptyList(),
                checking = false,
                records = emptyList(),
                saved = false,
                saving = false,
                saveError = null,
                error = null,
            )
        }
        startedAt = System.currentTimeMillis()
        playCurrent()
    }

    fun wrongItems(): List<WordItemEntity> = _state.value.records.filter { !it.correct }.map { it.item }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    override fun onCleared() {
        super.onCleared()
        runCatching { tts.stop() }
    }
}
