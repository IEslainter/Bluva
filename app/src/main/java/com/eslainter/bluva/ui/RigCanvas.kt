package com.eslainter.bluva.ui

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.eslainter.bluva.data.RigCharacter
import com.eslainter.bluva.data.RigPart
import com.eslainter.bluva.data.RigVector
import kotlin.math.cos
import kotlin.math.sin

@androidx.compose.runtime.Composable
internal fun RigCanvas(
    rig: RigCharacter,
    selectedPartId: String?,
    onSelectPart: (String) -> Unit,
    onMovePart: (String, RigVector) -> Unit
) {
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
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val nearest = rig.parts.asSequence()
                            .filter { it.visible }
                            .map { part ->
                                val screen = center + Offset(part.transform.position.x, part.transform.position.y)
                                part to (screen - tap).getDistance()
                            }
                            .filter { it.second < 52f }
                            .minByOrNull { it.second }
                        nearest?.first?.let { onSelectPart(it.id) }
                    }
                }
                .pointerInput(rig.parts, selectedPartId) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val selected = rig.parts.firstOrNull { it.id == selectedPartId && it.visible && !it.locked }
                        if (selected != null) {
                            onMovePart(
                                selected.id,
                                RigVector(
                                    selected.transform.position.x + dragAmount.x,
                                    selected.transform.position.y + dragAmount.y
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
                val sx = x * part.transform.scaleX
                val sy = y * part.transform.scaleY
                val radians = Math.toRadians(part.transform.rotation.toDouble())
                val rotatedX = sx * cos(radians).toFloat() - sy * sin(radians).toFloat()
                val rotatedY = sx * sin(radians).toFloat() + sy * cos(radians).toFloat()
                return center + Offset(
                    part.transform.position.x + rotatedX,
                    part.transform.position.y + rotatedY
                )
            }

            rig.joints.filter { it.enabled && rig.viewSettings.showJoints }.forEach { joint ->
                val a = rig.parts.firstOrNull { it.id == joint.partAId }
                val b = rig.parts.firstOrNull { it.id == joint.partBId }
                if (a != null && b != null) {
                    drawLine(
                        Color(0xFF69A9D8),
                        center + Offset(a.transform.position.x, a.transform.position.y),
                        center + Offset(b.transform.position.x, b.transform.position.y),
                        strokeWidth = 2f
                    )
                }
            }

            rig.parts.filter { it.visible }.sortedBy { it.depth }.forEach { part ->
                part.strokes.forEach { stroke ->
                    if (stroke.points.isNotEmpty()) {
                        val path = Path().apply {
                            val first = stroke.points.first()
                            moveTo(first.x, first.y)
                            stroke.points.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        val transformed = Path().apply {
                            stroke.points.forEachIndexed { index, point ->
                                val p = screenPoint(part, point.x, point.y)
                                if (index == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                            }
                        }
                        drawPath(
                            transformed,
                            Color(stroke.color),
                            style = Stroke(width = (stroke.width * (part.transform.scaleX + part.transform.scaleY) / 2f).coerceAtLeast(1f))
                        )
                    }
                }
                val origin = center + Offset(part.transform.position.x, part.transform.position.y)
                val selected = part.id == selectedPartId
                if (part.strokes.isEmpty()) {
                    drawCircle(
                        color = if (selected) Color(0xFF55B8FF) else Color(0xFF8C9AA5),
                        radius = if (selected) 21f else 16f,
                        center = origin,
                        style = Stroke(width = if (selected) 3f else 1.5f)
                    )
                    drawLine(Color(0xFF8C9AA5), origin - Offset(10f, 0f), origin + Offset(10f, 0f), 1.5f)
                    drawLine(Color(0xFF8C9AA5), origin - Offset(0f, 10f), origin + Offset(0f, 10f), 1.5f)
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
