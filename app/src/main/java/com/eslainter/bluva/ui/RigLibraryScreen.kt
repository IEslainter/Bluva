package com.eslainter.bluva.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
    val selected = draft ?: rigs.firstOrNull { it.id == selectedId }

    Column(Modifier.fillMaxSize().background(bg).padding(14.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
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
            if (rigs.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                        Text("Todavía no hay personajes", color = textMain, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text("Crea un rig para comenzar a construir tu personaje.", color = Color.Gray, fontSize = 10.sp)
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(rigs, key = { it.id }) { rig ->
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
        } else {
            RigEditorPanel(
                rig = selected,
                onChange = { draft = it },
                onSave = { onSave(selected); draft = selected.copy(version = selected.version + 1) },
                onDelete = { onDelete(selected); draft = null; selectedId = null }
            )
        }
    }
    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Crear personaje") },
            text = {
                OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Nombre del personaje") }, singleLine = true)
            },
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
private fun RigEditorPanel(
    rig: RigCharacter,
    onChange: (RigCharacter) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit
) {
    var partName by remember(rig.id) { mutableStateOf("") }
    var expanded by remember { mutableStateOf(true) }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        OutlinedTextField(
            value = rig.name, onValueChange = { onChange(rig.copy(name = it)) },
            modifier = Modifier.fillMaxWidth(), label = { Text("Nombre") }, singleLine = true
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { expanded = !expanded }, modifier = Modifier.weight(1f)) {
                Text(if (expanded) "Ocultar piezas" else "Mostrar piezas")
            }
            Button(onClick = onSave, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = accent)) {
                Text("Guardar", color = Color(0xFF101923))
            }
        }
        if (expanded) {
            Text("Jerarquía de piezas · ${rig.parts.size}", color = textMain, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                OutlinedTextField(value = partName, onValueChange = { partName = it }, modifier = Modifier.weight(1f), label = { Text("Nueva pieza") }, singleLine = true)
                TextButton(onClick = {
                    if (partName.isNotBlank()) {
                        onChange(rig.copy(parts = rig.parts + RigPart(name = partName.trim())))
                        partName = ""
                    }
                }) { Text("Añadir") }
            }
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                items(rig.parts, key = { it.id }) { part ->
                    Row(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(8.dp)).padding(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(part.name, color = textMain, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text("Profundidad ${part.depth} · ${part.keyframes.size} claves", color = Color.Gray, fontSize = 9.sp)
                        }
                        TextButton(onClick = { onChange(rig.copy(parts = rig.parts.map { if (it.id == part.id) it.copy(visible = !it.visible) else it })) }) {
                            Text(if (part.visible) "Visible" else "Oculta", fontSize = 9.sp)
                        }
                        TextButton(onClick = { onChange(rig.copy(parts = rig.parts.filterNot { it.id == part.id })) }) {
                            Text("Quitar", color = Color(0xFFFF9292), fontSize = 9.sp)
                        }
                    }
                }
            }
            Text("Articulaciones: ${rig.joints.size} · Controladores: ${rig.controllers.size} · Poses: ${rig.poses.size}", color = Color.Gray, fontSize = 10.sp)
        }
        OutlinedButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) { Text("Eliminar personaje", color = Color(0xFFFF9292)) }
    }
}
