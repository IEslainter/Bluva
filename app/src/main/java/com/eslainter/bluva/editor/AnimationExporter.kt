package com.eslainter.bluva.editor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.net.Uri
import com.eslainter.bluva.data.AnimationLayer
import com.eslainter.bluva.data.AnimationProject
import com.eslainter.bluva.data.DrawingStroke
import java.io.IOException
import kotlin.math.ceil
import kotlin.math.sqrt
import kotlin.random.Random
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object AnimationExporter {
    fun exportPngSequence(context: Context, project: AnimationProject, destination: Uri) {
        val output = context.contentResolver.openOutputStream(destination, "w")
            ?: throw IOException("No se pudo abrir el destino")
        output.use { stream ->
            ZipOutputStream(stream).use { zip ->
                val width = project.canvasWidth.coerceIn(256, 4096)
                val height = project.canvasHeight.coerceIn(256, 4096)
                val layers = exportLayers(project)
                val imageCache = mutableMapOf<String, Bitmap?>()
                try {
                    project.frames.forEachIndexed { index, _ ->
                        val bitmap = renderFrame(project, layers, index, width, height, imageCache)
                        try {
                            zip.putNextEntry(ZipEntry("frame_${(index + 1).toString().padStart(5, '0')}.png"))
                            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, zip)) {
                                throw IOException("No se pudo codificar el fotograma ${index + 1}")
                            }
                            zip.closeEntry()
                        } finally {
                            bitmap.recycle()
                        }
                    }
                    zip.putNextEntry(ZipEntry("README.txt"))
                    zip.write(("Bluva PNG sequence\nProject: ${project.name}\nFPS: ${project.fps}\nFrames: ${project.frames.size}\nCanvas: ${width}x${height}\nAudio is not included.").toByteArray(Charsets.UTF_8))
                    zip.closeEntry()
                } finally {
                    imageCache.values.filterNotNull().forEach { if (!it.isRecycled) it.recycle() }
                }
            }
        }
    }

    /** Exports a single transparent PNG sprite sheet, scaling uniformly to stay within 4096 px. */
    fun exportSpriteSheet(context: Context, project: AnimationProject, destination: Uri) {
        if (project.frames.isEmpty()) throw IOException("El proyecto no contiene fotogramas")
        val width = project.canvasWidth.coerceIn(256, 4096)
        val height = project.canvasHeight.coerceIn(256, 4096)
        val columns = ceil(sqrt(project.frames.size.toDouble())).toInt().coerceAtLeast(1)
        val rows = ceil(project.frames.size.toDouble() / columns).toInt().coerceAtLeast(1)
        val scale = minOf(1f, 4096f / (columns * width), 4096f / (rows * height))
        val cellWidth = (width * scale).toInt().coerceAtLeast(1)
        val cellHeight = (height * scale).toInt().coerceAtLeast(1)
        val sheet = Bitmap.createBitmap(columns * cellWidth, rows * cellHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)
        val layers = exportLayers(project)
        val imageCache = mutableMapOf<String, Bitmap?>()
        try {
            project.frames.indices.forEach { index ->
                val frame = renderFrame(project, layers, index, width, height, imageCache)
                try {
                    val left = (index % columns) * cellWidth
                    val top = (index / columns) * cellHeight
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                    canvas.drawBitmap(
                        frame,
                        null,
                        android.graphics.Rect(left, top, left + cellWidth, top + cellHeight),
                        paint
                    )
                } finally {
                    frame.recycle()
                }
            }
            val output = context.contentResolver.openOutputStream(destination, "w")
                ?: throw IOException("No se pudo abrir el destino")
            output.use {
                if (!sheet.compress(Bitmap.CompressFormat.PNG, 100, it)) {
                    throw IOException("No se pudo guardar la hoja de sprites")
                }
            }
        } finally {
            sheet.recycle()
            imageCache.values.filterNotNull().forEach { if (!it.isRecycled) it.recycle() }
        }
    }

    private fun exportLayers(project: AnimationProject): List<AnimationLayer> =
        project.layers.ifEmpty {
            listOf(AnimationLayer(
                id = "legacy_export",
                name = "Dibujo",
                strokesByFrame = project.frames.map { it.strokes }
            ))
        }

    private fun renderFrame(
        project: AnimationProject,
        layers: List<AnimationLayer>,
        index: Int,
        width: Int,
        height: Int,
        imageCache: MutableMap<String, Bitmap?>
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        layers.filter { it.visible && it.opacity > 0f }.forEach { layer ->
            val save = canvas.saveLayerAlpha(
                0f, 0f, width.toFloat(), height.toFloat(),
                (layer.opacity.coerceIn(0f, 1f) * 255).toInt()
            )
            val imagePath = layer.imagePathsByFrame.getOrNull(index)
            if (!imagePath.isNullOrBlank()) {
                val image = imageCache.getOrPut(imagePath) {
                    BitmapFactory.decodeFile(imagePath)
                }
                if (image != null && !image.isRecycled) {
                    val ratio = minOf(width.toFloat() / image.width, height.toFloat() / image.height)
                    val targetWidth = (image.width * ratio).toInt().coerceAtLeast(1)
                    val targetHeight = (image.height * ratio).toInt().coerceAtLeast(1)
                    val left = (width - targetWidth) / 2
                    val top = (height - targetHeight) / 2
                    canvas.drawBitmap(
                        image, null,
                        android.graphics.Rect(left, top, left + targetWidth, top + targetHeight),
                        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                    )
                }
            }
            layer.strokesByFrame.getOrNull(index).orEmpty().forEach { stroke ->
                drawStroke(canvas, stroke, width, height)
            }
            canvas.restoreToCount(save)
        }
        return bitmap
    }

    private fun drawStroke(canvas: Canvas, stroke: DrawingStroke, width: Int, height: Int) {
        if (stroke.points.isEmpty()) return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stroke.color
            style = Paint.Style.STROKE
            strokeWidth = if (stroke.widthNormalized) stroke.width * minOf(width, height) else stroke.width
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            if (stroke.isEraser) xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }
        val points = stroke.points.map {
            if (stroke.normalized) android.graphics.PointF(it.x * width, it.y * height)
            else android.graphics.PointF(it.x, it.y)
        }
        val first = points.first()
        if (stroke.brushImagePath.isNotBlank() && !stroke.isEraser) {
            val bitmap = runCatching { BitmapFactory.decodeFile(stroke.brushImagePath) }.getOrNull()
            if (bitmap != null) {
                val stampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = android.graphics.Color.alpha(stroke.color) }
                val stampWidth = paint.strokeWidth.coerceAtLeast(1f) * 2f
                val stampHeight = stampWidth * bitmap.height.toFloat() / bitmap.width.toFloat().coerceAtLeast(1f)
                val stampPoints = mutableListOf<android.graphics.PointF>()
                if (points.size == 1) stampPoints.add(points.first())
                else points.zipWithNext().forEach { (from, to) ->
                    val dx = to.x - from.x
                    val dy = to.y - from.y
                    val distance = sqrt(dx * dx + dy * dy)
                    val steps = (distance / (stampWidth * 0.22f).coerceAtLeast(1f)).toInt().coerceIn(1, 3000)
                    for (step in 0..steps) {
                        val t = step.toFloat() / steps
                        stampPoints.add(android.graphics.PointF(from.x + dx * t, from.y + dy * t))
                    }
                }
                stampPoints.forEach { point ->
                    val rect = android.graphics.RectF(point.x - stampWidth / 2f, point.y - stampHeight / 2f, point.x + stampWidth / 2f, point.y + stampHeight / 2f)
                    canvas.drawBitmap(bitmap, null, rect, stampPaint)
                }
                bitmap.recycle()
                return
            }
        }
        if (points.size == 1) {
            paint.style = Paint.Style.FILL
            canvas.drawCircle(first.x, first.y, (paint.strokeWidth / 2f).coerceAtLeast(0.5f), paint)
            return
        }
        val path = Path().apply {
            moveTo(first.x, first.y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
        }
        when (stroke.shape) {
            "rectangle" -> {
                val last = points.last()
                canvas.drawRect(minOf(first.x, last.x), minOf(first.y, last.y), maxOf(first.x, last.x), maxOf(first.y, last.y), paint)
            }
            "ellipse" -> {
                val last = points.last()
                canvas.drawOval(minOf(first.x, last.x), minOf(first.y, last.y), maxOf(first.x, last.x), maxOf(first.y, last.y), paint)
            }
            else -> {
                if (stroke.brushPreset == "Grafito" && !stroke.isEraser) {
                    val pencilPaint = Paint(paint).apply { alpha = (alpha * 0.78f).toInt() }
                    canvas.drawPath(path, pencilPaint)
                    val grain = Random(stroke.points.hashCode() xor stroke.color)
                    val fleckPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
                    points.zipWithNext().forEach { (from, to) ->
                        val dx = to.x - from.x
                        val dy = to.y - from.y
                        val distance = sqrt(dx * dx + dy * dy)
                        val steps = (distance / maxOf(paint.strokeWidth * 0.55f, 1.8f)).toInt().coerceIn(1, 1200)
                        val tangentX = if (distance > 0.001f) dx / distance else 1f
                        val tangentY = if (distance > 0.001f) dy / distance else 0f
                        val normalX = -tangentY
                        val normalY = tangentX
                        for (step in 0..steps) {
                            val t = step.toFloat() / steps
                            val centerX = from.x + dx * t
                            val centerY = from.y + dy * t
                            repeat(2) { particle ->
                                val along = (grain.nextFloat() - 0.5f) * paint.strokeWidth * 0.7f
                                val across = (grain.nextFloat() - 0.5f) * paint.strokeWidth * 0.9f
                                val x = centerX + tangentX * along + normalX * across
                                val y = centerY + tangentY * along + normalY * across
                                val radius = (paint.strokeWidth * (0.025f + grain.nextFloat() * 0.075f)).coerceAtLeast(0.22f)
                                if ((step + particle) % 3 == 0) {
                                    fleckPaint.color = android.graphics.Color.argb(
                                        (50 + grain.nextFloat() * 56).toInt(),
                                        255, 255, 255
                                    )
                                } else {
                                    val alpha = (android.graphics.Color.alpha(stroke.color) * (0.10f + grain.nextFloat() * 0.22f)).toInt().coerceIn(0, 255)
                                    fleckPaint.color = android.graphics.Color.argb(
                                        alpha,
                                        android.graphics.Color.red(stroke.color),
                                        android.graphics.Color.green(stroke.color),
                                        android.graphics.Color.blue(stroke.color)
                                    )
                                }
                                canvas.drawCircle(x, y, radius, fleckPaint)
                            }
                        }
                    }
                } else {
                    canvas.drawPath(path, paint)
                }
            }
        }
    }
}
