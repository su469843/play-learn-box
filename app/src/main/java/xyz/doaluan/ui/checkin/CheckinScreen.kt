package xyz.doaluan.ui.checkin

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import xyz.doaluan.data.model.ActivityTags
import xyz.doaluan.data.model.CheckInEntity
import xyz.doaluan.di.AppContainer
import xyz.doaluan.ui.appContainer
import xyz.doaluan.ui.components.NoticeBanner
import xyz.doaluan.ui.components.PrimaryButton
import xyz.doaluan.ui.components.StatBlock
import xyz.doaluan.ui.components.Tag
import xyz.doaluan.ui.components.TagTone
import xyz.doaluan.ui.components.ToolCard
import xyz.doaluan.ui.components.ToolScreen
import xyz.doaluan.ui.components.ToolTopBar
import xyz.doaluan.ui.theme.ToolTheme
import xyz.doaluan.util.DateUtils
import java.time.LocalDate
import java.time.YearMonth

data class CheckinUiState(
    val checkins: Map<String, CheckInEntity> = emptyMap(),
    val loaded: Boolean = false,
)

class CheckinViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(CheckinUiState())
    val state: StateFlow<CheckinUiState> = _state

    init {
        viewModelScope.launch {
            container.disciplineRepository.checkIns.collect { list ->
                _state.update { it.copy(checkins = list.associateBy { c -> c.date }, loaded = true) }
            }
        }
    }

    fun markToday() {
        viewModelScope.launch { container.disciplineRepository.markActivity(ActivityTags.MANUAL) }
    }
}

@Composable
fun CheckinScreen(onBack: () -> Unit) {
    val vm: CheckinViewModel = viewModel(factory = viewModelFactory {
        initializer { CheckinViewModel(appContainer()) }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    val c = ToolTheme.colors
    val today = remember { LocalDate.now() }
    val month = remember { YearMonth.from(today) }
    var selected by remember { mutableStateOf(today) }
    val dates = state.checkins.keys
    val streak = DateUtils.calcStreak(dates, today)
    val total = dates.size
    val monthPrefix = "${today.year}-" + "%02d".format(today.monthValue)
    val monthCount = dates.count { it.startsWith(monthPrefix) }

    ToolScreen {
        ToolTopBar(title = "打卡记录", onBack = onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            ToolCard(padding = 16.dp) {
                Row(Modifier.fillMaxWidth()) {
                    StatBlock("$streak", "连续打卡（天）", Modifier.weight(1f))
                    StatBlock("$monthCount", "本月打卡", Modifier.weight(1f))
                    StatBlock("$total", "累计打卡", Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(12.dp))
            ToolCard(padding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${month.year} 年 ${month.monthValue} 月", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    Spacer(Modifier.weight(1f))
                    if (state.checkins[DateUtils.keyOf(today)] == null) {
                        PrimaryButton("今日打卡", onClick = vm::markToday, modifier = Modifier.height(38.dp))
                    } else {
                        Tag("今日已打卡", tone = TagTone.ACCENT)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth()) {
                    listOf("一", "二", "三", "四", "五", "六", "日").forEach { label ->
                        Text(
                            label,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textTertiary,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                val leading = month.atDay(1).dayOfWeek.value - 1
                val dayCount = month.lengthOfMonth()
                val cells: List<LocalDate?> = List(leading) { null } + (1..dayCount).map { month.atDay(it) }
                cells.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        week.forEach { date ->
                            if (date == null) {
                                Spacer(Modifier.weight(1f).height(44.dp))
                            } else {
                                val key = DateUtils.keyOf(date)
                                val checked = state.checkins.containsKey(key)
                                val isToday = date == today
                                val isFuture = date.isAfter(today)
                                val isSelected = date == selected
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .padding(3.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            when {
                                                checked -> c.accentContainer
                                                isSelected -> c.bgSecondary
                                                else -> Color.Transparent
                                            }
                                        )
                                        .border(
                                            if (isToday) 1.5.dp else 0.dp,
                                            if (isToday) c.accent else Color.Transparent,
                                            RoundedCornerShape(12.dp),
                                        )
                                        .clickable { selected = date },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        "${date.dayOfMonth}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = when {
                                            isFuture -> c.textTertiary
                                            checked -> c.onAccentContainer
                                            else -> c.textPrimary
                                        },
                                        fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                    if (checked) {
                                        Box(
                                            Modifier
                                                .align(Alignment.BottomCenter)
                                                .padding(bottom = 4.dp)
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(c.accent)
                                        )
                                    }
                                }
                            }
                        }
                        repeat(7 - week.size) {
                            Spacer(Modifier.weight(1f).height(44.dp))
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                val sel = state.checkins[DateUtils.keyOf(selected)]
                val selLabel = "${selected.monthValue} 月 ${selected.dayOfMonth} 日"
                if (sel != null) {
                    val acts = sel.activities.split(",").filter { it.isNotBlank() }.joinToString(" · ") { ActivityTags.label(it) }
                    NoticeBanner("$selLabel 已打卡：$acts", background = c.accentContainer, contentColor = c.onAccentContainer)
                } else {
                    NoticeBanner("$selLabel 还没有打卡记录。")
                }
            }
            Spacer(Modifier.height(14.dp))
            NoticeBanner("完成听写、检验、背诵、番茄专注或划掉待办都会自动打卡；也可以点「今日打卡」手动记录。")
            Spacer(Modifier.height(24.dp))
        }
    }
}
