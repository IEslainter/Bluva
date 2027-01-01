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
                    Text("BLUVA 0.0.5", color = Color(0xFF9CB1C7), fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
