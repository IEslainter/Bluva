package com.eslainter.bluva.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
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
    onSelectLayer: (String) -> Unit,
    onAddLayer: () -> Unit,
    onAdd: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onExposureChange: (Int) -> Unit,
    selectedLayer: AnimationLayer?,
    onRenameLayer: (String) -> Unit,
    onVisibilityLayer: () -> Unit,
    onLockLayer: () -> Unit,
    onOpacityLayer: (Float) -> Unit,
    onDepthLayer: (Float) -> Unit,
    onDeleteLayer: () -> Unit,
    onionEnabled: Boolean,
    onionPrevious: Int,
    onionNext: Int,
    onionOpacity: Float,
    onOnionEnabled: (Boolean) -> Unit,
    onOnionPrevious: (Int) -> Unit,
    onOnionNext: (Int) -> Unit,
    onOnionOpacity: (Float) -> Unit,
    onOpenCharacters: () -> Unit = {}
) {
    var showOnionOptions by androidx.compose.runtime.remember(project.id) { androidx.compose.runtime.mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
            .background(panel).verticalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Text("TIMELINE", color = textMain, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(7.dp))
            Text("${project.frames.size} fotogramas", color = Color(0xFF8999AB), fontSize = 8.sp)
            Spacer(Modifier.weight(1f))
            Text("×${project.frames.getOrNull(selected)?.exposure ?: 1}", color = accent, fontSize = 9.sp)
            TextButton(onClick = { onExposureChange(-1) }, contentPadding = PaddingValues(horizontal = 2.dp, vertical = 0.dp)) {
                Text("−", fontSize = 11.sp)
            }
            TextButton(onClick = { onExposureChange(1) }, contentPadding = PaddingValues(horizontal = 2.dp, vertical = 0.dp)) {
                Text("+", fontSize = 11.sp)
            }
            TextButton(onClick = onAdd, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
                Text("+ Cel", color = accent, fontSize = 9.sp)
            }
            TextButton(onClick = onDuplicate, contentPadding = PaddingValues(horizontal = 3.dp, vertical = 0.dp)) {
                Text("Duplicar", fontSize = 8.sp)
            }
            TextButton(onClick = onOpenCharacters, contentPadding = PaddingValues(horizontal = 3.dp, vertical = 0.dp)) {
                Text("Personajes", color = accent, fontSize = 8.sp)
            }
            TextButton(onClick = onDelete, contentPadding = PaddingValues(horizontal = 3.dp, vertical = 0.dp)) {
                Text("×", color = Color(0xFFFF9292), fontSize = 12.sp)
            }
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            TextButton(onClick = { showOnionOptions = !showOnionOptions }, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
                Text(if (showOnionOptions) "ONION ▾" else "ONION ▸", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
            Switch(checked = onionEnabled, onCheckedChange = onOnionEnabled, modifier = Modifier.height(25.dp))
            Text(if (onionEnabled) "Activado" else "Desactivado", color = Color(0xFF8999AB), fontSize = 8.sp)
        }
        if (showOnionOptions) {
            Column(Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 5.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("Anteriores: $onionPrevious", color = textMain, fontSize = 8.sp)
                    Slider(value = onionPrevious.toFloat(), onValueChange = { onOnionPrevious(it.toInt()) }, valueRange = 0f..4f, steps = 3, modifier = Modifier.weight(1f))
                }
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("Siguientes: $onionNext", color = textMain, fontSize = 8.sp)
                    Slider(value = onionNext.toFloat(), onValueChange = { onOnionNext(it.toInt()) }, valueRange = 0f..4f, steps = 3, modifier = Modifier.weight(1f))
                }
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("Opacidad ${(onionOpacity * 100).toInt()}%", color = textMain, fontSize = 8.sp)
                    Slider(value = onionOpacity, onValueChange = onOnionOpacity, valueRange = 0.05f..0.8f, modifier = Modifier.weight(1f))
                }
            }
        }
        Row(Modifier.fillMaxWidth().heightIn(max = 112.dp)) {
            Column(
                Modifier.width(78.dp).padding(end = 4.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text("CAPAS", color = Color(0xFF718398), fontSize = 7.sp, fontWeight = FontWeight.Bold, modifier = Modifier.height(13.dp))
                layers.forEach { layer ->
                    Row(
                        Modifier.fillMaxWidth().height(27.dp).clip(RoundedCornerShape(4.dp))
                            .background(if (layer.id == selectedLayerId) accent else panel2)
                            .clickable { onSelectLayer(layer.id) }
                            .padding(horizontal = 5.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Text(if (layer.visible) "●" else "○", color = if (layer.visible) accent else Color.Gray, fontSize = 7.sp)
                        Spacer(Modifier.width(4.dp))
                        Text(layer.name, color = textMain, fontSize = 8.sp, maxLines = 1)
                    }
                }
                TextButton(onClick = onAddLayer, contentPadding = PaddingValues(0.dp), modifier = Modifier.height(22.dp)) {
                    Text("+ Capa", color = accent, fontSize = 8.sp)
                }
            }

            Row(
                Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        project.frames.forEachIndexed { index, _ ->
                            Box(
                                Modifier.width(40.dp).height(13.dp),
                                contentAlignment = androidx.compose.ui.Alignment.Center
                            ) {
                                Text("${index + 1}", color = if (index == selected) accent else Color(0xFF8999AB), fontSize = 8.sp)
                            }
                        }
                    }
                    layers.forEach { layer ->
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            project.frames.forEachIndexed { index, _ ->
                                val isActive = index == selected && layer.id == selectedLayerId
                                val strokes = layer.strokesByFrame.getOrNull(index).orEmpty()
                                Column(
                                    Modifier.width(40.dp).height(27.dp).clip(RoundedCornerShape(4.dp))
                                        .background(if (isActive) Color(0xFF315D86) else panel2)
                                        .clickable {
                                            onSelectLayer(layer.id)
                                            onSelect(index)
                                        }.padding(2.dp)
                                ) {
                                    Canvas(Modifier.fillMaxSize().clip(RoundedCornerShape(2.dp)).background(Color.White)) {
                                        strokes.forEach { drawThumbnailStroke(it) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        LayerProperties(
            layer = selectedLayer,
            onRename = onRenameLayer,
            onVisibility = onVisibilityLayer,
            onLock = onLockLayer,
            onOpacity = onOpacityLayer,
            onDepth = onDepthLayer,
            onDelete = onDeleteLayer
        )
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
            path, Color(stroke.color),
            style = Stroke(
                width = if (stroke.normalized) (stroke.width * size.minDimension).coerceAtLeast(0.7f) else (stroke.width * 0.12f).coerceAtLeast(0.7f),
                cap = StrokeCap.Round, join = StrokeJoin.Round
            )
        )
    }
}
