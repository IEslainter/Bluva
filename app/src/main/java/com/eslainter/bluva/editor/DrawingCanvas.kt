package com.eslainter.bluva.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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
import kotlin.random.Random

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
    canvasWidth: Int,
    canvasHeight: Int,
    customBrushPath: String,
    backgroundColor: Color,
    showGrid: Boolean,
    currentPoints: MutableList<DrawingPoint>,
    onCommit: (Int, String, DrawingStroke) -> Unit,
    onCameraChange: (Float, Float, Float) -> Unit
) {
    val documentMinSide = minOf(canvasWidth, canvasHeight).coerceAtLeast(1).toFloat()
    val selectedLayerDepth = layers.firstOrNull { it.id == selectedLayerId }?.depth ?: 0f
    val latestCommit = rememberUpdatedState(onCommit)
    val latestCameraChange = rememberUpdatedState(onCameraChange)
    var viewportZoom by remember(cameraZoom) { mutableFloatStateOf(cameraZoom) }
    var viewportOffsetX by remember(cameraOffsetX) { mutableFloatStateOf(cameraOffsetX) }
    var viewportOffsetY by remember(cameraOffsetY) { mutableFloatStateOf(cameraOffsetY) }
    val imageCels: Map<String, ImageBitmap> = remember(layers, frameIndex) {
        layers.mapNotNull { layer ->
            val path = layer.imagePathsByFrame.getOrNull(frameIndex)
            val bitmap = path?.let { runCatching { BitmapFactory.decodeFile(it)?.asImageBitmap() }.getOrNull() }
            if (bitmap == null) null else layer.id to bitmap
        }.toMap()
    }
    val brushImages: Map<String, ImageBitmap> = remember(layers, customBrushPath) {
        val paths = layers.flatMap { layer -> layer.strokesByFrame.flatten().map { it.brushImagePath } }
            .filter { it.isNotBlank() }.toSet() + listOf(customBrushPath).filter { it.isNotBlank() }
        paths.mapNotNull { path ->
            val bitmap = runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
            if (bitmap == null) null else path to bitmap
        }.toMap()
    }

    val documentAspect = canvasWidth.toFloat() / canvasHeight.coerceAtLeast(1).toFloat()

    Box(
        modifier.fillMaxSize()
            .background(if (backgroundColor == Color.White) Color(0xFF6B7280) else Color(0xFFB8BEC7))
            .padding(10.dp),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            val availableAspect = maxWidth / maxHeight
            val sheetWidth = if (availableAspect > documentAspect) maxHeight * documentAspect else maxWidth
            val sheetHeight = if (availableAspect > documentAspect) maxHeight else maxWidth / documentAspect

            Canvas(
        Modifier.size(sheetWidth, sheetHeight)
            .clip(RoundedCornerShape(5.dp))
            .background(backgroundColor)
            .pointerInput(tool, color, brushSize, stabilizer, brushPreset, customBrushPath, frameIndex, selectedLayerId, selectedLayerDepth, documentMinSide, cameraZoom, cameraOffsetX, cameraOffsetY) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val drawingFrameIndex = frameIndex
                    val drawingLayerId = selectedLayerId
                    val selectedDepth = selectedLayerDepth
                    val parallax = 1f - selectedDepth.coerceIn(0f, 100f) / 100f
                    val depthScale = 1f - selectedDepth.coerceIn(0f, 100f) / 500f
                    val canvasCenter = Offset(size.width / 2f, size.height / 2f)
                    fun toDocumentPoint(position: Offset): DrawingPoint {
                        val zoom = (viewportZoom * depthScale).coerceAtLeast(0.01f)
                        val localX = (position.x - canvasCenter.x - viewportOffsetX * parallax) / zoom + canvasCenter.x
                        val localY = (position.y - canvasCenter.y - viewportOffsetY * parallax) / zoom + canvasCenter.y
                        return DrawingPoint(
                            (localX / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                            (localY / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        )
                    }
                    currentPoints.clear()
                    currentPoints.add(toDocumentPoint(down.position))
                    var drawing = true
                    var cameraChanged = false
                    var previousCentroid: Offset? = null
                    var previousSpan = 0f
                    while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.size >= 2) {
                                if (drawing) {
                                    currentPoints.clear()
                                    drawing = false
                                }
                                val centroid = pressed.map { it.position }.reduce { a, b -> a + b } / pressed.size.toFloat()
                                val span = pressed.map { (it.position - centroid).getDistance() }.average().toFloat().coerceAtLeast(1f)
                                val oldCentroid = previousCentroid
                                if (oldCentroid != null && previousSpan > 0f) {
                                    val oldZoom = viewportZoom
                                    val newZoom = (oldZoom * (span / previousSpan)).coerceIn(0.5f, 2.5f)
                                    val zoomFactor = newZoom / oldZoom.coerceAtLeast(0.01f)
                                    viewportOffsetX = (
                                        centroid.x - canvasCenter.x -
                                            (oldCentroid.x - canvasCenter.x - viewportOffsetX) * zoomFactor
                                        ).coerceIn(-2000f, 2000f)
                                    viewportOffsetY = (
                                        centroid.y - canvasCenter.y -
                                            (oldCentroid.y - canvasCenter.y - viewportOffsetY) * zoomFactor
                                        ).coerceIn(-2000f, 2000f)
                                    viewportZoom = newZoom
                                    cameraChanged = true
                                }
                                previousCentroid = centroid
                                previousSpan = span
                                event.changes.forEach { it.consume() }
                            } else if (pressed.size == 1) {
                                previousCentroid = null
                                previousSpan = 0f
                                val change = pressed.first()
                                if (drawing) {
                                    val raw = toDocumentPoint(change.position)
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
                                }
                                change.consume()
                            } else {
                                if (drawing && currentPoints.isNotEmpty()) {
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
                                    latestCommit.value(
                                        drawingFrameIndex,
                                        drawingLayerId,
                                        DrawingStroke(
                                            points = currentPoints.toList(),
                                            color = strokeColor,
                                            width = width * documentMinSide / minOf(size.width, size.height).toFloat().coerceAtLeast(1f),
                                            isEraser = tool == "Borrador",
                                            normalized = true,
                                            shape = strokeShape,
                                            brushPreset = if (tool == "Lápiz") "Lápiz" else brushPreset,
                                            widthNormalized = false,
                                            brushImagePath = if (tool == "Pincel PNG") customBrushPath else ""
                                        )
                                    )
                                }
                                currentPoints.clear()
                                break
                            }
                    }
                    if (cameraChanged) {
                        latestCameraChange.value(viewportZoom, viewportOffsetX, viewportOffsetY)
                    }
                }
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
            val baseWidth = if (stroke.widthNormalized) stroke.width * size.minDimension else stroke.width * (size.minDimension / documentMinSide)
            val width = baseWidth * presetWidth
            val paint = tint ?: Color(stroke.color).copy(alpha = Color(stroke.color).alpha * layerOpacity * presetAlpha)
            val start = points.first()
            val end = points.last()
            val blend = if (stroke.isEraser) BlendMode.Clear else BlendMode.SrcOver
            val customImage = brushImages[stroke.brushImagePath]
            if (customImage != null && !stroke.isEraser) {
                val stampWidth = width.coerceAtLeast(1f) * 2f
                val stampHeight = stampWidth * customImage.height.toFloat() / customImage.width.toFloat().coerceAtLeast(1f)
                val stampPoints = mutableListOf<Offset>()
                if (points.size == 1) stampPoints.add(points.first())
                else points.zipWithNext().forEach { (from, to) ->
                    val distance = (to - from).getDistance()
                    val steps = (distance / (stampWidth * 0.22f).coerceAtLeast(1f)).toInt().coerceIn(1, 3000)
                    for (step in 0..steps) stampPoints.add(from + (to - from) * (step.toFloat() / steps))
                }
                stampPoints.forEach { point ->
                    drawImage(
                        image = customImage,
                        dstOffset = IntOffset((point.x - stampWidth / 2f).toInt(), (point.y - stampHeight / 2f).toInt()),
                        dstSize = IntSize(stampWidth.toInt().coerceAtLeast(1), stampHeight.toInt().coerceAtLeast(1)),
                        alpha = paint.alpha
                    )
                }
                return
            }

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
                        if (stroke.brushPreset == "Grafito" && !stroke.isEraser && tint == null) {
                            val pencilPaint = paint.copy(alpha = paint.alpha * 0.78f)
                            drawPath(
                                path,
                                pencilPaint,
                                style = Stroke(
                                    width = (width * 0.94f).coerceAtLeast(0.8f),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )

                            // Fine deterministic graphite grain: tiny dark particles and
                            // lighter pores make the line look like a real pencil mark.
                            val grain = Random(stroke.points.hashCode() xor stroke.color)
                            points.zipWithNext().forEach { (from, to) ->
                                val delta = to - from
                                val distance = delta.getDistance()
                                val steps = (distance / maxOf(width * 0.55f, 1.8f)).toInt().coerceIn(1, 1200)
                                val tangent = if (distance > 0.001f) delta / distance else Offset(1f, 0f)
                                val normal = Offset(-tangent.y, tangent.x)
                                for (step in 0..steps) {
                                    val t = step.toFloat() / steps
                                    val center = from + delta * t
                                    repeat(2) { particle ->
                                        val along = (grain.nextFloat() - 0.5f) * width * 0.7f
                                        val across = (grain.nextFloat() - 0.5f) * width * 0.9f
                                        val position = center + tangent * along + normal * across
                                        val radius = (width * (0.025f + grain.nextFloat() * 0.075f)).coerceAtLeast(0.22f)
                                        val fleck = if ((step + particle) % 3 == 0) {
                                            Color.White.copy(alpha = 0.20f + grain.nextFloat() * 0.22f)
                                        } else {
                                            paint.copy(alpha = paint.alpha * (0.10f + grain.nextFloat() * 0.22f))
                                        }
                                        drawCircle(fleck, radius, position)
                                    }
                                }
                            }
                        } else {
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
                translate(viewportOffsetX * parallax, viewportOffsetY * parallax)
                scale(viewportZoom * depthScale, viewportZoom * depthScale, canvasCenter)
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
                            width = brushSize * documentMinSide / size.minDimension.coerceAtLeast(1f),
                            isEraser = tool == "Borrador",
                            normalized = true,
                            shape = previewShape,
                            brushPreset = if (tool == "Lápiz") "Lápiz" else brushPreset,
                            widthNormalized = false,
                            brushImagePath = if (tool == "Pincel PNG") customBrushPath else ""
                        )
                    )
                }
            }
            drawContext.canvas.restore()
        }
            }
        }
    }
}
