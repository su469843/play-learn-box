package xyz.doaluan.ui.growth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import xyz.doaluan.di.AppContainer
import xyz.doaluan.growth.AchievementState
import xyz.doaluan.growth.GrowthStats
import xyz.doaluan.ui.appContainer
import xyz.doaluan.ui.components.NoticeBanner
import xyz.doaluan.ui.components.PillChip
import xyz.doaluan.ui.components.PrimaryButton
import xyz.doaluan.ui.components.SecondaryButton
import xyz.doaluan.ui.components.SectionLabel
import xyz.doaluan.ui.components.Tag
import xyz.doaluan.ui.components.TagTone
import xyz.doaluan.ui.components.ToolCard
import xyz.doaluan.ui.components.ToolScreen
import xyz.doaluan.ui.components.ToolTopBar
import xyz.doaluan.ui.icons.ToolIcons
import xyz.doaluan.ui.theme.ToolTheme
import kotlin.math.roundToInt
import kotlin.random.Random

class GrowthViewModel(container: AppContainer) : ViewModel() {
    val stats: StateFlow<GrowthStats> = container.growthRepository.stats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GrowthStats())
}

@Composable
fun GrowthScreen(initialTab: Int = 0) {
    val vm: GrowthViewModel = viewModel(factory = viewModelFactory {
        initializer { GrowthViewModel(appContainer()) }
    })
    val stats by vm.stats.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, 1)) }

    ToolScreen {
        ToolTopBar(title = "成长", subtitle = "等级 · 成就徽章 · 放松小站")
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                PillChip("成就徽章", tab == 0, { tab = 0 })
                PillChip("放松小站", tab == 1, { tab = 1 })
            }
            if (tab == 0) {
                AchievementTab(stats)
            } else {
                RelaxTab()
            }
        }
    }
}

// ---------- 成就徽章 ----------

@Composable
private fun AchievementTab(s: GrowthStats) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        LevelHeroCard(s)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MiniStat(ToolIcons.Flame, "${s.currentStreak}", "连续打卡（天）", Modifier.weight(1f))
            MiniStat(ToolIcons.Timer, "${s.focusMinutes}", "累计专注（分钟）", Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MiniStat(ToolIcons.Loop, "${s.reviewReps}", "复习次数", Modifier.weight(1f))
            MiniStat(ToolIcons.Medal, "${s.unlockedCount} / ${s.achievementStates.size}", "已解锁徽章", Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
        SectionLabel("成就徽章（${s.unlockedCount} / ${s.achievementStates.size}）")
        val states = s.achievementStates
        states.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { st -> AchievementCard(st, Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun LevelHeroCard(s: GrowthStats) {
    val c = ToolTheme.colors
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(c.heroStart, c.heroEnd),
                    start = Offset(0f, 0f),
                    end = Offset(1100f, 520f),
                )
            )
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.10f),
                radius = size.width * 0.34f,
                center = Offset(size.width * 0.95f, size.height * 0.02f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.07f),
                radius = size.width * 0.20f,
                center = Offset(size.width * 0.80f, size.height * 0.98f),
            )
        }
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Lv.${s.level}", style = MaterialTheme.typography.displaySmall, color = c.onHero)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "${s.levelTitle} · 累计 ${s.totalXp} 经验",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.onHero.copy(alpha = 0.88f),
                    )
                }
                Box(Modifier.size(62.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val stroke = 5.dp.toPx()
                        val inset = stroke / 2f
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        drawArc(
                            color = Color.White.copy(alpha = 0.26f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(stroke, cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = c.onHero,
                            startAngle = -90f,
                            sweepAngle = 360f * s.levelProgress.coerceIn(0f, 1f),
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(stroke, cap = StrokeCap.Round),
                        )
                    }
                    Text("${(s.levelProgress * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = c.onHero)
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${s.xpInLevel} / ${s.xpForNext} 经验", style = MaterialTheme.typography.bodySmall, color = c.onHero.copy(alpha = 0.88f))
                Spacer(Modifier.weight(1f))
                Text("还差 ${s.xpForNext - s.xpInLevel} 升级", style = MaterialTheme.typography.bodySmall, color = c.onHero.copy(alpha = 0.88f))
            }
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.24f))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(s.levelProgress.coerceIn(0.02f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(c.onHero)
                )
            }
        }
    }
}

@Composable
private fun MiniStat(icon: ImageVector, value: String, label: String, modifier: Modifier = Modifier) {
    val c = ToolTheme.colors
    ToolCard(modifier = modifier, padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(c.accentContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(value, style = MaterialTheme.typography.titleMedium, color = c.textPrimary, maxLines = 1)
                Text(label, style = MaterialTheme.typography.labelSmall, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun AchievementCard(st: AchievementState, modifier: Modifier = Modifier) {
    val c = ToolTheme.colors
    ToolCard(
        modifier = modifier,
        padding = 12.dp,
        borderColor = if (st.unlocked) c.accent.copy(alpha = 0.45f) else c.border,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BadgeMedallion(
                icon = ToolIcons.forAchievement(st.def.iconKey),
                tone = st.def.tone,
                unlocked = st.unlocked,
                size = 44.dp,
            )
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    st.def.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (st.unlocked) c.textPrimary else c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    st.progressLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (st.unlocked) c.accent else c.textTertiary,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            st.def.description,
            style = MaterialTheme.typography.bodySmall,
            color = c.textSecondary,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(c.bgTertiary)
        ) {
            if (st.ratio > 0f) {
                Box(
                    Modifier
                        .fillMaxWidth(st.ratio)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(c.accent)
                )
            }
        }
    }
}

// ---------- 放松小站 ----------

private const val BREATH_INHALE_MS = 4000L
private const val BREATH_HOLD_MS = 4000L
private const val BREATH_EXHALE_MS = 6000L
private const val BREATH_CYCLE_MS = BREATH_INHALE_MS + BREATH_HOLD_MS + BREATH_EXHALE_MS

private val NOTE_LINES = listOf(
    "慢慢来，比较快。",
    "今天完成的一小步，也是向前。",
    "先把眼前的一件事做好，就够了。",
    "记不住没关系，重复会让你熟悉。",
    "答错的题，是在帮你找到要补的地方。",
    "休息不是偷懒，是为了走得更远。",
    "不必和别人比，和昨天的自己比就好。",
    "专注 25 分钟，然后放心去休息。",
    "今天也值得被认真对待。",
    "写下来的东西，会更容易记住。",
    "卡住的时候，先深呼吸三次。",
    "你不需要一下子变得很厉害。",
    "把大目标拆小，就会轻松很多。",
    "哪怕只背了五个词，也算数。",
    "睡前想一想，今天做成了什么。",
    "保持节奏，比一时用力更重要。",
    "错题本越来越厚，说明你在进步。",
    "今天的小纸条：别忘了夸夸自己。",
    "每一次复习，都是在给记忆加固。",
    "允许自己慢一点，但别停下来。",
)

@Composable
private fun RelaxTab() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        NoticeBanner("做累了就来这里歇一会儿：跟着圆圈呼吸、捏破几张泡泡，或者抽一张小纸条。")
        Spacer(Modifier.height(12.dp))
        BreathingCard()
        Spacer(Modifier.height(12.dp))
        BubbleWrapCard()
        Spacer(Modifier.height(12.dp))
        NoteDrawCard()
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun BreathingCard() {
    val c = ToolTheme.colors
    var running by rememberSaveable { mutableStateOf(false) }
    var cycles by rememberSaveable { mutableIntStateOf(0) }
    var posMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(running) {
        if (!running) {
            posMs = 0L
            return@LaunchedEffect
        }
        var last = withFrameNanos { it }
        while (isActive) {
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1_000_000L).coerceAtLeast(0L)
            last = now
            val next = posMs + dt
            if (next >= BREATH_CYCLE_MS) {
                posMs = next - BREATH_CYCLE_MS
                cycles += 1
            } else {
                posMs = next
            }
        }
    }

    val phase = when {
        posMs < BREATH_INHALE_MS -> 0
        posMs < BREATH_INHALE_MS + BREATH_HOLD_MS -> 1
        else -> 2
    }
    val phaseLabel = when (phase) {
        0 -> "吸气"
        1 -> "屏息"
        else -> "呼气"
    }
    val phaseMs = when (phase) {
        0 -> BREATH_INHALE_MS
        1 -> BREATH_HOLD_MS
        else -> BREATH_EXHALE_MS
    }
    val phaseStart = when (phase) {
        0 -> 0L
        1 -> BREATH_INHALE_MS
        else -> BREATH_INHALE_MS + BREATH_HOLD_MS
    }
    val t = ((posMs - phaseStart).toFloat() / phaseMs).coerceIn(0f, 1f)
    val eased = t * t * (3f - 2f * t)
    val scale = when {
        !running -> 0.8f
        phase == 0 -> 0.62f + 0.38f * eased
        phase == 1 -> 1f
        else -> 1f - 0.38f * eased
    }
    val remainSec = ((phaseMs - (posMs - phaseStart) + 999) / 1000).coerceAtLeast(0)

    ToolCard(padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.accentContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(ToolIcons.Leaf, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("舒缓呼吸", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Text("吸气 4 秒 · 屏息 4 秒 · 呼气 6 秒", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
            }
            if (cycles > 0) Tag("已完成 $cycles 轮", tone = TagTone.ACCENT)
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(236.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(236.dp)) {
                val base = size.minDimension / 2f
                val r = (base * 0.88f * scale).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(c.accent.copy(alpha = 0.26f), c.accent.copy(alpha = 0.05f)),
                        center = center,
                        radius = r * 1.12f,
                    ),
                    radius = r * 1.12f,
                    center = center,
                )
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(c.accent, c.accentAlt),
                        start = Offset(center.x - r, center.y - r),
                        end = Offset(center.x + r, center.y + r),
                    ),
                    radius = r,
                    center = center,
                    alpha = 0.9f,
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.38f),
                    radius = r * 0.84f,
                    center = center,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (running) phaseLabel else "准备好就开始",
                    style = if (running) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                    color = Color.White,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    if (running) "$remainSec 秒" else "跟着圆圈一起深呼吸",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(
                text = if (running) "暂停一下" else if (cycles > 0) "再来一轮" else "开始呼吸",
                onClick = { running = !running },
                modifier = Modifier.weight(1f),
                icon = if (running) ToolIcons.Pause else ToolIcons.Play,
            )
            if (cycles > 0 || running) {
                SecondaryButton(
                    text = "清零",
                    onClick = {
                        running = false
                        cycles = 0
                    },
                    modifier = Modifier.weight(1f),
                    icon = ToolIcons.Refresh,
                )
            }
        }
    }
}

@Composable
private fun BubbleWrapCard() {
    val c = ToolTheme.colors
    var popped by remember { mutableStateOf(setOf<Int>()) }
    var round by remember { mutableIntStateOf(0) }
    val cols = 6
    val rows = 5
    val total = cols * rows

    ToolCard(padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.accentContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(ToolIcons.Bubble, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("解压捏泡泡", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Text(
                    if (popped.size >= total) "全部捏完啦，手指放松一下" else "点一下气泡把它捏破 · ${popped.size} / $total",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary,
                )
            }
            if (popped.isNotEmpty()) {
                TextButton(onClick = {
                    popped = emptySet()
                    round += 1
                }) {
                    Text("换一张", color = c.accent, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        key(round) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(rows) { r ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        repeat(cols) { col ->
                            val idx = r * cols + col
                            BubbleCell(
                                popped = idx in popped,
                                onPop = { popped = popped + idx },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BubbleCell(popped: Boolean, onPop: () -> Unit, modifier: Modifier = Modifier) {
    val c = ToolTheme.colors
    val progress by animateFloatAsState(
        targetValue = if (popped) 1f else 0f,
        animationSpec = tween(240, easing = FastOutSlowInEasing),
        label = "bubblePop",
    )
    val haptic = LocalHapticFeedback.current
    Canvas(
        modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .clickable(enabled = !popped) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onPop()
            }
    ) {
        val r = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val bubbleScale = 1f - 0.34f * progress
        val bubbleAlpha = 1f - 0.55f * progress
        if (progress < 1f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(c.accent.copy(alpha = 0.18f), c.bgTertiary),
                    center = Offset(center.x - r * 0.35f, center.y - r * 0.35f),
                    radius = r * 1.5f,
                ),
                radius = r * 0.9f * bubbleScale,
                center = center,
                alpha = bubbleAlpha,
            )
            drawCircle(
                color = c.border,
                radius = r * 0.9f * bubbleScale,
                center = center,
                style = Stroke(width = 1.4.dp.toPx()),
                alpha = bubbleAlpha,
            )
            drawArc(
                color = Color.White.copy(alpha = 0.9f * bubbleAlpha),
                startAngle = 205f,
                sweepAngle = 65f,
                useCenter = false,
                topLeft = Offset(center.x - r * 0.62f * bubbleScale, center.y - r * 0.62f * bubbleScale),
                size = Size(r * 1.24f * bubbleScale, r * 1.24f * bubbleScale),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
            )
        }
        if (progress > 0f) {
            drawCircle(
                color = c.accent.copy(alpha = (1f - progress) * 0.55f),
                radius = r * (0.45f + 0.5f * progress),
                center = center,
                style = Stroke(width = 1.6.dp.toPx()),
            )
            drawCircle(
                color = c.bgTertiary.copy(alpha = 0.85f),
                radius = r * 0.26f,
                center = center,
            )
        }
    }
}

@Composable
private fun NoteDrawCard() {
    val c = ToolTheme.colors
    var index by rememberSaveable { mutableIntStateOf(-1) }
    var shuffling by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    ToolCard(padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.accentContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(ToolIcons.Note, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("今日小纸条", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Text("抽一句给自己的小提醒", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 108.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(c.bgSecondary)
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = index,
                transitionSpec = {
                    if (targetState >= 0) {
                        (fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 5 }) togetherWith fadeOut(tween(120))
                    } else {
                        fadeIn(tween(200)) togetherWith fadeOut(tween(80))
                    }
                },
                label = "noteDraw",
            ) { i ->
                if (i < 0) {
                    Text(
                        "点下面的按钮，抽一张今天的小纸条",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textTertiary,
                        textAlign = TextAlign.Center,
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier
                                .size(width = 24.dp, height = 3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(c.accent)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            NOTE_LINES[i % NOTE_LINES.size],
                            style = MaterialTheme.typography.titleMedium,
                            color = c.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        SecondaryButton(
            text = if (shuffling) "正在洗牌…" else if (index < 0) "抽一张小纸条" else "再抽一张",
            onClick = {
                if (!shuffling) {
                    shuffling = true
                    scope.launch {
                        delay(360)
                        var next = Random.nextInt(NOTE_LINES.size)
                        if (NOTE_LINES.size > 1 && next == index) {
                            next = (next + 1 + Random.nextInt(NOTE_LINES.size - 1)) % NOTE_LINES.size
                        }
                        index = next
                        shuffling = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            icon = ToolIcons.Sparkles,
        )
    }
}
