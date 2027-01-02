package com.eslainter.bluva.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eslainter.bluva.data.AnimationLayer
import com.eslainter.bluva.ui.*

@Composable
fun ColorPalette(selected: Int, onColor: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        palette.forEach { color ->
            Box(
                Modifier.size(25.dp).clip(RoundedCornerShape(50))
                    .background(Color(color))
                    .clickable { onColor(color) }
                    .padding(2.dp)
            ) {
                if (selected == color) {
                    Box(
                        Modifier.fillMaxSize().clip(RoundedCornerShape(50))
                            .background(Color.Transparent)
                    )
                }
            }
        }
    }
}

@Composable
fun LayerStrip(
    layers: List<AnimationLayer>,
    selectedLayerId: String,
    onSelect: (String) -> Unit,
    onAdd: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        layers.forEachIndexed { index, layer ->
            Row(
                Modifier.clip(RoundedCornerShape(8.dp))
                    .background(if (layer.id == selectedLayerId) accent else panel)
                    .clickable { onSelect(layer.id) }
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text(if (layer.visible) "●" else "○", color = if (layer.visible) accent else Color.Gray, fontSize = 9.sp)
                Spacer(Modifier.width(5.dp))
                Text(layer.name, color = textMain, fontSize = 11.sp, maxLines = 1)
                if (layer.locked) {
                    Spacer(Modifier.width(4.dp))
                    Text("L", color = Color(0xFFFFC66D), fontSize = 9.sp)
                }
            }
        }
        TextButton(onClick = onAdd, contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp)) {
            Text("+ Capa", color = accent, fontSize = 11.sp)
        }
    }
}

@Composable
fun LayerProperties(
    layer: AnimationLayer?,
    onRename: (String) -> Unit,
    onVisibility: () -> Unit,
    onLock: () -> Unit,
    onOpacity: (Float) -> Unit,
    onDepth: (Float) -> Unit,
    onDelete: () -> Unit
) {
    if (layer == null) return
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
            .background(panel).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text("CEL / CAPA", color = Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onVisibility, contentPadding = PaddingValues(4.dp)) {
                Text(if (layer.visible) "Visible" else "Oculta", fontSize = 10.sp)
            }
            TextButton(onClick = onLock, contentPadding = PaddingValues(4.dp)) {
                Text(if (layer.locked) "Bloqueada" else "Bloquear", fontSize = 10.sp)
            }
        }
        OutlinedTextField(
            value = layer.name,
            onValueChange = onRename,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Nombre de la capa", fontSize = 10.sp) },
            textStyle = MaterialTheme.typography.bodySmall,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = textMain,
                unfocusedTextColor = textMain,
                focusedBorderColor = accent,
                unfocusedBorderColor = panel2
            )
        )
        Text("Opacidad  ${(layer.opacity * 100).toInt()}%", color = textMain, fontSize = 10.sp)
        Slider(value = layer.opacity, onValueChange = onOpacity, valueRange = 0.05f..1f)
        Text("Profundidad multiplano  ${layer.depth.toInt()}", color = textMain, fontSize = 10.sp)
        Slider(value = layer.depth, onValueChange = onDepth, valueRange = 0f..100f)
        TextButton(onClick = onDelete, contentPadding = PaddingValues(2.dp)) {
            Text("Eliminar capa", color = Color(0xFFFF8D94), fontSize = 10.sp)
        }
    }
}

@Composable
fun PropertiesPanel(
    color: Int,
    onColor: (Int) -> Unit,
    brushSize: Float,
    onBrushSize: (Float) -> Unit,
    stabilizer: Int,
    onStabilizer: (Int) -> Unit,
    onion: Boolean,
    onOnion: (Boolean) -> Unit,
    onionPrevious: Int,
    onionNext: Int,
    onionOpacity: Float,
    onOnionPrevious: (Int) -> Unit,
    onOnionNext: (Int) -> Unit,
    onOnionOpacity: (Float) -> Unit,
    fps: Int,
    onFps: () -> Unit,
    playing: Boolean,
    onPlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    cameraZoom: Float,
    onCameraZoom: (Float) -> Unit,
    cameraOffsetX: Float,
    onCameraOffsetX: (Float) -> Unit,
    cameraOffsetY: Float,
    onCameraOffsetY: (Float) -> Unit,
    playbackMode: String,
    onPlaybackMode: (String) -> Unit,
    showGrid: Boolean,
    onShowGrid: (Boolean) -> Unit
) {
    Column(
        Modifier.width(172.dp).fillMaxHeight().clip(RoundedCornerShape(10.dp))
            .background(panel).verticalScroll(rememberScrollState()).padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text("HERRAMIENTAS", color = Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text("Color", color = textMain, fontSize = 10.sp)
        ColorPalette(color, onColor)
        Text("Pincel  ${brushSize.toInt()} px", color = textMain, fontSize = 10.sp)
        Slider(value = brushSize, onValueChange = onBrushSize, valueRange = 0.5f..60f)
        Text("Estabilizador  $stabilizer%", color = textMain, fontSize = 10.sp)
        Slider(value = stabilizer.toFloat(), onValueChange = { onStabilizer(it.toInt()) }, valueRange = 0f..100f, steps = 99)
        Divider(color = panel2)
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text("Onion skin", color = textMain, fontSize = 10.sp)
            Spacer(Modifier.weight(1f))
            Switch(checked = onion, onCheckedChange = onOnion)
        }
        Text("Antes: $onionPrevious", color = textMain, fontSize = 9.sp)
        Slider(value = onionPrevious.toFloat(), onValueChange = { onOnionPrevious(it.toInt()) }, valueRange = 0f..4f, steps = 3)
        Text("Después: $onionNext", color = textMain, fontSize = 9.sp)
        Slider(value = onionNext.toFloat(), onValueChange = { onOnionNext(it.toInt()) }, valueRange = 0f..4f, steps = 3)
        Text("Opacidad onion", color = textMain, fontSize = 9.sp)
        Slider(value = onionOpacity, onValueChange = onOnionOpacity, valueRange = 0.05f..0.8f)
        Divider(color = panel2)
        Text("CÁMARA MULTIPLANO", color = Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text("Zoom ${(cameraZoom * 100).toInt()}%", color = textMain, fontSize = 9.sp)
        Slider(value = cameraZoom, onValueChange = onCameraZoom, valueRange = 0.5f..2.5f)
        Text("Desplazamiento X", color = textMain, fontSize = 9.sp)
        Slider(value = cameraOffsetX, onValueChange = onCameraOffsetX, valueRange = -160f..160f)
        Text("Desplazamiento Y", color = textMain, fontSize = 9.sp)
        Slider(value = cameraOffsetY, onValueChange = onCameraOffsetY, valueRange = -160f..160f)
        Divider(color = panel2)
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text("Cuadrícula", color = textMain, fontSize = 10.sp)
            Spacer(Modifier.weight(1f))
            Switch(checked = showGrid, onCheckedChange = onShowGrid)
        }
        Text("Reproducción", color = textMain, fontSize = 10.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            listOf("LOOP", "ONCE", "PING_PONG").forEach { mode ->
                FilterChip(
                    selected = playbackMode == mode,
                    onClick = { onPlaybackMode(mode) },
                    label = { Text(if (mode == "PING_PONG") "↔" else if (mode == "LOOP") "↻" else "1×", fontSize = 9.sp) },
                    modifier = Modifier.height(29.dp)
                )
            }
        }
        Divider(color = panel2)
        TextButton(onClick = onFps, contentPadding = PaddingValues(2.dp)) {
            Text("$fps FPS", color = accent, fontSize = 11.sp)
        }
        Button(
            onClick = onPlay,
            modifier = Modifier.fillMaxWidth().height(34.dp),
            contentPadding = PaddingValues(4.dp),
            colors = ButtonDefaults.buttonColors(containerColor = accent)
        ) {
            Text(if (playing) "Pausar" else "Reproducir", color = bg, fontSize = 11.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedButton(onClick = onPrevious, modifier = Modifier.weight(1f).height(32.dp), contentPadding = PaddingValues(2.dp)) {
                Text("Anterior", fontSize = 9.sp)
            }
            OutlinedButton(onClick = onNext, modifier = Modifier.weight(1f).height(32.dp), contentPadding = PaddingValues(2.dp)) {
                Text("Siguiente", fontSize = 9.sp)
            }
        }
    }
}
