package com.eslainter.bluva.editor

import com.eslainter.bluva.*
import com.eslainter.bluva.data.*
import com.eslainter.bluva.ui.*

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import kotlin.math.abs
import kotlin.math.sqrt

fun DrawScope.drawAnimationStroke(
    stroke: DrawingStroke,
    tint: Color? = null
) {
    if (stroke.points.isEmpty()) return

    val color = tint ?: Color(stroke.color)
    val width = stroke.width.coerceAtLeast(1f)
    val first = stroke.points.first()
    val last = stroke.points.last()

    when (stroke.type) {

        "line" -> {
            drawLine(
                color,
                Offset(first.x, first.y),
                Offset(last.x, last.y),
                width,
                cap = StrokeCap.Round
            )
        }

        "rect" -> {
            drawRect(
                color = color,
                topLeft = Offset(
                    minOf(first.x, last.x),
                    minOf(first.y, last.y)
                ),
                size = Size(
                    abs(last.x - first.x),
                    abs(last.y - first.y)
                ),
                style = Stroke(width)
            )
        }

        "ellipse" -> {
            drawOval(
                color = color,
                topLeft = Offset(
                    minOf(first.x, last.x),
                    minOf(first.y, last.y)
                ),
                size = Size(
                    abs(last.x - first.x),
                    abs(last.y - first.y)
                ),
                style = Stroke(width)
            )
        }

        else -> {
            if (stroke.points.size == 1) {
                drawCircle(
                    color,
                    width / 2,
                    Offset(first.x, first.y)
                )
            } else {
                val path = Path().apply {
                    moveTo(first.x, first.y)

                    stroke.points.drop(1).forEach {
                        lineTo(it.x, it.y)
                    }
                }

                drawPath(
                    path,
                    color,
                    style = Stroke(
                        width = width,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}

// --------------------------------------------------
// BORRADO REAL
// --------------------------------------------------

fun distance(
    a: DrawingPoint,
    b: DrawingPoint
): Float {
    val dx = a.x - b.x
    val dy = a.y - b.y
    return sqrt(dx * dx + dy * dy)
}

fun distanceToSegment(
    p: DrawingPoint,
    a: DrawingPoint,
    b: DrawingPoint
): Float {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val lengthSquared = dx * dx + dy * dy

    if (lengthSquared == 0f) return distance(p, a)

    val projection = (
        ((p.x - a.x) * dx + (p.y - a.y) * dy) / lengthSquared
    ).coerceIn(0f, 1f)

    val nearest = DrawingPoint(
        a.x + projection * dx,
        a.y + projection * dy
    )
    return distance(p, nearest)
}
