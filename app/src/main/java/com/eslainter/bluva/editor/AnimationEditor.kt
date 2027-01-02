package com.eslainter.bluva.editor

import android.media.MediaPlayer
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.IntOffset
import com.eslainter.bluva.data.*
import com.eslainter.bluva.engine.AnimationPlaybackMode
import com.eslainter.bluva.engine.BluvaAnimationEngine
import com.eslainter.bluva.ui.*
import java.util.UUID

@Composable
fun AnimationEditor(
    project: AnimationProject,
    onChange: (AnimationProject) -> Unit,
    onBack: () -> Unit,
    desktopMode: Boolean,
    characterLibrary: CharacterLibrarySnapshot,
    canvasBackground: String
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
    var showTimelineWindow by remember(project.id) { mutableStateOf(true) }
    var showBrushWindow by remember(project.id) { mutableStateOf(false) }
    var showStudioFeatures by remember(project.id) { mutableStateOf(false) }
    var showCharacterPicker by remember(project.id) { mutableStateOf(false) }
    var expandedCanvas by remember(project.id) { mutableStateOf(false) }
    val context = LocalContext.current
    var customBrushPath by remember(project.id) {
        mutableStateOf(context.getSharedPreferences("bluva_preferences", android.content.Context.MODE_PRIVATE).getString("custom_brush_path", "") ?: "")
    }
    val scope = rememberCoroutineScope()
    val brushImageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                val directory = java.io.File(context.filesDir, "custom_brushes").apply { mkdirs() }
                val destination = java.io.File(directory, "brush_${System.currentTimeMillis()}.png")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    destination.outputStream().use { output -> input.copyTo(output) }
                } ?: error("No se pudo leer el PNG")
                customBrushPath = destination.absolutePath
                context.getSharedPreferences("bluva_preferences", android.content.Context.MODE_PRIVATE)
                    .edit().putString("custom_brush_path", customBrushPath).apply()
                Toast.makeText(context, "Pincel PNG importado", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, it.message ?: "No se pudo importar el pincel", Toast.LENGTH_LONG).show()
            }
        }
    }
    var audioPlayer by remember(project.id) { mutableStateOf<MediaPlayer?>(null) }
    var audioPlaying by remember(project.id) { mutableStateOf(false) }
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

    val audioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val audioName = uri.lastPathSegment?.substringAfterLast('/') ?: "Pista de audio"
            val durationMs = runCatching {
                android.media.MediaMetadataRetriever().let { retriever ->
                    try {
                        retriever.setDataSource(context, uri)
                        retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                            ?.toLongOrNull()?.coerceAtLeast(1L) ?: 60_000L
                    } finally {
                        retriever.release()
                    }
                }
            }.getOrDefault(60_000L)
            val clip = AudioClip(
                name = audioName,
                uri = uri.toString(),
                timelineStartMs = 0L,
                sourceStartMs = 0L,
                sourceEndMs = durationMs
            )
            publishProject(liveProject.copy(
                audioUri = uri.toString(),
                audioName = audioName,
                audioClips = AudioTimelineEngine.normalize(liveProject.audioClips + clip)
            ))
        }
    }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            val snapshot = liveProject
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching { AnimationExporter.exportPngSequence(context, snapshot, uri) }
                }
                result.onSuccess {
                    Toast.makeText(context, "Secuencia PNG exportada", Toast.LENGTH_LONG).show()
                }.onFailure {
                    Toast.makeText(context, it.message ?: "No se pudo exportar", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val spriteSheetLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) {
            val snapshot = liveProject
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching { AnimationExporter.exportSpriteSheet(context, snapshot, uri) }
                }
                result.onSuccess {
                    Toast.makeText(context, "Hoja de sprites exportada", Toast.LENGTH_LONG).show()
                }.onFailure {
                    Toast.makeText(context, it.message ?: "No se pudo exportar la hoja", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    LaunchedEffect(project.audioUri, project.audioVolume) {
        audioPlaying = false
        audioPlayer?.release()
        audioPlayer = null
        if (project.audioUri.isNotBlank()) {
            audioPlayer = runCatching {
                MediaPlayer.create(context, Uri.parse(project.audioUri))?.apply {
                    setVolume(project.audioVolume, project.audioVolume)
                }
            }.getOrNull()
        }
    }
    DisposableEffect(project.id) {
        onDispose {
            audioPlayer?.release()
            audioPlayer = null
        }
    }

    LaunchedEffect(playing, audioPlayer, project.audioOffsetMs) {
        val player = audioPlayer
        if (playing && player != null) {
            runCatching {
                if (player.isPlaying) player.pause()
                val offset = project.audioOffsetMs
                player.seekTo(offset.coerceAtLeast(0))
                if (offset < 0) delay(-offset.toLong())
                if (playing) player.start()
            }
        } else {
            runCatching { if (player?.isPlaying == true) player.pause() }
        }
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
            layer.copy(
                strokesByFrame = drawings,
                imagePathsByFrame = layer.imagePathsByFrame.toMutableList().apply {
                    while (size < frames.size) add(null)
                    if (size > frames.size) subList(frames.size, size).clear()
                }
            )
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

    LaunchedEffect(playing, project.fps, project.frames.size, project.playbackMode, project.playbackStartFrame) {
        if (playing && project.frames.size > 1) {
            val mode = when (project.playbackMode) {
                "ONCE" -> AnimationPlaybackMode.ONCE
                "PING_PONG" -> AnimationPlaybackMode.PING_PONG
                else -> AnimationPlaybackMode.LOOP
            }
            animationEngine.play(
                fps = project.fps,
                frameCount = project.frames.size,
                startFrame = project.playbackStartFrame.coerceIn(0, frames.lastIndex),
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

    fun commitStroke(targetFrameIndex: Int, targetLayerId: String, stroke: DrawingStroke) {
        val sourceLayers = liveProject.layers.ifEmpty { safeLayers }
        val activeLayer = sourceLayers.firstOrNull { it.id == targetLayerId } ?: return
        if (activeLayer.locked) return
        val frame = targetFrameIndex.coerceIn(0, liveProject.frames.lastIndex.coerceAtLeast(0))
        val drawings = activeLayer.strokesByFrame.toMutableList()
        while (drawings.size <= frame) drawings.add(emptyList())
        val existing = drawings[frame]
        if (targetFrameIndex == frameIndex && targetLayerId == selectedLayerId) {
            undoStack.add(existing)
            if (undoStack.size > 40) undoStack.removeAt(0)
            redoStack.clear()
        }
        drawings[frame] = existing + stroke
        val updatedLayers = sourceLayers.map { layer ->
            if (layer.id == targetLayerId) layer.copy(strokesByFrame = drawings) else layer
        }
        publishProject(liveProject.copy(layers = updatedLayers))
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
            layer.copy(strokesByFrame = drawings, imagePathsByFrame = layer.imagePathsByFrame.toMutableList().apply {
                val currentImage = getOrNull(frameIndex)
                add(insertAt, if (duplicate) currentImage else null)
            })
        }
        val shiftedCues = liveProject.lipSyncCues.mapKeys { (index, _) ->
            if (index >= insertAt) index + 1 else index
        }.toMutableMap()
        if (duplicate) {
            liveProject.lipSyncCues[frameIndex]?.let { shiftedCues[insertAt] = it }
        }
        publishProject(liveProject.copy(
            frames = newFrames,
            layers = newLayers,
            lipSyncCues = shiftedCues,
            playbackStartFrame = if (liveProject.playbackStartFrame >= insertAt) {
                liveProject.playbackStartFrame + 1
            } else liveProject.playbackStartFrame
        ))
        selectedFrame = insertAt
    }

    fun deleteFrame() {
        if (frames.size <= 1) return
        playing = false
        val newFrames = frames.toMutableList().apply { removeAt(frameIndex) }
        val newLayers = safeLayers.map { layer ->
            layer.copy(strokesByFrame = layer.strokesByFrame.toMutableList().apply {
                if (frameIndex in indices) removeAt(frameIndex)
            }, imagePathsByFrame = layer.imagePathsByFrame.toMutableList().apply { if (frameIndex in indices) removeAt(frameIndex) })
        }
        val shiftedCues = liveProject.lipSyncCues.mapNotNull { (index, cue) ->
            when {
                index == frameIndex -> null
                index > frameIndex -> (index - 1) to cue
                else -> index to cue
            }
        }.toMap()
        val adjustedPlaybackStart = when {
            liveProject.playbackStartFrame > frameIndex -> liveProject.playbackStartFrame - 1
            liveProject.playbackStartFrame == frameIndex -> frameIndex.coerceAtMost(newFrames.lastIndex)
            else -> liveProject.playbackStartFrame
        }
        publishProject(liveProject.copy(
            frames = newFrames,
            layers = newLayers,
            lipSyncCues = shiftedCues,
            playbackStartFrame = adjustedPlaybackStart
        ))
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
        if (desktopMode) {
            Box(Modifier.fillMaxSize()) {
                Column(if (expandedCanvas) Modifier.fillMaxSize() else Modifier.fillMaxSize().padding(6.dp)) {
                    if (!expandedCanvas) {
                    EditorTopBar(project, onBack, { showFps = true }, { showSettings = true }, playing, frameIndex, frames.size, { if (!playing) { selectedFrame = project.playbackStartFrame.coerceIn(0, frames.lastIndex); playing = true } else playing = false }, { selectedFrame = (frameIndex - 1).coerceAtLeast(0); playing = false }, { selectedFrame = (frameIndex + 1).coerceAtMost(frames.lastIndex); playing = false })
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        listOf("Lápiz", "Pincel", "Pincel PNG", "Borrador").forEach {
                            ToolButton(it, selectedTool == it) { selectedTool = it; publishProject(liveProject.copy(selectedTool = it)) }
                        }
                        ToolButton("Undo", false, ::undo)
                        ToolButton("Redo", false, ::redo)
                        Divider(Modifier.width(1.dp).height(24.dp), color = panel2)
                        TextButton(onClick = { showTimelineWindow = !showTimelineWindow }) { Text(if (showTimelineWindow) "Ocultar timeline" else "Timeline") }
                        TextButton(onClick = { showBrushWindow = !showBrushWindow }) { Text(if (showBrushWindow) "Ocultar pincel" else "Pincel") }
                        TextButton(onClick = { brushImageLauncher.launch(arrayOf("image/png")) }) { Text("Importar PNG") }
                        TextButton(onClick = { showStudioFeatures = true }) { Text("Producción") }
                        TextButton(onClick = { expandedCanvas = true }) { Text("Ampliar dibujo") }
                    }
                    }
                    DrawingCanvas(
                        modifier = if (expandedCanvas) Modifier.fillMaxSize() else Modifier.weight(1f).fillMaxWidth().padding(vertical = 5.dp),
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
                        stabilizer = project.stabilizer,
                        brushPreset = project.brushPreset,
                        cameraZoom = project.cameraZoom,
                        cameraOffsetX = project.cameraOffsetX,
                        cameraOffsetY = project.cameraOffsetY,
                        canvasWidth = project.canvasWidth,
                        canvasHeight = project.canvasHeight,
                        customBrushPath = customBrushPath,
                        backgroundColor = if (canvasBackground == "Negro") androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White,
                        showGrid = project.showGrid,
                        currentPoints = currentPoints,
                        onCommit = { frame, layer, stroke -> commitStroke(frame, layer, stroke) },
                        onCameraChange = { zoom, offsetX, offsetY -> publishProject(liveProject.copy(cameraZoom = zoom, cameraOffsetX = offsetX, cameraOffsetY = offsetY)) }
                    )
                }
                if (!expandedCanvas && showTimelineWindow) {
                    WorkspaceWindow("Timeline", IntOffset(18, 280), 520.dp, 320.dp, { showTimelineWindow = false }) {
                        Timeline(
                            project, safeLayers, currentLayer.id, frameIndex,
                            { selectedFrame = it; playing = false },
                            { selectedLayerId = it }, ::addLayer,
                            { addFrame(false) }, { addFrame(true) }, ::deleteFrame, ::changeExposure
               ,
                            currentLayer,
                            { updateSelectedLayer { layer -> layer.copy(name = it.take(28)) } },
                            { updateSelectedLayer { it.copy(visible = !it.visible) } },
                            { updateSelectedLayer { it.copy(locked = !it.locked) } },
                            { updateSelectedLayer { layer -> layer.copy(opacity = it) } },
                            { updateSelectedLayer { layer -> layer.copy(depth = it) } },
                            {
                                if (safeLayers.size > 1) {
                                    val remaining = safeLayers.filterNot { it.id == currentLayer.id }
                                    updateLayers(remaining)
                                    selectedLayerId = remaining.first().id
                                }
                            },
                            project.onionSkin,
                            project.onionPrevious,
                            project.onionNext,
                            project.onionOpacity,
                            { publishProject(liveProject.copy(onionSkin = it)) },
                            { publishProject(liveProject.copy(onionPrevious = it.coerceIn(0, 4))) },
                            { publishProject(liveProject.copy(onionNext = it.coerceIn(0, 4))) },
                            { publishProject(liveProject.copy(onionOpacity = it.coerceIn(0.05f, 0.8f))) },
                            { showCharacterPicker = true }
                        )
                    }
                }
                if (!expandedCanvas && showBrushWindow) {
                    WorkspaceWindow("Pincel y animación", IntOffset(560, 45), 250.dp, 520.dp, { showBrushWindow = false }) {
                        PropertiesPanel(
                            color = selectedColor,
                            onColor = { selectedColor = it; publishProject(liveProject.copy(selectedColor = it)) },
                            brushSize = brushSize,
                            onBrushSize = { brushSize = it; publishProject(liveProject.copy(brushSize = it)) },
                            stabilizer = project.stabilizer,
                            onStabilizer = { publishProject(liveProject.copy(stabilizer = it.coerceIn(0, 100))) },
                            onion = project.onionSkin,
                            onOnion = { publishProject(liveProject.copy(onionSkin = it)) },
                            onionPrevious = project.onionPrevious,
                            onionNext = project.onionNext,
                            onionOpacity = project.onionOpacity,
                            onOnionPrevious = { publishProject(liveProject.copy(onionPrevious = it)) },
                            onOnionNext = { publishProject(liveProject.copy(onionNext = it)) },
                            onOnionOpacity = { publishProject(liveProject.copy(onionOpacity = it)) },
                            fps = project.fps,
                            onFps = { showFps = true },
                            playing = playing,
                            onPlay = { if (!playing) { selectedFrame = project.playbackStartFrame.coerceIn(0, frames.lastIndex); playing = true } else playing = false },
                            onPrevious = { selectedFrame = (frameIndex - 1).coerceAtLeast(0) },
                            onNext = { selectedFrame = (frameIndex + 1).coerceAtMost(frames.lastIndex) },
                            cameraZoom = project.cameraZoom,
                            onCameraZoom = { publishProject(liveProject.copy(cameraZoom = it)) },
                            cameraOffsetX = project.cameraOffsetX,
                            onCameraOffsetX = { publishProject(liveProject.copy(cameraOffsetX = it)) },
                            cameraOffsetY = project.cameraOffsetY,
                            onCameraOffsetY = { publishProject(liveProject.copy(cameraOffsetY = it)) },
                            playbackMode = project.playbackMode,
                            onPlaybackMode = { publishProject(liveProject.copy(playbackMode = it)) },
                            showGrid = project.showGrid,
                            onShowGrid = { publishProject(liveProject.copy(showGrid = it)) }
                        )
                    }
                }
                if (expandedCanvas) {
                    androidx.compose.material3.FilledTonalButton(
                        onClick = { expandedCanvas = false },
                        modifier = Modifier.align(androidx.compose.ui.Alignment.TopEnd).padding(12.dp)
                    ) { Text("Restaurar paneles") }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(6.dp)) {
                EditorTopBar(project, onBack, { showFps = true }, { showSettings = true }, playing, frameIndex, frames.size, { if (!playing) { selectedFrame = project.playbackStartFrame.coerceIn(0, frames.lastIndex); playing = true } else playing = false }, { selectedFrame = (frameIndex - 1).coerceAtLeast(0); playing = false }, { selectedFrame = (frameIndex + 1).coerceAtMost(frames.lastIndex); playing = false })
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Lápiz", "Pincel", "Pincel PNG", "Marcador", "Borrador", "Línea", "Rectángulo", "Elipse").forEach {
                        ToolButton(it, selectedTool == it) { selectedTool = it; publishProject(liveProject.copy(selectedTool = it)) }
                    }
                    ToolButton("Undo", false, ::undo)
                    ToolButton("Redo", false, ::redo)
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    TextButton(onClick = { brushImageLauncher.launch(arrayOf("image/png")) }) { Text("Importar pincel PNG") }
                    TextButton(onClick = { showBrushWindow = !showBrushWindow }) { Text(if (showBrushWindow) "Ocultar pincel" else "Pincel") }
                    TextButton(onClick = { showTimelineWindow = !showTimelineWindow }) { Text(if (showTimelineWindow) "Ocultar timeline" else "Timeline") }
                    TextButton(onClick = { showStudioFeatures = true }) { Text("Producción") }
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
                    stabilizer = project.stabilizer,
                    brushPreset = project.brushPreset,
                    cameraZoom = project.cameraZoom,
                    cameraOffsetX = project.cameraOffsetX,
                    cameraOffsetY = project.cameraOffsetY,
                    canvasWidth = project.canvasWidth,
                    canvasHeight = project.canvasHeight,
                    customBrushPath = customBrushPath,
                    backgroundColor = if (canvasBackground == "Negro") androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White,
                    showGrid = project.showGrid,
                    currentPoints = currentPoints,
                    onCommit = { frame, layer, stroke -> commitStroke(frame, layer, stroke) },
                    onCameraChange = { zoom, offsetX, offsetY -> publishProject(liveProject.copy(cameraZoom = zoom, cameraOffsetX = offsetX, cameraOffsetY = offsetY)) }
                )
                if (showBrushWindow) {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text("Pincel ${brushSize.toInt()}", color = textMain, fontSize = 9.sp)
                        Slider(value = brushSize, onValueChange = { brushSize = it; publishProject(liveProject.copy(brushSize = it)) }, valueRange = 0.5f..60f, modifier = Modifier.weight(1f))
                        Text("Estab. ${project.stabilizer}%", color = textMain, fontSize = 9.sp)
                        Slider(value = project.stabilizer.toFloat(), onValueChange = { publishProject(liveProject.copy(stabilizer = it.toInt())) }, valueRange = 0f..100f, modifier = Modifier.weight(1f))
                        TextButton(onClick = { showSettings = true }, contentPadding = PaddingValues(2.dp)) { Text("Ajustes", fontSize = 10.sp) }
                        TextButton(onClick = { showFps = true }, contentPadding = PaddingValues(2.dp)) { Text("${project.fps} FPS", fontSize = 10.sp) }
                        TextButton(onClick = { if (!playing) { selectedFrame = project.playbackStartFrame.coerceIn(0, frames.lastIndex); playing = true } else playing = false }, contentPadding = PaddingValues(2.dp)) { Text(if (playing) "Pausa" else "Play", fontSize = 10.sp) }
                    }
                    ColorPalette(selectedColor) { selectedColor = it; publishProject(liveProject.copy(selectedColor = it)) }
                }
                if (showTimelineWindow) {
                    Timeline(
                        project, safeLayers, currentLayer.id, frameIndex,
                        { selectedFrame = it; playing = false },
                        { selectedLayerId = it }, ::addLayer,
                        { addFrame(false) }, { addFrame(true) }, ::deleteFrame, ::changeExposure
           ,
                        currentLayer,
                        { updateSelectedLayer { layer -> layer.copy(name = it.take(28)) } },
                        { updateSelectedLayer { it.copy(visible = !it.visible) } },
                        { updateSelectedLayer { it.copy(locked = !it.locked) } },
                        { updateSelectedLayer { layer -> layer.copy(opacity = it) } },
                        { updateSelectedLayer { layer -> layer.copy(depth = it) } },
                        {
                            if (safeLayers.size > 1) {
                                val remaining = safeLayers.filterNot { it.id == currentLayer.id }
                                updateLayers(remaining)
                                selectedLayerId = remaining.first().id
                            }
                        },
                            project.onionSkin,
                            project.onionPrevious,
                            project.onionNext,
                            project.onionOpacity,
                            { publishProject(liveProject.copy(onionSkin = it)) },
                            { publishProject(liveProject.copy(onionPrevious = it.coerceIn(0, 4))) },
                            { publishProject(liveProject.copy(onionNext = it.coerceIn(0, 4))) },
                            { publishProject(liveProject.copy(onionOpacity = it.coerceIn(0.05f, 0.8f))) },
                            { showCharacterPicker = true }
                        )
                }
            }
        }
    }
    if (showStudioFeatures) {
        StudioFeaturesDialog(
            project = liveProject,
            selectedFrame = frameIndex,
            onProjectChange = { updated ->
                brushSize = updated.brushSize
                publishProject(updated)
            },
            onChooseAudio = { audioLauncher.launch(arrayOf("audio/*")) },
            onToggleAudioPreview = {
                runCatching {
                    val player = audioPlayer
                    if (player != null) {
                        if (player.isPlaying) {
                            player.pause()
                            audioPlaying = false
                        } else {
                            player.start()
                            audioPlaying = true
                        }
                    }
                }.onFailure {
                    Toast.makeText(context, "No se pudo reproducir el audio", Toast.LENGTH_SHORT).show()
                }
            },
            audioPlaying = audioPlaying,
            onExportSequence = {
                exportLauncher.launch("${liveProject.name}_frames.zip")
            },
            onExportSpriteSheet = {
                spriteSheetLauncher.launch("${liveProject.name}_spritesheet.png")
            },
            onClose = { showStudioFeatures = false }
        )
    }

    if (showCharacterPicker) {
        CharacterPickerDialog(
            snapshot = characterLibrary,
            onInsert = { asset ->
                runCatching {
                    if (asset.strokes.isNotEmpty()) {
                        updateCurrentStrokes(asset.strokes.toList())
                    } else {
                        val projectPath = CharacterLibraryStorage.copyAssetToProject(context, asset, liveProject.id)
                        val source = liveProject.layers.ifEmpty { safeLayers }
                        val updatedLayers = source.map { layer ->
                            if (layer.id == selectedLayerId) {
                                val images = layer.imagePathsByFrame.toMutableList()
                                while (images.size <= frameIndex) images.add(null)
                                images[frameIndex] = projectPath
                                layer.copy(imagePathsByFrame = images)
                            } else layer
                        }
                        publishProject(liveProject.copy(layers = updatedLayers))
                    }
                }.onSuccess {
                    showCharacterPicker = false
                }.onFailure {
                    Toast.makeText(context, it.message ?: "Este archivo no se puede insertar como dibujo todavía", Toast.LENGTH_LONG).show()
                }
            },
            onClose = { showCharacterPicker = false }
        )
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
                    Text("Zoom de cámara: ${(project.cameraZoom * 100).toInt()}%", fontSize = 11.sp)
                    Text("Inicio de reproducción", fontSize = 11.sp, color = textMain)
                    Text("Fotograma ${project.playbackStartFrame.coerceIn(0, frames.lastIndex) + 1} de ${frames.size}", fontSize = 10.sp, color = accent)
                    Slider(
                        value = project.playbackStartFrame.coerceIn(0, frames.lastIndex).toFloat(),
                        onValueChange = { publishProject(liveProject.copy(playbackStartFrame = it.toInt().coerceIn(0, frames.lastIndex))) },
                        valueRange = 0f..frames.lastIndex.coerceAtLeast(1).toFloat(),
                        steps = (frames.size - 2).coerceAtLeast(0),
                        enabled = frames.size > 1
                    )
                    TextButton(onClick = { publishProject(liveProject.copy(playbackStartFrame = frameIndex)) }, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
                        Text("Usar fotograma seleccionado", fontSize = 10.sp)
                    }
                    Slider(value = project.cameraZoom, onValueChange = { publishProject(liveProject.copy(cameraZoom = it)) }, valueRange = 0.5f..2.5f)
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text("Cuadrícula", fontSize = 11.sp)
                        Spacer(Modifier.weight(1f))
                        Switch(checked = project.showGrid, onCheckedChange = { publishProject(liveProject.copy(showGrid = it)) })
                    }
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text("Onion skin", fontSize = 11.sp)
                        Spacer(Modifier.weight(1f))
                        Switch(checked = project.onionSkin, onCheckedChange = { publishProject(liveProject.copy(onionSkin = it)) })
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSettings = false }) { Text("Cerrar") } }
        )
    }
}
