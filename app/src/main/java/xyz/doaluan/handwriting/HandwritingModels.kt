package xyz.doaluan.handwriting

/** 归一化坐标（0..1）的笔迹点，横竖屏旋转后仍能正确绘制。 */
data class StrokePoint(val x: Float, val y: Float)

data class HandStroke(val points: List<StrokePoint>) {
    fun toInkPoints(aspect: Float): List<InkPointData> {
        val a = aspect.coerceIn(0.2f, 5f)
        return points.mapIndexed { i, p -> InkPointData(p.x * 1000f * a, p.y * 1000f, i * 16L) }
    }
}

fun strokesToInk(strokes: List<HandStroke>, aspect: Float): List<InkStrokeData> =
    strokes.filter { it.points.isNotEmpty() }.map { InkStrokeData(it.toInkPoints(aspect)) }
