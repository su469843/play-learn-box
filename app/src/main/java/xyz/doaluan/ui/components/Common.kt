package xyz.doaluan.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.text.KeyboardOptions as AndroidKeyboardOptions
import xyz.doaluan.data.model.Subjects
import xyz.doaluan.ui.theme.ToolTheme
import xyz.doaluan.ui.theme.isDeepSeek

@Composable
fun ToolTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val c = ToolTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回", tint = c.textPrimary)
            }
        } else {
            Spacer(Modifier.width(12.dp))
        }
        Column(
            Modifier
                .weight(1f)
                .padding(start = if (onBack != null) 0.dp else 4.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                color = c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        actions()
        Spacer(Modifier.width(8.dp))
    }
}

@Composable
fun ToolCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 16.dp,
    shape: RoundedCornerShape? = null,
    background: Color = ToolTheme.colors.card,
    borderColor: Color = ToolTheme.colors.border,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = ToolTheme.colors
    val cardShape = shape ?: RoundedCornerShape(if (c.isDeepSeek) 20.dp else 16.dp)
    val base = modifier
        .fillMaxWidth()
        .clip(cardShape)
        .background(background)
        .border(1.dp, borderColor, cardShape)
    val clickModifier = if (onClick != null) base.clickable(onClick = onClick) else base
    Column(clickModifier.padding(padding), content = content)
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
) {
    val c = ToolTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(if (c.isDeepSeek) 16.dp else 14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = c.primaryBtn,
            contentColor = c.onPrimaryBtn,
            disabledContainerColor = c.primaryBtn.copy(alpha = 0.32f),
            disabledContentColor = c.onPrimaryBtn.copy(alpha = 0.85f),
        ),
        contentPadding = PaddingValues(horizontal = 20.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = c.onPrimaryBtn, strokeWidth = 2.dp)
            Spacer(Modifier.width(10.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val c = ToolTheme.colors
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(if (c.isDeepSeek) 16.dp else 14.dp),
        border = BorderStroke(1.dp, c.border),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = c.card,
            contentColor = c.textPrimary,
            disabledContentColor = c.textTertiary,
        ),
        contentPadding = PaddingValues(horizontal = 18.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@Composable
fun PillChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = ToolTheme.colors
    val bg by animateColorAsState(if (selected) c.primaryBtn else c.bgSecondary, label = "chipBg")
    val fg by animateColorAsState(if (selected) c.onPrimaryBtn else c.textSecondary, label = "chipFg")
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

enum class TagTone { NEUTRAL, ACCENT, DANGER, WARN }

@Composable
fun Tag(text: String, modifier: Modifier = Modifier, tone: TagTone = TagTone.NEUTRAL) {
    val c = ToolTheme.colors
    val bg = when (tone) {
        TagTone.NEUTRAL -> c.bgSecondary
        TagTone.ACCENT -> c.accentContainer
        TagTone.DANGER -> c.errorContainer
        TagTone.WARN -> c.warningContainer
    }
    val fg = when (tone) {
        TagTone.NEUTRAL -> c.textSecondary
        TagTone.ACCENT -> c.onAccentContainer
        TagTone.DANGER -> c.error
        TagTone.WARN -> c.warning
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 3.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.2.sp), color = fg, maxLines = 1)
    }
}

@Composable
fun SubjectTag(subject: String, modifier: Modifier = Modifier) {
    Tag(Subjects.label(subject), modifier = modifier)
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    val c = ToolTheme.colors
    Row(
        modifier = modifier.padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (c.isDeepSeek) {
            Box(
                Modifier
                    .size(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(c.accent)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = if (c.isDeepSeek) c.textSecondary else c.textTertiary,
        )
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val c = ToolTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(44.dp))
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
        if (actionText != null && onAction != null) {
            Spacer(Modifier.height(18.dp))
            PrimaryButton(text = actionText, onClick = onAction)
        }
    }
}

@Composable
fun LoadingState(text: String, modifier: Modifier = Modifier) {
    val c = ToolTheme.colors
    Row(modifier = modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = c.accent, strokeWidth = 2.dp)
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
    }
}

@Composable
fun ErrorBanner(message: String, modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null) {
    val c = ToolTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(c.errorContainer)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            message,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = c.error,
        )
        if (onRetry != null) {
            TextButton(onClick = onRetry) { Text("重试", color = c.error, style = MaterialTheme.typography.labelLarge) }
        }
    }
}

@Composable
fun NoticeBanner(
    message: String,
    modifier: Modifier = Modifier,
    background: Color? = null,
    contentColor: Color? = null,
    icon: ImageVector? = null,
) {
    val c = ToolTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(background ?: c.bgSecondary)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = contentColor ?: c.textSecondary, modifier = Modifier.size(18.dp).padding(top = 1.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(message, style = MaterialTheme.typography.bodyMedium, color = contentColor ?: c.textSecondary)
    }
}

@Composable
fun ToolTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    label: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    enabled: Boolean = true,
    keyboardOptions: AndroidKeyboardOptions = AndroidKeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
) {
    val c = ToolTheme.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        placeholder = if (placeholder.isNotBlank()) {
            { Text(placeholder, color = c.textTertiary, style = MaterialTheme.typography.bodyLarge) }
        } else {
            null
        },
        label = label?.let { { Text(it, color = c.textSecondary) } },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else minLines,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.textPrimary),
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        isError = isError,
        shape = RoundedCornerShape(if (c.isDeepSeek) 16.dp else 14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = c.accent,
            unfocusedBorderColor = c.border,
            disabledBorderColor = c.divider,
            errorBorderColor = c.error,
            cursorColor = c.accent,
            focusedContainerColor = c.bg,
            unfocusedContainerColor = c.bg,
            disabledContainerColor = c.bgSecondary,
            errorContainerColor = c.bg,
            focusedTextColor = c.textPrimary,
            unfocusedTextColor = c.textPrimary,
            disabledTextColor = c.textTertiary,
            focusedLabelColor = c.accent,
            unfocusedLabelColor = c.textSecondary,
        ),
    )
}

@Composable
fun ToolDialog(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val c = ToolTheme.colors
    val radius = if (c.isDeepSeek) 24.dp else 20.dp
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(radius))
                .background(c.card)
                .border(1.dp, c.border, RoundedCornerShape(radius))
                .padding(20.dp),
            content = content,
        )
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmText: String = "确定",
    dismissText: String = "取消",
    destructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = ToolTheme.colors
    ToolDialog(onDismiss = onDismiss) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
        Spacer(Modifier.height(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onDismiss) { Text(dismissText, color = c.textSecondary) }
            Spacer(Modifier.width(6.dp))
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (destructive) c.error else c.primaryBtn,
                    contentColor = Color.White,
                ),
            ) { Text(confirmText) }
        }
    }
}

@Composable
fun ToolScreen(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ToolTheme.colors.bg),
        content = content,
    )
}

@Composable
fun InlineMarkdownText(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
) {
    val annotated = remember(text) { parseInlineMarkdown(text) }
    Text(annotated, style = style, color = color, modifier = modifier)
}

private fun parseInlineMarkdown(text: String): AnnotatedString = buildAnnotatedString {
    text.split("**").forEachIndexed { index, part ->
        if (index % 2 == 1) {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(part) }
        } else {
            append(part)
        }
    }
}

@Composable
fun MarkdownText(markdown: String, modifier: Modifier = Modifier) {
    val c = ToolTheme.colors
    val lines = remember(markdown) { markdown.replace("\r\n", "\n").lines() }
    Column(modifier = modifier) {
        lines.forEach { raw ->
            val line = raw.trimEnd()
            val trimmed = line.trim()
            when {
                trimmed.isEmpty() -> Spacer(Modifier.height(6.dp))
                trimmed == "---" || trimmed == "***" -> HorizontalDivider(color = c.divider, modifier = Modifier.padding(vertical = 8.dp))
                line.startsWith("### ") -> {
                    Spacer(Modifier.height(4.dp))
                    InlineMarkdownText(line.removePrefix("### ").trim(), c.textPrimary, style = MaterialTheme.typography.titleSmall)
                }
                line.startsWith("## ") -> {
                    Spacer(Modifier.height(8.dp))
                    InlineMarkdownText(line.removePrefix("## ").trim(), c.textPrimary, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(2.dp))
                }
                line.startsWith("# ") -> {
                    Spacer(Modifier.height(8.dp))
                    InlineMarkdownText(line.removePrefix("# ").trim(), c.textPrimary, style = MaterialTheme.typography.titleLarge)
                }
                Regex("^\\s*[-*•]\\s+").containsMatchIn(line) -> {
                    Row(Modifier.padding(vertical = 3.dp)) {
                        Text("•", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary, modifier = Modifier.padding(end = 8.dp))
                        InlineMarkdownText(line.replaceFirst(Regex("^\\s*[-*•]\\s+"), ""), c.textPrimary, modifier = Modifier.weight(1f))
                    }
                }
                Regex("^\\s*\\d+[.、)]\\s*").containsMatchIn(line) -> {
                    val match = Regex("^\\s*(\\d+[.、)])\\s*").find(line)
                    val prefix = match?.groupValues?.getOrNull(1) ?: ""
                    val rest = if (match != null) line.substring(match.range.last + 1) else line
                    Row(Modifier.padding(vertical = 3.dp)) {
                        Text(prefix, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary, modifier = Modifier.padding(end = 8.dp))
                        InlineMarkdownText(rest, c.textPrimary, modifier = Modifier.weight(1f))
                    }
                }
                trimmed.startsWith(">") -> NoticeBanner(trimmed.removePrefix(">").trim())
                else -> InlineMarkdownText(line, c.textPrimary, modifier = Modifier.padding(vertical = 3.dp))
            }
        }
    }
}

@Composable
fun StatBlock(value: String, label: String, modifier: Modifier = Modifier) {
    val c = ToolTheme.colors
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = c.textPrimary)
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
    }
}

fun formatClock(totalSeconds: Int): String {
    val s = totalSeconds.coerceAtLeast(0)
    return "%02d:%02d".format(s / 60, s % 60)
}
