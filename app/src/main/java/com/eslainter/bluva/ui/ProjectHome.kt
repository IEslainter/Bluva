package com.eslainter.bluva.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import com.eslainter.bluva.data.AnimationProject

@Composable
fun ProjectHome(
    projects: List<AnimationProject>,
    onCreate: (String, Int, Int, Int) -> Unit,
    onOpen: (AnimationProject) -> Unit,
    onDelete: (AnimationProject) -> Unit,
    onImport: () -> Unit,
    onExport: (AnimationProject) -> Unit,
    onOpenCharacterLibrary: () -> Unit,
    desktopMode: Boolean,
    onDesktopMode: (Boolean) -> Unit,
    appearanceMode: String,
    onAppearanceMode: (String) -> Unit,
    canvasBackground: String,
    onCanvasBackground: (String) -> Unit,
    accentName: String,
    onAccentName: (String) -> Unit,
    updateChannel: String,
    onUpdateChannel: (String) -> Unit,
    onCheckUpdates: () -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var selectedSection by remember { mutableStateOf("Inicio") }
    var selectedAspect by remember { mutableStateOf("16:9") }
    var selectedFps by remember { mutableFloatStateOf(12f) }
    var customWidth by remember { mutableStateOf("1920") }
    var customHeight by remember { mutableStateOf("1080") }
    var customHex by remember { mutableStateOf("#83BDF2") }
    var deleteTarget by remember { mutableStateOf<AnimationProject?>(null) }

    val aspects = listOf(
        Triple("16:9", 1920, 1080),
        Triple("1:1", 1080, 1080),
        Triple("9:16", 1080, 1920),
        Triple("4:3", 1440, 1080)
    )

    BoxWithConstraints(Modifier.fillMaxSize().background(bg)) {
        val compact = maxWidth < 620.dp
        val navWidth = if (compact) 104.dp else 154.dp
        val padding = if (compact) 10.dp else 16.dp
        val filtered = projects.filter { it.name.contains(query, true) }.sortedByDescending { it.updatedAt }
        val featured = filtered.firstOrNull()

        Row(Modifier.fillMaxSize()) {
            Column(
                Modifier.width(navWidth).fillMaxHeight().background(panel)
                    .padding(horizontal = if (compact) 7.dp else 11.dp, vertical = 14.dp)
            ) {
                Text("BLUVA", color = accent, fontSize = if (compact) 20.sp else 23.sp, fontWeight = FontWeight.ExtraBold)
                Text("ANIMATION", color = Color.Gray, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(22.dp))
                listOf("Inicio", "Biblioteca", "Proyectos", "Personajes", "Preferencias").forEach { section ->
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(7.dp))
                            .background(if (selectedSection == section) panel2 else Color.Transparent)
                            .clickable { if (section == "Personajes") onOpenCharacterLibrary() else selectedSection = section }
                            .padding(horizontal = 7.dp, vertical = if (compact) 9.dp else 10.dp)
                    ) {
                        Text(
                            if (compact && section == "Preferencias") "Ajustes" else section,
                            color = if (selectedSection == section) accent else textMain,
                            fontSize = if (compact) 10.sp else 11.sp,
                            fontWeight = if (selectedSection == section) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                }
                Spacer(Modifier.weight(1f))
                Text("0.1.1", color = textMain, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("2D workspace", color = Color.Gray, fontSize = 8.sp)
            }

            Column(Modifier.weight(1f).fillMaxHeight().padding(padding)) {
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
                                "Personajes" -> "Personajes"
                                else -> "Tu espacio"
                            },
                            color = textMain, fontSize = if (compact) 17.sp else 20.sp,
                            fontWeight = FontWeight.Bold, maxLines = 1
                        )
                        Text("Organiza tus escenas y continúa animando.", color = Color.Gray, fontSize = 9.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = onImport, contentPadding = PaddingValues(horizontal = 5.dp, vertical = 7.dp)) {
                            Text("Importar", color = accent, fontSize = 9.sp)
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
                }

                Spacer(Modifier.height(12.dp))
                if (selectedSection == "Preferencias") {
                    Column(
                        Modifier.fillMaxSize().clip(RoundedCornerShape(11.dp))
                            .background(panel).verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("Actualizaciones", color = textMain, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text("Canal de versiones", color = textMain, fontSize = 11.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = updateChannel == "estable",
                                onClick = { onUpdateChannel("estable") },
                                label = { Text("Estable", fontSize = 10.sp) }
                            )
                            FilterChip(
                                selected = updateChannel == "beta",
                                onClick = { onUpdateChannel("beta") },
                                label = { Text("Beta", fontSize = 10.sp) }
                            )
                        }
                        Button(
                            onClick = onCheckUpdates,
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Buscar actualizaciones", color = Color(0xFF101923), fontSize = 10.sp)
                        }
                        Text(
                            "Bluva revisa las publicaciones de GitHub. Antes de instalar, Android siempre pedirá confirmación. Las versiones deben estar firmadas con la misma clave que la app instalada.",
                            color = Color.Gray, fontSize = 9.sp
                        )
                        Divider(color = panel2)
                        Text("Apariencia", color = textMain, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text("Tema de la interfaz", color = textMain, fontSize = 11.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Sistema", "Claro", "Oscuro").forEach { mode ->
                                FilterChip(
                                    selected = appearanceMode == mode,
                                    onClick = { onAppearanceMode(mode) },
                                    label = { Text(mode, fontSize = 10.sp) }
                                )
                            }
                        }
                        Divider(color = panel2)
                        Text("Fondo del lienzo", color = textMain, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text("Color del área donde dibujas", color = Color.Gray, fontSize = 10.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Blanco", "Negro").forEach { mode ->
                                FilterChip(
                                    selected = canvasBackground == mode,
                                    onClick = { onCanvasBackground(mode) },
                                    label = { Text(mode, fontSize = 10.sp) }
                                )
                            }
                        }
                        Text("Color de interfaz", color = textMain, fontSize = 11.sp)
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            interfaceAccents.entries.toList().chunked(3).forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    row.forEach { entry ->
                                        FilterChip(
                                            selected = accentName == entry.key,
                                            onClick = { onAccentName(entry.key) },
                                            label = {
                                                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                                    Box(Modifier.size(10.dp).clip(RoundedCornerShape(50)).background(entry.value))
                                                    Spacer(Modifier.width(5.dp))
                                                    Text(entry.key, fontSize = 10.sp)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customHex,
                                onValueChange = { customHex = it.take(7) },
                                modifier = Modifier.weight(1f),
                                label = { Text("Color HEX", fontSize = 10.sp) },
                                singleLine = true
                            )
                            TextButton(
                                onClick = {
                                    val value = customHex.trim().uppercase()
                                    if (Regex("^#[0-9A-F]{6}$").matches(value)) onAccentName(value)
                                }
                            ) { Text("Aplicar") }
                        }
                        Text("Puedes elegir una paleta o introducir un color HEX. Los cambios se conservan al cerrar la app.", color = Color.Gray, fontSize = 9.sp)
                    }
                } else {
                    OutlinedTextField(
                        value = query, onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                        placeholder = { Text("Buscar proyectos...", fontSize = 11.sp, color = Color.Gray) },
                        singleLine = true, textStyle = MaterialTheme.typography.bodySmall,
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color(0xFFE8F0F8), unfocusedTextColor = Color(0xFFE8F0F8),
                            focusedBorderColor = accent, unfocusedBorderColor = panel2, cursorColor = accent
                        )
                    )
                    Spacer(Modifier.height(12.dp))
                    if (filtered.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                            Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                                Text(if (query.isBlank()) "Todavía no hay proyectos" else "Sin resultados", color = Color(0xFFE8F0F8), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(6.dp))
                                Text("Crea un proyecto para comenzar.", color = Color.Gray, fontSize = 10.sp)
                                Spacer(Modifier.height(10.dp))
                                Button(onClick = { showCreate = true }) { Text("Crear proyecto", fontSize = 10.sp) }
                            }
                        }
                    } else {
                        if (selectedSection == "Inicio" && query.isBlank() && featured != null) {
                            Column(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp))
                                    .background(panel).clickable { onOpen(featured) }.padding(13.dp)
                            ) {
                                Text("CONTINUAR", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(5.dp))
                                Text(featured.name, color = textMain, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                Text("${featured.frames.size} fotogramas · ${featured.fps} FPS", color = Color.Gray, fontSize = 9.sp)
                                Spacer(Modifier.height(6.dp))
                                Text("Abrir proyecto  →", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (selectedSection == "Biblioteca") "Todos los proyectos" else "Proyectos recientes", color = Color(0xFFE8F0F8), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("${filtered.size}", color = Color.Gray, fontSize = 9.sp)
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
                                    Modifier.clip(RoundedCornerShape(9.dp)).background(panel)
                                        .clickable { onOpen(project) }.padding(8.dp)
                                ) {
                                    Box(
                                        Modifier.fillMaxWidth().height(if (compact) 66.dp else 78.dp)
                                            .clip(RoundedCornerShape(7.dp)).background(panel2),
                                        contentAlignment = androidx.compose.ui.Alignment.Center
                                    ) {
                                        Text("BLUVA", color = accent, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                    Spacer(Modifier.height(7.dp))
                                    Text(project.name, color = Color(0xFFE8F0F8), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text("${project.frames.size} frames · ${project.fps} FPS", color = Color.Gray, fontSize = 8.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        TextButton(onClick = { onExport(project) }, contentPadding = PaddingValues(0.dp)) {
                                            Text("Exportar", color = accent, fontSize = 9.sp)
                                        }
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
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Nuevo proyecto") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name, onValueChange = { name = it },
                        label = { Text("Nombre del proyecto") }, singleLine = true
                    )
                    Text("Velocidad de animación", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("${selectedFps.toInt()} FPS", fontSize = 11.sp, color = accent)
                    Slider(
                        value = selectedFps,
                        onValueChange = { selectedFps = it },
                        valueRange = 1f..60f,
                        steps = 58
                    )
                    Text("Relación de aspecto", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        aspects.chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                row.forEach { preset ->
                                    FilterChip(
                                        selected = selectedAspect == preset.first,
                                        onClick = {
                                            selectedAspect = preset.first
                                            customWidth = preset.second.toString()
                                            customHeight = preset.third.toString()
                                        },
                                        label = { Text(preset.first, fontSize = 11.sp) }
                                    )
                                }
                            }
                        }
                        FilterChip(
                            selected = selectedAspect == "Personalizado",
                            onClick = { selectedAspect = "Personalizado" },
                            label = { Text("Personalizado", fontSize = 11.sp) }
                        )
                    }
                    if (selectedAspect == "Personalizado") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = customWidth,
                                onValueChange = { customWidth = it.filter { ch -> ch.isDigit() }.take(4) },
                                modifier = Modifier.weight(1f),
                                label = { Text("Ancho (px)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            OutlinedTextField(
                                value = customHeight,
                                onValueChange = { customHeight = it.filter { ch -> ch.isDigit() }.take(4) },
                                modifier = Modifier.weight(1f),
                                label = { Text("Alto (px)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                        }
                        val widthValue = customWidth.toIntOrNull()
                        val heightValue = customHeight.toIntOrNull()
                        val validDimensions = widthValue != null && widthValue in 256..4096 &&
                            heightValue != null && heightValue in 256..4096
                        Text(
                            if (validDimensions) "Resolución: ${widthValue} × ${heightValue} px"
                            else "Cada dimensión debe estar entre 256 y 4096 px.",
                            color = if (validDimensions) Color.Gray else Color(0xFFFF9292),
                            fontSize = 10.sp
                        )
                    }
                    Text("Podrás configurar la cuadrícula y el onion skin dentro del editor.", color = Color.Gray, fontSize = 10.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val widthValue = if (selectedAspect == "Personalizado") customWidth.toIntOrNull() else aspects.firstOrNull { it.first == selectedAspect }?.second
                    val heightValue = if (selectedAspect == "Personalizado") customHeight.toIntOrNull() else aspects.firstOrNull { it.first == selectedAspect }?.third
                    if (name.isNotBlank() && widthValue != null && widthValue in 256..4096 &&
                        heightValue != null && heightValue in 256..4096) {
                        onCreate(name.trim(), selectedFps.toInt().coerceIn(1, 60), widthValue, heightValue)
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
            confirmButton = { TextButton(onClick = { onDelete(target); deleteTarget = null }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancelar") } }
        )
    }
}
