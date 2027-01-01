package com.eslainter.bluva.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eslainter.bluva.data.AnimationLayer
import com.eslainter.bluva.data.AnimationProject
import com.eslainter.bluva.data.DrawingStroke
import com.eslainter.bluva.ui.*

@Composable
fun Timeline(
    project: AnimationProject,
    layers: List<AnimationLayer>,
    selectedLayerId: String,
    selected: Int,
    onSelect: (Int) -> Unit,
    onAdd: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onExposureChange: (Int) -> Unit
) {
    val selectedLayer = layers.firstOrNull { it.id == selectedLayerId }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp))
            .background(panel).padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("EXPOSICIÓN · ${project.frames.size}", color = textMain, fontSize = 9.sp)
                Spacer(Modifier.width(6.dp))
                Text("×${project.frames.getOrNull(selected)?.exposure ?: 1}", color = accent, fontSize = 9.sp)
                TextButton(onClick = { onExposureChange(-1) }, contentPadding = PaddingValues(horizontal = 3.dp, vertical = 0.dp)) {
                    Text("−", fontSize = 12.sp)
                }
                TextButton(onClick = { onExposureChange(1) }, contentPadding = PaddingValues(horizontal = 3.dp, vertical = 0.dp)) {
                    Text("+", fontSize = 12.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                TextButton(onClick = onAdd, contentPadding = PaddingValues(horizontal = 5.dp, vertical = 1.dp)) {
                    Text("+", fontSize = 13.sp)
                }
                TextButton(onClick = onDuplicate, contentPadding = PaddingValues(horizontal = 5.dp, vertical = 1.dp)) {
                    Text("Duplicar", fontSize = 9.sp)
                }
                TextButton(onClick = onDelete, contentPadding = PaddingValues(horizontal = 5.dp, vertical = 1.dp)) {
                    Text("Eliminar", color = Color(0xFFFF9292), fontSize = 9.sp)
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            project.frames.forEachIndexed { index, frame ->
                val strokes = selectedLayer?.strokesByFrame?.getOrNull(index).orEmpty()
                Column(
                    Modifier.width(58.dp).clip(RoundedCornerShape(6.dp))
                        .background(if (selected == index) Color(0xFF315D86) else panel2)
                        .clickable { onSelect(index) }.padding(4.dp)
                ) {
                    Canvas(Modifier.fillMaxWidth().height(35.dp).background(Color.White)) {
                        strokes.forEach { stroke -> drawThumbnailStroke(stroke) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${index + 1}", color = Color.White, fontSize = 9.sp)
                        Text("×${frame.exposure}", color = Color(0xFFB8C7D8), fontSize = 8.sp)
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawThumbnailStroke(stroke: DrawingStroke) {
    if (stroke.points.isEmpty()) return
    val points = stroke.points.map {
        if (stroke.normalized) androidx.compose.ui.geometry.Offset(it.x * size.width, it.y * size.height)
        else androidx.compose.ui.geometry.Offset(it.x.coerceIn(0f, size.width), it.y.coerceIn(0f, size.height))
    }
    if (points.size == 1) {
        drawCircle(Color(stroke.color), 1.5f, points.first())
    } else {
        val path = Path().apply {
            moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(
            path,
            Color(stroke.color),
            style = Stroke(
                width = if (stroke.normalized) (stroke.width * size.minDimension).coerceAtLeast(0.7f) else (stroke.width * 0.12f).coerceAtLeast(0.7f),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}
