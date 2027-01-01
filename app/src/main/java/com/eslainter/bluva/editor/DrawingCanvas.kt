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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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

@Composable
fun DrawingCanvas(
    modifier: Modifier,
    frame: AnimationFrame,
    previous: AnimationFrame?,
    next: AnimationFrame?,
    onion: Boolean,
    tool: String,
    color: Int,
    size: Float,
    currentPoints: MutableList<DrawingPoint>,
    onCommit: (DrawingStroke) -> Unit
) {
    Canvas(
        modifier.clip(RoundedCornerShape(7.dp))
            .background(Color.White)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .pointerInput(tool, color, size) {
                detectDragGestures(
                    onDragStart = { offset ->
                        currentPoints.clear()
                        currentPoints.add(DrawingPoint(offset.x, offset.y))
                    },
                    onDrag = { change, _ ->
                        currentPoints.add(
                            DrawingPoint(change.position.x, change.position.y)
                        )
                        change.consume()
                    },
                    onDragEnd = {
                        if (currentPoints.isNotEmpty()) {
                            val strokeColor = Color(color).copy(
                                alpha = if (tool == "Marcador") 0.45f else 1f
                            ).toArgbCompat()
                            val strokeWidth = when (tool) {
                                "Borrador" -> size * 3f
                                "Pincel" -> size * 1.8f
                                "Marcador" -> size * 2.5f
                                else -> size
                            }
                            val committedPoints = if (tool == "Línea" && currentPoints.size > 1) {
                                listOf(currentPoints.first(), currentPoints.last())
                            } else {
                                currentPoints.toList()
                            }
                            onCommit(
                                DrawingStroke(
                                    committedPoints,
                                    strokeColor,
                                    strokeWidth,
                                    isEraser = tool == "Borrador"
                                )
                            )
                        }
                        currentPoints.clear()
                    },
                    onDragCancel = { currentPoints.clear() }
                )
            }
    ) {
        fun drawOne(stroke: DrawingStroke, tint: Color? = null) {
            if (stroke.points.isEmpty()) return
            val paint = tint ?: Color(stroke.color)
            if (stroke.points.size == 1) {
                drawCircle(
                    paint,
                    stroke.width / 2,
                    Offset(stroke.points[0].x, stroke.points[0].y),
                    blendMode = if (stroke.isEraser) BlendMode.Clear else BlendMode.SrcOver
                )
            } else {
                val path = Path().apply {
                    moveTo(stroke.points.first().x, stroke.points.first().y)
                    stroke.points.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(
                    path,
                    paint,
                    style = Stroke(
                        width = stroke.width,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    ),
                    blendMode = if (stroke.isEraser) BlendMode.Clear else BlendMode.SrcOver
                )
            }
        }

        if (onion) {
            previous?.strokes?.forEach {
                drawOne(it, Color(0x66F05B70))
            }
            next?.strokes?.forEach {
                drawOne(it, Color(0x6654B98A))
            }
        }

        frame.strokes.forEach { drawOne(it) }

        if (currentPoints.isNotEmpty()) {
            drawOne(
                DrawingStroke(
                    currentPoints.toList(),
                    color,
                    size,
                    isEraser = tool == "Borrador"
                )
            )
        }
    }
}

private fun Color.toArgbCompat(): Int {
    return android.graphics.Color.argb(
        (alpha * 255).toInt(),
        (red * 255).toInt(),
        (green * 255).toInt(),
        (blue * 255).toInt()
    )
}
