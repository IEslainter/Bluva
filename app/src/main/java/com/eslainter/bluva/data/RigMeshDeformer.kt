package com.eslainter.bluva.data

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Warps vector strokes through the same regular grid used by imported bitmap meshes.
 * Stroke coordinates are normalized against the shared bounds of the part, so separate
 * strokes keep their relative positions while the mesh is edited.
 */
object RigMeshDeformer {
    fun deformStrokes(strokes: List<DrawingStroke>, mesh: RigMesh): List<DrawingStroke> {
        if (strokes.isEmpty() || !mesh.enabled || mesh.columns < 2 || mesh.rows < 2) return strokes
        if (mesh.vertices.size != mesh.columns * mesh.rows) return strokes

        val sourcePoints = strokes.flatMap { stroke -> expandShape(stroke).points }
        if (sourcePoints.isEmpty()) return strokes
        val minX = sourcePoints.minOf { it.x }
        val maxX = sourcePoints.maxOf { it.x }
        val minY = sourcePoints.minOf { it.y }
        val maxY = sourcePoints.maxOf { it.y }
        val width = (maxX - minX).takeIf { it > 0.0001f } ?: 1f
        val height = (maxY - minY).takeIf { it > 0.0001f } ?: 1f

        return strokes.map { original ->
            val expanded = expandShape(original)
            if (expanded.points.isEmpty()) original
            else expanded.copy(
                points = expanded.points.map { point ->
                    val u = ((point.x - minX) / width).coerceIn(0f, 1f)
                    val v = ((point.y - minY) / height).coerceIn(0f, 1f)
                    val warped = mapNormalized(u, v, mesh)
                    DrawingPoint(minX + warped.x * width, minY + warped.y * height)
                },
                shape = if (original.shape == "rectangle" || original.shape == "ellipse") "path" else original.shape
            )
        }
    }

    fun mapNormalized(u: Float, v: Float, mesh: RigMesh): RigVector {
        if (!mesh.enabled || mesh.columns < 2 || mesh.rows < 2 ||
            mesh.vertices.size != mesh.columns * mesh.rows
        ) return RigVector(u, v)

        val gx = u.coerceIn(0f, 1f) * (mesh.columns - 1)
        val gy = v.coerceIn(0f, 1f) * (mesh.rows - 1)
        val x0 = gx.toInt().coerceIn(0, mesh.columns - 2)
        val y0 = gy.toInt().coerceIn(0, mesh.rows - 2)
        val tx = gx - x0
        val ty = gy - y0

        fun vertex(x: Int, y: Int): RigVector {
            val item = mesh.vertices[y * mesh.columns + x]
            val baseX = x.toFloat() / (mesh.columns - 1)
            val baseY = y.toFloat() / (mesh.rows - 1)
            val weight = item.weight.coerceIn(0f, 1f)
            return RigVector(
                baseX + (item.position.x / 100f - baseX) * weight,
                baseY + (item.position.y / 100f - baseY) * weight
            )
        }

        val topLeft = vertex(x0, y0)
        val topRight = vertex(x0 + 1, y0)
        val bottomLeft = vertex(x0, y0 + 1)
        val bottomRight = vertex(x0 + 1, y0 + 1)
        val top = RigVector(
            topLeft.x + (topRight.x - topLeft.x) * tx,
            topLeft.y + (topRight.y - topLeft.y) * tx
        )
        val bottom = RigVector(
            bottomLeft.x + (bottomRight.x - bottomLeft.x) * tx,
            bottomLeft.y + (bottomRight.y - bottomLeft.y) * tx
        )
        return RigVector(
            top.x + (bottom.x - top.x) * ty,
            top.y + (bottom.y - top.y) * ty
        )
    }

    private fun expandShape(stroke: DrawingStroke): DrawingStroke {
        val points = stroke.points
        if (points.size < 2) return stroke
        val first = points.first()
        val last = points.last()
        return when (stroke.shape) {
            "rectangle" -> {
                val left = minOf(first.x, last.x)
                val right = maxOf(first.x, last.x)
                val top = minOf(first.y, last.y)
                val bottom = maxOf(first.y, last.y)
                val result = buildList {
                    for (step in 0..8) {
                        val t = step / 8f
                        add(DrawingPoint(left + (right - left) * t, top))
                    }
                    for (step in 1..8) {
                        val t = step / 8f
                        add(DrawingPoint(right, top + (bottom - top) * t))
                    }
                    for (step in 1..8) {
                        val t = step / 8f
                        add(DrawingPoint(right - (right - left) * t, bottom))
                    }
                    for (step in 1..7) {
                        val t = step / 8f
                        add(DrawingPoint(left, bottom - (bottom - top) * t))
                    }
                }
                stroke.copy(points = result)
            }
            "ellipse" -> {
                val centerX = (first.x + last.x) / 2f
                val centerY = (first.y + last.y) / 2f
                val radiusX = kotlin.math.abs(last.x - first.x) / 2f
                val radiusY = kotlin.math.abs(last.y - first.y) / 2f
                stroke.copy(points = (0 until 48).map { index ->
                    val angle = (index / 48f * 2f * PI).toFloat()
                    DrawingPoint(centerX + cos(angle) * radiusX, centerY + sin(angle) * radiusY)
                })
            }
            else -> stroke
        }
    }
}
