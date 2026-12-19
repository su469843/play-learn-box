package xyz.doaluan.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

private fun toolIcon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply(block).build()

private fun ImageVector.Builder.stroke(width: Float = 1.7f, builder: PathBuilder.() -> Unit) {
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        strokeLineMiter = 4f,
        pathFillType = PathFillType.NonZero,
        pathBuilder = builder,
    )
}

private fun ImageVector.Builder.fill(builder: PathBuilder.() -> Unit) {
    path(
        fill = SolidColor(Color.Black),
        pathFillType = PathFillType.NonZero,
        pathBuilder = builder,
    )
}

private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
    moveTo(cx - r, cy)
    arcToRelative(r, r, 0f, false, true, r * 2f, 0f)
    arcToRelative(r, r, 0f, false, true, -r * 2f, 0f)
    close()
}

/** 自绘的一套线性图标（24dp 网格，圆头描边），替代 emoji 与默认图标。 */
object ToolIcons {

    val Home: ImageVector by lazy {
        toolIcon("ToolHome") {
            stroke {
                moveTo(3.2f, 11.2f); lineTo(12f, 3.6f); lineTo(20.8f, 11.2f)
                moveTo(5.4f, 9.6f); lineTo(5.4f, 18.6f)
                quadTo(5.4f, 20.4f, 7.2f, 20.4f); lineTo(16.8f, 20.4f)
                quadTo(18.6f, 20.4f, 18.6f, 18.6f); lineTo(18.6f, 9.6f)
                moveTo(9.8f, 20.4f); lineTo(9.8f, 15.4f)
                quadTo(9.8f, 14.2f, 11f, 14.2f); lineTo(13f, 14.2f)
                quadTo(14.2f, 14.2f, 14.2f, 15.4f); lineTo(14.2f, 20.4f)
            }
        }
    }

    val Library: ImageVector by lazy {
        toolIcon("ToolLibrary") {
            stroke {
                moveTo(6.2f, 3.8f); lineTo(15.8f, 3.8f)
                quadTo(18f, 3.8f, 18f, 6f); lineTo(18f, 17.2f)
                quadTo(18f, 19.4f, 15.8f, 19.4f); lineTo(6.2f, 19.4f)
                quadTo(4.2f, 19.4f, 4.2f, 17.4f); lineTo(4.2f, 5.8f)
                quadTo(4.2f, 3.8f, 6.2f, 3.8f); close()
                moveTo(8.4f, 3.8f); lineTo(8.4f, 19.4f)
                moveTo(11.4f, 8.6f); lineTo(15f, 8.6f)
                moveTo(11.4f, 12.2f); lineTo(13.8f, 12.2f)
            }
        }
    }

    val Quiz: ImageVector by lazy {
        toolIcon("ToolQuiz") {
            stroke {
                moveTo(6.2f, 3.6f); lineTo(17.8f, 3.6f)
                quadTo(20.4f, 3.6f, 20.4f, 6.2f); lineTo(20.4f, 17.8f)
                quadTo(20.4f, 20.4f, 17.8f, 20.4f); lineTo(6.2f, 20.4f)
                quadTo(3.6f, 20.4f, 3.6f, 17.8f); lineTo(3.6f, 6.2f)
                quadTo(3.6f, 3.6f, 6.2f, 3.6f); close()
                moveTo(8.2f, 12.2f); lineTo(11f, 15f); lineTo(15.8f, 9.4f)
            }
        }
    }

    val Sprout: ImageVector by lazy {
        toolIcon("ToolSprout") {
            stroke {
                moveTo(12f, 21f); lineTo(12f, 10.6f)
                moveTo(12f, 14.2f)
                curveTo(7.6f, 14.2f, 4.6f, 11.6f, 4.8f, 7.2f)
                curveTo(9.2f, 7f, 12f, 9.6f, 12f, 14.2f)
                moveTo(12f, 11.8f)
                curveTo(12f, 7.8f, 14.8f, 5.2f, 19.2f, 5.2f)
                curveTo(19.4f, 9.6f, 16.8f, 12f, 12f, 11.8f)
            }
        }
    }

    val Timer: ImageVector by lazy {
        toolIcon("ToolTimer") {
            stroke {
                circle(12f, 13.2f, 7.2f)
                moveTo(9.8f, 2.9f); lineTo(14.2f, 2.9f)
                moveTo(12f, 2.9f); lineTo(12f, 5.8f)
                moveTo(12f, 13.2f); lineTo(12f, 9.4f)
                moveTo(12f, 13.2f); lineTo(15.2f, 15f)
            }
        }
    }

    val Sliders: ImageVector by lazy {
        toolIcon("ToolSliders") {
            stroke {
                moveTo(4f, 6.4f); lineTo(8.2f, 6.4f)
                moveTo(12.8f, 6.4f); lineTo(20f, 6.4f)
                circle(10.5f, 6.4f, 2.3f)
                moveTo(4f, 12f); lineTo(13.2f, 12f)
                moveTo(17.8f, 12f); lineTo(20f, 12f)
                circle(15.5f, 12f, 2.3f)
                moveTo(4f, 17.6f); lineTo(6.2f, 17.6f)
                moveTo(10.8f, 17.6f); lineTo(20f, 17.6f)
                circle(8.5f, 17.6f, 2.3f)
            }
        }
    }

    val Sparkles: ImageVector by lazy {
        toolIcon("ToolSparkles") {
            fill {
                moveTo(11.2f, 3.4f)
                curveTo(12f, 8.6f, 14.8f, 11.4f, 20f, 12.2f)
                curveTo(14.8f, 13f, 12f, 15.8f, 11.2f, 21f)
                curveTo(10.4f, 15.8f, 7.6f, 13f, 2.4f, 12.2f)
                curveTo(7.6f, 11.4f, 10.4f, 8.6f, 11.2f, 3.4f)
                close()
                moveTo(18.6f, 2.6f)
                curveTo(18.9f, 4.4f, 19.6f, 5.1f, 21.4f, 5.4f)
                curveTo(19.6f, 5.7f, 18.9f, 6.4f, 18.6f, 8.2f)
                curveTo(18.3f, 6.4f, 17.6f, 5.7f, 15.8f, 5.4f)
                curveTo(17.6f, 5.1f, 18.3f, 4.4f, 18.6f, 2.6f)
                close()
            }
        }
    }

    val Camera: ImageVector by lazy {
        toolIcon("ToolCamera") {
            stroke {
                moveTo(6.4f, 6.6f); lineTo(9.4f, 6.6f); lineTo(10.6f, 4.4f); lineTo(13.4f, 4.4f); lineTo(14.6f, 6.6f)
                lineTo(17.6f, 6.6f)
                quadTo(20.4f, 6.6f, 20.4f, 9.4f); lineTo(20.4f, 17f)
                quadTo(20.4f, 19.6f, 17.8f, 19.6f); lineTo(6.2f, 19.6f)
                quadTo(3.6f, 19.6f, 3.6f, 17f); lineTo(3.6f, 9.4f)
                quadTo(3.6f, 6.6f, 6.4f, 6.6f); close()
                circle(12f, 13f, 3.4f)
            }
        }
    }

    val Wave: ImageVector by lazy {
        toolIcon("ToolWave") {
            stroke(1.9f) {
                moveTo(4f, 10.2f); lineTo(4f, 13.8f)
                moveTo(8f, 7.2f); lineTo(8f, 16.8f)
                moveTo(12f, 4.2f); lineTo(12f, 19.8f)
                moveTo(16f, 7.4f); lineTo(16f, 16.6f)
                moveTo(20f, 10.2f); lineTo(20f, 13.8f)
            }
        }
    }

    val Flame: ImageVector by lazy {
        toolIcon("ToolFlame") {
            fill {
                moveTo(12.4f, 2.6f)
                curveTo(12.8f, 6.2f, 17f, 8.6f, 17f, 13.8f)
                curveTo(17f, 17.4f, 14.8f, 20.4f, 12f, 20.4f)
                curveTo(9.2f, 20.4f, 7f, 17.4f, 7f, 13.8f)
                curveTo(7f, 11.6f, 8.2f, 10f, 9.4f, 8.4f)
                curveTo(9.7f, 10.2f, 10.5f, 11.1f, 11.4f, 11.3f)
                curveTo(11.2f, 8.2f, 11.6f, 5.2f, 12.4f, 2.6f)
                close()
            }
        }
    }

    val Crown: ImageVector by lazy {
        toolIcon("ToolCrown") {
            stroke {
                moveTo(3.8f, 18.6f); lineTo(2.8f, 8.2f); lineTo(8.2f, 12.2f); lineTo(12f, 5.2f)
                lineTo(15.8f, 12.2f); lineTo(21.2f, 8.2f); lineTo(20.2f, 18.6f); close()
                moveTo(5.4f, 21.4f); lineTo(18.6f, 21.4f)
            }
        }
    }

    val Pen: ImageVector by lazy {
        toolIcon("ToolPen") {
            stroke {
                moveTo(4.2f, 19.8f); lineTo(5f, 15.4f); lineTo(15.6f, 4.8f)
                quadTo(17.4f, 3f, 19.2f, 4.8f)
                quadTo(21f, 6.6f, 19.2f, 8.4f); lineTo(8.6f, 19f); close()
                moveTo(13.8f, 6.6f); lineTo(17.4f, 10.2f)
            }
        }
    }

    val Book: ImageVector by lazy {
        toolIcon("ToolBook") {
            stroke {
                moveTo(12f, 6.8f)
                curveTo(10.2f, 5.2f, 7.4f, 4.4f, 4.4f, 4.6f)
                lineTo(4.4f, 18.2f)
                curveTo(7.4f, 18f, 10.2f, 18.8f, 12f, 20.4f)
                curveTo(13.8f, 18.8f, 16.6f, 18f, 19.6f, 18.2f)
                lineTo(19.6f, 4.6f)
                curveTo(16.6f, 4.4f, 13.8f, 5.2f, 12f, 6.8f); close()
                moveTo(12f, 6.8f); lineTo(12f, 20.4f)
            }
        }
    }

    val Medal: ImageVector by lazy {
        toolIcon("ToolMedal") {
            stroke {
                moveTo(8.4f, 14f); lineTo(6.6f, 21f); lineTo(12f, 18.6f); lineTo(17.4f, 21f); lineTo(15.6f, 14f)
                circle(12f, 9f, 5.6f)
                moveTo(9.8f, 9f); lineTo(11.4f, 10.6f); lineTo(14.4f, 7.4f)
            }
        }
    }

    val Loop: ImageVector by lazy {
        toolIcon("ToolLoop") {
            stroke {
                moveTo(17f, 2.8f); lineTo(20.2f, 6f); lineTo(17f, 9.2f)
                moveTo(4f, 11.4f); lineTo(4f, 9.6f)
                quadTo(4f, 6f, 7.6f, 6f); lineTo(19.8f, 6f)
                moveTo(7f, 21.2f); lineTo(3.8f, 18f); lineTo(7f, 14.8f)
                moveTo(20f, 12.6f); lineTo(20f, 14.4f)
                quadTo(20f, 18f, 16.4f, 18f); lineTo(4.2f, 18f)
            }
        }
    }

    val Sun: ImageVector by lazy {
        toolIcon("ToolSun") {
            stroke {
                circle(12f, 12f, 4.2f)
                moveTo(12f, 2.8f); lineTo(12f, 5.2f)
                moveTo(12f, 18.8f); lineTo(12f, 21.2f)
                moveTo(2.8f, 12f); lineTo(5.2f, 12f)
                moveTo(18.8f, 12f); lineTo(21.2f, 12f)
                moveTo(5.5f, 5.5f); lineTo(7.2f, 7.2f)
                moveTo(16.8f, 16.8f); lineTo(18.5f, 18.5f)
                moveTo(5.5f, 18.5f); lineTo(7.2f, 16.8f)
                moveTo(16.8f, 7.2f); lineTo(18.5f, 5.5f)
            }
        }
    }

    val Moon: ImageVector by lazy {
        toolIcon("ToolMoon") {
            fill {
                moveTo(20.4f, 14.4f)
                curveTo(19.2f, 15f, 17.8f, 15.4f, 16.3f, 15.4f)
                curveTo(12.2f, 15.4f, 8.9f, 12.1f, 8.9f, 8f)
                curveTo(8.9f, 6.5f, 9.3f, 5.1f, 10f, 3.9f)
                curveTo(6.2f, 5.2f, 3.5f, 8.9f, 3.5f, 13.2f)
                curveTo(3.5f, 17.4f, 6.8f, 20.6f, 11f, 20.6f)
                curveTo(15.2f, 20.6f, 18.7f, 18f, 20.4f, 14.4f)
                close()
            }
        }
    }

    val Star: ImageVector by lazy {
        toolIcon("ToolStar") {
            fill {
                moveTo(12f, 3.2f); lineTo(14.6f, 8.8f); lineTo(20.8f, 9.6f); lineTo(16.2f, 13.9f)
                lineTo(17.4f, 20.2f); lineTo(12f, 16.9f); lineTo(6.6f, 20.2f); lineTo(7.8f, 13.9f)
                lineTo(3.2f, 9.6f); lineTo(9.4f, 8.8f); close()
            }
        }
    }

    val Checklist: ImageVector by lazy {
        toolIcon("ToolChecklist") {
            stroke {
                moveTo(9.4f, 6.4f); lineTo(20f, 6.4f)
                moveTo(9.4f, 12f); lineTo(20f, 12f)
                moveTo(9.4f, 17.6f); lineTo(20f, 17.6f)
                moveTo(3.6f, 6.2f); lineTo(5f, 7.6f); lineTo(7.2f, 5f)
                moveTo(3.6f, 11.8f); lineTo(5f, 13.2f); lineTo(7.2f, 10.6f)
                moveTo(3.6f, 17.4f); lineTo(5f, 18.8f); lineTo(7.2f, 16.2f)
            }
        }
    }

    val Note: ImageVector by lazy {
        toolIcon("ToolNote") {
            stroke {
                moveTo(6.2f, 3.6f); lineTo(15.2f, 3.6f); lineTo(19.8f, 8.2f); lineTo(19.8f, 18.2f)
                quadTo(19.8f, 20.4f, 17.6f, 20.4f); lineTo(6.2f, 20.4f)
                quadTo(4f, 20.4f, 4f, 18.2f); lineTo(4f, 5.8f)
                quadTo(4f, 3.6f, 6.2f, 3.6f); close()
                moveTo(14.8f, 3.8f); lineTo(14.8f, 8.6f); lineTo(19.6f, 8.6f)
                moveTo(7.6f, 12.6f); lineTo(16f, 12.6f)
                moveTo(7.6f, 16.2f); lineTo(12.8f, 16.2f)
            }
        }
    }

    val Stack: ImageVector by lazy {
        toolIcon("ToolStack") {
            stroke {
                moveTo(12f, 3.6f); lineTo(20.4f, 8f); lineTo(12f, 12.4f); lineTo(3.6f, 8f); close()
                moveTo(4.2f, 12.2f); lineTo(12f, 16.2f); lineTo(19.8f, 12.2f)
                moveTo(4.2f, 16.2f); lineTo(12f, 20.2f); lineTo(19.8f, 16.2f)
            }
        }
    }

    val Leaf: ImageVector by lazy {
        toolIcon("ToolLeaf") {
            stroke {
                moveTo(5f, 19f)
                curveTo(4.6f, 12.8f, 8.4f, 6.4f, 19.4f, 4.6f)
                curveTo(19.8f, 14.8f, 14.6f, 19.4f, 5f, 19f); close()
                moveTo(5f, 19f); lineTo(14f, 10f)
            }
        }
    }

    val Bubble: ImageVector by lazy {
        toolIcon("ToolBubble") {
            stroke {
                circle(10f, 10.4f, 6.4f)
                circle(17.4f, 17.2f, 2.8f)
            }
            fill {
                circle(8f, 8.2f, 1.1f)
            }
        }
    }

    val Palette: ImageVector by lazy {
        toolIcon("ToolPalette") {
            stroke(1.6f) {
                moveTo(12f, 3.2f)
                curveTo(7.2f, 3.2f, 3.2f, 7f, 3.2f, 11.8f)
                curveTo(3.2f, 16.8f, 7.2f, 20.8f, 12f, 20.8f)
                curveTo(13.4f, 20.8f, 14.2f, 19.9f, 14.2f, 18.8f)
                curveTo(14.2f, 18.2f, 14f, 17.7f, 13.7f, 17.3f)
                curveTo(13.3f, 16.8f, 13.6f, 16f, 14.4f, 16f)
                lineTo(16.4f, 16f)
                curveTo(18.8f, 16f, 20.8f, 14f, 20.8f, 11.6f)
                curveTo(20.8f, 6.8f, 16.8f, 3.2f, 12f, 3.2f); close()
            }
            fill {
                circle(7.8f, 11.6f, 1.15f)
                circle(10f, 8f, 1.15f)
                circle(13.8f, 7.8f, 1.15f)
                circle(16.8f, 10.4f, 1.15f)
            }
        }
    }

    val Chart: ImageVector by lazy {
        toolIcon("ToolChart") {
            stroke {
                moveTo(4f, 20f); lineTo(20f, 20f)
                moveTo(7f, 16.2f); lineTo(7f, 11f)
                moveTo(12f, 16.2f); lineTo(12f, 5.6f)
                moveTo(17f, 16.2f); lineTo(17f, 8.8f)
            }
        }
    }

    val Transfer: ImageVector by lazy {
        toolIcon("ToolTransfer") {
            stroke {
                moveTo(7f, 4.4f); lineTo(3.8f, 7.6f); lineTo(7f, 10.8f)
                moveTo(3.8f, 7.6f); lineTo(16f, 7.6f)
                quadTo(19.6f, 7.6f, 19.6f, 11.2f); lineTo(19.6f, 12.4f)
                moveTo(17f, 19.6f); lineTo(20.2f, 16.4f); lineTo(17f, 13.2f)
                moveTo(20.2f, 16.4f); lineTo(8f, 16.4f)
                quadTo(4.4f, 16.4f, 4.4f, 12.8f); lineTo(4.4f, 11.6f)
            }
        }
    }

    val Calendar: ImageVector by lazy {
        toolIcon("ToolCalendar") {
            stroke {
                moveTo(5.4f, 5.4f); lineTo(18.6f, 5.4f)
                quadTo(20.6f, 5.4f, 20.6f, 7.4f); lineTo(20.6f, 18.4f)
                quadTo(20.6f, 20.4f, 18.6f, 20.4f); lineTo(5.4f, 20.4f)
                quadTo(3.4f, 20.4f, 3.4f, 18.4f); lineTo(3.4f, 7.4f)
                quadTo(3.4f, 5.4f, 5.4f, 5.4f); close()
                moveTo(3.6f, 10.2f); lineTo(20.4f, 10.2f)
                moveTo(8.2f, 3.2f); lineTo(8.2f, 7f)
                moveTo(15.8f, 3.2f); lineTo(15.8f, 7f)
            }
        }
    }

    val Play: ImageVector by lazy {
        toolIcon("ToolPlay") {
            fill {
                moveTo(8f, 5.2f); lineTo(19f, 12f); lineTo(8f, 18.8f); close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        toolIcon("ToolPause") {
            stroke(3f) {
                moveTo(9f, 5.4f); lineTo(9f, 18.6f)
                moveTo(15f, 5.4f); lineTo(15f, 18.6f)
            }
        }
    }

    val Refresh: ImageVector by lazy {
        toolIcon("ToolRefresh") {
            stroke {
                moveTo(4.4f, 12f)
                curveTo(4.4f, 7.8f, 7.8f, 4.4f, 12f, 4.4f)
                curveTo(14.6f, 4.4f, 16.9f, 5.7f, 18.3f, 7.7f)
                moveTo(18.9f, 3.8f); lineTo(18.9f, 8.2f); lineTo(14.5f, 8.2f)
                moveTo(19.6f, 12f)
                curveTo(19.6f, 16.2f, 16.2f, 19.6f, 12f, 19.6f)
                curveTo(9.4f, 19.6f, 7.1f, 18.3f, 5.7f, 16.3f)
                moveTo(5.1f, 20.2f); lineTo(5.1f, 15.8f); lineTo(9.5f, 15.8f)
            }
        }
    }

    val Check: ImageVector by lazy {
        toolIcon("ToolCheck") {
            stroke(2f) {
                moveTo(4.8f, 12.6f); lineTo(9.6f, 17.4f); lineTo(19f, 7.6f)
            }
        }
    }

    val CheckCircle: ImageVector by lazy {
        toolIcon("ToolCheckCircle") {
            stroke {
                circle(12f, 12f, 8.6f)
                moveTo(8f, 12.4f); lineTo(11f, 15.2f); lineTo(16f, 9.4f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        toolIcon("ToolChevronRight") {
            stroke(2f) {
                moveTo(9.2f, 5.4f); lineTo(15.8f, 12f); lineTo(9.2f, 18.6f)
            }
        }
    }

    val Close: ImageVector by lazy {
        toolIcon("ToolClose") {
            stroke(2f) {
                moveTo(6f, 6f); lineTo(18f, 18f)
                moveTo(18f, 6f); lineTo(6f, 18f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        toolIcon("ToolPlus") {
            stroke(2f) {
                moveTo(12f, 5f); lineTo(12f, 19f)
                moveTo(5f, 12f); lineTo(19f, 12f)
            }
        }
    }

    val Lock: ImageVector by lazy {
        toolIcon("ToolLock") {
            stroke {
                moveTo(7f, 10.6f); lineTo(17f, 10.6f)
                quadTo(18.6f, 10.6f, 18.6f, 12.2f); lineTo(18.6f, 18.2f)
                quadTo(18.6f, 19.8f, 17f, 19.8f); lineTo(7f, 19.8f)
                quadTo(5.4f, 19.8f, 5.4f, 18.2f); lineTo(5.4f, 12.2f)
                quadTo(5.4f, 10.6f, 7f, 10.6f); close()
                moveTo(8.2f, 10.6f); lineTo(8.2f, 8.2f)
                arcToRelative(3.8f, 3.8f, 0f, false, true, 7.6f, 0f)
                lineTo(15.8f, 10.6f)
            }
        }
    }

    fun forAchievement(key: String): ImageVector = when (key) {
        "spark" -> Sparkles
        "flame" -> Flame
        "crown" -> Crown
        "pen" -> Pen
        "book" -> Book
        "quiz" -> Quiz
        "medal" -> Medal
        "loop" -> Loop
        "timer" -> Timer
        "sun" -> Sun
        "checklist" -> Checklist
        "note" -> Note
        "library" -> Library
        "stack" -> Stack
        else -> Star
    }
}
