package xyz.doaluan.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.net.Uri
import xyz.doaluan.handwriting.HandStroke
import java.io.ByteArrayOutputStream

object ImageUtils {
    fun loadScaledBitmap(context: Context, uri: Uri, maxDim: Int = 1600): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxDim) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return null
            val maxSide = maxOf(decoded.width, decoded.height)
            if (maxSide > maxDim) {
                val scale = maxDim.toFloat() / maxSide
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true,
                )
            } else {
                decoded
            }
        } catch (e: Exception) {
            null
        }
    }

    fun bitmapToJpeg(bitmap: Bitmap, quality: Int = 82): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return out.toByteArray()
    }

    /** 把手写笔迹渲染成白底黑字的位图，供 AI 视觉批改。 */
    fun strokesToBitmap(strokes: List<HandStroke>, aspect: Float): Bitmap? {
        val valid = strokes.filter { it.points.isNotEmpty() }
        if (valid.isEmpty()) return null
        val a = aspect.coerceIn(0.3f, 4f)
        val width = if (a >= 1f) 1400 else 900
        val height = (width / a).toInt().coerceIn(400, 1800)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = (width / 90f).coerceAtLeast(8f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.FILL
        }
        for (stroke in valid) {
            if (stroke.points.size == 1) {
                val p = stroke.points[0]
                canvas.drawCircle(p.x * width, p.y * height, paint.strokeWidth, fill)
                continue
            }
            val path = Path()
            val first = stroke.points[0]
            path.moveTo(first.x * width, first.y * height)
            for (i in 1 until stroke.points.size) {
                val p = stroke.points[i]
                path.lineTo(p.x * width, p.y * height)
            }
            canvas.drawPath(path, paint)
        }
        // 裁掉大片空白，保留一圈边距，让手写内容在 AI 眼里更大更清晰
        return try {
            cropToContent(bitmap, valid, width, height) ?: bitmap
        } catch (e: Exception) {
            bitmap
        }
    }

    private fun cropToContent(bitmap: Bitmap, strokes: List<HandStroke>, width: Int, height: Int): Bitmap? {
        var minX = 1f
        var minY = 1f
        var maxX = 0f
        var maxY = 0f
        strokes.forEach { s ->
            s.points.forEach { p ->
                if (p.x < minX) minX = p.x
                if (p.y < minY) minY = p.y
                if (p.x > maxX) maxX = p.x
                if (p.y > maxY) maxY = p.y
            }
        }
        val left = ((minX - 0.05f).coerceAtLeast(0f) * width).toInt()
        val top = ((minY - 0.05f).coerceAtLeast(0f) * height).toInt()
        val right = ((maxX + 0.05f).coerceAtMost(1f) * width).toInt()
        val bottom = ((maxY + 0.05f).coerceAtMost(1f) * height).toInt()
        val w = right - left
        val h = bottom - top
        if (w < 32 || h < 32) return null
        return Bitmap.createBitmap(bitmap, left, top, w, h)
    }
}
