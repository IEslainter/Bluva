package com.eslainter.bluva.editor

import com.eslainter.bluva.*
import com.eslainter.bluva.data.*
import com.eslainter.bluva.ui.*

import com.eslainter.bluva.data.*
import com.eslainter.bluva.ui.*

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AnimationEditor(
    project: AnimationProject,
    onChange: (AnimationProject) -> Unit,
    onBack: () -> Unit
) {
    var selectedFrame by remember(project.id) { mutableIntStateOf(0) }
    var selectedTool by remember(project.id) { mutableStateOf(project.selectedTool) }
    var brushSize by remember(project.id) { mutableFloatStateOf(project.brushSize) }
    var selectedColor by remember(project.id) { mutableIntStateOf(project.selectedColor) }
    var onionSkin by remember(project.id) { mutableStateOf(project.onionSkin) }
    var playing by remember(project.id) { mutableStateOf(false) }
    var showFps by remember { mutableStateOf(false) }
    val currentPoints = remember(project.id) { mutableStateListOf<DrawingPoint>() }

    val frame = project.frames.getOrElse(selectedFrame) { AnimationFrame() }
    val previous = project.frames.getOrNull(selectedFrame - 1)
    val next = project.frames.getOrNull(selectedFrame + 1)

    LaunchedEffect(playing, project.fps, project.frames.size) {
        var previousNanos = 0L
        var accumulatedNanos = 0L
        val frameDurationNanos = 1_000_000_000L / project.fps.coerceIn(1, 60)
        while (playing && project.frames.isNotEmpty()) {
            val now = withFrameNanos { it }
            if (previousNanos != 0L) {
                accumulatedNanos += (now - previousNanos).coerceAtMost(250_000_000L)
                while (accumulatedNanos >= frameDurationNanos) {
                    selectedFrame = (selectedFrame + 1) % project.frames.size
                    accumulatedNanos -= frameDurationNanos
                }
            }
            previousNanos = now
        }
    }

    fun updateFrame(newFrame: AnimationFrame) {
        val list = project.frames.toMutableList()
        list[selectedFrame] = newFrame
        onChange(project.copy(frames = list))
    }

    fun addFrame(duplicate: Boolean) {
        playing = false
        val list = project.frames.toMutableList()
        val newFrame = if (duplicate) frame.copy() else AnimationFrame()
        list.add(selectedFrame + 1, newFrame)
        onChange(project.copy(frames = list))
        selectedFrame++
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val tabletLayout = maxWidth >= 720.dp

        if (tabletLayout) {
            Row(Modifier.fillMaxSize().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ToolRail(
                    selectedTool = selectedTool,
                    onTool = {
                        selectedTool = it
                        onChange(project.copy(selectedTool = it))
                    },
                    onUndo = {
                        if (frame.strokes.isNotEmpty()) {
                            updateFrame(frame.copy(strokes = frame.strokes.dropLast(1)))
                        }
                    }
                )

                Column(Modifier.weight(1f).fillMaxHeight()) {
                    EditorTopBar(project, onBack, onFps = { showFps = true })
                    DrawingCanvas(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 6.dp),
                        frame = frame,
                        previous = previous,
                        next = next,
                        onion = onionSkin,
                        tool = selectedTool,
                        color = selectedColor,
                        size = brushSize,
                        currentPoints = currentPoints,
                        onCommit = { updateFrame(frame.copy(strokes = frame.strokes + it)) }
                    )
                    Timeline(
                        project = project,
                        selected = selectedFrame,
                        onSelect = {
                            playing = false
                            selectedFrame = it
                        },
                        onAdd = { addFrame(false) },
                        onDuplicate = { addFrame(true) },
                        onDelete = {
                            if (project.frames.size > 1) {
                                playing = false
                                val list = project.frames.toMutableList()
                                list.removeAt(selectedFrame)
                                onChange(project.copy(frames = list))
                                selectedFrame = selectedFrame.coerceAtMost(list.lastIndex)
                            }
                        }
                    )
                }

                PropertiesPanel(
                    color = selectedColor,
                    onColor = {
                        selectedColor = it
                        onChange(project.copy(selectedColor = it))
                    },
                    size = brushSize,
                    onSize = {
                        brushSize = it
                        onChange(project.copy(brushSize = it))
                    },
                    onion = onionSkin,
                    onOnion = {
                        onionSkin = it
                        onChange(project.copy(onionSkin = it))
                    },
                    fps = project.fps,
                    onFps = { showFps = true },
                    playing = playing,
                    onPlay = { playing = !playing },
                    onPrevious = { selectedFrame = (selectedFrame - 1).coerceAtLeast(0) },
                    onNext = { selectedFrame = (selectedFrame + 1).coerceAtMost(project.frames.lastIndex) }
                )
            }
        } else {
            Column(Modifier.fillMaxSize().padding(8.dp)) {
                EditorTopBar(project, onBack, onFps = { showFps = true })
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    listOf("Lápiz", "Pincel", "Marcador", "Borrador", "Línea").forEach {
                        ToolButton(it, selectedTool == it) {
                        selectedTool = it
                        onChange(project.copy(selectedTool = it))
                    }
                    }
                    ToolButton("Deshacer", false) {
                        if (frame.strokes.isNotEmpty()) {
                            updateFrame(frame.copy(strokes = frame.strokes.dropLast(1)))
                        }
                    }
                }
                DrawingCanvas(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 6.dp),
                    frame = frame,
                    previous = previous,
                    next = next,
                    onion = onionSkin,
                    tool = selectedTool,
                    color = selectedColor,
                    size = brushSize,
                    currentPoints = currentPoints,
                    onCommit = { updateFrame(frame.copy(strokes = frame.strokes + it)) }
                )
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("Tamaño", color = textMain, fontSize = 12.sp)
                    Slider(
                        value = brushSize,
                        onValueChange = {
                            brushSize = it
                            onChange(project.copy(brushSize = it))
                        },
                        valueRange = 1f..35f,
                        modifier = Modifier.weight(1f)
                    )
                    Text("${brushSize.toInt()}", color = accent)
                }
                ColorPalette(selectedColor, onColor = {
                    selectedColor = it
                    onChange(project.copy(selectedColor = it))
                })
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("Onion skin", color = textMain, fontSize = 12.sp)
                    Switch(checked = onionSkin, onCheckedChange = {
                        onionSkin = it
                        onChange(project.copy(onionSkin = it))
                    })
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { showFps = true }) { Text("${project.fps} FPS") }
                    TextButton(onClick = { playing = !playing }) {
                        Text(if (playing) "Pausar" else "Reproducir")
                    }
                }
                Timeline(
                    project = project,
                    selected = selectedFrame,
                    onSelect = {
                        playing = false
                        selectedFrame = it
                    },
                    onAdd = { addFrame(false) },
                    onDuplicate = { addFrame(true) },
                    onDelete = {
                        if (project.frames.size > 1) {
                            playing = false
                            val list = project.frames.toMutableList()
                            list.removeAt(selectedFrame)
                            onChange(project.copy(frames = list))
                            selectedFrame = selectedFrame.coerceAtMost(list.lastIndex)
                        }
                    }
                )
            }
        }
    }

    if (showFps) {
        var fpsValue by remember(project.fps) { mutableFloatStateOf(project.fps.toFloat()) }
        AlertDialog(
            onDismissRequest = { showFps = false },
            title = { Text("Velocidad de animación") },
            text = {
                Column {
                    Text("${fpsValue.toInt()} FPS")
                    Slider(
                        value = fpsValue,
                        onValueChange = { fpsValue = it },
                        valueRange = 1f..60f,
                        steps = 58
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onChange(project.copy(fps = fpsValue.toInt().coerceIn(1, 60)))
                    showFps = false
                }) { Text("Aplicar") }
            },
            dismissButton = {
                TextButton(onClick = { showFps = false }) { Text("Cancelar") }
            }
        )
    }
}
