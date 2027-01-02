package com.eslainter.bluva.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import android.graphics.BitmapFactory
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.eslainter.bluva.data.AnimationLayer
import com.eslainter.bluva.data.DrawingPoint
import com.eslainter.bluva.data.DrawingStroke

@Composable
fun DrawingCanvas(
    modifier: Modifier,
    layers: List<AnimationLayer>,
    frameIndex: Int,
    selectedLayerId: String,
    onion: Boolean,
    onionPrevious: Int,
    onionNext: Int,
    onionOpacity: Float,
    tool: String,
    color: Int,
    brushSize: Float,
    stabilizer: Int,
    brushPreset: String,
    cameraZoom: Float,
    cameraOffsetX: Float,
    cameraOffsetY: Float,
    showGrid: Boolean,
    currentPoints: MutableList<DrawingPoint>,
    onCommit: (Int, String, DrawingStroke) -> Unit
) {
    val latestCommit = rememberUpdatedState(onCommit)
    val imageCels: Map<String, ImageBitmap> = remember(layers, frameIndex) {
        layers.mapNotNull { layer ->
            val path = layer.imagePathsByFrame.getOrNull(frameIndex)
            val bitmap = path?.let { runCatching { BitmapFactory.decodeFile(it)?.asImageBitmap() }.getOrNull() }
            if (bitmap == null) null else layer.id to bitmap
        }.toMap()
    }

    Canvas(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White)
            .pointerInput(tool, color, brushSize, stabilizer, frameIndex, selectedLayerId) {
                var drawingFrameIndex = frameIndex
                var drawingLayerId = selectedLayerId
                detectDragGestures(
                    onDragStart = { offset ->
                        drawingFrameIndex = frameIndex
                        drawingLayerId = selectedLayerId
                        currentPoints.clear()
                        currentPoints.add(
                            DrawingPoint(
                                (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            )
                        )
                    },
                    onDrag = { change, _ ->
                        val raw = DrawingPoint(
                            (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                            (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        )
                        val previous = currentPoints.lastOrNull()
                        if (previous == null || stabilizer <= 0) {
                            currentPoints.add(raw)
                        } else {
                            val responsiveness = 1f - stabilizer.coerceIn(0, 100) / 100f * 0.88f
                            currentPoints.add(DrawingPoint(
                                previous.x + (raw.x - previous.x) * responsiveness,
                                previous.y + (raw.y - previous.y) * responsiveness
                            ))
                        }
                        change.consume()
                    },
                    onDragEnd = {
                        if (currentPoints.isNotEmpty()) {
                            val strokeShape = when (tool) {
                                "Línea" -> "line"
                                "Rectángulo" -> "rectangle"
                                "Elipse" -> "ellipse"
                                else -> "path"
                            }
                            val strokeColor = android.graphics.Color.argb(
                                if (tool == "Marcador") 115 else 255,
                                android.graphics.Color.red(color),
                                android.graphics.Color.green(color),
                                android.graphics.Color.blue(color)
                            )
                            val width = when (tool) {
                                "Borrador" -> brushSize * 3f
                                "Pincel" -> brushSize * 1.65f
                                "Marcador" -> brushSize * 2.2f
                                else -> brushSize
                            }
                            val minCanvasSide = minOf(size.width, size.height).toFloat().coerceAtLeast(1f)
                            latestCommit.value(
                                drawingFrameIndex,
                                drawingLayerId,
                                DrawingStroke(
                                    points = currentPoints.toList(),
                                    color = strokeColor,
                                    width = width / minCanvasSide,
                                    isEraser = tool == "Borrador",
                                    normalized = true,
                                    shape = strokeShape,
                                    brushPreset = brushPreset
                                )
                            )
                        }
                        currentPoints.clear()
                    },
                    onDragCancel = { currentPoints.clear() }
                )
            }
    ) {
        val canvasCenter = Offset(size.width / 2f, size.height / 2f)

        if (showGrid) {
            val step = (size.minDimension / 20f).coerceAtLeast(12f)
            var x = 0f
            while (x <= size.width) {
                drawLine(Color(0xFFE9EDF1), Offset(x, 0f), Offset(x, size.height), 0.7f)
                x += step
            }
            var y = 0f
            while (y <= size.height) {
                drawLine(Color(0xFFE9EDF1), Offset(0f, y), Offset(size.width, y), 0.7f)
                y += step
            }
        }

        fun drawOne(stroke: DrawingStroke, tint: Color? = null, layerOpacity: Float = 1f) {
            if (stroke.points.isEmpty()) return
            val points = stroke.points.map {
                if (stroke.normalized) Offset(it.x * size.width, it.y * size.height)
                else Offset(it.x, it.y)
            }
            val presetAlpha = when (stroke.brushPreset) {
                "Suave" -> 0.62f
                "Texturizado" -> 0.82f
                else -> 1f
            }
            val presetWidth = when (stroke.brushPreset) {
                "Tinta" -> 1.22f
                "Suave" -> 1.12f
                else -> 1f
            }
            val width = (if (stroke.normalized) stroke.width * size.minDimension else stroke.width) * presetWidth
            val paint = tint ?: Color(stroke.color).copy(alpha = Color(stroke.color).alpha * layerOpacity * presetAlpha)
            val start = points.first()
            val end = points.last()
            val blend = if (stroke.isEraser) BlendMode.Clear else BlendMode.SrcOver

            when (stroke.shape) {
                "rectangle" -> {
                    val left = minOf(start.x, end.x)
                    val top = minOf(start.y, end.y)
                    drawRect(
                        color = paint,
                        topLeft = Offset(left, top),
                        size = Size(kotlin.math.abs(end.x - start.x), kotlin.math.abs(end.y - start.y)),
                        style = Stroke(width = width.coerceAtLeast(0.8f)),
                        blendMode = blend
                    )
                }
                "ellipse" -> {
                    val left = minOf(start.x, end.x)
                    val top = minOf(start.y, end.y)
                    drawOval(
                        color = paint,
                        topLeft = Offset(left, top),
                        size = Size(kotlin.math.abs(end.x - start.x), kotlin.math.abs(end.y - start.y)),
                        style = Stroke(width = width.coerceAtLeast(0.8f)),
                        blendMode = blend
                    )
                }
                else -> {
                    if (points.size == 1) {
                        drawCircle(
                            color = paint,
                            radius = (width / 2f).coerceAtLeast(0.5f),
                            center = start,
                            blendMode = blend
                        )
                    } else {
                        val path = Path().apply {
                            moveTo(start.x, start.y)
                            points.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(
                            path,
                            paint,
                            style = Stroke(
                                width = width.coerceAtLeast(0.8f),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            ),
                            blendMode = blend
                        )
                    }
                }
            }
        }

        // Onion skin is deliberately limited to the selected layer so adjacent
        // poses stay readable while other cels remain visible at their current frame.
        if (onion) {
            val selected = layers.firstOrNull { it.id == selectedLayerId }
            selected?.let { layer ->
                for (distance in onionPrevious downTo 1) {
                    val previous = layer.strokesByFrame.getOrNull(frameIndex - distance)
                    val alpha = onionOpacity / distance.coerceAtLeast(1)
                    previous?.forEach { drawOne(it, Color(0xFFE65C70).copy(alpha = alpha)) }
                }
                for (distance in 1..onionNext) {
                    val following = layer.strokesByFrame.getOrNull(frameIndex + distance)
                    val alpha = onionOpacity / distance.coerceAtLeast(1)
                    following?.forEach { drawOne(it, Color(0xFF43A887).copy(alpha = alpha)) }
                }
            }
        }

        layers.filter { it.visible }.forEach { layer ->
            val strokes = layer.strokesByFrame.getOrNull(frameIndex).orEmpty()
            val parallax = 1f - (layer.depth.coerceIn(0f, 100f) / 100f)
            val depthScale = 1f - (layer.depth.coerceIn(0f, 100f) / 500f)

            // Isolate each cel plane so an eraser affects only that layer.
            drawContext.canvas.saveLayer(Rect(0f, 0f, size.width, size.height), Paint())
            withTransform({
                translate(cameraOffsetX * parallax, cameraOffsetY * parallax)
                scale(cameraZoom * depthScale, cameraZoom * depthScale, canvasCenter)
            }) {
                imageCels[layer.id]?.let { bitmap: ImageBitmap ->
                    val scale = minOf(size.width / bitmap.width, size.height / bitmap.height)
                    val width = (bitmap.width * scale).toInt().coerceAtLeast(1)
                    val height = (bitmap.height * scale).toInt().coerceAtLeast(1)
                    drawImage(
                        image = bitmap,
                        dstOffset = IntOffset(((size.width - width) / 2f).toInt(), ((size.height - height) / 2f).toInt()),
                        dstSize = IntSize(width, height),
                        alpha = layer.opacity
                    )
                }
                strokes.forEach { drawOne(it, layerOpacity = layer.opacity) }
                if (layer.id == selectedLayerId && currentPoints.isNotEmpty()) {
                    val previewShape = when (tool) {
                        "Línea" -> "line"
                        "Rectángulo" -> "rectangle"
                        "Elipse" -> "ellipse"
                        else -> "path"
                    }
                    drawOne(
                        DrawingStroke(
                            points = currentPoints.toList(),
                            color = color,
                            width = brushSize / size.minDimension.coerceAtLeast(1f),
                            isEraser = tool == "Borrador",
                            normalized = true,
                            shape = previewShape,
                            brushPreset = brushPreset
                        )
                    )
                }
            }
            drawContext.canvas.restore()
        }
    }
}
