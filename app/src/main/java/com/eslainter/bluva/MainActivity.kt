
package com.eslainter.bluva

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import kotlin.math.abs
import kotlin.math.sqrt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BluvaApp() }
    }
}

private val bg = Color(0xFF10151E)
private val panel = Color(0xFF1A2330)
private val panel2 = Color(0xFF263445)
private val accent = Color(0xFF83BDF2)
private val mainText = Color(0xFFE8F0F8)

private val palette = listOf(
    0xFF202020.toInt(),
    0xFF2585D1.toInt(),
    0xFFE34D59.toInt(),
    0xFF42A875.toInt(),
    0xFFFFB347.toInt(),
    0xFF9B72CF.toInt(),
    0xFF15AABF.toInt(),
    0xFFFFFFFF.toInt()
)

data class DrawingPoint(
    val x: Float,
    val y: Float
)

data class DrawingStroke(
    val points: List<DrawingPoint>,
    val color: Int,
    val width: Float,
    val type: String = "freehand"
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

private fun Color.toArgbCompat(): Int {
    return android.graphics.Color.argb(
        (alpha * 255).toInt(),
        (red * 255).toInt(),
        (green * 255).toInt(),
        (blue * 255).toInt()
    )
}

// --------------------------------------------------
// ALMACENAMIENTO
// --------------------------------------------------

object ProjectStorage {

    private fun folder(context: android.content.Context) =
        File(context.filesDir, "bluva_projects").apply {
            mkdirs()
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
                                    put("type", stroke.type)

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

        File(folder(context), "${project.id}.json")
            .writeText(json.toString())
    }

    fun loadAll(
        context: android.content.Context
    ): List<AnimationProject> {

        return folder(context).listFiles()
            ?.filter { it.extension == "json" }
            ?.mapNotNull { file ->
                try {
                    val json = JSONObject(file.readText())
                    val frameArray =
                        json.optJSONArray("frames") ?: JSONArray()

                    val frames = mutableListOf<AnimationFrame>()

                    for (i in 0 until frameArray.length()) {
                        val frameJson = frameArray.getJSONObject(i)
                        val strokeArray =
                            frameJson.optJSONArray("strokes") ?: JSONArray()

                        val strokes = mutableListOf<DrawingStroke>()

                        for (j in 0 until strokeArray.length()) {
                            val strokeJson = strokeArray.getJSONObject(j)
                            val pointArray =
                                strokeJson.optJSONArray("points") ?: JSONArray()

                            val points = mutableListOf<DrawingPoint>()

                            for (k in 0 until pointArray.length()) {
                                val point = pointArray.getJSONObject(k)

                                points.add(
                                    DrawingPoint(
                                        point.optDouble("x").toFloat(),
                                        point.optDouble("y").toFloat()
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
                                    ).toFloat(),
                                    type = strokeJson.optString(
                                        "type",
                                        "freehand"
                                    )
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
            } ?: emptyList()
    }

    fun delete(
        context: android.content.Context,
        project: AnimationProject
    ) {
        File(folder(context), "${project.id}.json").delete()
    }
}

// --------------------------------------------------
// APLICACIÓN
// --------------------------------------------------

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
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = bg
        ) {
            if (activeProject == null) {

                ProjectHome(
                    projects = projects,
                    onCreate = { name ->
                        saveProject(
                            AnimationProject(
                                id = UUID.randomUUID().toString(),
                                name = name
                            )
                        )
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
}

// --------------------------------------------------
// PROYECTOS
// --------------------------------------------------

@Composable
fun ProjectHome(
    projects: List<AnimationProject>,
    onCreate: (String) -> Unit,
    onOpen: (AnimationProject) -> Unit,
    onDelete: (AnimationProject) -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var deleteTarget by remember {
        mutableStateOf<AnimationProject?>(null)
    }

    Column(
        Modifier.fillMaxSize().padding(22.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "BLUVA",
                    color = accent,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "2D ANIMATION STUDIO  •  0.0.4",
                    color = Color.Gray,
                    fontSize = 11.sp
                )
            }

            Button(
                onClick = { showCreate = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent
                )
            ) {
                Text("+ Nuevo", color = bg)
            }
        }

        Spacer(Modifier.height(28.dp))

        Text(
            "Mis proyectos",
            color = mainText,
            fontSize = 21.sp,
            fontWeight = FontWeight.SemiBold
        )

        Text(
            "${projects.size} proyectos",
            color = Color.Gray,
            fontSize = 12.sp
        )

        Spacer(Modifier.height(16.dp))

        if (projects.isEmpty()) {

            Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Todavía no hay proyectos",
                        color = mainText,
                        fontSize = 17.sp
                    )
                    Text(
                        "Crea uno para comenzar a animar.",
                        color = Color.Gray
                    )
                }
            }

        } else {

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 220.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(projects, key = { it.id }) { project ->

                    Column(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(panel)
                            .clickable { onOpen(project) }
                            .padding(14.dp)
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(90.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(panel2),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "BLUVA",
                                color = accent,
                                fontSize = 22.sp
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        Text(
                            project.name,
                            color = mainText,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            "${project.frames.size} fotogramas • ${project.fps} FPS",
                            color = Color.Gray,
                            fontSize = 12.sp
                        )

                        TextButton(
                            onClick = { deleteTarget = project }
                        ) {
                            Text(
                                "Eliminar",
                                color = Color(0xFFFF8585)
                            )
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
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (name.isNotBlank()) {
                            onCreate(name.trim())
                            name = ""
                            showCreate = false
                        }
                    }
                ) {
                    Text("Crear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Eliminar proyecto") },
            text = { Text("¿Eliminar ${target.name}?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(target)
                        deleteTarget = null
                    }
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

// --------------------------------------------------
// HISTORIAL DE ACCIONES
// --------------------------------------------------

private class EditHistory {
    val undo = mutableStateListOf<AnimationProject>()
    val redo = mutableStateListOf<AnimationProject>()

    fun record(project: AnimationProject) {
        undo.add(project)

        if (undo.size > 60) {
            undo.removeAt(0)
        }

        redo.clear()
    }

    fun undo(current: AnimationProject): AnimationProject? {
        if (undo.isEmpty()) return null

        redo.add(current)
        return undo.removeAt(undo.lastIndex)
    }

    fun redo(current: AnimationProject): AnimationProject? {
        if (redo.isEmpty()) return null

        undo.add(current)
        return redo.removeAt(redo.lastIndex)
    }
}

// --------------------------------------------------
// HERRAMIENTAS GEOMÉTRICAS
// --------------------------------------------------

private fun DrawScope.drawAnimationStroke(
    stroke: DrawingStroke,
    tint: Color? = null
) {
    if (stroke.points.isEmpty()) return

    val color = tint ?: Color(stroke.color)
    val width = stroke.width.coerceAtLeast(1f)
    val first = stroke.points.first()
    val last = stroke.points.last()

    when (stroke.type) {

        "line" -> {
            drawLine(
                color,
                Offset(first.x, first.y),
                Offset(last.x, last.y),
                width,
                cap = StrokeCap.Round
            )
        }

        "rect" -> {
            drawRect(
                color = color,
                topLeft = Offset(
                    minOf(first.x, last.x),
                    minOf(first.y, last.y)
                ),
                size = Size(
                    abs(last.x - first.x),
                    abs(last.y - first.y)
                ),
                style = Stroke(width)
            )
        }

        "ellipse" -> {
            drawOval(
                color = color,
                topLeft = Offset(
                    minOf(first.x, last.x),
                    minOf(first.y, last.y)
                ),
                size = Size(
                    abs(last.x - first.x),
                    abs(last.y - first.y)
                ),
                style = Stroke(width)
            )
        }

        else -> {
            if (stroke.points.size == 1) {
                drawCircle(
                    color,
                    width / 2,
                    Offset(first.x, first.y)
                )
            } else {
                val path = Path().apply {
                    moveTo(first.x, first.y)

                    stroke.points.drop(1).forEach {
                        lineTo(it.x, it.y)
                    }
                }

                drawPath(
                    path,
                    color,
                    style = Stroke(
                        width = width,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}

// --------------------------------------------------
// BORRADO REAL
// --------------------------------------------------

private fun distance(
    a: DrawingPoint,
    b: DrawingPoint
): Float {
    val dx = a.x - b.x
    val dy = a.y - b.y
    return sqrt(dx * dx + dy * dy)
}

private fun distanceToSegment(
    p: DrawingPoint,
 