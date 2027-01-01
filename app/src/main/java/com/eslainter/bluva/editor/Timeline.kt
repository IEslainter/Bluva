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
fun Timeline(
    project: AnimationProject,
    selected: Int,
    onSelect: (Int) -> Unit,
    onAdd: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(panel)
            .padding(8.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Text("TIMELINE", color = textMain, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onAdd, contentPadding = PaddingValues(5.dp)) {
                    Text("+ Frame")
                }
                TextButton(onClick = onDuplicate, contentPadding = PaddingValues(5.dp)) {
                    Text("Duplicar")
                }
                TextButton(onClick = onDelete, contentPadding = PaddingValues(5.dp)) {
                    Text("Eliminar", color = Color(0xFFFF8585))
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            project.frames.forEachIndexed { index, frame ->
                Column(
                    Modifier.width(66.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected == index) Color(0xFF315D86) else panel2)
                        .clickable { onSelect(index) }
                        .padding(5.dp)
                ) {
                    Canvas(
                        Modifier.fillMaxWidth().height(42.dp)
                            .background(Color.White)
                    ) {
                        val allPoints = frame.strokes.flatMap { it.points }
                        val maxX = (allPoints.maxOfOrNull { it.x } ?: 1f).coerceAtLeast(1f)
                        val maxY = (allPoints.maxOfOrNull { it.y } ?: 1f).coerceAtLeast(1f)
                        val sx = size.width / maxX
                        val sy = size.height / maxY

                        frame.strokes.forEach { stroke ->
                            if (stroke.points.isNotEmpty()) {
                                val path = Path().apply {
                                    moveTo(
                                        stroke.points.first().x * sx,
                                        stroke.points.first().y * sy
                                    )
                                    stroke.points.drop(1).forEach {
                                        lineTo(it.x * sx, it.y * sy)
                                    }
                                }
                                drawPath(
                                    path,
                                    Color(stroke.color),
                                    style = Stroke(
                                        width = (stroke.width * sx).coerceAtLeast(1f),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        }
                    }
                    Text(
                        "${index + 1}",
                        color = Color.White,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}
