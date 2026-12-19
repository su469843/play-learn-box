package xyz.doaluan.ui.banks

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import xyz.doaluan.data.model.BookKinds
import xyz.doaluan.data.model.BookWithCount
import xyz.doaluan.data.model.Subjects
import xyz.doaluan.di.AppContainer
import xyz.doaluan.ui.appContainer
import xyz.doaluan.ui.components.EmptyState
import xyz.doaluan.ui.components.NoticeBanner
import xyz.doaluan.ui.components.SectionLabel
import xyz.doaluan.ui.components.SubjectTag
import xyz.doaluan.ui.components.ToolCard
import xyz.doaluan.ui.components.ToolScreen
import xyz.doaluan.ui.components.ToolTopBar
import xyz.doaluan.ui.icons.ToolIcons
import xyz.doaluan.ui.theme.ToolTheme

data class BanksUiState(
    val wordBanks: List<BookWithCount> = emptyList(),
    val mistakeBooks: List<BookWithCount> = emptyList(),
    val loaded: Boolean = false,
)

class BanksViewModel(container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(BanksUiState())
    val state: StateFlow<BanksUiState> = _state

    init {
        viewModelScope.launch {
            container.bookRepository.booksWithCount.collect { all ->
                _state.update {
                    it.copy(
                        wordBanks = all.filter { b -> b.book.kind == BookKinds.WORD_BANK },
                        mistakeBooks = all.filter { b -> b.book.kind == BookKinds.MISTAKE_BOOK },
                        loaded = true,
                    )
                }
            }
        }
    }
}

@Composable
fun BanksScreen(
    onOpenBank: (Long) -> Unit,
    onCreateBook: (Long, String) -> Unit,
    onPhotoImport: () -> Unit,
) {
    val vm: BanksViewModel = viewModel(factory = viewModelFactory {
        initializer { BanksViewModel(appContainer()) }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    val c = ToolTheme.colors
    ToolScreen {
        ToolTopBar(
            title = "词库",
            actions = {
                IconButton(onClick = { onCreateBook(0L, BookKinds.WORD_BANK) }) {
                    Icon(ToolIcons.Plus, contentDescription = "新建词库", tint = c.textPrimary)
                }
                IconButton(onClick = onPhotoImport) {
                    Icon(ToolIcons.Camera, contentDescription = "拍照建词库", tint = c.textPrimary)
                }
            },
        )
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionCard(
                    title = "拍照建词库",
                    subtitle = "拍张照片，AI 自动整理",
                    icon = ToolIcons.Camera,
                    modifier = Modifier.weight(1f),
                    onClick = onPhotoImport,
                )
                QuickActionCard(
                    title = "新建词库",
                    subtitle = "手动添加词条",
                    icon = ToolIcons.Plus,
                    modifier = Modifier.weight(1f),
                    onClick = { onCreateBook(0L, BookKinds.WORD_BANK) },
                )
            }
            Spacer(Modifier.height(16.dp))
            SectionLabel("我的词库（${state.wordBanks.size}）")
            if (state.loaded && state.wordBanks.isEmpty()) {
                EmptyState(
                    icon = ToolIcons.Library,
                    title = "还没有词库",
                    subtitle = "拍一张单词表、词语表或算式表的照片，让 AI 帮你整理成词库。",
                    actionText = "拍照建词库",
                    onAction = onPhotoImport,
                )
            } else {
                state.wordBanks.forEach { bank ->
                    BankCard(bank = bank, onClick = { onOpenBank(bank.book.id) })
                    Spacer(Modifier.height(8.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("错题本（${state.mistakeBooks.size}）")
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { onCreateBook(0L, BookKinds.MISTAKE_BOOK) }) {
                    Text("+ 新建错题本", color = c.accent, style = MaterialTheme.typography.labelLarge)
                }
            }
            if (state.mistakeBooks.isEmpty()) {
                NoticeBanner("答错的题目可以按科目收进错题本，检验结束后由你自己选择加到哪个本子里。")
            } else {
                state.mistakeBooks.forEach { bank ->
                    BankCard(bank = bank, isMistake = true, onClick = { onOpenBank(bank.book.id) })
                    Spacer(Modifier.height(8.dp))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun QuickActionCard(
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
                .background(c.bgSecondary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = c.textPrimary, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun BankCard(bank: BookWithCount, isMistake: Boolean = false, onClick: () -> Unit) {
    val c = ToolTheme.colors
    ToolCard(onClick = onClick, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.bgSecondary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    Subjects.label(bank.book.subject).take(1),
                    style = MaterialTheme.typography.titleMedium,
                    color = c.textPrimary,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    bank.book.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SubjectTag(bank.book.subject)
                    Spacer(Modifier.width(8.dp))
                    Text("${bank.itemCount} 个词条", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                    if (isMistake) {
                        Spacer(Modifier.width(8.dp))
                        Text("错题本", style = MaterialTheme.typography.bodySmall, color = c.textTertiary)
                    }
                }
            }
            Icon(ToolIcons.ChevronRight, contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(18.dp))
        }
    }
}
