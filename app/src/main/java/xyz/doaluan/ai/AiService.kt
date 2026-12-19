package xyz.doaluan.ai

import android.util.Base64
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import xyz.doaluan.data.model.BookEntity
import xyz.doaluan.data.model.HandwritingVerdict
import xyz.doaluan.data.model.MemoryEntryEntity
import xyz.doaluan.data.model.OcrItem
import xyz.doaluan.data.model.QuestionDraft
import xyz.doaluan.data.model.QuestionTemplates
import xyz.doaluan.data.model.QuestionTypes
import xyz.doaluan.data.model.QuizQuestionEntity
import xyz.doaluan.data.model.Subjects
import xyz.doaluan.data.model.WordItemEntity
import xyz.doaluan.data.prefs.AiEndpoint
import xyz.doaluan.data.prefs.SettingsStore
import xyz.doaluan.util.TextUtils

private fun systemMessage(text: String): JsonObject = buildJsonObject {
    put("role", "system")
    put("content", text)
}

private fun userTextMessage(text: String): JsonObject = buildJsonObject {
    put("role", "user")
    put("content", text)
}

private fun userTextAndImageMessage(text: String, imageBase64Jpeg: String): JsonObject = buildJsonObject {
    put("role", "user")
    putJsonArray("content") {
        addJsonObject {
            put("type", "text")
            put("text", text)
        }
        addJsonObject {
            put("type", "image_url")
            putJsonObject("image_url") {
                put("url", "data:image/jpeg;base64,$imageBase64Jpeg")
            }
        }
    }
}

@Serializable
private data class OcrDraft(val term: String = "", val meaning: String = "", val hint: String = "")

@Serializable
private data class QuizDraftEnvelope(val questions: List<QuestionDraftJson> = emptyList())

@Serializable
private data class QuestionDraftJson(
    val template: String = "",
    val type: String = "input",
    val stem: String = "",
    val options: List<String> = emptyList(),
    val answer: String = "",
    val explanation: String = "",
    val speak: String = "",
)

@Serializable
data class JudgeItem(val id: Int, val question: String, val reference: String, val studentAnswer: String)

@Serializable
private data class JudgeEnvelope(val results: List<JudgeResultJson> = emptyList())

@Serializable
private data class JudgeResultJson(val id: Int = 0, val correct: Boolean = false)

@Serializable
private data class HandwritingJson(
    @SerialName("is_correct") val isCorrect: Boolean = false,
    val recognized: String = "",
    val reason: String = "",
)

object TemplateGuide {
    val guide: Map<String, String> = linkedMapOf(
        QuestionTemplates.CHOICE_MEANING to "看词选义：stem 给 term；options 给 4 个中文释义（1 个正确 + 3 个来自其他词条的干扰项）；answer 必须等于正确的那个选项原文；type=choice。",
        QuestionTemplates.CHOICE_TERM to "看义选词：stem 给中文释义；options 给 4 个 term（1 个正确 + 3 个干扰项）；answer 必须等于正确的那个选项原文；type=choice。",
        QuestionTemplates.INPUT_MEANING to "看词写义：stem 给 term；学生输入或口述中文释义；answer 给简洁参考答案；options 为空；type=input。",
        QuestionTemplates.INPUT_TERM to "看义写词：stem 给中文释义；学生输入或口述 term；answer 给该 term；options 为空；type=input。",
        QuestionTemplates.LISTEN_TERM to "听音写词：speak 填要朗读的 term；stem 写「听录音，写出你听到的单词」；answer 为该 term；options 为空；type=input。",
        QuestionTemplates.JUDGE to "判断正误：stem 写一句判断陈述（例如「apple 的意思是“香蕉”」）；options 固定为 [\"正确\",\"错误\"]；answer 为 \"正确\" 或 \"错误\"；type=choice。",
    )
}

class AiService(
    private val settingsStore: SettingsStore,
    private val aiClient: AiClient,
) {
    private suspend fun llmEndpoint(): AiEndpoint = settingsStore.llm.first()

    private suspend fun visionEndpoint(): AiEndpoint {
        val vision = settingsStore.vision.first()
        return if (vision.apiKey.isBlank()) settingsStore.llm.first() else vision
    }

    suspend fun ocrToItems(imageJpeg: ByteArray, subject: String, extraHint: String = ""): List<OcrItem> {
        val b64 = Base64.encodeToString(imageJpeg, Base64.NO_WRAP)
        val subjectLabel = Subjects.label(subject)
        val prompt = buildString {
            appendLine("科目：$subjectLabel")
            appendLine("请识别图片里的听写内容（单词表 / 词语表 / 算式题等）及其对应的释义或答案，整理成词库条目。")
            appendLine("只输出一个 JSON 数组，每个元素格式：{\"term\":\"词条（题目面）\",\"meaning\":\"对应的释义或答案\",\"hint\":\"补充信息，没有就留空\"}")
            appendLine("要求：")
            when (subject) {
                Subjects.ENGLISH -> {
                    appendLine("- term 为英文单词或短语，meaning 为中文释义")
                    appendLine("- hint 可以放音标、词性、例句")
                }
                Subjects.CHINESE -> {
                    appendLine("- term 为词语，meaning 为释义")
                    appendLine("- hint 可以放拼音")
                }
                Subjects.MATH -> {
                    appendLine("- term 为算式或题目，meaning 为答案")
                    appendLine("- hint 可以放解题步骤")
                }
                else -> appendLine("- term 为要考的内容，meaning 为对应答案")
            }
            if (extraHint.isNotBlank()) appendLine("补充说明：${extraHint.trim()}")
        }
        val messages = listOf(
            systemMessage("你是一个严谨的学习助手，负责把图片里的学习内容整理成结构化词库。你只输出 JSON，不输出任何解释或 Markdown 代码块。"),
            userTextAndImageMessage(prompt, b64),
        )
        val text = aiClient.chat(visionEndpoint(), "vision", messages, temperature = 0.2)
        val arr = TextUtils.extractJsonArray(text)
            ?: throw AiException("AI 没有返回有效的词库，请换一张更清晰的照片再试")
        val drafts = runCatching { AiJson.json.decodeFromString<List<OcrDraft>>(arr) }
            .getOrElse { throw AiException("解析识别结果失败：${it.message?.take(80) ?: "格式不正确"}") }
        val items = drafts.map { OcrItem(it.term.trim(), it.meaning.trim(), it.hint.trim()) }
            .filter { it.term.isNotBlank() }
        if (items.isEmpty()) throw AiException("图片里没有识别到可用的词条")
        return items
    }

    suspend fun generateQuiz(
        book: BookEntity,
        items: List<WordItemEntity>,
        count: Int,
        templates: List<String>,
        memory: List<MemoryEntryEntity>,
    ): List<QuestionDraft> {
        val pool = items.filter { it.term.isNotBlank() && it.meaning.isNotBlank() }
        if (pool.isEmpty()) throw AiException("这个词库还没有可用的词条（需要词条和释义都不为空）")
        val selected = pool.shuffled().take(40)
        val bankText = selected.joinToString("\n") { item ->
            buildString {
                append("- term: ${item.term} | meaning: ${item.meaning}")
                if (item.hint.isNotBlank()) append(" | hint: ${item.hint}")
                if (item.lastResult == "WRONG" || item.quizWrong > 0 || item.dictationWrong > 0) append(" | 历史易错")
            }
        }
        val templateText = templates.filter { TemplateGuide.guide.containsKey(it) }
            .ifEmpty { TemplateGuide.guide.keys.toList() }
            .joinToString("\n") { "- ${it}：${TemplateGuide.guide[it]}" }
        val memoryText = if (memory.isEmpty()) {
            "（暂无历史学习记忆）"
        } else {
            memory.take(5).joinToString("\n\n") { "【${it.title}】\n${TextUtils.truncate(it.content, 900)}" }
        }
        val prompt = buildString {
            appendLine("请根据下面的学生词库和学生的历史学习记忆，生成 $count 道练习题。")
            appendLine()
            appendLine("【学生词库】科目：${Subjects.label(book.subject)}，名称：${book.name}")
            appendLine(bankText)
            appendLine()
            appendLine("【可用题型模板】（template 字段必须使用下面的英文 id）")
            appendLine(templateText)
            appendLine()
            appendLine("【学生历史学习记忆（分析报告）】")
            appendLine(memoryText)
            appendLine()
            appendLine("【输出格式】只输出 JSON 对象：")
            appendLine("{\"questions\":[{\"template\":\"input_meaning\",\"type\":\"input\",\"stem\":\"题干\",\"options\":[],\"answer\":\"参考答案\",\"explanation\":\"简短解析\",\"speak\":\"需要朗读的文本，没有则留空\"}]}")
            appendLine("规则：")
            appendLine("- 一共生成 $count 道题，题型尽量覆盖上面的模板")
            appendLine("- type 只能是 \"choice\"（选择作答）或 \"input\"（输入作答）")
            appendLine("- type=choice 时 options 至少 2 个，answer 必须与某个选项完全一致")
            appendLine("- type=input 时 options 为空数组，answer 简洁准确")
            appendLine("- 根据历史记忆中的薄弱点调整出题侧重和难度，避免重复出已经掌握的内容")
            appendLine("- 每道题都要有简短的 explanation")
        }
        val messages = listOf(
            systemMessage("你是经验丰富的出题老师，擅长根据学生的词库和学习薄弱点针对性出题。你只输出 JSON，不输出任何解释或 Markdown 代码块。"),
            userTextMessage(prompt),
        )
        val text = aiClient.chat(llmEndpoint(), "chat", messages, temperature = 0.6)
        val obj = TextUtils.extractJsonObject(text)
            ?: throw AiException("AI 没有返回有效的题目，请重试")
        val envelope = runCatching { AiJson.json.decodeFromString<QuizDraftEnvelope>(obj) }
            .getOrElse { throw AiException("解析题目失败：${it.message?.take(80) ?: "格式不正确"}") }
        val drafts = envelope.questions.mapNotNull { sanitizeDraft(it) }.take(count)
        if (drafts.isEmpty()) throw AiException("AI 没有生成可用的题目，请重试")
        return drafts
    }

    private fun sanitizeDraft(q: QuestionDraftJson): QuestionDraft? {
        val template = q.template.trim().ifBlank { QuestionTemplates.INPUT_MEANING }
        var options = q.options.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        var answer = q.answer.trim()
        val stem = q.stem.trim()
        if (stem.isBlank() || answer.isBlank()) return null
        var type = q.type.trim().lowercase()
        if (type != QuestionTypes.CHOICE && type != QuestionTypes.INPUT) {
            type = if (options.size >= 2) QuestionTypes.CHOICE else QuestionTypes.INPUT
        }
        if (template == QuestionTemplates.JUDGE && options.isEmpty()) {
            options = listOf("正确", "错误")
            type = QuestionTypes.CHOICE
        }
        if (type == QuestionTypes.CHOICE) {
            if (options.size < 2) {
                type = QuestionTypes.INPUT
                options = emptyList()
            } else if (options.none { TextUtils.normalizeBasic(it) == TextUtils.normalizeBasic(answer) }) {
                options = options + answer
            }
        } else {
            options = emptyList()
        }
        return QuestionDraft(
            template = template,
            type = type,
            stem = stem,
            options = options,
            answer = answer,
            explanation = q.explanation.trim(),
            speak = q.speak.trim(),
        )
    }

    suspend fun judgeInputs(requests: List<JudgeItem>): Map<Int, Boolean> {
        if (requests.isEmpty()) return emptyMap()
        val payload = AiJson.json.encodeToString(ListSerializer(JudgeItem.serializer()), requests)
        val prompt = "请逐题判断学生的作答是否正确（意思相同、同义词、近义表述都算对；明显写错或答非所问算错）。\n\n题目列表：\n$payload\n\n只输出 JSON：{\"results\":[{\"id\":1,\"correct\":true}]}，每个 id 都要有结果。"
        val messages = listOf(
            systemMessage("你是严谨的阅卷老师。只输出 JSON，不输出任何解释或 Markdown 代码块。"),
            userTextMessage(prompt),
        )
        val text = aiClient.chat(llmEndpoint(), "chat", messages, temperature = 0.0)
        val obj = TextUtils.extractJsonObject(text) ?: throw AiException("AI 阅卷结果无法解析")
        val parsed = AiJson.json.decodeFromString<JudgeEnvelope>(obj)
        return parsed.results.associate { it.id to it.correct }
    }

    suspend fun analyzeReport(
        book: BookEntity,
        questions: List<QuizQuestionEntity>,
        memory: List<MemoryEntryEntity>,
    ): String {
        val total = questions.size
        val correct = questions.count { it.correct == true }
        val wrong = questions.filter { it.correct != true }
        val wrongText = if (wrong.isEmpty()) {
            "（本次全部答对，没有错题）"
        } else {
            wrong.joinToString("\n") { q ->
                "${q.orderIndex + 1}. [${QuestionTemplates.label(q.template)}] ${q.stem}｜正确答案：${q.answer}｜学生作答：${q.userAnswer.ifBlank { "（未作答）" }}｜解析：${q.explanation.ifBlank { "无" }}"
            }
        }
        val memoryText = if (memory.isEmpty()) "（无）" else memory.take(2).joinToString("\n\n") {
            "【${it.title}】\n${TextUtils.truncate(it.content, 600)}"
        }
        val prompt = buildString {
            appendLine("以下是一次检验的结果，请写一份详细的学习分析报告。")
            appendLine("词库：${Subjects.label(book.subject)} · ${book.name}")
            appendLine("总题数：$total，答对：$correct，答错：${total - correct}")
            appendLine()
            appendLine("【错题详情】")
            appendLine(wrongText)
            appendLine()
            appendLine("【更早的学习记忆】")
            appendLine(memoryText)
            appendLine()
            appendLine("请输出 Markdown 格式的分析报告，包含以下小节：")
            appendLine("## 总体评价")
            appendLine("## 错误分析（逐题说明错因：概念不清 / 拼写混淆 / 释义记错 / 粗心等）")
            appendLine("## 薄弱知识点")
            appendLine("## 下一步学习建议")
            appendLine("## 下次出题建议（给下一次 AI 出题的具体侧重点）")
            appendLine("要求：语言简洁、具体，直接引用错题内容，400~700 字。")
        }
        val messages = listOf(
            systemMessage("你是一位耐心、专业的学习分析老师，擅长从错题中总结规律并给出可执行的建议。"),
            userTextMessage(prompt),
        )
        return aiClient.chat(llmEndpoint(), "chat", messages, temperature = 0.5, maxTokens = 1600)
    }

    /** AI 不可用时使用的本地兜底报告。 */
    fun buildFallbackReport(book: BookEntity, questions: List<QuizQuestionEntity>): String {
        val total = questions.size
        val wrong = questions.filter { it.correct != true }
        val correct = total - wrong.size
        return buildString {
            appendLine("## 总体评价")
            appendLine("本次「${book.name}」共 ${total} 题，答对 $correct 题，答错 ${wrong.size} 题。")
            appendLine()
            appendLine("## 错误分析")
            if (wrong.isEmpty()) {
                appendLine("本次全部答对，状态很好，继续保持。")
            } else {
                wrong.forEach { q ->
                    appendLine("- 第 ${q.orderIndex + 1} 题（${QuestionTemplates.label(q.template)}）：${q.stem}")
                    appendLine("  - 正确答案：${q.answer}")
                    appendLine("  - 你的作答：${q.userAnswer.ifBlank { "（未作答）" }}")
                    if (q.explanation.isNotBlank()) appendLine("  - 解析：${q.explanation}")
                }
            }
            appendLine()
            appendLine("## 下一步学习建议")
            if (wrong.isEmpty()) {
                appendLine("- 可以尝试更高难度或混合题型的检验。")
            } else {
                appendLine("- 把上面的错题对照词库重新记一遍，再用「背诵」模式巩固。")
                appendLine("- 稍后可以在设置里配置 AI 模型，获取更详细的智能分析。")
            }
        }
    }

    suspend fun judgeHandwriting(imageJpeg: ByteArray, expected: String): HandwritingVerdict {
        val b64 = Base64.encodeToString(imageJpeg, Base64.NO_WRAP)
        val messages = listOf(
            systemMessage("你是手写识别与批改助手。判断图片中手写的内容是否与目标一致。允许连笔、大小写差异、轻微潦草；如果明显拼写错误或无法辨认则判定不一致。只输出 JSON，不输出任何解释或 Markdown 代码块。"),
            userTextAndImageMessage(
                "目标内容：「$expected」\n请判断图片中手写的内容是否与目标一致，只输出 JSON：{\"is_correct\": true 或 false, \"recognized\": \"你识别出的手写内容\", \"reason\": \"一句话原因\"}",
                b64,
            ),
        )
        val text = aiClient.chat(visionEndpoint(), "vision", messages, temperature = 0.0)
        val obj = TextUtils.extractJsonObject(text) ?: throw AiException("AI 批改结果无法解析")
        val parsed = AiJson.json.decodeFromString<HandwritingJson>(obj)
        return HandwritingVerdict(parsed.isCorrect, parsed.recognized.trim(), parsed.reason.trim())
    }
}
