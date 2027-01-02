package com.eslainter.bluva.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eslainter.bluva.data.*
import java.util.UUID

@Composable
fun CharacterLibraryScreen(
    snapshot: CharacterLibrarySnapshot,
    onSnapshotChange: (CharacterLibrarySnapshot) -> Unit,
    onImport: (String, String) -> Unit,
    onBack: () -> Unit
) {
    var selectedCharacter by remember { mutableStateOf<String?>(null) }
    var folderPath by remember { mutableStateOf("") }
    var showNewCharacter by remember { mutableStateOf(false) }
    var showNewFolder by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    val character = snapshot.characters.firstOrNull { it.id == selectedCharacter }
    val folders = snapshot.folders[selectedCharacter].orEmpty()
    val prefix = if (folderPath.isBlank()) "" else "$folderPath/"
    val childFolders = folders.filter { path ->
        path.startsWith(prefix) && path.removePrefix(prefix).isNotBlank() && !path.removePrefix(prefix).contains("/")
    }.map { it.removePrefix(prefix) }.distinct().sorted()
    val visibleAssets = snapshot.assets.filter { it.characterId == selectedCharacter && it.folderPath == folderPath }

    Column(Modifier.fillMaxSize().background(bg).padding(14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Personajes", color = textMain, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onBack) { Text("Cerrar") }
        }
        Text("Biblioteca global · disponible en todos tus proyectos", color = Color.Gray, fontSize = 10.sp)
        Spacer(Modifier.height(12.dp))
        if (character == null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Elige un personaje", color = textMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Button(onClick = { name = ""; showNewCharacter = true }) { Text("+ Crear personaje") }
            }
            Spacer(Modifier.height(10.dp))
            if (snapshot.characters.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Todavía no hay personajes. Crea uno para comenzar.", color = Color.Gray)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    snapshot.characters.forEach { item ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(panel)
                                .clickable { selectedCharacter = item.id; folderPath = "" }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("▣", color = accent, fontSize = 20.sp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(item.name, color = textMain, fontWeight = FontWeight.SemiBold)
                                Text("${snapshot.assets.count { it.characterId == item.id }} archivos", color = Color.Gray, fontSize = 10.sp)
                            }
                            Text("›", color = accent, fontSize = 22.sp)
                        }
                    }
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { selectedCharacter = null; folderPath = "" }) { Text("‹ Personajes") }
                Text(character.name, color = textMain, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { name = ""; showNewFolder = true }) { Text("+ Carpeta") }
                Button(onClick = { onImport(character.id, folderPath) }) { Text("Subir archivos") }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { folderPath = "" }, enabled = folderPath.isNotBlank()) { Text("Raíz") }
                if (folderPath.isNotBlank()) {
                    Text(" / ", color = Color.Gray)
                    Text(folderPath, color = accent, fontSize = 11.sp)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { folderPath = folderPath.substringBeforeLast('/', "") }) { Text("‹ Atrás") }
                }
            }
            Spacer(Modifier.height(6.dp))
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 112.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                items(childFolders, key = { "folder:$it" }) { folder ->
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(panel)
                            .clickable { folderPath = listOf(folderPath, folder).filter { it.isNotBlank() }.joinToString("/") }
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("📁", fontSize = 28.sp)
                        Text(folder, color = textMain, fontSize = 11.sp, maxLines = 2)
                    }
                }
                items(visibleAssets, key = { it.id }) { asset ->
                    val bitmap = remember(asset.localPath) { runCatching { BitmapFactory.decodeFile(asset.localPath)?.asImageBitmap() }.getOrNull() }
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(panel).padding(7.dp)) {
                        Box(Modifier.fillMaxWidth().height(94.dp).clip(RoundedCornerShape(6.dp)).background(panel2), contentAlignment = Alignment.Center) {
                            if (bitmap != null && asset.mimeType.startsWith("image/")) {
                                Image(bitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                            } else {
                                Text(asset.originalName.substringAfterLast('.', "FILE").uppercase(), color = accent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(asset.name, color = textMain, fontSize = 10.sp, maxLines = 2)
                        Text(asset.originalName.substringAfterLast('.', "archivo").uppercase(), color = Color.Gray, fontSize = 8.sp)
                    }
                }
            }
        }
    }

    if (showNewCharacter) {
        AlertDialog(
            onDismissRequest = { showNewCharacter = false },
            title = { Text("Nuevo personaje") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it.take(80) }, label = { Text("Nombre") }, singleLine = true) },
            confirmButton = { TextButton(onClick = {
                runCatching {
                    require(snapshot.characters.none { it.name.equals(name.trim(), true) }) { "Ese personaje ya existe" }
                    snapshot.copy(characters = snapshot.characters + LibraryCharacter(UUID.randomUUID().toString(), name.trim()))
                }.onSuccess(onSnapshotChange)
                showNewCharacter = false
            }, enabled = name.isNotBlank()) { Text("Crear") } },
            dismissButton = { TextButton(onClick = { showNewCharacter = false }) { Text("Cancelar") } }
        )
    }
    if (showNewFolder && character != null) {
        AlertDialog(
            onDismissRequest = { showNewFolder = false },
            title = { Text("Nueva carpeta") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it.take(80) }, label = { Text("Nombre") }, singleLine = true) },
            confirmButton = { TextButton(onClick = {
                runCatching {
                    val segment = name.trim().replace(Regex("[/\\\\\\u0000-\\u001F]"), "_").take(80)
                    val path = listOf(folderPath.trim('/'), segment).filter { it.isNotBlank() }.joinToString("/")
                    val existing = snapshot.folders[character.id].orEmpty()
                    require(existing.none { it.equals(path, true) }) { "Esa carpeta ya existe" }
                    snapshot.copy(folders = snapshot.folders + (character.id to (existing + path)))
                }.onSuccess(onSnapshotChange)
                showNewFolder = false
            }, enabled = name.isNotBlank()) { Text("Crear") } },
            dismissButton = { TextButton(onClick = { showNewFolder = false }) { Text("Cancelar") } }
        )
    }
}
