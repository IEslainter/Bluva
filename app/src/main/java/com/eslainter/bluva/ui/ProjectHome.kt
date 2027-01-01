package com.eslainter.bluva.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eslainter.bluva.data.AnimationProject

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
            context.getSharedPreferences("bluva_settings", Context.MODE_PRIVATE)
                .getInt("default_fps", 12).coerceIn(1, 60)
        )
    }
    var showCreate by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var selectedSection by remember { mutableStateOf("Inicio") }
    var deleteTarget by remember { mutableStateOf<AnimationProject?>(null) }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF0D121B))) {
        val compact = maxWidth < 620.dp
        val navWidth = if (compact) 104.dp else 154.dp
        val contentPadding = if (compact) 10.dp else 16.dp
        val filtered = projects.filter { it.name.contains(query, ignoreCase = true) }
            .sortedByDescending { it.updatedAt }
        val featured = filtered.firstOrNull()

        Row(Modifier.fillMaxSize()) {
            Column(
                Modifier.width(navWidth).fillMaxHeight()
                    .background(Color(0xFF121B28))
                    .padding(horizontal = if (compact) 7.dp else 11.dp, vertical = 14.dp)
            ) {
                Text("BLUVA", color = accent, fontSize = if (compact) 20.sp else 23.sp, fontWeight = FontWeight.ExtraBold)
                Text("ANIMATION", color = Color(0xFF78899D), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(22.dp))
                listOf("Inicio", "Biblioteca", "Proyectos", "Preferencias").forEach { section ->
                    val label = if (compact && section == "Preferencias") "Ajustes" else section
                    val active = selectedSection == section
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(7.dp))
                            .background(if (active) Color(0xFF20364D) else Color.Transparent)
                            .clickable { selectedSection = section }
                            .padding(horizontal = 7.dp, vertical = if (compact) 9.dp else 10.dp)
                    ) {
                        Text(
                            label,
                            color = if (active) accent else Color(0xFFB4C0CE),
                            fontSize = if (compact) 10.sp else 11.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                }
                Spacer(Modifier.weight(1f))
                Text("0.0.8", color = Color(0xFF9CB1C7), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("2D workspace", color = Color(0xFF65788D), fontSize = 8.sp)
            }

            Column(
                Modifier.weight(1f).fillMaxHeight()
                    .padding(horizontal = contentPadding, vertical = contentPadding)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            when (selectedSection) {
                                "Biblioteca" -> "Biblioteca"
                                "Proyectos" -> "Proyectos"
                                "Preferencias" -> "Preferencias"
                                else -> "Tu espacio"
                            },
                            color = Color(0xFFE8F0F8),
                            fontSize = if (compact) 17.sp else 20.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            if (compact) "Anima tus ideas." else "Organiza tus escenas y continúa animando.",
                            color = Color(0xFF8292A5),
                            fontSize = 9.sp
                        )
                    }
                    Button(
                        onClick = { showCreate = true },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = if (compact) 8.dp else 12.dp, vertical = 7.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent)
                    ) {
                        Text("+ Nuevo", color = Color(0xFF101923), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                    placeholder = { Text("Buscar proyectos...", fontSize = 11.sp, color = Color(0xFF708196)) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall,
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color(0xFFE8F0F8),
                        unfocusedTextColor = Color(0xFFE8F0F8),
                        focusedBorderColor = accent,
                        unfocusedBorderColor = Color(0xFF2A394A),
                        cursorColor = accent
                    )
                )

                Spacer(Modifier.height(13.dp))
                if (selectedSection == "Preferencias") {
                    Column(
                        Modifier.fillMaxSize().clip(RoundedCornerShape(11.dp))
                            .background(Color(0xFF172231)).padding(14.dp)
                    ) {
                        Text("Preferencias generales", color = Color(0xFFE8F0F8), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text("Valores predeterminados para proyectos nuevos.", color = Color(0xFF91A1B4), fontSize = 10.sp)
                        Spacer(Modifier.height(18.dp))
                        Text("FPS iniciales: $defaultFps", color = Color(0xFFE8F0F8), fontSize = 12.sp)
                        Slider(
                            value = defaultFps.toFloat(),
                            onValueChange = {
                                defaultFps = it.toInt().coerceIn(1, 60)
                                context.getSharedPreferences("bluva_settings", Context.MODE_PRIVATE)
                                    .edit().putInt("default_fps", defaultFps).apply()
                            },
                            valueRange = 1f..60f,
                            steps = 58
                        )
                        Text("Este valor solo afecta proyectos nuevos. Cada proyecto conserva sus propios FPS.", color = Color(0xFF91A1B4), fontSize = 10.sp)
                        Spacer(Modifier.height(14.dp))
                        Text("Guardado automático", color = Color(0xFFE8F0F8), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("Los trazos se guardan al confirmar cada dibujo.", color = Color(0xFF91A1B4), fontSize = 10.sp)
                    }
                } else if (filtered.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                        Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                            Text(if (query.isBlank()) "Todavía no hay proyectos" else "Sin resultados", color = Color(0xFFE8F0F8), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(5.dp))
                            Text("Crea un proyecto para comenzar.", color = Color(0xFF8191A4), fontSize = 10.sp)
                            Spacer(Modifier.height(10.dp))
                            Button(onClick = { showCreate = true }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                                Text("Crear proyecto", fontSize = 10.sp)
                            }
                        }
                    }
                } else {
                    if (selectedSection == "Inicio" && query.isBlank() && featured != null) {
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp))
                                .background(Color(0xFF172638)).clickable { onOpen(featured) }.padding(13.dp)
                        ) {
                            Text("CONTINUAR", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(5.dp))
                            Text(featured.name, color = Color(0xFFF0F5FA), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text("${featured.frames.size} fotogramas · ${featured.fps} FPS", color = Color(0xFF9AAABD), fontSize = 9.sp)
                            Spacer(Modifier.height(6.dp))
                            Text("Abrir proyecto  →", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Text(if (selectedSection == "Biblioteca") "Todos los proyectos" else "Proyectos recientes", color = Color(0xFFE8F0F8), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("${filtered.size}", color = Color(0xFF8292A5), fontSize = 9.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    val cards = if (selectedSection == "Inicio" && query.isBlank()) filtered.drop(1) else filtered
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = if (compact) 132.dp else 164.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(cards, key = { it.id }) { project ->
                            Column(
                                Modifier.clip(RoundedCornerShape(9.dp))
                                    .background(Color(0xFF172231))
                                    .clickable { onOpen(project) }.padding(8.dp)
                            ) {
                                Box(
                                    Modifier.fillMaxWidth().height(if (compact) 66.dp else 78.dp)
                                        .clip(RoundedCornerShape(7.dp)).background(Color(0xFF223449)),
                                    contentAlignment = androidx.compose.ui.Alignment.Center
                                ) {
                                    Text("BLUVA", color = Color(0xFF6688A8), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                Spacer(Modifier.height(7.dp))
                                Text(project.name, color = Color(0xFFE8F0F8), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text("${project.frames.size} frames · ${project.fps} FPS", color = Color(0xFF8292A5), fontSize = 8.sp)
                                TextButton(onClick = { deleteTarget = project }, contentPadding = PaddingValues(0.dp)) {
                                    Text("Eliminar", color = Color(0xFFFF9292), fontSize = 9.sp)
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
