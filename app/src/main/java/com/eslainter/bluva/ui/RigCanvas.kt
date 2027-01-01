package com.eslainter.bluva.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.util.Base64
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.eslainter.bluva.data.RigCharacter
import com.eslainter.bluva.data.RigPart
import com.eslainter.bluva.data.RigHierarchyEngine
import com.eslainter.bluva.data.RigMeshDeformer
import com.eslainter.bluva.data.RigVector
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.atan2

@androidx.compose.runtime.Composable
internal fun RigCanvas(
    rig: RigCharacter,
    selectedPartId: String?,
    onSelectPart: (String) -> Unit,
    onMovePart: (String, RigVector) -> Unit,
    onRotatePart: (String, Float) -> Unit,
    onScalePart: (String, Float) -> Unit,
    onMovePivot: (String, RigVector) -> Unit,
    onMoveVertex: (String, String, RigVector) -> Unit
) {
    var selectedVertexId by remember(rig.id, selectedPartId) { mutableStateOf<String?>(null) }
    var rotating by remember(rig.id, selectedPartId) { mutableStateOf(false) }
    var scaling by remember(rig.id, selectedPartId) { mutableStateOf(false) }
    var movingPivot by remember(rig.id, selectedPartId) { mutableStateOf(false) }
    var pivotStartLocal by remember(rig.id, selectedPartId) { mutableStateOf(RigVector()) }
    var pivotAccumulated by remember(rig.id, selectedPartId) { mutableStateOf(Offset.Zero) }
    var previousScaleDistance by remember(rig.id, selectedPartId) { mutableStateOf(1f) }
    val currentOnScalePart by rememberUpdatedState(onScalePart)
    var rotationStartAngle by remember(rig.id, selectedPartId) { mutableStateOf(0f) }
    var rotationStartValue by remember(rig.id, selectedPartId) { mutableStateOf(0f) }
    var dragStartWorld by remember(rig.id, selectedPartId) { mutableStateOf(RigVector()) }
    var accumulatedDrag by remember(rig.id, selectedPartId) { mutableStateOf(Offset.Zero) }
    val importedImages = remember(rig.parts) {
        rig.parts.mapNotNull { part ->
            val encoded = part.imageDataBase64 ?: return@mapNotNull null
            runCatching {
                val bytes = Base64.decode(encoded, Base64.DEFAULT)
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                bitmap?.let { part.id to it }
            }.getOrNull()
        }.filterNotNull().toMap()
    }
    Box(
        Modifier.fillMaxWidth()
            .height(300.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF101820))
    ) {
        Canvas(
            Modifier.fillMaxWidth().height(300.dp)
                .pointerInput(rig.parts) {
                    detectTapGestures { tap ->
                        val selected = rig.parts.firstOrNull { it.id == selectedPartId && it.mesh.enabled }
                        val nearestVertex = selected?.mesh?.vertices
                            ?.map { vertex ->
                                vertex to (rigPointOnScreen(rig, selected, vertex.position.x, vertex.position.y, size.width, size.height) - tap).getDistance()
                            }
                            ?.filter { it.second < 20f }
                            ?.minByOrNull { it.second }
                        if (nearestVertex != null) {
                            selectedVertexId = nearestVertex.first.id
                        } else {
                            selectedVertexId = null
                            val nearest = rig.parts.asSequence()
                                .filter { it.visible }
                                .map { part ->
                                    val worldPosition = RigHierarchyEngine.worldTransform(rig, part.id).position
                                    val screen = Offset(size.width / 2f, size.height / 2f) +
                                        Offset(worldPosition.x, worldPosition.y)
                                    part to (screen - tap).getDistance()
                                }
                                .filter { it.second < 52f }
                                .minByOrNull { it.second }
                            nearest?.first?.let { onSelectPart(it.id) }
                        }
                    }
                }
                .pointerInput(selectedPartId, selectedVertexId) {
                    detectDragGestures(
                        onDragStart = { start ->
                            val selected = rig.parts.firstOrNull { it.id == selectedPartId && it.visible && !it.locked }
                            if (selected != null) {
                                val world = RigHierarchyEngine.worldTransform(rig, selected.id)
                                val center = Offset(size.width / 2f + world.position.x, size.height / 2f + world.position.y)
                                val rotateHandle = center + Offset(0f, -42f)
                                val scaleHandle = center + Offset(32f, 32f)
                                val pivotX = selected.pivot.x * world.scaleX
                                val pivotY = selected.pivot.y * world.scaleY
                                val pivotRadians = Math.toRadians(world.rotation.toDouble())
                                val pivot = center + Offset(
                                    pivotX * cos(pivotRadians).toFloat() - pivotY * sin(pivotRadians).toFloat(),
                                    pivotX * sin(pivotRadians).toFloat() + pivotY * cos(pivotRadians).toFloat()
                                )
                                movingPivot = rig.viewSettings.showPivots && (pivot - start).getDistance() < 18f
                                rotating = !movingPivot && (rotateHandle - start).getDistance() < 20f
                                scaling = !movingPivot && !rotating && (scaleHandle - start).getDistance() < 20f
                                pivotStartLocal = selected.pivot
                                pivotAccumulated = Offset.Zero
                                previousScaleDistance = (start - center).getDistance().coerceAtLeast(1f)
                                accumulatedDrag = Offset.Zero
                                dragStartWorld = world.position
                                if (rotating) {
                                    rotationStartValue = world.rotation
                                    rotationStartAngle = Math.toDegrees(
                                        atan2((start.y - center.y).toDouble(), (start.x - center.x).toDouble())
                                    ).toFloat()
                                }
                            }
                        },
                        onDragEnd = { rotating = false; scaling = false; movingPivot = false },
                        onDragCancel = { rotating = false; scaling = false; movingPivot = false }
                    ) { change, dragAmount ->
                        change.consume()
                        val selected = rig.parts.firstOrNull { it.id == selectedPartId && it.visible && !it.locked }
                        if (selected != null && movingPivot) {
                            pivotAccumulated += dragAmount
                            val world = RigHierarchyEngine.worldTransform(rig, selected.id)
                            val radians = Math.toRadians(world.rotation.toDouble())
                            val cosine = kotlin.math.cos(radians).toFloat()
                            val sine = kotlin.math.sin(radians).toFloat()
                            val dx = (pivotAccumulated.x * cosine + pivotAccumulated.y * sine) /
                                world.scaleX.coerceAtLeast(0.001f)
                            val dy = (-pivotAccumulated.x * sine + pivotAccumulated.y * cosine) /
                                world.scaleY.coerceAtLeast(0.001f)
                            onMovePivot(selected.id, RigVector(pivotStartLocal.x + dx, pivotStartLocal.y + dy))
                        } else if (selected != null && rotating) {
                            val world = RigHierarchyEngine.worldTransform(rig, selected.id)
                            val center = Offset(size.width / 2f + world.position.x, size.height / 2f + world.position.y)
                            val angle = Math.toDegrees(
                                atan2((change.position.y - center.y).toDouble(), (change.position.x - center.x).toDouble())
                            ).toFloat()
                            var delta = angle - rotationStartAngle
                            while (delta > 180f) delta -= 360f
                            while (delta < -180f) delta += 360f
                            onRotatePart(selected.id, rotationStartValue + delta)
                        } else if (selected != null && scaling) {
                            val world = RigHierarchyEngine.worldTransform(rig, selected.id)
                            val center = Offset(size.width / 2f + world.position.x, size.height / 2f + world.position.y)
                            val distance = (change.position - center).getDistance().coerceAtLeast(1f)
                            val factor = (distance / previousScaleDistance).coerceIn(0.5f, 2f)
                            currentOnScalePart(selected.id, factor)
                            previousScaleDistance = distance
                        } else if (selected != null && selectedVertexId != null && selected.mesh.enabled) {
                            val vertex = selected.mesh.vertices.firstOrNull { it.id == selectedVertexId }
                            if (vertex != null) {
                                val vertexWorld = RigHierarchyEngine.worldTransform(rig, selected.id)
                                val radians = Math.toRadians(vertexWorld.rotation.toDouble())
                                val cosine = kotlin.math.cos(radians).toFloat()
                                val sine = kotlin.math.sin(radians).toFloat()
                                val dx = (dragAmount.x * cosine + dragAmount.y * sine) /
                                    vertexWorld.scaleX.coerceAtLeast(0.001f)
                                val dy = (-dragAmount.x * sine + dragAmount.y * cosine) /
                                    vertexWorld.scaleY.coerceAtLeast(0.001f)
                                onMoveVertex(
                                    selected.id,
                                    vertex.id,
                                    RigVector(vertex.position.x + dx, vertex.position.y + dy)
                                )
                            }
                        } else if (selected != null) {
                            accumulatedDrag += dragAmount
                            onMovePart(
                                selected.id,
                                RigVector(
                                    dragStartWorld.x + accumulatedDrag.x,
                                    dragStartWorld.y + accumulatedDrag.y
                                )
                            )
                        }
                    }
                }
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val gridColor = Color(0xFF263746)
            for (x in 0..(size.width / 32f).toInt()) {
                val px = x * 32f
                drawLine(gridColor, Offset(px, 0f), Offset(px, size.height), 1f)
            }
            for (y in 0..(size.height / 32f).toInt()) {
                val py = y * 32f
                drawLine(gridColor, Offset(0f, py), Offset(size.width, py), 1f)
            }
            drawLine(Color(0xFF38566B), Offset(center.x, 0f), Offset(center.x, size.height), 1f)
            drawLine(Color(0xFF38566B), Offset(0f, center.y), Offset(size.width, center.y), 1f)

            fun screenPoint(part: RigPart, x: Float, y: Float): Offset {
                val world = RigHierarchyEngine.worldTransform(rig, part.id)
                val sx = x * world.scaleX
                val sy = y * world.scaleY
                val radians = Math.toRadians(world.rotation.toDouble())
                val rotatedX = sx * cos(radians).toFloat() - sy * sin(radians).toFloat()
                val rotatedY = sx * sin(radians).toFloat() + sy * cos(radians).toFloat()
                return center + Offset(
                    world.position.x + rotatedX,
                    world.position.y + rotatedY
                )
            }

            rig.joints.filter { it.enabled && rig.viewSettings.showJoints }.forEach { joint ->
                val a = rig.parts.firstOrNull { it.id == joint.partAId }
                val b = rig.parts.firstOrNull { it.id == joint.partBId }
                if (a != null && b != null) {
                    drawLine(
                        Color(0xFF69A9D8),
                        center + RigHierarchyEngine.worldTransform(rig, a.id).position.let { Offset(it.x, it.y) },
                        center + RigHierarchyEngine.worldTransform(rig, b.id).position.let { Offset(it.x, it.y) },
                        strokeWidth = 2f
                    )
                }
            }

            rig.parts.filter { it.visible }.sortedBy { it.depth }.forEach { part ->
                val world = RigHierarchyEngine.worldTransform(rig, part.id)
                if (part.mesh.enabled && (rig.viewSettings.showMeshes || part.id == selectedPartId)) {
                    val vertices = part.mesh.vertices
                    val columns = part.mesh.columns.coerceAtLeast(1)
                    val rows = part.mesh.rows.coerceAtLeast(1)
                    vertices.forEachIndexed { index, vertex ->
                        val column = index % columns
                        val row = index / columns
                        val point = screenPoint(part, vertex.position.x, vertex.position.y)
                        if (column < columns - 1 && index + 1 < vertices.size) {
                            val next = vertices[index + 1]
                            drawLine(Color(0xFF65B5E8), point, screenPoint(part, next.position.x, next.position.y), 1.5f)
                        }
                        if (row < rows - 1 && index + columns < vertices.size) {
                            val next = vertices[index + columns]
                            drawLine(Color(0xFF65B5E8), point, screenPoint(part, next.position.x, next.position.y), 1.5f)
                        }
                        drawCircle(
                            if (vertex.id == selectedVertexId) Color(0xFFFFC66D) else Color(0xFF65B5E8),
                            if (vertex.id == selectedVertexId) 7f else 4f,
                            point
                        )
                    }
                }
                importedImages[part.id]?.let { bitmap ->
                    val aspect = (part.imageWidth.toFloat() / part.imageHeight.coerceAtLeast(1)).coerceIn(0.1f, 10f)
                    val displayWidth = if (aspect >= 1f) 180f else 180f * aspect
                    val displayHeight = if (aspect >= 1f) 180f / aspect else 180f
                    val origin = center + Offset(world.position.x, world.position.y)
                    val native = drawContext.canvas.nativeCanvas
                    val checkpoint = native.save()
                    native.translate(origin.x, origin.y)
                    native.rotate(world.rotation)
                    native.scale(world.scaleX, world.scaleY)
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                    val mesh = part.mesh
                    val expectedVertices = mesh.columns * mesh.rows
                    if (mesh.enabled && mesh.columns >= 2 && mesh.rows >= 2 && mesh.vertices.size == expectedVertices) {
                        val points = FloatArray(expectedVertices * 2)
                        mesh.vertices.forEachIndexed { index, vertex ->
                            points[index * 2] = (vertex.position.x / 100f - 0.5f) * displayWidth
                            points[index * 2 + 1] = (vertex.position.y / 100f - 0.5f) * displayHeight
                        }
                        native.drawBitmapMesh(bitmap, mesh.columns - 1, mesh.rows - 1, points, 0, null, 0, paint)
                    } else {
                        native.drawBitmap(
                            bitmap,
                            null,
                            android.graphics.RectF(-displayWidth / 2f, -displayHeight / 2f, displayWidth / 2f, displayHeight / 2f),
                            paint
                        )
                    }
                    native.restoreToCount(checkpoint)
                }
                RigMeshDeformer.deformStrokes(part.strokes, part.mesh).forEach { stroke ->
                    if (stroke.points.isNotEmpty()) {
                        val transformed = Path().apply {
                            stroke.points.forEachIndexed { index, point ->
                                val p = screenPoint(part, point.x, point.y)
                                if (index == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                            }
                        }
                        drawPath(
                            transformed,
                            Color(stroke.color),
                            style = Stroke(width = (stroke.width * (world.scaleX + world.scaleY) / 2f).coerceAtLeast(1f))
                        )
                    }
                }
                val origin = center + Offset(world.position.x, world.position.y)
                val selected = part.id == selectedPartId
                if (part.strokes.isEmpty() && part.imageDataBase64 == null) {
                    drawCircle(
                        color = if (selected) Color(0xFF55B8FF) else Color(0xFF8C9AA5),
                        radius = if (selected) 21f else 16f,
                        center = origin,
                        style = Stroke(width = if (selected) 3f else 1.5f)
                    )
                    drawLine(Color(0xFF8C9AA5), origin - Offset(10f, 0f), origin + Offset(10f, 0f), 1.5f)
                    drawLine(Color(0xFF8C9AA5), origin - Offset(0f, 10f), origin + Offset(0f, 10f), 1.5f)
                }
                if (selected && rig.viewSettings.showControllers) {
                    val rotateHandle = origin + Offset(0f, -42f)
                    drawLine(Color(0xFFFFC66D), origin, rotateHandle, 2f)
                    drawCircle(Color(0xFFFFC66D), 8f, rotateHandle)
                    drawCircle(Color(0xFF101820), 3f, rotateHandle)
                    val scaleHandle = origin + Offset(32f, 32f)
                    drawLine(Color(0xFF72D6B2), origin, scaleHandle, 2f)
                    drawCircle(Color(0xFF72D6B2), 8f, scaleHandle)
                    drawCircle(Color(0xFF101820), 3f, scaleHandle)
                }
                if (selected && rig.viewSettings.showPivots) {
                    val pivot = screenPoint(part, part.pivot.x, part.pivot.y)
                    drawCircle(Color(0xFFFFC66D), 6f, pivot)
                    drawLine(Color(0xFFFFC66D), pivot - Offset(10f, 0f), pivot + Offset(10f, 0f), 1.5f)
                    drawLine(Color(0xFFFFC66D), pivot - Offset(0f, 10f), pivot + Offset(0f, 10f), 1.5f)
                }
            }
        }
    }
}


private fun rigPointOnScreen(rig: RigCharacter, part: RigPart, x: Float, y: Float, width: Int, height: Int): Offset {
    val world = RigHierarchyEngine.worldTransform(rig, part.id)
    val radians = Math.toRadians(world.rotation.toDouble())
    val sx = x * world.scaleX
    val sy = y * world.scaleY
    val rotatedX = sx * kotlin.math.cos(radians).toFloat() - sy * kotlin.math.sin(radians).toFloat()
    val rotatedY = sx * kotlin.math.sin(radians).toFloat() + sy * kotlin.math.cos(radians).toFloat()
    return Offset(width / 2f, height / 2f) + Offset(world.position.x + rotatedX, world.position.y + rotatedY)
}
