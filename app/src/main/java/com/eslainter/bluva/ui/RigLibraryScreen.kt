package com.eslainter.bluva.ui

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.delay

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eslainter.bluva.data.*

@Composable
fun RigLibraryScreen(
    rigs: List<RigCharacter>,
    onCreate: (RigCharacter) -> Unit,
    onSave: (RigCharacter) -> Unit,
    onDelete: (RigCharacter) -> Unit,
    onBack: () -> Unit
) {
    var selectedId by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf<RigCharacter?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var searchText by remember { mutableStateOf("") }
    val selected = draft ?: rigs.firstOrNull { it.id == selectedId }
    val groupedRigs = rigs.map { rig -> rig.copy(folderPath = RigFolderPath.normalize(rig.folderPath)) }
        .filter { rig ->
            searchText.isBlank() || rig.name.contains(searchText, true) ||
                rig.folderPath.contains(searchText, true) || rig.tags.any { it.contains(searchText, true) }
        }.groupBy { it.folderPath.ifBlank { "Sin carpeta" } }.toSortedMap()

    Column(Modifier.fillMaxSize().background(bg).padding(14.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("BIBLIOTECA DE RIGS", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(selected?.name ?: "Personajes", color = textMain, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text("Bluva 0.1.1 · Sistema de personajes", color = Color.Gray, fontSize = 10.sp)
            }
            TextButton(onClick = { if (selected != null) { draft = null; selectedId = null } else onBack() }) {
                Text(if (selected != null) "Biblioteca" else "Volver")
            }
        }
        Spacer(Modifier.height(12.dp))
        if (selected == null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Tus personajes · ${rigs.size}", color = textMain, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Button(onClick = { showCreate = true }, colors = ButtonDefaults.buttonColors(containerColor = accent)) {
                    Text("+ Nuevo rig", color = Color(0xFF101923))
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = searchText, onValueChange = { searchText = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Buscar personajes, carpetas o etiquetas") }, singleLine = true)
            if (rigs.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Todavía no hay personajes", color = textMain, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text("Crea un rig para comenzar a construir tu personaje.", color = Color.Gray, fontSize = 10.sp)
                    }
                }
            } else if (groupedRigs.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No hay resultados para esa búsqueda.", color = Color.Gray, fontSize = 12.sp)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    groupedRigs.forEach { (folder, folderRigs) ->
                        item(key = "folder_$folder") {
                            Text("▸ $folder · ${folderRigs.size}", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp, bottom = 2.dp))
                        }
                        items(folderRigs, key = { it.id }) { rig ->
                            Row(
                                Modifier.fillMaxWidth().background(panel, RoundedCornerShape(10.dp))
                                    .clickable { selectedId = rig.id; draft = rig }
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(rig.name, color = textMain, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text("${rig.parts.size} piezas · ${rig.joints.size} articulaciones · ${rig.poses.size} poses", color = Color.Gray, fontSize = 10.sp)
                                    Text("Versión ${rig.version}", color = accent, fontSize = 9.sp)
                                }
                                Text("Abrir  →", color = accent, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        } else {
            RigEditorPanel(
                rig = selected,
                onChange = { updatedRig: RigCharacter -> draft = updatedRig },
                onSave = { onSave(selected) },
                onDelete = { onDelete(selected); draft = null; selectedId = null }
            )
        }
    }
    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Crear personaje") },
            text = { OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Nombre del personaje") }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) {
                        val rig = RigCharacter(name = newName.trim())
                        onCreate(rig); selectedId = rig.id; draft = rig
                        newName = ""; showCreate = false
                    }
                }) { Text("Crear") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun RigEditorPanel(rig: RigCharacter, onChange: (RigCharacter) -> Unit, onSave: () -> Unit, onDelete: () -> Unit) {
    var partName by remember(rig.id) { mutableStateOf("") }
    var frameText by remember(rig.id) { mutableStateOf("0") }
    var jointName by remember(rig.id) { mutableStateOf("Articulación") }
    var selectedJointId by remember(rig.id) { mutableStateOf<String?>(null) }
    var controllerName by remember(rig.id) { mutableStateOf("Controlador") }
    var controllerBehavior by remember(rig.id) { mutableStateOf("ROTATION") }
    var poseName by remember(rig.id) { mutableStateOf("Pose nueva") }
    var previewFrame by remember(rig.id) { mutableFloatStateOf(0f) }
    var interpolation by remember(rig.id) { mutableStateOf(RigInterpolation.LINEAR) }
    var isPlaying by remember(rig.id) { mutableStateOf(false) }
    var playbackFps by remember(rig.id) { mutableIntStateOf(24) }
    val maxPreviewFrame = maxOf(60, rig.parts.flatMap { it.keyframes }.maxOfOrNull { it.frame } ?: 0)
    LaunchedEffect(isPlaying, playbackFps, maxPreviewFrame, rig.id) {
        while (isPlaying) {
            delay((1000L / playbackFps.coerceIn(1, 60)).coerceAtLeast(1L))
            if (previewFrame.toInt() >= maxPreviewFrame) {
                previewFrame = 0f
            } else {
                previewFrame += 1f
            }
        }
    }
    val evaluatedPreview = RigAnimationEngine.evaluate(rig, previewFrame.toInt(), interpolation)
    val evaluatedRig = remember(rig, previewFrame, interpolation) {
        RigControllerEngine.apply(RigAnimationEngine.evaluateCharacter(rig, previewFrame.toInt(), interpolation))
    }
    var selectedPartId by remember(rig.id) { mutableStateOf(rig.parts.firstOrNull()?.id) }
    val context = LocalContext.current
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= 8 * 1024 * 1024) { "La imagen supera 8 MB" }
                        output.write(buffer, 0, count)
                    }
                    output.toByteArray()
                } ?: error("No se pudo leer la imagen")
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                require(bounds.outWidth in 1..4096 && bounds.outHeight in 1..4096) { "Dimensiones de imagen no compatibles" }
                require(bounds.outWidth.toLong() * bounds.outHeight.toLong() <= 16_000_000L) { "La imagen tiene demasiados píxeles" }
                val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                val target = rig.parts.firstOrNull { it.id == selectedPartId }
                if (target == null) {
                    val part = RigPart(
                        name = "Dibujo importado",
                        imageDataBase64 = encoded,
                        imageWidth = bounds.outWidth,
                        imageHeight = bounds.outHeight
                    )
                    onChange(rig.copy(parts = rig.parts + part))
                    selectedPartId = part.id
                } else {
                    onChange(rig.copy(parts = rig.parts.map { part ->
                        if (part.id == target.id) part.copy(
                            imageDataBase64 = encoded,
                            imageWidth = bounds.outWidth,
                            imageHeight = bounds.outHeight
                        ) else part
                    }))
                }
            }.onFailure { error ->
                android.widget.Toast.makeText(context, error.message ?: "No se pudo importar la imagen", android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }
    val selectedPart = rig.parts.firstOrNull { it.id == selectedPartId }
    var pivotX by remember(selectedPart?.id) { mutableFloatStateOf(selectedPart?.pivot?.x ?: 0f) }
    var pivotY by remember(selectedPart?.id) { mutableFloatStateOf(selectedPart?.pivot?.y ?: 0f) }
    var rotation by remember(selectedPart?.id) { mutableFloatStateOf(selectedPart?.transform?.rotation ?: 0f) }
    var scaleX by remember(selectedPart?.id) { mutableFloatStateOf(selectedPart?.transform?.scaleX ?: 1f) }
    var scaleY by remember(selectedPart?.id) { mutableFloatStateOf(selectedPart?.transform?.scaleY ?: 1f) }

    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            OutlinedTextField(value = rig.name, onValueChange = { onChange(rig.copy(name = it)) }, modifier = Modifier.fillMaxWidth(), label = { Text("Nombre del personaje") }, singleLine = true)
            OutlinedTextField(
                value = rig.folderPath,
                onValueChange = { onChange(rig.copy(folderPath = RigFolderPath.normalize(it))) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Carpeta (ej. Personajes/Principales)") },
                singleLine = true
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onSave, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = accent)) { Text("Guardar", color = Color(0xFF101923)) }
                OutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f)) { Text("Eliminar rig") }
            }
        }
        item {
            ModuleCard("Lienzo del personaje", "Toca una pieza para seleccionarla y arrástrala para moverla.") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { imagePicker.launch(arrayOf("image/png", "image/jpeg", "image/webp")) }) {
                        Text("Importar dibujo")
                    }
                    if (selectedPart?.imageDataBase64 != null) {
                        OutlinedButton(onClick = {
                            onChange(rig.copy(parts = rig.parts.map { part ->
                                if (part.id == selectedPart.id) part.copy(imageDataBase64 = null, imageWidth = 0, imageHeight = 0) else part
                            }))
                        }) { Text("Quitar imagen") }
                    }
                }
                RigCanvas(
                    rig = evaluatedRig,
                    selectedPartId = selectedPartId,
                    onSelectPart = { selectedPartId = it },
                    onMovePart = { partId, position ->
                        val localPosition = RigHierarchyEngine.localPositionForWorld(evaluatedRig, partId, position)
                        onChange(rig.copy(parts = rig.parts.map { part ->
                            if (part.id == partId) part.copy(
                                transform = part.transform.copy(position = localPosition)
                            ) else part
                        }))
                    },
                    onRotatePart = { partId, worldRotation ->
                        val localRotation = RigHierarchyEngine.localRotationForWorld(evaluatedRig, partId, worldRotation)
                        onChange(rig.copy(parts = rig.parts.map { part ->
                            if (part.id == partId) part.copy(transform = part.transform.copy(rotation = localRotation)) else part
                        }))
                    },
                    onScalePart = { partId, factor ->
                        onChange(rig.copy(parts = rig.parts.map { part ->
                            if (part.id == partId) part.copy(
                                transform = part.transform.copy(
                                    scaleX = (part.transform.scaleX * factor).coerceIn(0.05f, 20f),
                                    scaleY = (part.transform.scaleY * factor).coerceIn(0.05f, 20f)
                                )
                            ) else part
                        }))
                    },
                    onMovePivot = { partId, position ->
                        onChange(rig.copy(parts = rig.parts.map { part ->
                            if (part.id == partId) part.copy(pivot = position) else part
                        }))
                    },
                    onMoveVertex = { partId, vertexId, position ->
                        onChange(rig.copy(parts = rig.parts.map { part ->
                            if (part.id == partId) part.copy(
                                mesh = part.mesh.copy(vertices = part.mesh.vertices.map { vertex ->
                                    if (vertex.id == vertexId) vertex.copy(position = position) else vertex
                                })
                            ) else part
                        }))
                    }
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Pieza: ${selectedPart?.name ?: "ninguna"}", color = accent, fontSize = 10.sp)
                    Text("Arrastre directo · escala 1:1", color = Color.Gray, fontSize = 9.sp)
                }
            }
        }
        item {
            ModuleCard("01 · Piezas y jerarquía", "${rig.parts.size} piezas") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = partName, onValueChange = { partName = it }, modifier = Modifier.weight(1f), label = { Text("Nueva pieza") }, singleLine = true)
                    TextButton(onClick = { if (partName.isNotBlank()) { val p = RigPart(name = partName.trim()); onChange(rig.copy(parts = rig.parts + p)); selectedPartId = p.id; partName = "" } }) { Text("Añadir") }
                }
                rig.parts.forEach { part ->
                    Row(Modifier.fillMaxWidth().clickable { selectedPartId = part.id }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(part.name, color = if (part.id == selectedPartId) accent else textMain, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("Profundidad ${part.depth} · ${part.keyframes.size} claves", color = Color.Gray, fontSize = 9.sp)
                        }
                        TextButton(onClick = { onChange(rig.copy(parts = rig.parts.map { if (it.id == part.id) it.copy(visible = !it.visible) else it })) }) { Text(if (part.visible) "Visible" else "Oculta") }
                        TextButton(onClick = { onChange(rig.copy(parts = rig.parts.filterNot { it.id == part.id }, joints = rig.joints.filter { it.partAId != part.id && it.partBId != part.id }, controllers = rig.controllers.map { it.copy(affectedPartIds = it.affectedPartIds - part.id) })) }) { Text("Quitar", color = Color(0xFFFF9292)) }
                    }
                    Divider(color = Color.Gray.copy(alpha = .2f))
                }
            }
        }
        item {
            ModuleCard("02 · Articulaciones y pivotes", "Conexiones entre piezas") {
                if (selectedPart != null) {
                    Text("Pieza seleccionada: ${selectedPart.name}", color = accent, fontSize = 11.sp)
                    Text("Pivote X: ${pivotX.toInt()}", color = textMain, fontSize = 10.sp)
                    Slider(value = pivotX, onValueChange = { pivotX = it }, valueRange = -500f..500f)
                    Text("Pivote Y: ${pivotY.toInt()}", color = textMain, fontSize = 10.sp)
                    Slider(value = pivotY, onValueChange = { pivotY = it }, valueRange = -500f..500f)
                    Button(onClick = { onChange(rig.copy(parts = rig.parts.map { if (it.id == selectedPart.id) it.copy(pivot = RigVector(pivotX, pivotY)) else it })) }) { Text("Aplicar pivote") }
                    Divider(color = Color.Gray.copy(alpha = .2f))
                    Text("Rotación: ${rotation.toInt()}°", color = textMain, fontSize = 10.sp)
                    Slider(value = rotation, onValueChange = { rotation = it }, valueRange = -180f..180f)
                    Text("Escala horizontal: ${"%.2f".format(scaleX)}", color = textMain, fontSize = 10.sp)
                    Slider(value = scaleX, onValueChange = { scaleX = it }, valueRange = 0.1f..3f)
                    Text("Escala vertical: ${"%.2f".format(scaleY)}", color = textMain, fontSize = 10.sp)
                    Slider(value = scaleY, onValueChange = { scaleY = it }, valueRange = 0.1f..3f)
                    Button(onClick = {
                        onChange(rig.copy(parts = rig.parts.map { part ->
                            if (part.id == selectedPart.id) part.copy(
                                transform = part.transform.copy(rotation = rotation, scaleX = scaleX, scaleY = scaleY)
                            ) else part
                        }))
                    }) { Text("Aplicar transformación") }
                }
                OutlinedTextField(value = jointName, onValueChange = { jointName = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Nombre de articulación") }, singleLine = true)
                val candidates = rig.parts.filter { it.id != selectedPartId }
                Text("Jerarquía de piezas", color = accent, fontSize = 11.sp)
                if (selectedPart != null) {
                    Text("Padre actual: ${rig.parts.firstOrNull { it.id == selectedPart.parentId }?.name ?: "Ninguno"}", color = Color.Gray, fontSize = 9.sp)
                    TextButton(
                        onClick = { onChange(rig.copy(parts = rig.parts.map { if (it.id == selectedPart.id) it.copy(parentId = null) else it })) },
                        enabled = selectedPart.parentId != null
                    ) { Text("Quitar relación de padre") }
                    candidates.forEach { candidate ->
                        val valid = RigHierarchyEngine.canParent(rig, candidate.id, selectedPart.id)
                        TextButton(
                            onClick = {
                                if (valid) onChange(rig.copy(
                                    parts = rig.parts.map { if (it.id == candidate.id) it.copy(parentId = selectedPart.id) else it },
                                    joints = rig.joints + RigJoint(name = jointName, partAId = selectedPart.id, partBId = candidate.id)
                                ))
                            },
                            enabled = valid,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Conectar ${candidate.name} como hija de ${selectedPart.name}") }
                    }
                } else {
                    Text("Selecciona una pieza para editar su jerarquía.", color = Color.Gray, fontSize = 10.sp)
                }
                rig.joints.forEach { joint ->
                    Column(Modifier.fillMaxWidth().clickable { selectedJointId = if (selectedJointId == joint.id) null else joint.id }.padding(vertical = 3.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${joint.name}: ${rig.parts.firstOrNull { it.id == joint.partAId }?.name ?: "?"} ↔ ${rig.parts.firstOrNull { it.id == joint.partBId }?.name ?: "?"}", color = textMain, fontSize = 10.sp, modifier = Modifier.weight(1f))
                            TextButton(onClick = { onChange(rig.copy(joints = rig.joints.filterNot { it.id == joint.id })); if (selectedJointId == joint.id) selectedJointId = null }) { Text("Quitar") }
                        }
                        if (selectedJointId == joint.id) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Activa", color = textMain, fontSize = 9.sp, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = joint.enabled,
                                    onCheckedChange = { enabled ->
                                        onChange(rig.copy(joints = rig.joints.map { if (it.id == joint.id) it.copy(enabled = enabled) else it }))
                                    }
                                )
                            }
                            Text("Tipo de articulación", color = accent, fontSize = 9.sp)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                listOf("HINGE", "FIXED", "FREE").forEach { type ->
                                    TextButton(onClick = { onChange(rig.copy(joints = rig.joints.map { if (it.id == joint.id) it.copy(type = type) else it })) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 1.dp)) {
                                        Text(when (type) { "HINGE" -> "Bisagra"; "FIXED" -> "Fija"; else -> "Libre" }, color = if (joint.type == type) accent else Color.Gray, fontSize = 9.sp)
                                    }
                                }
                            }
                            if (joint.type == "FIXED") {
                                Text("Rotación fija: ${joint.restRotation.toInt()}°", color = Color.Gray, fontSize = 9.sp)
                                Slider(value = joint.restRotation.coerceIn(-180f, 180f), onValueChange = { value -> onChange(rig.copy(joints = rig.joints.map { if (it.id == joint.id) it.copy(restRotation = value) else it })) }, valueRange = -180f..180f)
                            }
                            if (joint.type != "FREE" && joint.type != "FIXED") {
                            Text("Rotación mínima: ${joint.minRotation.toInt()}°", color = Color.Gray, fontSize = 9.sp)
                            Slider(
                                value = joint.minRotation.coerceIn(-180f, 180f),
                                onValueChange = { value ->
                                    onChange(rig.copy(joints = rig.joints.map { if (it.id == joint.id) it.copy(minRotation = value.coerceAtMost(it.maxRotation)) else it }))
                                },
                                valueRange = -180f..180f
                            )
                            Text("Rotación máxima: ${joint.maxRotation.toInt()}°", color = Color.Gray, fontSize = 9.sp)
                            Slider(
                                value = joint.maxRotation.coerceIn(-180f, 180f),
                                onValueChange = { value ->
                                    onChange(rig.copy(joints = rig.joints.map { if (it.id == joint.id) it.copy(maxRotation = value.coerceAtLeast(it.minRotation)) else it }))
                                },
                                valueRange = -180f..180f
                            )
                            }
                        }
                    }
                }
            }
        }
        item {
            ModuleCard("03 · Mallas y deformación", selectedPart?.let { "${it.mesh.vertices.size} vértices" } ?: "Selecciona una pieza") {
                if (selectedPart != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Malla activa", color = textMain, modifier = Modifier.weight(1f))
                        Switch(checked = selectedPart.mesh.enabled, onCheckedChange = { enabled ->
                            val mesh = if (enabled && selectedPart.mesh.vertices.isEmpty()) {
                                val vertices = (0..2).flatMap { y -> (0..2).map { x -> RigMeshVertex(position = RigVector(x * 50f, y * 50f)) } }
                                selectedPart.mesh.copy(enabled = true, columns = 3, rows = 3, vertices = vertices)
                            } else selectedPart.mesh.copy(enabled = enabled)
                            onChange(rig.copy(parts = rig.parts.map { if (it.id == selectedPart.id) it.copy(mesh = mesh) else it }))
                        })
                    }
                    selectedPart.mesh.vertices.forEachIndexed { index, vertex ->
                        Text("Vértice ${index + 1} · X ${vertex.position.x.toInt()} · Y ${vertex.position.y.toInt()}", color = Color.Gray, fontSize = 9.sp)
                    }
                    Text("La malla base se genera en una cuadrícula 3×3. Mueve sus vértices en el lienzo para deformar las imágenes y los trazos vectoriales de esta pieza.", color = Color.Gray, fontSize = 9.sp)
                } else Text("Añade y selecciona una pieza para crear su malla.", color = Color.Gray, fontSize = 10.sp)
            }
        }
        item {
            ModuleCard("04 · Controladores", "${rig.controllers.size} controladores") {
                OutlinedTextField(value = controllerName, onValueChange = { controllerName = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Nombre") }, singleLine = true)
                Text("Tipo de control", color = accent, fontSize = 10.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    listOf("ROTATION", "ROTATION_OFFSET", "MOVE_X", "MOVE_X_OFFSET", "MOVE_Y", "MOVE_Y_OFFSET", "SCALE", "SCALE_MULTIPLY").forEach { behavior ->
                        TextButton(
                            onClick = { controllerBehavior = behavior },
                            contentPadding = PaddingValues(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                when (behavior) {
                                    "ROTATION" -> "Giro"
                                    "ROTATION_OFFSET" -> "Giro +"
                                    "MOVE_X" -> "X"
                                    "MOVE_X_OFFSET" -> "X +"
                                    "MOVE_Y" -> "Y"
                                    "MOVE_Y_OFFSET" -> "Y +"
                                    "SCALE" -> "Escala"
                                    else -> "Escala ×"
                                },
                                color = if (controllerBehavior == behavior) accent else Color.Gray,
                                fontSize = 9.sp
                            )
                        }
                    }
                }
                Button(onClick = {
                    val ids = selectedPartId?.let { listOf(it) } ?: emptyList()
                    if (ids.isNotEmpty()) onChange(rig.copy(controllers = rig.controllers + RigController(
                        name = controllerName,
                        affectedPartIds = ids,
                        behavior = controllerBehavior,
                        parameters = mapOf("value" to if (controllerBehavior == "SCALE" || controllerBehavior == "SCALE_MULTIPLY") 1f else 0f)
                    )))
                }, enabled = selectedPart != null) { Text("Crear controlador para pieza seleccionada") }
                rig.controllers.forEach { controller ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(controller.name, color = textMain, fontSize = 11.sp)
                            Text("Afecta a ${controller.affectedPartIds.size} piezas · ${controller.behavior}", color = Color.Gray, fontSize = 9.sp)
                            val value = controller.parameters["value"] ?: 0f
                            val range = if (controller.behavior == "SCALE" || controller.behavior == "SCALE_MULTIPLY") 0.1f..3f else if (controller.behavior.startsWith("ROTATION")) -180f..180f else -300f..300f
                            Text(
                                "${when (controller.behavior) { "ROTATION" -> "Rotación"; "ROTATION_OFFSET" -> "Offset de giro"; "MOVE_X" -> "Posición X"; "MOVE_X_OFFSET" -> "Offset X"; "MOVE_Y" -> "Posición Y"; "MOVE_Y_OFFSET" -> "Offset Y"; "SCALE" -> "Escala"; "SCALE_MULTIPLY" -> "Multiplicador de escala"; else -> "Valor" }}: ${"%.1f".format(value)}",
                                color = textMain,
                                fontSize = 9.sp
                            )
                            Slider(
                                value = value.coerceIn(range.start, range.endInclusive),
                                onValueChange = { next ->
                                    onChange(rig.copy(controllers = rig.controllers.map { current ->
                                        if (current.id == controller.id) current.copy(parameters = current.parameters + ("value" to next)) else current
                                    }))
                                },
                                valueRange = range
                            )
                            Text("Piezas controladas", color = Color.Gray, fontSize = 9.sp)
                            rig.parts.forEach { target ->
                                Row(
                                    Modifier.fillMaxWidth().clickable {
                                        onChange(rig.copy(controllers = rig.controllers.map { current ->
                                            if (current.id == controller.id) {
                                                val ids = if (target.id in current.affectedPartIds) current.affectedPartIds - target.id else current.affectedPartIds + target.id
                                                current.copy(affectedPartIds = ids)
                                            } else current
                                        }))
                                    }.padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = target.id in controller.affectedPartIds,
                                        onCheckedChange = { checked ->
                                            onChange(rig.copy(controllers = rig.controllers.map { current ->
                                                if (current.id == controller.id) {
                                                    val ids = if (checked) current.affectedPartIds + target.id else current.affectedPartIds - target.id
                                                    current.copy(affectedPartIds = ids)
                                                } else current
                                            }))
                                        }
                                    )
                                    Text(target.name, color = textMain, fontSize = 10.sp)
                                }
                            }
                        }
                        TextButton(onClick = { onChange(rig.copy(controllers = rig.controllers.filterNot { it.id == controller.id })) }) { Text("Quitar") }
                    }
                }
            }
        }
        item {
            ModuleCard("05 · Timeline, poses y variantes", "${rig.poses.size} poses guardadas") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Fotograma ${previewFrame.toInt()}", color = textMain, fontSize = 11.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { isPlaying = !isPlaying }) {
                        Text(if (isPlaying) "Pausar" else "Reproducir")
                    }
                    TextButton(onClick = { isPlaying = false; previewFrame = 0f }) { Text("Inicio") }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("FPS", color = Color.Gray, fontSize = 10.sp)
                    listOf(12, 24, 30, 60).forEach { fps ->
                        TextButton(
                            onClick = { playbackFps = fps },
                            contentPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(fps.toString(), color = if (playbackFps == fps) accent else Color.Gray, fontSize = 10.sp)
                        }
                    }
                    Text("${playbackFps} fps", color = accent, fontSize = 9.sp)
                }
                Slider(
                    value = previewFrame,
                    onValueChange = { previewFrame = it },
                    valueRange = 0f..maxPreviewFrame.toFloat()
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        RigInterpolation.LINEAR,
                        RigInterpolation.HOLD,
                        RigInterpolation.EASE_IN_OUT,
                        RigInterpolation.BEZIER
                    ).forEach { mode ->
                        TextButton(
                            onClick = { interpolation = mode },
                            contentPadding = PaddingValues(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                when (mode) {
                                    RigInterpolation.LINEAR -> "Lineal"
                                    RigInterpolation.HOLD -> "Constante"
                                    RigInterpolation.EASE_IN_OUT -> "Suave"
                                    RigInterpolation.BEZIER -> "Bézier"
                                },
                                color = if (interpolation == mode) accent else Color.Gray,
                                fontSize = 9.sp
                            )
                        }
                    }
                }
                evaluatedPreview.forEach { evaluated ->
                    val partName = rig.parts.firstOrNull { it.id == evaluated.partId }?.name ?: "Pieza"
                    Text(
                        "$partName · X ${evaluated.transform.position.x.toInt()} · Y ${evaluated.transform.position.y.toInt()} · R ${evaluated.transform.rotation.toInt()}° · ${if (evaluated.visible) "Visible" else "Oculta"}",
                        color = if (evaluated.partId == selectedPartId) accent else Color.Gray,
                        fontSize = 9.sp
                    )
                }
                OutlinedTextField(value = frameText, onValueChange = { frameText = it.filter(Char::isDigit).take(6) }, label = { Text("Fotograma") }, singleLine = true)
                Button(onClick = {
                    val frame = frameText.toIntOrNull() ?: 0
                    if (selectedPart != null) {
                        val key = RigPartKeyframe(frame = frame, transform = selectedPart.transform, depth = selectedPart.depth, visible = selectedPart.visible)
                        onChange(rig.copy(parts = rig.parts.map { if (it.id == selectedPart.id) it.copy(keyframes = (it.keyframes.filterNot { k -> k.frame == frame } + key).sortedBy { k -> k.frame }) else it }))
                    }
                }, enabled = selectedPart != null) { Text("Crear clave para pieza seleccionada") }
                Button(onClick = {
                    val frame = frameText.toIntOrNull() ?: previewFrame.toInt()
                    val updatedParts = rig.parts.map { part ->
                        val key = RigPartKeyframe(
                            frame = frame,
                            transform = part.transform,
                            depth = part.depth,
                            visible = part.visible,
                            variantId = null
                        )
                        part.copy(keyframes = (part.keyframes.filterNot { it.frame == frame } + key).sortedBy { it.frame })
                    }
                    onChange(rig.copy(parts = updatedParts))
                    previewFrame = frame.toFloat()
                }, enabled = rig.parts.isNotEmpty()) { Text("Crear claves para todas las piezas") }
                OutlinedTextField(value = poseName, onValueChange = { poseName = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Nombre de pose") }, singleLine = true)
                Button(onClick = {
                    val pose = RigPose(name = poseName, transforms = rig.parts.associate { it.id to it.transform }, variants = emptyMap())
                    onChange(rig.copy(poses = rig.poses + pose))
                }, enabled = rig.parts.isNotEmpty()) { Text("Guardar pose actual") }
                rig.poses.forEach { pose ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(pose.name, color = textMain, modifier = Modifier.weight(1f), fontSize = 11.sp)
                        TextButton(onClick = {
                            val frame = frameText.toIntOrNull() ?: previewFrame.toInt()
                            onChange(RigAnimationEngine.applyPose(rig, pose, frame))
                            previewFrame = frame.toFloat()
                        }) { Text("Aplicar en fotograma") }
                        TextButton(onClick = { onChange(rig.copy(poses = rig.poses.filterNot { it.id == pose.id })) }) { Text("Eliminar") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModuleCard(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(12.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(title, color = textMain, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = accent, fontSize = 9.sp)
        content()
    }
}
