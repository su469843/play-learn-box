package xyz.doaluan.growth

data class GrowthStats(
    val checkinDays: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val dictationItems: Int = 0,
    val dictationSessions: Int = 0,
    val quizSessions: Int = 0,
    val quizCorrect: Int = 0,
    val perfectQuizzes: Int = 0,
    val reviewReps: Int = 0,
    val focusCompleted: Int = 0,
    val focusMinutes: Int = 0,
    val todosDone: Int = 0,
    val memoryCount: Int = 0,
    val bookCount: Int = 0,
    val itemCount: Int = 0,
) {
    val totalXp: Int get() = GrowthRules.totalXp(this)
    val level: Int get() = GrowthRules.levelOf(totalXp)
    val levelTitle: String get() = GrowthRules.levelTitle(level)
    val xpInLevel: Int get() = totalXp % GrowthRules.XP_PER_LEVEL
    val xpForNext: Int get() = GrowthRules.XP_PER_LEVEL
    val levelProgress: Float get() = (xpInLevel.toFloat() / xpForNext).coerceIn(0f, 1f)
    val achievementStates: List<AchievementState> get() = GrowthRules.achievementStates(this)
    val unlockedCount: Int get() = achievementStates.count { it.unlocked }
}

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val iconKey: String,
    val target: Int,
    val tone: Int,
)

data class AchievementState(val def: AchievementDef, val progress: Int) {
    val unlocked: Boolean get() = progress >= def.target
    val ratio: Float get() = (progress.toFloat() / def.target).coerceIn(0f, 1f)
    val progressLabel: String get() = if (unlocked) "已达成" else "${progress.coerceAtMost(def.target)} / ${def.target}"
}

sealed interface GrowthEvent {
    data class AchievementUnlocked(val def: AchievementDef) : GrowthEvent
    data class LevelUp(val level: Int, val title: String) : GrowthEvent
}

object GrowthRules {
    const val XP_PER_LEVEL = 100

    val achievements: List<AchievementDef> = listOf(
        AchievementDef("first_checkin", "初次启程", "完成第一次打卡，学习之旅正式开始", "spark", 1, 0),
        AchievementDef("streak_3", "三日之约", "连续打卡 3 天，习惯正在发芽", "flame", 3, 0),
        AchievementDef("streak_7", "七日坚持", "连续打卡 7 天，一周不断更", "crown", 7, 2),
        AchievementDef("dictation_20", "听写小试", "累计听写 20 个词条", "pen", 20, 0),
        AchievementDef("dictation_100", "听写达人", "累计听写 100 个词条", "book", 100, 2),
        AchievementDef("quiz_first", "首战检验", "完成第一次 AI 检验", "quiz", 1, 0),
        AchievementDef("quiz_perfect", "全对时刻", "一次检验全部答对（至少 5 题）", "medal", 1, 2),
        AchievementDef("review_30", "记忆加固", "艾宾浩斯复习累计 30 次", "loop", 30, 1),
        AchievementDef("focus_first", "第一颗番茄", "完成 1 个番茄专注", "timer", 1, 0),
        AchievementDef("focus_300", "心流时光", "累计专注 300 分钟", "sun", 300, 2),
        AchievementDef("todo_10", "清单收割", "完成 10 个待办事项", "checklist", 10, 1),
        AchievementDef("report_3", "复盘高手", "生成 3 篇检验分析报告", "note", 3, 1),
        AchievementDef("library_5", "词库收藏家", "拥有 5 个词库或本子", "library", 5, 0),
        AchievementDef("words_200", "词条满仓", "词库词条总数达到 200", "stack", 200, 2),
    )

    fun progressOf(def: AchievementDef, s: GrowthStats): Int = when (def.id) {
        "first_checkin" -> s.checkinDays
        "streak_3", "streak_7" -> s.bestStreak
        "dictation_20", "dictation_100" -> s.dictationItems
        "quiz_first" -> s.quizSessions
        "quiz_perfect" -> s.perfectQuizzes
        "review_30" -> s.reviewReps
        "focus_first" -> s.focusCompleted
        "focus_300" -> s.focusMinutes
        "todo_10" -> s.todosDone
        "report_3" -> s.memoryCount
        "library_5" -> s.bookCount
        "words_200" -> s.itemCount
        else -> 0
    }

    fun achievementStates(s: GrowthStats): List<AchievementState> =
        achievements.map { AchievementState(it, progressOf(it, s)) }

    fun totalXp(s: GrowthStats): Int =
        s.dictationItems * 2 +
            s.quizCorrect * 3 +
            s.reviewReps * 2 +
            s.focusMinutes +
            s.todosDone * 5 +
            s.checkinDays * 8 +
            s.memoryCount * 5

    fun levelOf(xp: Int): Int = xp.coerceAtLeast(0) / XP_PER_LEVEL + 1

    fun levelTitle(level: Int): String = when {
        level <= 1 -> "新手上路"
        level == 2 -> "渐入佳境"
        level == 3 -> "小有所成"
        level == 4 -> "稳步向前"
        level == 5 -> "自律达人"
        level == 6 -> "学海行者"
        level == 7 -> "登堂入室"
        level == 8 -> "融会贯通"
        level == 9 -> "博学多闻"
        else -> "学神之路"
    }
}
