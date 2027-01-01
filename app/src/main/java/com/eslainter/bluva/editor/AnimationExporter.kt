package com.eslainter.bluva.editor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.net.Uri
import com.eslainter.bluva.data.AnimationProject
import com.eslainter.bluva.data.DrawingStroke
import java.io.IOException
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
                project.frames.forEachIndexed { index, _ ->
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    try {
                        val canvas = Canvas(bitmap)
                        canvas.drawColor(android.graphics.Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
                        project.layers.filter { it.visible }.forEach { layer ->
                            val save = canvas.saveLayerAlpha(
                                0f, 0f, width.toFloat(), height.toFloat(),
                                (layer.opacity.coerceIn(0f, 1f) * 255).toInt()
                            )
                            layer.strokesByFrame.getOrNull(index).orEmpty().forEach { stroke ->
                                drawStroke(canvas, stroke, width, height)
                            }
                            canvas.restoreToCount(save)
                        }
                        val entry = ZipEntry("frame_${(index + 1).toString().padStart(5, '0')}.png")
                        zip.putNextEntry(entry)
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, zip)
                        zip.closeEntry()
                    } finally {
                        bitmap.recycle()
                    }
                }
                zip.putNextEntry(ZipEntry("README.txt"))
                zip.write(("Bluva PNG sequence\nProject: ${project.name}\nFPS: ${project.fps}\nFrames: ${project.frames.size}\nCanvas: ${width}x${height}\nAudio is not included in this image sequence.").toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
    }

    private fun drawStroke(canvas: Canvas, stroke: DrawingStroke, width: Int, height: Int) {
        if (stroke.points.isEmpty()) return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stroke.color
            style = Paint.Style.STROKE
            strokeWidth = if (stroke.normalized) stroke.width * minOf(width, height) else stroke.width
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            if (stroke.isEraser) xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }
        val points = stroke.points.map {
            if (stroke.normalized) android.graphics.PointF(it.x * width, it.y * height)
            else android.graphics.PointF(it.x, it.y)
        }
        val first = points.first()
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
                canvas.drawRect(
                    minOf(first.x, last.x), minOf(first.y, last.y),
                    maxOf(first.x, last.x), maxOf(first.y, last.y), paint
                )
            }
            "ellipse" -> {
                val last = points.last()
                canvas.drawOval(
                    minOf(first.x, last.x), minOf(first.y, last.y),
                    maxOf(first.x, last.x), maxOf(first.y, last.y), paint
                )
            }
            else -> canvas.drawPath(path, paint)
        }
    }
}
