package xyz.doaluan.util

import kotlin.math.max
import kotlin.math.min

object TextUtils {
    private val PUNCT = Regex("[\\p{Punct}\\p{P}\\s·•、，。；;：:！？!?\\(\\)（）\\[\\]【】\"'“”‘’]")
    private val POS_PREFIX = Regex("^\\s*(n|v|vt|vi|adj|adv|prep|pron|conj|num|art|int|interj|aux|abbr|pl|phr)\\.\\s*", RegexOption.IGNORE_CASE)
    private val POS_INLINE = Regex("(^|[；;，,\\s])(n|v|vt|vi|adj|adv|prep|pron|conj|num|art|int|interj|aux|abbr|pl|phr)\\.\\s*", RegexOption.IGNORE_CASE)

    fun normalizeBasic(s: String): String = s.trim().lowercase().replace(PUNCT, "")

    fun normalizeAnswer(s: String): String {
        var t = s.trim().lowercase()
        t = t.replace(Regex("[（(][^）)]*[）)]"), "")
        t = POS_PREFIX.replace(t, "")
        t = POS_INLINE.replace(t, " ")
        return t.replace(PUNCT, "")
    }

    fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = min(min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            val tmp = prev
            prev = cur
            cur = tmp
        }
        return prev[b.length]
    }

    fun similarity(a: String, b: String): Double {
        val maxLen = max(a.length, b.length)
        if (maxLen == 0) return 1.0
        return 1.0 - levenshtein(a, b).toDouble() / maxLen
    }

    /**
     * 输入题本地判分：true=对，false=错，null=拿不准（交给 AI 判）。
     */
    fun gradeInput(expected: String, userAnswer: String): Boolean? {
        val e = normalizeAnswer(expected)
        val u = normalizeAnswer(userAnswer)
        if (u.isEmpty()) return false
        if (e.isEmpty()) return null
        if (e == u) return true
        if ((e.contains(u) || u.contains(e)) && similarity(e, u) >= 0.5) return true
        val sim = similarity(e, u)
        return when {
            sim >= 0.78 -> true
            sim < 0.45 -> false
            else -> null
        }
    }

    fun extractJsonObject(text: String): String? = extractBalanced(text, '{', '}')

    fun extractJsonArray(text: String): String? = extractBalanced(text, '[', ']')

    private fun extractBalanced(text: String, open: Char, close: Char): String? {
        val cleaned = text.replace("```json", "").replace("```", "")
        var start = -1
        var depth = 0
        var inStr = false
        var esc = false
        for (i in cleaned.indices) {
            val c = cleaned[i]
            if (inStr) {
                if (esc) esc = false else if (c == '\\') esc = true else if (c == '"') inStr = false
                continue
            }
            when (c) {
                '"' -> inStr = true
                open -> {
                    if (start == -1) start = i
                    depth++
                }
                close -> {
                    if (start != -1) {
                        depth--
                        if (depth == 0) return cleaned.substring(start, i + 1)
                    }
                }
            }
        }
        return null
    }

    private val SV_TAG = Regex("<\\|[^|]*\\|>")

    fun cleanAsrText(text: String): String = SV_TAG.replace(text, "").trim()

    fun truncate(text: String, maxLen: Int): String =
        if (text.length <= maxLen) text else text.take(maxLen) + "…"
}
