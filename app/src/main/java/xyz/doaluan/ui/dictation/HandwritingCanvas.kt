package xyz.doaluan.ui.dictation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import xyz.doaluan.handwriting.HandStroke
import xyz.doaluan.handwriting.StrokePoint
import xyz.doaluan.ui.theme.ToolTheme

/**
 * 手写画板：坐标以 0..1 归一化保存，竖屏 / 横屏切换时笔迹不会变形。
 */
@Composable
fun HandwritingCanvas(
    strokes: List<HandStroke>,
    enabled: Boolean,
    onStrokeFinished: (HandStroke) -> Unit,
    onAspectChanged: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = ToolTheme.colors
    var activePoints by remember { mutableStateOf<List<StrokePoint>>(emptyList()) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val latestEnabled by rememberUpdatedState(enabled)
    val latestOnStroke by rememberUpdatedState(onStrokeFinished)

    fun normalize(offset: Offset): StrokePoint {
        val w = size.width.coerceAtLeast(1).toFloat()
        val h = size.height.coerceAtLeast(1).toFloat()
        return StrokePoint((offset.x / w).coerceIn(0f, 1f), (offset.y / h).coerceIn(0f, 1f))
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(c.paper)
            .border(1.dp, c.border, RoundedCornerShape(16.dp))
            .onSizeChanged {
                size = it
                if (it.height > 0) onAspectChanged(it.width.toFloat() / it.height.toFloat())
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        if (latestEnabled) {
                            activePoints = listOf(normalize(offset))
                        }
                    },
                    onDrag = { change, _ ->
                        if (latestEnabled && activePoints.isNotEmpty()) {
                            change.consume()
                            activePoints = activePoints + normalize(change.position)
                        }
                    },
                    onDragEnd = {
                        if (activePoints.isNotEmpty()) {
                            latestOnStroke(HandStroke(activePoints))
                            activePoints = emptyList()
                        }
                    },
                    onDragCancel = { activePoints = emptyList() },
                )
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val ink = c.ink
            val strokeWidth = 3.5.dp.toPx()
            fun drawOne(points: List<StrokePoint>) {
                if (points.isEmpty()) return
                if (points.size == 1) {
                    drawCircle(ink, radius = strokeWidth, center = Offset(points[0].x * w, points[0].y * h))
                    return
                }
                val path = Path()
                path.moveTo(points[0].x * w, points[0].y * h)
                for (i in 1 until points.size) {
                    val p = points[i]
                    path.lineTo(p.x * w, p.y * h)
                }
                drawPath(
                    path,
                    color = ink,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
            strokes.forEach { drawOne(it.points) }
            drawOne(activePoints)
        }
    }
}
