package com.eslainter.bluva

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
import androidx.compose.runtime.withFrameNanos
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BluvaApp() }
    }
}

private val bg = Color(0xFF10151E)
private val panel = Color(0xFF1A2330)
private val panel2 = Color(0xFF222E3D)
private val accent = Color(0xFF83BDF2)
private val textMain = Color(0xFFE8F0F8)
private val palette = listOf(
    0xFF202020.toInt(),
    0xFF2585D1.toInt(),
    0xFFE34D59.toInt(),
    0xFF42A875.toInt(),
    0xFFFFB347.toInt(),
    0xFF9B72CF.toInt(),
    0xFFFFFFFF.toInt()
)

data class DrawingPoint(val x: Float, val y: Float)

data class DrawingStroke(
    val points: List<DrawingPoint>,
    val color: Int,
    val width: Float,
    val isEraser: Boolean = false
)

data class AnimationFrame(
    val strokes: List<DrawingStroke> = emptyList()
)

data class AnimationProject(
    val id: String,
    val name: String,
    val fps: Int = 12,
    val frames: List<AnimationFrame> = listOf(AnimationFrame()),
    val brushSize: Float = 5f,
    val selectedColor: Int = 0xFF2585D1.toInt(),
    val selectedTool: String = "Lápiz",
    val onionSkin: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

object ProjectStorage {
    private fun folder(context: android.content.Context) =
        File(context.filesDir, "bluva_projects").apply { mkdirs() }

    fun save(context: android.content.Context, project: AnimationProject) {
        val json = JSONObject().apply {
            put("id", project.id)
            put("name", project.name)
            put("fps", project.fps.coerceIn(1, 60))
            put("brushSize", project.brushSize.coerceIn(1f, 35f))
            put("selectedColor", project.selectedColor)
            put("selectedTool", project.selectedTool)
            put("onionSkin", project.onionSkin)
            put("updatedAt", project.updatedAt)
            put("frames", JSONArray().apply {
                project.frames.forEach { frame ->
                    put(JSONObject().apply {
                        put("strokes", JSONArray().apply {
                            frame.strokes.forEach { stroke ->
                                put(JSONObject().apply {
                                    put("color", stroke.color)
                                    put("width", stroke.width)
                                    put("isEraser", stroke.isEraser)
                                    put("points", JSONArray().apply {
                                        stroke.points.forEach { point ->
                                            put(JSONObject().apply {
                                                put("x", point.x)
                                                put("y", point.y)
                                            })
                                        }
                                    })
                                })
                            }
                        })
                    })
                }
            })
        }
        val destination = File(folder(context), "${project.id}.json")
        val temporary = File(folder(context), "${project.id}.tmp")
        temporary.writeText(json.toString())
        if (!temporary.renameTo(destination)) {
            destination.writeText(temporary.readText())
            temporary.delete()
        }
    }

    fun loadAll(context: android.content.Context): List<AnimationProject> {
        return folder(context).listFiles()
            ?.filter { it.extension == "json" }
            ?.mapNotNull { file ->
                try {
                    val json = JSONObject(file.readText())
                    val framesJson = json.optJSONArray("frames") ?: JSONArray()
                    val frames = mutableListOf<AnimationFrame>()

                    for (i in 0 until framesJson.length()) {
                        val strokesJson = framesJson.getJSONObject(i)
                            .optJSONArray("strokes") ?: JSONArray()
                        val strokes = mutableListOf<DrawingStroke>()

                        for (j in 0 until strokesJson.length()) {
                            val strokeJson = strokesJson.getJSONObject(j)
                            val pointsJson = strokeJson.optJSONArray("points")
                                ?: JSONArray()
                            val points = mutableListOf<DrawingPoint>()

                            for (k in 0 until pointsJson.length()) {
                                val p = pointsJson.getJSONObject(k)
                                points.add(
                                    DrawingPoint(
                                        p.optDouble("x").toFloat(),
                                        p.optDouble("y").toFloat()
                                    )
                                )
                            }

                            strokes.add(
                                DrawingStroke(
                                    points,
                                    strokeJson.optInt("color", 0xFF2585D1.toInt()),
                                    strokeJson.optDouble("width", 5.0).toFloat(),
                                    strokeJson.optBoolean("isEraser", false)
                                )
                            )
                        }
                        frames.add(AnimationFrame(strokes))
                    }

                    AnimationProject(
                        id = json.getString("id"),
                        name = json.optString("name", "Proyecto"),
                        fps = json.optInt("fps", 12).coerceIn(1, 60),
                        frames = frames.ifEmpty { listOf(AnimationFrame()) },
                        brushSize = json.optDouble("brushSize", 5.0).toFloat().coerceIn(1f, 35f),
                        selectedColor = json.optInt("selectedColor", 0xFF2585D1.toInt()),
                        selectedTool = json.optString("selectedTool", "Lápiz")
                            .takeIf { it in listOf("Lápiz", "Pincel", "Marcador", "Borrador", "Línea") } ?: "Lápiz",
                        onionSkin = json.optBoolean("onionSkin", true),
                        updatedAt = json.optLong("updatedAt")
                    )
                } catch (_: Exception) {
                    null
                }
            } ?: emptyList()
    }

    fun delete(context: android.content.Context, project: AnimationProject) {
        File(folder(context), "${project.id}.json").delete()
    }
}

@Composable
fun BluvaApp() {
    val context = LocalContext.current
    val projects = remember {
        mutableStateListOf<AnimationProject>().apply {
            addAll(ProjectStorage.loadAll(context))
        }
    }
    var active by remember { mutableStateOf<AnimationProject?>(null) }

    fun save(project: AnimationProject) {
        val updated = project.copy(updatedAt = System.currentTimeMillis())
        ProjectStorage.save(context, updated)
        val index = projects.indexOfFirst { it.id == updated.id }
        if (index >= 0) projects[index] = updated else projects.add(updated)
        active = updated
    }

    MaterialTheme {
        Surface(Modifier.fillMaxSize(), color = bg) {
            if (active == null) {
                ProjectHome(
                    projects = projects,
                    onCreate = { name, fps ->
                        save(
                            AnimationProject(
                                UUID.randomUUID().toString(),
                                name,
                                fps = fps
                            )
                        )
                    },
                    onOpen = { active = it },
                    onDelete = {
                        ProjectStorage.delete(context, it)
                        projects.remove(it)
                    }
                )
            } else {
                AnimationEditor(
                    project = active!!,
                    onChange = { save(it) },
                    onBack = { active = null }
                )
            }
        }
    }
}

@Composable
fun ProjectHome(
    projects: List<AnimationProject>,
    onCreate: (String, Int) -> Unit,
    onOpen: (AnimationProject) -> Unit,
    onDelete: (AnimationProject) -> Unit
) {
    val context = LocalContext.current
    var defaultFps by remember {
        mutableIntStateOf(
            context.getSharedPreferences("bluva_settings", android.content.Context.MODE_PRIVATE)
                .getInt("default_fps", 12).coerceIn(1, 60)
        )
    }
    var showCreate by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var selectedSection by remember { mutableStateOf("Inicio") }
    var deleteTarget by remember { mutableStateOf<AnimationProject?>(null) }

    val filtered = projects.filter {
        it.name.contains(query, ignoreCase = true)
    }
    val featured = filtered.firstOrNull()
    val visibleProjects = if (selectedSection == "Inicio") filtered.drop(1) else filtered

    Row(
        Modifier.fillMaxSize().background(Color(0xFF0D121B))
    ) {
        Column(
            Modifier.width(190.dp).fillMaxHeight()
                .background(Color(0xFF121B28))
                .padding(horizontal = 14.dp, vertical = 22.dp)
        ) {
            Text("BLUVA", color = accent, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
            Text("ANIMATION STUDIO", color = Color(0xFF78899D), fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(34.dp))
            Text("WORKSPACE", color = Color(0xFF63758A), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            listOf("Inicio", "Biblioteca", "Proyectos", "Preferencias").forEach { section ->
                val active = selectedSection == section
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp))
                        .background(if (active) Color(0xFF20364D) else Color.Transparent)
                        .clickable { selectedSection = section }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Text(
                        section,
                        color = if (active) accent else Color(0xFFB4C0CE),
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                    )
                }
                Spacer(Modifier.height(4.dp))
            }
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1A2736)).padding(12.dp)
            ) {
                Column {
                    Text("BLUVA 0.0.6", color = Color(0xFF9CB1C7), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("2D animation workspace", color = Color(0xFF65788D), fontSize = 9.sp)
                }
            }
        }

        Column(
            Modifier.weight(1f).fillMaxHeight().padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        when (selectedSection) {
                            "Biblioteca" -> "Biblioteca"
                            "Proyectos" -> "Tus proyectos"
                            "Preferencias" -> "Preferencias"
                            else -> "Tu espacio creativo"
                        },
                        color = Color(0xFFE8F0F8), fontSize = 24.sp, fontWeight = FontWeight.Bold
                    )
                    Text("Organiza tus ideas y continúa animando.", color = Color(0xFF8292A5), fontSize = 12.sp)
                }
                Button(
                    onClick = { showCreate = true },
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    contentPadding = PaddingValues(horizontal = 17.dp, vertical = 11.dp)
                ) {
                    Text("+ Nuevo proyecto", color = Color(0xFF101923), fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(20.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Buscar proyectos...", color = Color(0xFF708196)) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color(0xFFE8F0F8),
                    unfocusedTextColor = Color(0xFFE8F0F8),
                    focusedBorderColor = accent,
                    unfocusedBorderColor = Color(0xFF2A394A),
                    cursorColor = accent
                )
            )

            Spacer(Modifier.height(22.dp))
            if (selectedSection == "Preferencias") {
                Column(
                    Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF172231)).padding(22.dp)
                ) {
                    Text("Preferencias generales", color = Color(0xFFE8F0F8), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("Ajustes predeterminados para tus nuevos proyectos.", color = Color(0xFF91A1B4), fontSize = 13.sp)
                    Spacer(Modifier.height(26.dp))
                    Text("Velocidad predeterminada", color = Color(0xFFE8F0F8), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("$defaultFps FPS", color = accent, fontSize = 13.sp)
                    Slider(
                        value = defaultFps.toFloat(),
                        onValueChange = {
                            defaultFps = it.toInt().coerceIn(1, 60)
                            context.getSharedPreferences("bluva_settings", android.content.Context.MODE_PRIVATE)
                                .edit().putInt("default_fps", defaultFps).apply()
                        },
                        valueRange = 1f..60f,
                        steps = 58
                    )
                    Spacer(Modifier.height(14.dp))
                    Text("Guardado", color = Color(0xFFE8F0F8), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("Bluva guarda los cambios de dibujo automáticamente al confirmar cada trazo.", color = Color(0xFF91A1B4), fontSize = 12.sp)
                    Spacer(Modifier.height(22.dp))
                    OutlinedButton(onClick = {
                        defaultFps = 12
                        context.getSharedPreferences("bluva_settings", android.content.Context.MODE_PRIVATE)
                            .edit().putInt("default_fps", 12).apply()
                    }) {
                        Text("Restablecer FPS")
                    }
                }
            } else if (filtered.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                        Text(if (query.isBlank()) "Todavía no hay proyectos" else "No se encontraron proyectos", color = Color(0xFFE8F0F8), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Text("Crea un proyecto para comenzar a animar.", color = Color(0xFF8191A4), fontSize = 12.sp)
                        Spacer(Modifier.height(14.dp))
                        Button(onClick = { showCreate = true }, colors = ButtonDefaults.buttonColors(containerColor = accent)) {
                            Text("Crear proyecto", color = Color(0xFF101923))
                        }
                    }
                }
            } else {
                if (selectedSection == "Inicio" && featured != null && query.isBlank()) {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
                            .background(Color(0xFF172638)).clickable { onOpen(featured) }.padding(20.dp)
                    ) {
                        Text("CONTINUAR TRABAJANDO", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        Text(featured.name, color = Color(0xFFF0F5FA), fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        Text("${featured.frames.size} fotogramas  •  ${featured.fps} FPS", color = Color(0xFF9AAABD), fontSize = 12.sp)
                        Spacer(Modifier.height(15.dp))
                        Text("Abrir proyecto  →", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(Modifier.height(18.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(if (selectedSection == "Biblioteca") "Biblioteca de proyectos" else "Proyectos recientes", color = Color(0xFFE8F0F8), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("${filtered.size} proyectos", color = Color(0xFF8292A5), fontSize = 11.sp)
                }
                Spacer(Modifier.height(12.dp))
                val cards = if (selectedSection == "Inicio" && query.isBlank()) visibleProjects else filtered
                if (cards.isEmpty()) {
                    Text("Tu proyecto destacado aparece arriba.", color = Color(0xFF7F90A4), fontSize = 12.sp)
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 190.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 22.dp),
                        horizontalArrangement = Arrangement.spacedBy(13.dp),
                        verticalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        items(cards, key = { it.id }) { project ->
                            Column(
                                Modifier.clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF172231))
                                    .clickable { onOpen(project) }
                                    .padding(11.dp)
                            ) {
                                Box(
                                    Modifier.fillMaxWidth().height(105.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF223449)),
                                    contentAlignment = androidx.compose.ui.Alignment.Center
                                ) {
                                    Text("BLUVA", color = Color(0xFF6688A8), fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                Spacer(Modifier.height(11.dp))
                                Text(project.name, color = Color(0xFFE8F0F8), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Spacer(Modifier.height(3.dp))
                                Text("${project.frames.size} frames  •  ${project.fps} FPS", color = Color(0xFF8292A5), fontSize = 11.sp)
                                TextButton(onClick = { deleteTarget = project }) {
                                    Text("Eliminar", color = Color(0xFFFF9292), fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Nuevo proyecto") },
            text = {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre") }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        onCreate(name.trim(), defaultFps)
                        name = ""
                        showCreate = false
                    }
                }) { Text("Crear") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancelar") } }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Eliminar proyecto") },
            text = { Text("¿Eliminar ${target.name}?") },
            confirmButton = {
                TextButton(onClick = { onDelete(target); deleteTarget = null }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancelar") } }
        )
    }
}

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

@Composable
fun EditorTopBar(project: AnimationProject, onBack: () -> Unit, onFps: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(42.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 8.dp)) {
            Text("← Proyectos")
        }
        Text(project.name, color = textMain, fontWeight = FontWeight.SemiBold)
        TextButton(onClick = onFps, contentPadding = PaddingValues(horizontal = 8.dp)) {
            Text("${project.fps} FPS", color = accent)
        }
    }
}

@Composable
fun ToolRail(
    selectedTool: String,
    onTool: (String) -> Unit,
    onUndo: () -> Unit
) {
    Column(
        Modifier.width(62.dp).fillMaxHeight()
            .clip(RoundedCornerShape(10.dp))
            .background(panel)
            .padding(5.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        listOf("Lápiz", "Pincel", "Marcador", "Borrador", "Línea").forEach {
            ToolButton(it, selectedTool == it) { onTool(it) }
        }
        Divider(color = panel2)
        ToolButton("Deshacer", false, onUndo)
    }
}

@Composable
fun ToolButton(name: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(if (selected) Color(0xFF315D86) else panel2)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 9.dp),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        Text(
            name,
            color = if (selected) Color.White else textMain,
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}

@Composable
fun DrawingCanvas(
    modifier: Modifier,
    frame: AnimationFrame,
    previous: AnimationFrame?,
    next: AnimationFrame?,
    onion: Boolean,
    tool: String,
    color: Int,
    size: Float,
    currentPoints: MutableList<DrawingPoint>,
    onCommit: (DrawingStroke) -> Unit
) {
    Canvas(
        modifier.clip(RoundedCornerShape(7.dp))
            .background(Color.White)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .pointerInput(tool, color, size) {
                detectDragGestures(
                    onDragStart = { offset ->
                        currentPoints.clear()
                        currentPoints.add(DrawingPoint(offset.x, offset.y))
                    },
                    onDrag = { change, _ ->
                        currentPoints.add(
                            DrawingPoint(change.position.x, change.position.y)
                        )
                        change.consume()
                    },
                    onDragEnd = {
                        if (currentPoints.isNotEmpty()) {
                            val strokeColor = Color(color).copy(
                                alpha = if (tool == "Marcador") 0.45f else 1f
                            ).toArgbCompat()
                            val strokeWidth = when (tool) {
                                "Borrador" -> size * 3f
                                "Pincel" -> size * 1.8f
                                "Marcador" -> size * 2.5f
                                else -> size
                            }
                            val committedPoints = if (tool == "Línea" && currentPoints.size > 1) {
                                listOf(currentPoints.first(), currentPoints.last())
                            } else {
                                currentPoints.toList()
                            }
                            onCommit(
                                DrawingStroke(
                                    committedPoints,
                                    strokeColor,
                                    strokeWidth,
                                    isEraser = tool == "Borrador"
                                )
                            )
                        }
                        currentPoints.clear()
                    },
                    onDragCancel = { currentPoints.clear() }
                )
            }
    ) {
        fun drawOne(stroke: DrawingStroke, tint: Color? = null) {
            if (stroke.points.isEmpty()) return
            val paint = tint ?: Color(stroke.color)
            if (stroke.points.size == 1) {
                drawCircle(
                    paint,
                    stroke.width / 2,
                    Offset(stroke.points[0].x, stroke.points[0].y),
                    blendMode = if (stroke.isEraser) BlendMode.Clear else BlendMode.SrcOver
                )
            } else {
                val path = Path().apply {
                    moveTo(stroke.points.first().x, stroke.points.first().y)
                    stroke.points.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(
                    path,
                    paint,
                    style = Stroke(
                        width = stroke.width,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    ),
                    blendMode = if (stroke.isEraser) BlendMode.Clear else BlendMode.SrcOver
                )
            }
        }

        if (onion) {
            previous?.strokes?.forEach {
                drawOne(it, Color(0x66F05B70))
            }
            next?.strokes?.forEach {
                drawOne(it, Color(0x6654B98A))
            }
        }

        frame.strokes.forEach { drawOne(it) }

        if (currentPoints.isNotEmpty()) {
            drawOne(
                DrawingStroke(
                    currentPoints.toList(),
                    color,
                    size,
                    isEraser = tool == "Borrador"
                )
            )
        }
    }
}

private fun Color.toArgbCompat(): Int {
    return android.graphics.Color.argb(
        (alpha * 255).toInt(),
        (red * 255).toInt(),
        (green * 255).toInt(),
        (blue * 255).toInt()
    )
}

@Composable
fun ColorPalette(selected: Int, onColor: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        palette.forEach { color ->
            Box(
                Modifier
                    .size(27.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(color))
                    .clickable { onColor(color) }
                    .padding(2.dp)
            ) {
                if (selected == color) {
                    Box(
                        Modifier.fillMaxSize()
                            .clip(RoundedCornerShape(50))
                            .background(Color.Transparent)
                    )
                }
            }
        }
    }
}

@Composable
fun PropertiesPanel(
    color: Int,
    onColor: (Int) -> Unit,
    size: Float,
    onSize: (Float) -> Unit,
    onion: Boolean,
    onOnion: (Boolean) -> Unit,
    fps: Int,
    onFps: () -> Unit,
    playing: Boolean,
    onPlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Column(
        Modifier.width(178.dp).fillMaxHeight()
            .clip(RoundedCornerShape(10.dp))
            .background(panel)
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("PROPIEDADES", color = Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text("Color", color = textMain, fontSize = 12.sp)
        ColorPalette(color, onColor)
        Divider(color = panel2)
        Text("Tamaño: ${size.toInt()} px", color = textMain, fontSize = 12.sp)
        Slider(value = size, onValueChange = onSize, valueRange = 1f..35f)
        Divider(color = panel2)
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text("Onion skin", color = textMain, fontSize = 11.sp)
            Spacer(Modifier.weight(1f))
            Switch(checked = onion, onCheckedChange = onOnion)
        }
        Divider(color = panel2)
        TextButton(onClick = onFps) { Text("$fps FPS") }
        Button(
            onClick = onPlay,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = accent)
        ) {
            Text(if (playing) "Pausar" else "Reproducir", color = bg)
        }
        OutlinedButton(onClick = onPrevious, modifier = Modifier.fillMaxWidth()) {
            Text("Anterior")
        }
        OutlinedButton(onClick = onNext, modifier = Modifier.fillMaxWidth()) {
            Text("Siguiente")
        }
    }
}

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