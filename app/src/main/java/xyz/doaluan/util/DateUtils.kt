package xyz.doaluan.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateUtils {
    private val dayFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("MM-dd HH:mm")
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun dayKey(ts: Long = System.currentTimeMillis()): String =
        Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()).toLocalDate().format(dayFormatter)

    fun dateOf(key: String): LocalDate = LocalDate.parse(key, dayFormatter)

    fun keyOf(date: LocalDate): String = date.format(dayFormatter)

    fun formatDateTime(ts: Long): String =
        Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()).format(dateTimeFormatter)

    fun formatTime(ts: Long): String =
        Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()).format(timeFormatter)

    fun formatDate(ts: Long): String = dayKey(ts)

    fun friendlyDate(ts: Long): String {
        val d = Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()).toLocalDate()
        val today = LocalDate.now()
        return when (d) {
            today -> "今天 " + formatTime(ts)
            today.minusDays(1) -> "昨天 " + formatTime(ts)
            else -> "$d".replace("-", "/")
        }
    }

    fun weekdayLabel(date: LocalDate): String = when (date.dayOfWeek.value) {
        1 -> "周一"
        2 -> "周二"
        3 -> "周三"
        4 -> "周四"
        5 -> "周五"
        6 -> "周六"
        else -> "周日"
    }

    fun monthDayGreeting(now: LocalDate = LocalDate.now()): String {
        val week = when (now.dayOfWeek.value) {
            1 -> "星期一"
            2 -> "星期二"
            3 -> "星期三"
            4 -> "星期四"
            5 -> "星期五"
            6 -> "星期六"
            else -> "星期日"
        }
        return "${now.monthValue} 月 ${now.dayOfMonth} 日 · $week"
    }

    /** 连续打卡天数：今天已打卡则从今天往前数，否则从昨天往前数。 */
    fun calcStreak(dates: Set<String>, today: LocalDate = LocalDate.now()): Int {
        var cursor = if (dates.contains(keyOf(today))) today else today.minusDays(1)
        var streak = 0
        while (dates.contains(keyOf(cursor))) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    /** 历史最长连续打卡天数。 */
    fun bestStreak(dates: Set<String>): Int {
        if (dates.isEmpty()) return 0
        val sorted = dates.mapNotNull { runCatching { dateOf(it) }.getOrNull() }.distinct().sorted()
        var best = 0
        var current = 0
        var prev: LocalDate? = null
        for (d in sorted) {
            current = if (prev != null && d == prev.plusDays(1)) current + 1 else 1
            if (current > best) best = current
            prev = d
        }
        return best
    }

    fun dueLabel(dueAt: Long, now: Long = System.currentTimeMillis()): String {
        val diff = dueAt - now
        if (diff <= 0) return "现在到期"
        val minutes = diff / 60000
        return when {
            minutes < 1 -> "不到 1 分钟后"
            minutes < 60 -> "${minutes} 分钟后"
            minutes < 60 * 24 -> "${minutes / 60} 小时后"
            else -> {
                val days = minutes / (60 * 24)
                val hours = (minutes % (60 * 24)) / 60
                if (hours == 0L) "${days} 天后" else "${days} 天 ${hours} 小时后"
            }
        }
    }

    fun sizeLabel(bytes: Long): String = when {
        bytes < 1024 -> "${bytes} B"
        bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.1f MB", bytes / 1024.0 / 1024.0)
    }
}
