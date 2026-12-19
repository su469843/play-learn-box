package xyz.doaluan.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import xyz.doaluan.data.model.ActivityTags
import xyz.doaluan.data.model.MemoryEntryEntity
import xyz.doaluan.di.AppContainer
import xyz.doaluan.growth.GrowthStats
import xyz.doaluan.ui.appContainer
import xyz.doaluan.ui.components.PrimaryButton
import xyz.doaluan.ui.components.SectionLabel
import xyz.doaluan.ui.components.ToolCard
import xyz.doaluan.ui.components.ToolScreen
import xyz.doaluan.ui.icons.ToolIcons
import xyz.doaluan.ui.theme.ToolTheme
import xyz.doaluan.util.DateUtils
import java.util.Calendar

data class HomeUiState(
    val loaded: Boolean = false,
    val streak: Int = 0,
    val checkedToday: Boolean = false,
    val todayActivities: List<String> = emptyList(),
    val dueCount: Int = 0,
    val bankCount: Int = 0,
    val itemCount: Int = 0,
    val recentReport: MemoryEntryEntity? = null,
    val growth: GrowthStats = GrowthStats(),
)

class HomeViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state

    init {
        viewModelScope.launch {
            combine(
                container.studyRepository.reviewStates,
                container.disciplineRepository.checkIns,
                container.quizRepository.memory,
                container.bookRepository.booksWithCount,
            ) { states, checkins, memory, books ->
                val now = System.currentTimeMillis()
                val dates = checkins.map { it.date }.toSet()
                val todayKey = DateUtils.dayKey(now)
                val today = checkins.firstOrNull { it.date == todayKey }
                HomeUiState(
                    loaded = true,
                    streak = DateUtils.calcStreak(dates),
                    checkedToday = today != null,
                    todayActivities = today?.activities?.split(",")?.filter { it.isNotBlank() } ?: emptyList(),
                    dueCount = states.count { it.dueAt <= now },
                    bankCount = books.size,
                    itemCount = books.sumOf { it.itemCount },
                    recentReport = memory.firstOrNull(),
                )
            }.collect { newState ->
                _state.update { old ->
                    old.copy(
                        loaded = newState.loaded,
                        streak = newState.streak,
                        checkedToday = newState.checkedToday,
                        todayActivities = newState.todayActivities,
                        dueCount = newState.dueCount,
                        bankCount = newState.bankCount,
                        itemCount = newState.itemCount,
                        recentReport = newState.recentReport,
                    )
                }
            }
        }
        viewModelScope.launch {
            container.growthRepository.stats.collect { g ->
                _state.update { it.copy(growth = g) }
            }
        }
    }

    fun checkIn() {
        viewModelScope.launch {
            container.disciplineRepository.markActivity(ActivityTags.MANUAL)
        }
    }
}

private fun reportPreview(markdown: String): String {
    return markdown
        .replace("#", "")
        .replace("*", "")
        .replace("`", "")
        .replace(">", "")
        .lines()
        .map { it.trim() }
        .filter { it.isNotBlank() && !it.startsWith("---") }
        .joinToString(" ")
        .take(170)
}

@Composable
fun HomeScreen(
    onOpenDue: () -> Unit,
    onPhotoImport: () -> Unit,
    onOpenBanks: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenDiscipline: () -> Unit,
    onOpenMemory: (Long) -> Unit,
    onOpenCheckin: () -> Unit,
    onOpenGrowth: () -> Unit,
    onOpenRelax: () -> Unit,
) {
    val vm: HomeViewModel = viewModel(factory = viewModelFactory {
        initializer { HomeViewModel(appContainer()) }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    val c = ToolTheme.colors
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = when (hour) {
        in 5..10 -> "早上好"
        in 11..13 -> "中午好"
        in 14..17 -> "下午好"
        else -> "晚上好"
    }

    ToolScreen {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(ToolIcons.Sparkles, contentDescription = null, tint = c.onPrimaryBtn, modifier = Modifier.size(21.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(DateUtils.monthDayGreeting(), style = MaterialTheme.typography.bodySmall, color = c.textTertiary)
                    Spacer(Modifier.height(1.dp))
                    Text(greeting, style = MaterialTheme.typography.headlineMedium, color = c.textPrimary)
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(c.bgSecondary)
                        .clickable(onClick = onOpenCheckin)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        ToolIcons.Flame,
                        contentDescription = null,
                        tint = if (state.streak > 0) c.accent else c.textTertiary,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("连续 ${state.streak} 天", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                }
            }
            Spacer(Modifier.height(16.dp))

            HomeGrowthBanner(state.growth, onOpenGrowth)
            Spacer(Modifier.height(12.dp))

            ToolCard(padding = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(if (state.checkedToday) c.accentContainer else c.bgSecondary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (state.checkedToday) ToolIcons.CheckCircle else ToolIcons.Calendar,
                            contentDescription = null,
                            tint = if (state.checkedToday) c.accent else c.textSecondary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (state.checkedToday) "今日已打卡" else "今天还没打卡", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Spacer(Modifier.height(2.dp))
                        val summary = if (state.todayActivities.isEmpty()) {
                            "完成听写、检验、背诵或专注会自动记录"
                        } else {
                            state.todayActivities.joinToString(" · ") { ActivityTags.label(it) }
                        }
                        Text(summary, style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (!state.checkedToday) {
                        Spacer(Modifier.width(8.dp))
                        PrimaryButton("打卡", onClick = vm::checkIn, modifier = Modifier.height(42.dp))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            ToolCard(
                onClick = if (state.dueCount > 0) onOpenDue else null,
                padding = 16.dp,
                borderColor = if (state.dueCount > 0) c.accent.copy(alpha = 0.45f) else c.border,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(if (state.dueCount > 0) c.accentContainer else c.bgSecondary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            ToolIcons.Loop,
                            contentDescription = null,
                            tint = if (state.dueCount > 0) c.onAccentContainer else c.textSecondary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("今日待复习", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Text(
                            if (state.dueCount > 0) "艾宾浩斯提醒：有 ${state.dueCount} 个词条到期待复习" else "暂时没有到期的复习",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary,
                        )
                    }
                    if (state.dueCount > 0) {
                        Icon(ToolIcons.ChevronRight, contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

            SectionLabel("快捷开始")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeActionCard("拍照建词库", "AI 整理成词库", ToolIcons.Camera, Modifier.weight(1f), onPhotoImport)
                HomeActionCard("开始听写", "语文 · 数学 · 英语", ToolIcons.Wave, Modifier.weight(1f), onOpenBanks)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeActionCard("AI 检验", "出题 + 分析报告", ToolIcons.Quiz, Modifier.weight(1f), onOpenQuiz)
                HomeActionCard("番茄专注", "自律 · 待办清单", ToolIcons.Timer, Modifier.weight(1f), onOpenDiscipline)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeActionCard("成就徽章", "等级与成长记录", ToolIcons.Medal, Modifier.weight(1f), onOpenGrowth)
                HomeActionCard("放松小站", "呼吸 · 泡泡 · 小纸条", ToolIcons.Leaf, Modifier.weight(1f), onOpenRelax)
            }

            val report = state.recentReport
            if (report != null) {
                Spacer(Modifier.height(16.dp))
                SectionLabel("最近的分析报告")
                ToolCard(onClick = { onOpenMemory(report.id) }, padding = 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(ToolIcons.Note, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(report.title, style = MaterialTheme.typography.titleMedium, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        reportPreview(report.content),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(DateUtils.friendlyDate(report.createdAt), style = MaterialTheme.typography.bodySmall, color = c.textTertiary)
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("共 ${state.bankCount} 个本子 · ${state.itemCount} 个词条", style = MaterialTheme.typography.bodySmall, color = c.textTertiary)
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun HomeGrowthBanner(g: GrowthStats, onClick: () -> Unit) {
    val c = ToolTheme.colors
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(c.heroStart, c.heroEnd),
                    start = Offset(0f, 0f),
                    end = Offset(900f, 420f),
                )
            )
            .clickable(onClick = onClick)
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.10f),
                radius = size.width * 0.28f,
                center = Offset(size.width * 0.96f, size.height * 0.08f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.07f),
                radius = size.width * 0.16f,
                center = Offset(size.width * 0.86f, size.height * 1.0f),
            )
        }
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("LV", style = MaterialTheme.typography.labelSmall, color = c.onHero.copy(alpha = 0.8f))
                    Text("${g.level}", style = MaterialTheme.typography.titleLarge, color = c.onHero)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(g.levelTitle, style = MaterialTheme.typography.titleMedium, color = c.onHero)
                Spacer(Modifier.height(2.dp))
                Text(
                    "累计 ${g.totalXp} 经验 · 已解锁 ${g.unlockedCount}/${g.achievementStates.size} 枚徽章",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.onHero.copy(alpha = 0.86f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.24f))
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(g.levelProgress.coerceIn(0.03f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(c.onHero)
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Icon(ToolIcons.ChevronRight, contentDescription = null, tint = c.onHero.copy(alpha = 0.86f), modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun HomeActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = ToolTheme.colors
    ToolCard(modifier = modifier, onClick = onClick, padding = 14.dp) {
        Box(
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(c.accentContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
