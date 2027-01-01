package com.eslainter.bluva.ui

import com.eslainter.bluva.*
import com.eslainter.bluva.data.*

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
