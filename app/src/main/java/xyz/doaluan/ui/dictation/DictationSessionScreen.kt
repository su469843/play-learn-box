package xyz.doaluan.ui.dictation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.launch
import xyz.doaluan.data.model.BookEntity
import xyz.doaluan.data.model.JudgeTypes
import xyz.doaluan.data.model.OcrItem
import xyz.doaluan.data.model.SessionModes
import xyz.doaluan.data.model.Subjects
import xyz.doaluan.data.model.WordItemEntity
import xyz.doaluan.ui.LocalAppContainer
import xyz.doaluan.ui.appContainer
import xyz.doaluan.ui.components.ConfirmDialog
import xyz.doaluan.ui.components.ErrorBanner
import xyz.doaluan.ui.components.LoadingState
import xyz.doaluan.ui.components.NoticeBanner
import xyz.doaluan.ui.components.PrimaryButton
import xyz.doaluan.ui.components.SecondaryButton
import xyz.doaluan.ui.components.SectionLabel
import xyz.doaluan.ui.components.Tag
import xyz.doaluan.ui.components.TagTone
import xyz.doaluan.ui.components.ToolCard
import xyz.doaluan.ui.components.ToolDialog
import xyz.doaluan.ui.components.ToolScreen
import xyz.doaluan.ui.components.ToolTopBar
import xyz.doaluan.ui.icons.ToolIcons
import xyz.doaluan.ui.theme.ToolTheme

@Composable
fun DictationSessionScreen(onExit: () -> Unit) {
    val container = LocalAppContainer.current
    val vm: DictationViewModel = viewModel(factory = viewModelFactory {
        initializer { DictationViewModel(appContainer(), createSavedStateHandle()) }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    val speaking by container.ttsManager.speaking.collectAsStateWithLifecycle()
    val mistakeBooks by container.bookRepository.mistakeBooks.collectAsStateWithLifecycle(initialValue = emptyList())
    val c = ToolTheme.colors
    var showExit by remember { mutableStateOf(false) }
    var showMistakeDialog by remember { mutableStateOf(false) }

    BackHandler {
        if (state.stage == DictationStage.RESULT) onExit() else showExit = true
    }

    ToolScreen {
        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                LoadingState("正在准备听写…")
            }
            state.items.isEmpty() && state.error != null -> Column(Modifier.fillMaxSize().padding(20.dp)) {
                ErrorBanner(state.error ?: "加载失败")
                Spacer(Modifier.height(16.dp))
                SecondaryButton("返回", onExit, Modifier.fillMaxWidth())
            }
            state.stage == DictationStage.RESULT -> DictationResultContent(
                state = state,
                onExit = onExit,
                onRetryWrong = vm::retryWrongOnly,
                onRetrySave = vm::retrySave,
                onAddMistake = { showMistakeDialog = true },
            )
            else -> {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { showExit = true }) {
                        Icon(Icons.Rounded.Close, contentDescription = "退出听写", tint = c.textPrimary)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            state.book?.name ?: "听写",
                            style = MaterialTheme.typography.titleMedium,
                            color = c.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            if (state.mode == SessionModes.PAPER) "本子上写 · 自己批改" else "屏幕手写 · 实验性",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary,
                        )
                    }
                    Text(
                        "${state.index + 1} / ${state.items.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = c.textSecondary,
                        modifier = Modifier.padding(end = 12.dp),
                    )
                }
                val progress = if (state.items.isEmpty()) 0f else state.index.toFloat() / state.items.size
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(3.dp),
                    color = c.accent,
                    trackColor = c.bgTertiary,
                )
                if (state.mode == SessionModes.PAPER) {
                    PaperQuestionContent(state, speaking, vm)
                } else {
                    ScreenHandwritingContent(state, speaking, vm)
                }
            }
        }
    }

    if (showExit) {
        ConfirmDialog(
            title = "退出听写？",
            text = "当前进度不会保存。",
            confirmText = "退出",
            dismissText = "继续听写",
            destructive = true,
            onConfirm = {
                showExit = false
                onExit()
            },
            onDismiss = { showExit = false },
        )
    }
    if (showMistakeDialog) {
        MistakeBookDialog(
            mistakeBooks = mistakeBooks,
            wrongItems = vm.wrongItems(),
            onDismiss = { showMistakeDialog = false },
        )
    }
}

private fun dictationPrompt(subject: String?): String = when (subject) {
    Subjects.ENGLISH -> "听发音，写下你听到的单词"
    Subjects.CHINESE -> "听读音，写下你听到的词语"
    Subjects.MATH -> "听算式，写出答案"
    else -> "听题目，写下答案"
}

@Composable
private fun SpeakerButton(speaking: Boolean, onClick: () -> Unit, size: Dp = 132.dp) {
    val c = ToolTheme.colors
    val transition = rememberInfiniteTransition(label = "speaker")
    val breath by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(animation = tween(850, easing = FastOutSlowInEasing), repeatMode = RepeatMode.Reverse),
        label = "breath",
    )
    val scale = if (speaking) breath else 1f
    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(if (speaking) c.accentContainer else c.bgSecondary)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            ToolIcons.Wave,
            contentDescription = "播放读音",
            tint = if (speaking) c.onAccentContainer else c.textPrimary,
            modifier = Modifier.size(size * 0.36f),
        )
    }
}

@Composable
private fun PaperQuestionContent(state: DictationUiState, speaking: Boolean, vm: DictationViewModel) {
    val c = ToolTheme.colors
    val item = state.items.getOrNull(state.index) ?: return
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(8.dp))
        SpeakerButton(speaking = speaking, onClick = vm::playCurrent)
        Spacer(Modifier.height(14.dp))
        Text(dictationPrompt(state.book?.subject), style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
        Spacer(Modifier.height(4.dp))
        Text("听不清可以点喇叭再听一遍", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
        if (state.error != null) {
            Spacer(Modifier.height(10.dp))
            NoticeBanner(state.error ?: "", background = c.warningContainer, contentColor = c.warning)
        }
        Spacer(Modifier.weight(1f))
        if (!state.revealed) {
            PrimaryButton("核对答案", onClick = vm::revealAnswer, modifier = Modifier.fillMaxWidth())
        } else {
            ToolCard(modifier = Modifier.fillMaxWidth(), padding = 18.dp) {
                Text("参考答案", style = MaterialTheme.typography.labelMedium, color = c.textTertiary)
                Spacer(Modifier.height(4.dp))
                Text(item.term, style = MaterialTheme.typography.headlineMedium, color = c.textPrimary)
                if (item.hint.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(item.hint, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                }
                if (item.meaning.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(item.meaning, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton("我写对了", onClick = { vm.selfGrade(true) }, modifier = Modifier.weight(1f))
                    SecondaryButton("我写错了", onClick = { vm.selfGrade(false) }, modifier = Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun ScreenHandwritingContent(state: DictationUiState, speaking: Boolean, vm: DictationViewModel) {
    val c = ToolTheme.colors
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        val landscape = maxWidth > maxHeight
        val promptArea: @Composable () -> Unit = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SpeakerButton(speaking = speaking, onClick = vm::playCurrent, size = 64.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(dictationPrompt(state.book?.subject), style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
                    Text(
                        "实验性功能：手写识别可能有误差，推荐用本子写。横屏、竖屏都支持。",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                    )
                }
            }
        }
        val errorArea: @Composable () -> Unit = {
            if (state.error != null) {
                NoticeBanner(state.error ?: "", background = c.warningContainer, contentColor = c.warning)
            }
        }
        val body: @Composable () -> Unit = {
            val fb = state.feedback
            if (fb != null) {
                ScreenFeedbackCard(fb, onNext = { vm.continueFromFeedback() }, onSelfGrade = { vm.continueFromFeedback(it) })
            } else {
                Column(Modifier.fillMaxSize()) {
                    HandwritingCanvas(
                        strokes = state.strokes,
                        enabled = !state.checking,
                        onStrokeFinished = vm::addStroke,
                        onAspectChanged = vm::updateCanvasAspect,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        SecondaryButton("撤销", vm::undoStroke, enabled = state.strokes.isNotEmpty() && !state.checking, icon = Icons.AutoMirrored.Rounded.Undo)
                        SecondaryButton("清空", vm::clearStrokes, enabled = state.strokes.isNotEmpty() && !state.checking, icon = Icons.Rounded.LayersClear)
                        Spacer(Modifier.weight(1f))
                        PrimaryButton(
                            text = if (state.checking) "批改中…" else "提交批改",
                            onClick = vm::submitHandwriting,
                            loading = state.checking,
                            icon = Icons.Rounded.Check,
                        )
                    }
                }
            }
        }
        if (landscape) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(0.36f).fillMaxHeight()) {
                    promptArea()
                    Spacer(Modifier.height(8.dp))
                    errorArea()
                }
                Box(Modifier.weight(0.64f).fillMaxHeight()) { body() }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                promptArea()
                Spacer(Modifier.height(8.dp))
                errorArea()
                if (state.error != null) Spacer(Modifier.height(8.dp))
                Box(Modifier.weight(1f).fillMaxWidth()) { body() }
            }
        }
    }
}

@Composable
private fun ScreenFeedbackCard(fb: ScreenFeedback, onNext: () -> Unit, onSelfGrade: (Boolean) -> Unit) {
    val c = ToolTheme.colors
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ToolCard(modifier = Modifier.fillMaxWidth(), padding = 18.dp) {
            if (fb.needSelfGrade) {
                NoticeBanner(fb.reason, background = c.warningContainer, contentColor = c.warning)
                Spacer(Modifier.height(10.dp))
                Text("对照答案自己判断一下：", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Spacer(Modifier.height(8.dp))
                AnswerReveal(fb.expected)
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton("我写对了", onClick = { onSelfGrade(true) }, modifier = Modifier.weight(1f))
                    SecondaryButton("我写错了", onClick = { onSelfGrade(false) }, modifier = Modifier.weight(1f))
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (fb.correct) ToolIcons.CheckCircle else Icons.Rounded.Cancel,
                        contentDescription = null,
                        tint = if (fb.correct) c.accent else c.error,
                        modifier = Modifier.size(30.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(if (fb.correct) "答对了" else "答错了", style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
                        val by = when (fb.judgedBy) {
                            JudgeTypes.LOCAL -> "本地识别判定"
                            JudgeTypes.AI -> "AI 视觉判定"
                            else -> ""
                        }
                        if (by.isNotBlank()) Text(by, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (fb.recognized.isNotBlank()) {
                    Text("识别到的内容：${fb.recognized}", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                }
                if (fb.reason.isNotBlank()) {
                    Text(fb.reason, style = MaterialTheme.typography.bodySmall, color = c.textTertiary)
                }
                Spacer(Modifier.height(10.dp))
                AnswerReveal(fb.expected)
                Spacer(Modifier.height(14.dp))
                PrimaryButton("下一题", onClick = onNext, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun AnswerReveal(expected: String) {
    val c = ToolTheme.colors
    Column {
        Text("正确答案", style = MaterialTheme.typography.labelMedium, color = c.textTertiary)
        Spacer(Modifier.height(2.dp))
        Text(expected, style = MaterialTheme.typography.headlineSmall, color = c.textPrimary)
    }
}

@Composable
private fun DictationResultContent(
    state: DictationUiState,
    onExit: () -> Unit,
    onRetryWrong: () -> Unit,
    onRetrySave: () -> Unit,
    onAddMistake: () -> Unit,
) {
    val c = ToolTheme.colors
    val total = state.records.size
    val right = state.records.count { it.correct }
    val wrong = state.records.filter { !it.correct }
    ToolScreen {
        ToolTopBar(title = "听写结果", subtitle = state.book?.name, onBack = onExit)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            ToolCard(padding = 20.dp) {
                Text(state.book?.name ?: "", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("$right", style = MaterialTheme.typography.displaySmall, color = c.textPrimary)
                    Text(
                        " / $total 正确",
                        style = MaterialTheme.typography.titleMedium,
                        color = c.textSecondary,
                        modifier = Modifier.padding(start = 6.dp, top = 8.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    val pct = if (total > 0) right * 100 / total else 0
                    Tag("正确率 $pct%", tone = if (pct >= 80) TagTone.ACCENT else TagTone.WARN)
                }
                Spacer(Modifier.height(8.dp))
                when {
                    state.saving -> LoadingState("正在保存结果…")
                    state.saveError != null -> ErrorBanner(state.saveError ?: "", onRetry = onRetrySave)
                    state.saved -> Text("已保存到「${state.book?.name}」", style = MaterialTheme.typography.bodySmall, color = c.accent)
                }
            }
            Spacer(Modifier.height(12.dp))
            if (wrong.isNotEmpty()) {
                SectionLabel("写错的词条（${wrong.size}）")
                ToolCard(padding = 6.dp) {
                    wrong.forEachIndexed { i, r ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(r.item.term, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                if (r.item.meaning.isNotBlank()) {
                                    Text(r.item.meaning, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                                }
                            }
                            Tag("错", tone = TagTone.DANGER)
                        }
                        if (i < wrong.size - 1) HorizontalDivider(color = c.divider, modifier = Modifier.padding(horizontal = 10.dp))
                    }
                }
                Spacer(Modifier.height(14.dp))
                PrimaryButton("把错词加入错题本", onClick = onAddMistake, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                SecondaryButton("只重听写这 ${wrong.size} 个错词", onClick = onRetryWrong, modifier = Modifier.fillMaxWidth())
            } else {
                NoticeBanner("全部写对了，太棒了！", background = c.accentContainer, contentColor = c.onAccentContainer)
            }
            Spacer(Modifier.height(14.dp))
            SecondaryButton("完成", onClick = onExit, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun MistakeBookDialog(mistakeBooks: List<BookEntity>, wrongItems: List<WordItemEntity>, onDismiss: () -> Unit) {
    val c = ToolTheme.colors
    val container = LocalAppContainer.current
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf(setOf<Long>()) }
    var saving by remember { mutableStateOf(false) }
    var addedCount by remember { mutableStateOf<Int?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    ToolDialog(onDismiss = { if (!saving) onDismiss() }) {
        if (addedCount != null) {
            Text("已加入错题本", style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
            Spacer(Modifier.height(10.dp))
            NoticeBanner(
                "已把 ${addedCount ?: 0} 条错词加入所选的错题本（重复的会自动跳过）。",
                background = c.accentContainer,
                contentColor = c.onAccentContainer,
            )
            Spacer(Modifier.height(16.dp))
            PrimaryButton("完成", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
        } else {
            Text("加入错题本", style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
            Spacer(Modifier.height(4.dp))
            Text("选择要把这 ${wrongItems.size} 个错词加入哪些本子（可多选）", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
            Spacer(Modifier.height(10.dp))
            Column(Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState())) {
                mistakeBooks.forEach { book ->
                    val checked = book.id in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !saving) { selected = if (checked) selected - book.id else selected + book.id }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { on -> selected = if (on) selected + book.id else selected - book.id },
                            enabled = !saving,
                            colors = CheckboxDefaults.colors(checkedColor = c.accent, uncheckedColor = c.border),
                        )
                        Column(Modifier.weight(1f).padding(start = 6.dp)) {
                            Text(book.name, style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
                            Text(Subjects.label(book.subject), style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        }
                    }
                }
            }
            if (error != null) {
                Spacer(Modifier.height(8.dp))
                ErrorBanner(error ?: "")
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { if (!saving) onDismiss() }) { Text("取消", color = c.textSecondary) }
                Spacer(Modifier.width(6.dp))
                Button(
                    onClick = {
                        if (selected.isEmpty() || saving) return@Button
                        saving = true
                        error = null
                        scope.launch {
                            try {
                                val n = container.bookRepository.addToBooks(
                                    selected.toList(),
                                    wrongItems.map { OcrItem(it.term, it.meaning, it.hint) },
                                )
                                addedCount = n
                            } catch (e: Exception) {
                                error = e.message ?: "加入失败"
                            }
                            saving = false
                        }
                    },
                    enabled = selected.isNotEmpty() && !saving,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.primaryBtn, contentColor = c.onPrimaryBtn),
                ) {
                    if (saving) {
                        CircularProgressIndicator(Modifier.size(16.dp), color = c.onPrimaryBtn, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("加入（${selected.size}）")
                }
            }
        }
    }
}
