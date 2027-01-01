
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BluvaApp()
        }
    }
}

// MODELOS

data class DrawingPoint(
    val x: Float,
    val y: Float
)

data class DrawingStroke(
    val points: List<DrawingPoint>,
    val color: Int,
    val width: Float
)

data class AnimationFrame(
    val strokes: List<DrawingStroke> = emptyList()
)

data class AnimationProject(
    val id: String,
    val name: String,
    val fps: Int = 12,
    val frames: List<AnimationFrame> = listOf(AnimationFrame()),
    val updatedAt: Long = System.currentTimeMillis()
)

// ALMACENAMIENTO LOCAL

object ProjectStorage {

    private fun projectFolder(context: android.content.Context): File {
        return File(context.filesDir, "bluva_projects").apply {
            mkdirs()
        }
    }

    fun save(
        context: android.content.Context,
        project: AnimationProject
    ) {
        val json = JSONObject().apply {
            put("id", project.id)
            put("name", project.name)
            put("fps", project.fps)
            put("updatedAt", project.updatedAt)

            put("frames", JSONArray().apply {
                project.frames.forEach { frame ->
                    put(JSONObject().apply {
                        put("strokes", JSONArray().apply {
                            frame.strokes.forEach { stroke ->
                                put(JSONObject().apply {
                                    put("color", stroke.color)
                                    put("width", stroke.width)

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

        File(
            projectFolder(context),
            "${project.id}.json"
        ).writeText(json.toString())
    }

    fun loadAll(context: android.content.Context): List<AnimationProject> {
        return projectFolder(context)
            .listFiles()
            ?.filter { it.extension == "json" }
            ?.mapNotNull { file ->
                try {
                    val json = JSONObject(file.readText())

                    val framesJson = json.optJSONArray("frames")
                        ?: JSONArray()

                    val frames = mutableListOf<AnimationFrame>()

                    for (i in 0 until framesJson.length()) {
                        val frameJson = framesJson.getJSONObject(i)
                        val strokesJson =
                            frameJson.optJSONArray("strokes") ?: JSONArray()

                        val strokes = mutableListOf<DrawingStroke>()

                        for (j in 0 until strokesJson.length()) {
                            val strokeJson = strokesJson.getJSONObject(j)
                            val pointsJson =
                                strokeJson.optJSONArray("points") ?: JSONArray()

                            val points = mutableListOf<DrawingPoint>()

                            for (k in 0 until pointsJson.length()) {
                                val point = pointsJson.getJSONObject(k)

                                points.add(
                                    DrawingPoint(
                                        x = point.optDouble("x").toFloat(),
                                        y = point.optDouble("y").toFloat()
                                    )
                                )
                            }

                            strokes.add(
                                DrawingStroke(
                                    points = points,
                                    color = strokeJson.optInt(
                                        "color",
                                        0xFF2585D1.toInt()
                                    ),
                                    width = strokeJson.optDouble(
                                        "width",
                                        5.0
                                    ).toFloat()
                                )
                            )
                        }

                        frames.add(AnimationFrame(strokes))
                    }

                    AnimationProject(
                        id = json.getString("id"),
                        name = json.optString("name", "Proyecto"),
                        fps = json.optInt("fps", 12),
                        frames = frames.ifEmpty {
                            listOf(AnimationFrame())
                        },
                        updatedAt = json.optLong("updatedAt")
                    )
                } catch (_: Exception) {
                    null
                }
            }
            ?: emptyList()
    }

    fun delete(
        context: android.content.Context,
        project: AnimationProject
    ) {
        File(
            projectFolder(context),
            "${project.id}.json"
        ).delete()
    }
}

// APLICACIÓN

@Composable
fun BluvaApp() {
    val context = LocalContext.current

    val projects = remember {
        mutableStateListOf<AnimationProject>().apply {
            addAll(ProjectStorage.loadAll(context))
        }
    }

    var activeProject by remember {
        mutableStateOf<AnimationProject?>(null)
    }

    fun saveProject(project: AnimationProject) {
        val updated = project.copy(
            updatedAt = System.currentTimeMillis()
        )

        ProjectStorage.save(context, updated)

        val index = projects.indexOfFirst {
            it.id == updated.id
        }

        if (index >= 0) {
            projects[index] = updated
        } else {
            projects.add(updated)
        }

        activeProject = updated
    }

    MaterialTheme {
        if (activeProject == null) {
            ProjectHome(
                projects = projects,
                onCreate = { name ->
                    val project = AnimationProject(
                        id = UUID.randomUUID().toString(),
                        name = name
                    )

                    saveProject(project)
                },
                onOpen = {
                    activeProject = it
                },
                onDelete = {
                    ProjectStorage.delete(context, it)
                    projects.remove(it)
                }
            )
        } else {
            AnimationEditor(
                project = activeProject!!,
                onChange = { saveProject(it) },
                onBack = {
                    activeProject?.let {
                        ProjectStorage.save(context, it)
                    }
                    activeProject = null
                }
            )
        }
    }
}

// PANTALLA DE PROYECTOS

@Composable
fun ProjectHome(
    projects: List<AnimationProject>,
    onCreate: (String) -> Unit,
    onOpen: (AnimationProject) -> Unit,
    onDelete: (AnimationProject) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    var projectName by remember { mutableStateOf("") }
    var deleteTarget by remember {
        mutableStateOf<AnimationProject?>(null)
    }

    val dark = Color(0xFF111827)
    val panel = Color(0xFF1D2939)
    val blue = Color(0xFF79B9F2)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(dark)
            .padding(20.dp)
    ) {
        Spacer(Modifier.height(20.dp))

        Text(
            "BLUVA",
            color = Color(0xFFB9DEFF),
            style = MaterialTheme.typography.displaySmall
        )

        Text(
            "2D ANIMATION STUDIO",
            color = Color.LightGray,
            style = MaterialTheme.typography.labelMedium
        )

        Spacer(Modifier.height(35.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    "Mis proyectos",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineSmall
                )

                Text(
                    "${projects.size} proyectos",
                    color = Color.Gray
                )
            }

            Button(
                onClick = { showDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = blue
                )
            ) {
                Text("+ Crear")
            }
        }

        Spacer(Modifier.height(20.dp))

        if (projects.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    "Todavía no tienes proyectos.",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    "Crea tu primer proyecto para comenzar a animar.",
                    color = Color.Gray
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(
                    items = projects,
                    key = { it.id }
                ) { project ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(panel)
                            .clickable {
                                onOpen(project)
                            }
                            .padding(15.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                project.name,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium
                            )

                            Spacer(Modifier.height(5.dp))

                            Text(
                                "${project.frames.size} fotogramas • ${project.fps} FPS",
                                color = Color.LightGray,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        TextButton(
                            onClick = {
                                deleteTarget = project
                            }
                        ) {
                            Text(
                                "Eliminar",
                                color = Color(0xFFFF8B8B)
                            )
                        }
                    }
                }
            }
        }

        Text(
            "BLUVA • ANIMATION WORKSPACE",
            color = Color.Gray,
            style = MaterialTheme.typography.labelSmall
        )
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = {
                showDialog = false
            },
            title = {
                Text("Nuevo proyecto")
            },
            text = {
                OutlinedTextField(
                    value = projectName,
                    onValueChange = {
                        projectName = it
                    },
                    label = {
                        Text("Nombre del proyecto")
                    },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (projectName.isNotBlank()) {
                            onCreate(projectName.trim())
                            projectName = ""
                            showDialog = false
                        }
                    }
                ) {
                    Text("Crear")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDialog = false
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    deleteTarget?.let { project ->
        AlertDialog(
            onDismissRequest = {
                deleteTarget = null
            },
            title = {
                Text("Eliminar proyecto")
            },
            text = {
                Text("¿Quieres eliminar ${project.name}? Esta acción no se puede deshacer.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(project)
                        deleteTarget = null
                    }
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        deleteTarget = null
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

// EDITOR

@Composable
fun AnimationEditor(
    project: AnimationProject,
    onChange: (AnimationProject) -> Unit,
    onBack: () -> Unit
) {
    var selectedFrame by remember(project.id) {
        mutableIntStateOf(0)
    }

    var selectedTool by remember(project.id) {
        mutableStateOf("Pincel")
    }

    var brushSize by remember(project.id) {
        mutableFloatStateOf(5f)
    }

    var isPlaying by remember(project.id) {
        mutableStateOf(false)
    }

    val currentPoints = remember(project.id) {
        mutableStateListOf<DrawingPoint>()
    }

    val canvasColor = Color.White
    val dark = Color(0xFF111827)
    val blue = Color(0xFF79B9F2)

    LaunchedEffect(isPlaying, project.fps, project.frames.size) {
        while (isPlaying) {
            delay(1000L / project.fps.coerceAtLeast(1))

            selectedFrame =
                (selectedFrame + 1) % project.frames.size
        }
    }

    val frame = project.frames.getOrElse(selectedFrame) {
        AnimationFrame()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(dark)
            .padding(12.dp)
    ) {
        // BARRA SUPERIOR

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = {
                isPlaying = false
                onBack()
            }) {
                Text("← Proyectos")
            }

            Text(
                project.name,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                "${project.fps} FPS",
                color = blue
            )
        }

        Spacer(Modifier.height(12.dp))

        // HERRAMIENTAS

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            EditorTool(
                "Pincel",
                selectedTool == "Pincel"
            ) {
                selectedTool = "Pincel"
            }

            EditorTool(
                "Borrador",
                selectedTool == "Borrador"
            ) {
                selectedTool = "Borrador"
            }

            EditorTool(
                "Deshacer",
                false
            ) {
                val strokes = frame.strokes

                if (strokes.isNotEmpty()) {
                    val newFrames = project.frames.toMutableList()

                    newFrames[selectedFrame] =
                        frame.copy(strokes = strokes.dropLast(1))

                    onChange(project.copy(frames = newFrames))
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // LIENZO

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(canvasColor)
                .pointerInput(
                    project.id,
                    selectedFrame,
                    selectedTool,
                    brushSize
                ) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            currentPoints.clear()
                            currentPoints.add(
                                DrawingPoint(offset.x, offset.y)
                            )
                        },
                        onDrag = { change, _ ->
                            currentPoints.add(
                                DrawingPoint(
                                    change.position.x,
                                    change.position.y
                                )
                            )
                            change.consume()
                        },
                        onDragEnd = {
                            if (currentPoints.isNotEmpty()) {
                                val color =
                                    if (selectedTool == "Borrador") {
                                        canvasColor
                                    } else {
                                        Color(0xFF2585D1)
                                    }

                                val stroke = DrawingStroke(
                                    points = currentPoints.toList(),
                                    color = color.toArgb(),
                                    width = if (
                                        selectedTool == "Borrador"
                                    ) 28f else brushSize
                                )

                                val newFrames =
                                    project.frames.toMutableList()

                                newFrames[selectedFrame] =
                                    frame.copy(
                                        strokes = frame.strokes + stroke
                                    )

                                onChange(
                                    project.copy(frames = newFrames)
                                )
                            }

                            currentPoints.clear()
                        },
                        onDragCancel = {
                            currentPoints.clear()
                        }
                    )
                }
        ) {
            fun drawStroke(stroke: DrawingStroke) {
                if (stroke.points.isEmpty()) return

                val color = Color(stroke.color)

                if (stroke.points.size == 1) {
                    drawCircle(
                        color = color,
                        radius = stroke.width / 2,
                        center = Offset(
                            stroke.points.first().x,
                            stroke.points.first().y
                        )
                    )
                } else {
                    val path = Path().apply {
                        moveTo(
                            stroke.points.first().x,
                            stroke.points.first().y
                        )

                        stroke.points.drop(1).forEach {
                            lineTo(it.x, it.y)
                        }
                    }

                    drawPath(
                        path = path,
                        color = color,
                        style = Stroke(
                            width = stroke.width,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }

            frame.strokes.forEach {
                drawStroke(it)
            }

            if (currentPoints.isNotEmpty()) {
                drawStroke(
                    DrawingStroke(
                        points = currentPoints.toList(),
                        color = if (selectedTool == "Borrador") {
                            canvasColor.toArgb()
                        } else {
                            Color(0xFF2585D1).toArgb()
                        },
                        width = if (selectedTool == "Borrador") {
                            28f
                        } else {
                            brushSize
                        }
                    )
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // GROSOR

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "Grosor del pincel",
                color = Color.White
            )

            Text(
                "${brushSize.toInt()} px",
                color = blue
            )
        }

        Slider(
            value = brushSize,
            onValueChange = {
                brushSize = it
            },
            valueRange = 1f..30f
        )

        // TIMELINE

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "TIMELINE",
                color = Color.White,
                style = MaterialTheme.typography.labelLarge
            )

            Text(
                "${project.frames.size} frames",
                color = Color.LightGray
            )
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            project.frames.forEachIndexed { index, item ->
                Column(
                    modifier = Modifier
                        .width(62.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (selectedFrame == index) {
                                Color(0xFF315D86)
                            } else {
                                Color(0xFF263244)
                            }
                        )
                        .clickable {
                            isPlaying = false
                            currentPoints.clear()
                            selectedFrame = index
                        }
                        .padding(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .background(Color.White)
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            item.strokes.forEach { stroke ->
                                if (stroke.points.size >= 2) {
                                    val path = Path().apply {
                                        moveTo(
                                            stroke.points.first().x / 4,
                                            stroke.points.first().y / 4
                                        )

                                        stroke.points.drop(1).forEach {
                                            lineTo(
                                                it.x / 4,
                                                it.y / 4
                                            )
                                        }
                                    }

                                    drawPath(
                                        path,
                                        Color(stroke.color),
                                        style = Stroke(
                                            width = stroke.width / 2
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        "${index + 1}",
                        color = Color.White
                    )
                }
            }

            Button(
                onClick = {
                    isPlaying = false
                    currentPoints.clear()

                    val newFrames =
                        project.frames + AnimationFrame()

                    onChange(
                        project.copy(frames = newFrames)
                    )

                    selectedFrame = newFrames.lastIndex
                },
                modifier = Modifier
                    .width(62.dp)
                    .height(68.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Text("+")
            }
        }

        Spacer(Modifier.height(10.dp))

        // CONTROLES DE ANIMACIÓN

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    isPlaying = !isPlaying
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = blue
                )
            ) {
                Text(
                    if (isPlaying) "Pausar" else "Reproducir",
                    color = dark
                )
            }

            OutlinedButton(
                onClick = {
                    isPlaying = false

                    if (project.frames.size > 1) {
                        val newFrames =
                            project.frames.toMutableList()

                        newFrames.removeAt(selectedFrame)

                        onChange(
                            project.copy(frames = newFrames)
                        )

                        selectedFrame = selectedFrame.coerceAtMost(
                            newFrames.lastIndex
                        )
                    }
                },
                enabled = project.frames.size > 1,
                modifier = Modifier.weight(1f)
            ) {
                Text("Eliminar frame")
            }
        }
    }
}

@Composable
fun EditorTool(
    name: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) {
                Color(0xFF315D86)
            } else {
                Color(0xFF263244)
            }
        )
    ) {
        Text(name)
    }
}
