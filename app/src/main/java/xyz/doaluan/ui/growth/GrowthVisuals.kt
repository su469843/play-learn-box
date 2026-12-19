package xyz.doaluan.ui.growth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import xyz.doaluan.growth.AchievementDef
import xyz.doaluan.growth.GrowthEvent
import xyz.doaluan.ui.components.PrimaryButton
import xyz.doaluan.ui.icons.ToolIcons
import xyz.doaluan.ui.theme.ToolColors
import xyz.doaluan.ui.theme.ToolTheme
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

fun badgeColors(tone: Int, unlocked: Boolean, c: ToolColors): Pair<Color, Color> {
    if (!unlocked) return c.bgTertiary to c.border
    return when (tone) {
        0 -> Color(0xFF5B7BFF) to Color(0xFF3D5BF0)
        1 -> Color(0xFF2CC5A8) to Color(0xFF0FA88B)
        else -> Color(0xFFF6B24A) to Color(0xFFEE7F2B)
    }
}

@Composable
fun BadgeMedallion(
    icon: ImageVector,
    tone: Int,
    unlocked: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 60.dp,
) {
    val c = ToolTheme.colors
    val (start, end) = badgeColors(tone, unlocked, c)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = this.size.width
            val radius = w / 2f
            drawCircle(
                brush = Brush.linearGradient(listOf(start, end), start = Offset(0f, 0f), end = Offset(w, w)),
                radius = radius,
                center = Offset(radius, radius),
            )
            drawCircle(
                color = Color.White.copy(alpha = if (unlocked) 0.30f else 0.12f),
                radius = radius * 0.84f,
                center = Offset(radius, radius),
                style = Stroke(width = w * 0.035f, cap = StrokeCap.Round),
            )
            if (unlocked) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.16f),
                    radius = radius * 0.58f,
                    center = Offset(radius, radius),
                )
            }
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (unlocked) Color.White else c.textSecondary,
            modifier = Modifier.size(size * 0.42f),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(size * 0.32f)
                .clip(CircleShape)
                .background(c.bg),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(size * 0.025f)
                    .clip(CircleShape)
                    .background(if (unlocked) c.accent else c.bgTertiary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (unlocked) ToolIcons.Check else ToolIcons.Lock,
                    contentDescription = null,
                    tint = if (unlocked) Color.White else c.textTertiary,
                    modifier = Modifier.size(size * 0.16f),
                )
            }
        }
    }
}

private data class ConfettiParticle(
    val angle: Float,
    val speed: Float,
    val size: Float,
    val color: Color,
    val spin: Float,
    val round: Boolean,
)

@Composable
fun ConfettiBurst(modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(2300, easing = LinearEasing))
        }
    }
    val particles = remember {
        val palette = listOf(
            Color(0xFF4D6BFE), Color(0xFF7B93FF), Color(0xFF2CC5A8),
            Color(0xFFF6B24A), Color(0xFFF2708A), Color(0xFF8B5CF6),
        )
        val rnd = Random(20261219)
        List(64) {
            ConfettiParticle(
                angle = rnd.nextFloat() * (Math.PI * 2).toFloat(),
                speed = 0.35f + rnd.nextFloat() * 0.65f,
                size = 7f + rnd.nextFloat() * 9f,
                color = palette[rnd.nextInt(palette.size)],
                spin = (rnd.nextFloat() - 0.5f) * 720f,
                round = rnd.nextBoolean(),
            )
        }
    }
    Canvas(modifier) {
        val t = progress.value
        val cx = size.width / 2f
        val cy = size.height * 0.40f
        val maxDist = hypot(size.width, size.height) * 0.55f
        val eased = 1f - (1f - t) * (1f - t)
        val alpha = (1f - t * t).coerceIn(0f, 1f)
        particles.forEach { p ->
            val dist = maxDist * p.speed * eased
            val x = cx + cos(p.angle) * dist
            val y = cy + sin(p.angle) * dist + t * t * 140f
            val s = p.size * (1f - 0.3f * t)
            rotate(degrees = p.spin * t, pivot = Offset(x, y)) {
                if (p.round) {
                    drawCircle(color = p.color.copy(alpha = alpha), radius = s * 0.42f, center = Offset(x, y))
                } else {
                    drawRect(color = p.color.copy(alpha = alpha), topLeft = Offset(x - s / 2f, y - s / 2f), size = Size(s, s * 0.55f))
                }
            }
        }
    }
}

@Composable
private fun GlowRays(modifier: Modifier = Modifier) {
    val c = ToolTheme.colors
    val transition = rememberInfiniteTransition(label = "rays")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable<Float>(animation = tween<Float>(14000, easing = LinearEasing)),
        label = "rayAngle",
    )
    Canvas(modifier.graphicsLayer { rotationZ = angle }) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val inner = size.minDimension * 0.27f
        val outer = size.minDimension * 0.47f
        for (i in 0 until 14) {
            val rad = Math.toRadians((i * 360.0 / 14.0))
            val long = i % 2 == 0
            val end = inner + (outer - inner) * if (long) 1f else 0.62f
            drawLine(
                color = c.accent.copy(alpha = if (long) 0.28f else 0.16f),
                start = Offset(center.x + cos(rad).toFloat() * inner, center.y + sin(rad).toFloat() * inner),
                end = Offset(center.x + cos(rad).toFloat() * end, center.y + sin(rad).toFloat() * end),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun LevelMedallion(level: Int, size: Dp = 108.dp) {
    val c = ToolTheme.colors
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = this.size.width
            val r = w / 2f
            drawCircle(
                brush = Brush.linearGradient(
                    listOf(c.heroStart, c.heroEnd),
                    start = Offset(0f, 0f),
                    end = Offset(w, w),
                ),
                radius = r,
                center = Offset(r, r),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.28f),
                radius = r * 0.86f,
                center = Offset(r, r),
                style = Stroke(width = w * 0.03f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.12f),
                radius = r * 0.62f,
                center = Offset(r, r),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("LV", style = MaterialTheme.typography.labelSmall, color = c.onHero.copy(alpha = 0.8f))
            Text("$level", style = MaterialTheme.typography.headlineMedium, color = c.onHero)
        }
    }
}

@Composable
fun CelebrationDialog(event: GrowthEvent, onDismiss: () -> Unit) {
    val c = ToolTheme.colors
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val scale by animateFloatAsState(
        targetValue = if (shown) 1f else 0.4f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "badgeIn",
    )
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp),
            contentAlignment = Alignment.Center,
        ) {
            ConfettiBurst(Modifier.fillMaxSize())
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(c.card)
                    .border(1.dp, c.border, RoundedCornerShape(28.dp))
                    .padding(horizontal = 22.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (event) {
                    is GrowthEvent.AchievementUnlocked -> {
                        Text("解锁新成就", style = MaterialTheme.typography.labelLarge, color = c.accent)
                        Spacer(Modifier.height(10.dp))
                        AchievementBadgeShowcase(event.def, scale)
                        Spacer(Modifier.height(12.dp))
                        Text(event.def.title, style = MaterialTheme.typography.headlineSmall, color = c.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            event.def.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                    is GrowthEvent.LevelUp -> {
                        Text("等级提升", style = MaterialTheme.typography.labelLarge, color = c.accent)
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier.size(168.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            GlowRays(Modifier.fillMaxSize())
                            Box(Modifier.size(112.dp).graphicsLayer { rotationZ = -4f }) {
                                LevelMedallion(level = event.level, size = 112.dp)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Lv.${event.level} · ${event.title}", style = MaterialTheme.typography.headlineSmall, color = c.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "经验又涨了一截，离下一个称号更近了。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
                PrimaryButton("收下这份小成就", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun AchievementBadgeShowcase(def: AchievementDef, scale: Float) {
    Box(modifier = Modifier.size(168.dp), contentAlignment = Alignment.Center) {
        GlowRays(Modifier.fillMaxSize())
        Box(modifier = Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }) {
            BadgeMedallion(
                icon = ToolIcons.forAchievement(def.iconKey),
                tone = def.tone,
                unlocked = true,
                size = 104.dp,
            )
        }
    }
}
