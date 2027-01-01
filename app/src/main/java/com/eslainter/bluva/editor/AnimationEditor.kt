package com.eslainter.bluva.editor

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eslainter.bluva.data.*
import com.eslainter.bluva.engine.AnimationPlaybackMode
import com.eslainter.bluva.engine.BluvaAnimationEngine
import com.eslainter.bluva.ui.*
import java.util.UUID

@Composable
fun AnimationEditor(
    project: AnimationProject,
    onChange: (AnimationProject) -> Unit,
    onBack: () -> Unit
) {
    var selectedFrame by remember(project.id) { mutableIntStateOf(0) }
    var selectedLayerId by remember(project.id) {
        mutableStateOf(project.layers.firstOrNull()?.id ?: "layer_legacy")
    }
    var selectedTool by remember(project.id) { mutableStateOf(project.selectedTool) }
    var brushSize by remember(project.id) { mutableFloatStateOf(project.brushSize) }
    var selectedColor by remember(project.id) { mutableIntStateOf(project.selectedColor) }
    var playing by remember(project.id) { mutableStateOf(false) }
    var showFps by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    val animationEngine = remember(project.id) { BluvaAnimationEngine() }
    val currentPoints = remember(project.id) { mutableStateListOf<DrawingPoint>() }
    val undoStack = remember(project.id) { mutableStateListOf<List<DrawingStroke>>() }
    val redoStack = remember(project.id) { mutableStateListOf<List<DrawingStroke>>() }

    // Keep an immediate editor-side snapshot so rapid strokes never build on
    // a stale project value while the parent composable is recomposing.
    var liveProject by remember(project.id) { mutableStateOf(project) }
    LaunchedEffect(project) { liveProject = project }

    fun publishProject(updated: AnimationProject) {
        liveProject = updated
        onChange(updated)
    }

    val frames = liveProject.frames.ifEmpty { listOf(AnimationFrame()) }
    val frameIndex = selectedFrame.coerceIn(0, frames.lastIndex)
    val safeLayers = remember(liveProject.id, liveProject.layers, liveProject.frames.size, liveProject.frames) {
        val source = liveProject.layers.ifEmpty {
            listOf(
                AnimationLayer(
                    id = "layer_legacy",
                    name = "Dibujo",
                    strokesByFrame = frames.map { it.strokes }
                )
            )
        }
        source.map { layer ->
            val drawings = layer.strokesByFrame.toMutableList()
            while (drawings.size < frames.size) drawings.add(emptyList())
            if (drawings.size > frames.size) drawings.subList(frames.size, drawings.size).clear()
            layer.copy(strokesByFrame = drawings)
        }
    }
    val currentLayer = safeLayers.firstOrNull { it.id == selectedLayerId } ?: safeLayers.first()
    val currentStrokes = currentLayer.strokesByFrame.getOrNull(frameIndex).orEmpty()

    LaunchedEffect(project.id) {
        if (project.layers.isEmpty()) {
            onChange(project.copy(layers = safeLayers))
            selectedLayerId = safeLayers.first().id
        }
    }

    LaunchedEffect(frameIndex, selectedLayerId) {
        currentPoints.clear()
        undoStack.clear()
        redoStack.clear()
    }

    LaunchedEffect(playing, project.fps, project.frames.size, project.playbackMode) {
        if (playing && project.frames.size > 1) {
            val mode = when (project.playbackMode) {
                "ONCE" -> AnimationPlaybackMode.ONCE
                "PING_PONG" -> AnimationPlaybackMode.PING_PONG
                else -> AnimationPlaybackMode.LOOP
            }
            animationEngine.play(
                fps = project.fps,
                frameCount = project.frames.size,
                startFrame = frameIndex,
                mode = mode,
                frameExposures = frames.map { it.exposure },
                onFrame = { selectedFrame = it },
                onFinished = { playing = false }
            )
        } else {
            animationEngine.stop()
        }
    }

    DisposableEffect(animationEngine) {
        onDispose { animationEngine.release() }
    }

    fun updateLayers(layers: List<AnimationLayer>) {
        publishProject(liveProject.copy(layers = layers))
    }

    fun latestStrokes(): List<DrawingStroke> {
        val layer = liveProject.layers.firstOrNull { it.id == selectedLayerId }
            ?: liveProject.layers.firstOrNull()
        return layer?.strokesByFrame?.getOrNull(frameIndex).orEmpty()
    }

    fun updateCurrentStrokes(strokes: List<DrawingStroke>) {
        val source = liveProject.layers.ifEmpty { safeLayers }
        val updated = source.map { layer ->
            if (layer.id == selectedLayerId) {
                val drawings = layer.strokesByFrame.toMutableList()
                while (drawings.size <= frameIndex) drawings.add(emptyList())
                drawings[frameIndex] = strokes.toList()
                layer.copy(strokesByFrame = drawings)
            } else layer
        }
        publishProject(liveProject.copy(layers = updated))
    }

    fun commitStroke(stroke: DrawingStroke) {
        val activeLayer = liveProject.layers.firstOrNull { it.id == selectedLayerId }
            ?: currentLayer
        if (activeLayer.locked) return
        val existing = latestStrokes()
        undoStack.add(existing)
        if (undoStack.size > 40) undoStack.removeAt(0)
        redoStack.clear()
        updateCurrentStrokes(existing + stroke)
    }

    fun undo() {
        if (undoStack.isNotEmpty()) {
            redoStack.add(latestStrokes())
            val previous = undoStack.removeAt(undoStack.lastIndex)
            updateCurrentStrokes(previous)
        }
    }

    fun redo() {
        if (redoStack.isNotEmpty()) {
            undoStack.add(latestStrokes())
            val next = redoStack.removeAt(redoStack.lastIndex)
            updateCurrentStrokes(next)
        }
    }

    fun addFrame(duplicate: Boolean) {
        playing = false
        val insertAt = frameIndex + 1
        val newFrames = frames.toMutableList().apply {
            add(insertAt, if (duplicate) frames[frameIndex].copy() else AnimationFrame())
        }
        val newLayers = safeLayers.map { layer ->
            val existing = layer.strokesByFrame.getOrNull(frameIndex).orEmpty()
            val drawings = layer.strokesByFrame.toMutableList()
            drawings.add(insertAt, if (duplicate) existing.toList() else emptyList())
            layer.copy(strokesByFrame = drawings)
        }
        publishProject(liveProject.copy(frames = newFrames, layers = newLayers))
        selectedFrame = insertAt
    }

    fun deleteFrame() {
        if (frames.size <= 1) return
        playing = false
        val newFrames = frames.toMutableList().apply { removeAt(frameIndex) }
        val newLayers = safeLayers.map { layer ->
            layer.copy(strokesByFrame = layer.strokesByFrame.toMutableList().apply {
                if (frameIndex in indices) removeAt(frameIndex)
            })
        }
        onChange(project.copy(frames = newFrames, layers = newLayers))
        selectedFrame = frameIndex.coerceAtMost(newFrames.lastIndex)
    }

    fun changeExposure(delta: Int) {
        val updatedFrames = frames.toMutableList()
        val current = updatedFrames[frameIndex]
        updatedFrames[frameIndex] = current.copy(exposure = (current.exposure + delta).coerceIn(1, 24))
        publishProject(liveProject.copy(frames = updatedFrames))
    }

    fun addLayer() {
        val layer = AnimationLayer(
            id = UUID.randomUUID().toString(),
            name = "Capa ${safeLayers.size + 1}",
            strokesByFrame = List(frames.size) { emptyList() }
        )
        updateLayers(safeLayers + layer)
        selectedLayerId = layer.id
    }

    fun updateSelectedLayer(transform: (AnimationLayer) -> AnimationLayer) {
        updateLayers(safeLayers.map { if (it.id == currentLayer.id) transform(it) else it })
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val desktopLayout = maxWidth >= 720.dp

        if (desktopLayout) {
            Row(
                Modifier.fillMaxSize().padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ToolRail(
                    selectedTool = selectedTool,
                    onTool = { selectedTool = it; onChange(project.copy(selectedTool = it)) },
                    onUndo = ::undo,
                    onRedo = ::redo
                )
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    EditorTopBar(project, onBack, { showFps = true }, { showSettings = true })
                    LayerStrip(safeLayers, currentLayer.id, { selectedLayerId = it }, ::addLayer)
                    DrawingCanvas(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 5.dp),
                        layers = safeLayers,
                        frameIndex = frameIndex,
                        selectedLayerId = currentLayer.id,
                        onion = project.onionSkin,
                        onionPrevious = project.onionPrevious,
                        onionNext = project.onionNext,
                        onionOpacity = project.onionOpacity,
                        tool = selectedTool,
                        color = selectedColor,
                        brushSize = brushSize,
                        cameraZoom = project.cameraZoom,
                        cameraOffsetX = project.cameraOffsetX,
                        cameraOffsetY = project.cameraOffsetY,
                        showGrid = project.showGrid,
                        currentPoints = currentPoints,
                        onCommit = ::commitStroke
                    )
                    Timeline(
                        project, safeLayers, currentLayer.id, frameIndex,
                        { selectedFrame = it; playing = false },
                        { addFrame(false) }, { addFrame(true) }, ::deleteFrame, ::changeExposure
                    )
                }
                Column(
                    Modifier.width(180.dp).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LayerProperties(
                        layer = currentLayer,
                        onRename = { updateSelectedLayer { layer -> layer.copy(name = it.take(28)) } },
                        onVisibility = { updateSelectedLayer { it.copy(visible = !it.visible) } },
                        onLock = { updateSelectedLayer { it.copy(locked = !it.locked) } },
                        onOpacity = { updateSelectedLayer { layer -> layer.copy(opacity = it) } },
                        onDepth = { updateSelectedLayer { layer -> layer.copy(depth = it) } },
                        onDelete = {
                            if (safeLayers.size > 1) {
                                val remaining = safeLayers.filterNot { it.id == currentLayer.id }
                                updateLayers(remaining)
                                selectedLayerId = remaining.first().id
                            }
                        }
                    )
                    PropertiesPanel(
                        color = selectedColor,
                        onColor = { selectedColor = it; onChange(project.copy(selectedColor = it)) },
                        brushSize = brushSize,
                        onBrushSize = { brushSize = it; onChange(project.copy(brushSize = it)) },
                        onion = project.onionSkin,
                        onOnion = { onChange(project.copy(onionSkin = it)) },
                        onionPrevious = project.onionPrevious,
                        onionNext = project.onionNext,
                        onionOpacity = project.onionOpacity,
                        onOnionPrevious = { onChange(project.copy(onionPrevious = it)) },
                        onOnionNext = { onChange(project.copy(onionNext = it)) },
                        onOnionOpacity = { onChange(project.copy(onionOpacity = it)) },
                        fps = project.fps,
                        onFps = { showFps = true },
                        playing = playing,
                        onPlay = { playing = !playing },
                        onPrevious = { selectedFrame = (frameIndex - 1).coerceAtLeast(0) },
                        onNext = { selectedFrame = (frameIndex + 1).coerceAtMost(frames.lastIndex) },
                        cameraZoom = project.cameraZoom,
                        onCameraZoom = { onChange(project.copy(cameraZoom = it)) },
                        cameraOffsetX = project.cameraOffsetX,
                        onCameraOffsetX = { onChange(project.copy(cameraOffsetX = it)) },
                        cameraOffsetY = project.cameraOffsetY,
                        onCameraOffsetY = { onChange(project.copy(cameraOffsetY = it)) },
                        playbackMode = project.playbackMode,
                        onPlaybackMode = { onChange(project.copy(playbackMode = it)) },
                        showGrid = project.showGrid,
                        onShowGrid = { onChange(project.copy(showGrid = it)) }
                    )
                }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(6.dp)) {
                EditorTopBar(project, onBack, { showFps = true }, { showSettings = true })
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Lápiz", "Pincel", "Marcador", "Borrador", "Línea", "Rectángulo", "Elipse").forEach {
                        ToolButton(it, selectedTool == it) {
                            selectedTool = it
                            onChange(project.copy(selectedTool = it))
                        }
                    }
                    ToolButton("Undo", false, ::undo)
                    ToolButton("Redo", false, ::redo)
                }
                DrawingCanvas(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 5.dp),
                    layers = safeLayers,
                    frameIndex = frameIndex,
                    selectedLayerId = currentLayer.id,
                    onion = project.onionSkin,
                    onionPrevious = project.onionPrevious,
                    onionNext = project.onionNext,
                    onionOpacity = project.onionOpacity,
                    tool = selectedTool,
                    color = selectedColor,
                    brushSize = brushSize,
                    cameraZoom = project.cameraZoom,
                    cameraOffsetX = project.cameraOffsetX,
                    cameraOffsetY = project.cameraOffsetY,
                    showGrid = project.showGrid,
                    currentPoints = currentPoints,
                    onCommit = ::commitStroke
                )
                LayerStrip(safeLayers, currentLayer.id, { selectedLayerId = it }, ::addLayer)
                LayerProperties(
                    layer = currentLayer,
                    onRename = { updateSelectedLayer { layer -> layer.copy(name = it.take(28)) } },
                    onVisibility = { updateSelectedLayer { it.copy(visible = !it.visible) } },
                    onLock = { updateSelectedLayer { it.copy(locked = !it.locked) } },
                    onOpacity = { updateSelectedLayer { layer -> layer.copy(opacity = it) } },
                    onDepth = { updateSelectedLayer { layer -> layer.copy(depth = it) } },
                    onDelete = {
                        if (safeLayers.size > 1) {
                            val remaining = safeLayers.filterNot { it.id == currentLayer.id }
                            updateLayers(remaining)
                            selectedLayerId = remaining.first().id
                        }
                    }
                )
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("Pincel ${brushSize.toInt()}", color = textMain, fontSize = 9.sp)
                    Slider(
                        value = brushSize,
                        onValueChange = { brushSize = it; onChange(project.copy(brushSize = it)) },
                        valueRange = 0.5f..60f,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { showSettings = true }, contentPadding = PaddingValues(2.dp)) {
                        Text("Ajustes", fontSize = 10.sp)
                    }
                    TextButton(onClick = { showFps = true }, contentPadding = PaddingValues(2.dp)) {
                        Text("${project.fps} FPS", fontSize = 10.sp)
                    }
                    TextButton(onClick = { playing = !playing }, contentPadding = PaddingValues(2.dp)) {
                        Text(if (playing) "Pausa" else "Play", fontSize = 10.sp)
                    }
                }
                ColorPalette(selectedColor) {
                    selectedColor = it
                    onChange(project.copy(selectedColor = it))
                }
                Timeline(
                    project, safeLayers, currentLayer.id, frameIndex,
                    { selectedFrame = it; playing = false },
                    { addFrame(false) }, { addFrame(true) }, ::deleteFrame, ::changeExposure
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
                    Slider(value = fpsValue, onValueChange = { fpsValue = it }, valueRange = 1f..60f, steps = 58)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onChange(project.copy(fps = fpsValue.toInt().coerceIn(1, 60)))
                    showFps = false
                }) { Text("Aplicar") }
            },
            dismissButton = { TextButton(onClick = { showFps = false }) { Text("Cancelar") } }
        )
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Ajustes de animación") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Lienzo: ${project.canvasWidth} × ${project.canvasHeight}", fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf(Triple(1920, 1080, "16:9"), Triple(1080, 1080, "1:1"), Triple(1080, 1920, "9:16")).forEach { preset ->
                            FilterChip(
                                selected = project.canvasWidth == preset.first && project.canvasHeight == preset.second,
                                onClick = { onChange(project.copy(canvasWidth = preset.first, canvasHeight = preset.second)) },
                                label = { Text(preset.third, fontSize = 10.sp) }
                            )
                        }
                    }
                    Text("Zoom de cámara: ${(project.cameraZoom * 100).toInt()}%", fontSize = 11.sp)
                    Slider(value = project.cameraZoom, onValueChange = { onChange(project.copy(cameraZoom = it)) }, valueRange = 0.5f..2.5f)
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text("Cuadrícula", fontSize = 11.sp)
                        Spacer(Modifier.weight(1f))
                        Switch(checked = project.showGrid, onCheckedChange = { onChange(project.copy(showGrid = it)) })
                    }
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text("Onion skin", fontSize = 11.sp)
                        Spacer(Modifier.weight(1f))
                        Switch(checked = project.onionSkin, onCheckedChange = { onChange(project.copy(onionSkin = it)) })
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSettings = false }) { Text("Cerrar") } }
        )
    }
}
