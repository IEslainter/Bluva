package com.eslainter.bluva.editor

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eslainter.bluva.data.*
import com.eslainter.bluva.ui.*

@Composable
fun CharacterPickerDialog(
    snapshot: CharacterLibrarySnapshot,
    onInsert: (CharacterAsset) -> Unit,
    onClose: () -> Unit
) {
    var characterId by remember(snapshot.characters) { mutableStateOf(snapshot.characters.firstOrNull()?.id.orEmpty()) }
    var folderPath by remember { mutableStateOf("") }
    val character = snapshot.characters.firstOrNull { it.id == characterId }
    val allFolders = snapshot.folders[characterId].orEmpty()
    val prefix = if (folderPath.isBlank()) "" else "$folderPath/"
    val childFolders = allFolders.filter { it.startsWith(prefix) }
        .map { it.removePrefix(prefix).substringBefore("/") }.filter { it.isNotBlank() }.distinct().sorted()
    val assets = snapshot.assets.filter { it.characterId == characterId && it.folderPath == folderPath && !it.originalName.endsWith(".bluva", true) }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Personajes") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                if (snapshot.characters.isEmpty()) {
                    Text("Todavía no hay personajes. Crea uno desde la Biblioteca global.", color = MaterialTheme.colorScheme.onSurface)
                } else {
                    Text("Personaje", fontSize = 11.sp)
                    snapshot.characters.forEach { item ->
                        TextButton(onClick = { characterId = item.id; folderPath = "" }) {
                            Text(if (item.id == characterId) "●  ${item.name}" else item.name)
                        }
                    }
                    Divider()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { folderPath = "" }, enabled = folderPath.isNotBlank()) { Text("Raíz") }
                        if (folderPath.isNotBlank()) {
                            Text(folderPath, fontSize = 10.sp)
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { folderPath = folderPath.substringBeforeLast('/', "") }) { Text("‹") }
                        }
                    }
                    childFolders.forEach { folder ->
                        TextButton(onClick = { folderPath = listOf(folderPath, folder).filter { it.isNotBlank() }.joinToString("/") }) {
                            Text("📁  $folder")
                        }
                    }
                    Divider()
                    Text("Dibujos", fontSize = 11.sp)
                    assets.forEach { asset ->
                        val bitmap = remember(asset.localPath) { runCatching { BitmapFactory.decodeFile(asset.localPath)?.asImageBitmap() }.getOrNull() }
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(7.dp)).background(panel)
                                .clickable(enabled = asset.strokes.isNotEmpty() || asset.mimeType == "image/png" || asset.mimeType == "image/jpeg" || asset.mimeType == "image/svg+xml" || asset.originalName.endsWith(".svg", true) || asset.originalName.endsWith(".psd", true)) { onInsert(asset) }.padding(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(54.dp).clip(RoundedCornerShape(5.dp)).background(panel2), contentAlignment = Alignment.Center) {
                                if (bitmap != null) Image(bitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                                else Text(if (asset.strokes.isNotEmpty()) "DIBUJO" else asset.originalName.substringAfterLast('.', "FILE").uppercase(), color = accent, fontSize = 10.sp)
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(asset.name, fontSize = 11.sp, color = textMain)
                                Text(asset.originalName, fontSize = 8.sp, color = androidx.compose.ui.graphics.Color.Gray, maxLines = 1)
                            }
                            Text(if (asset.strokes.isNotEmpty() || asset.mimeType == "image/png" || asset.mimeType == "image/jpeg" || asset.mimeType == "image/svg+xml" || asset.originalName.endsWith(".svg", true) || asset.originalName.endsWith(".psd", true)) "Insertar" else "Solo archivo", color = accent, fontSize = 10.sp)
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                    if (childFolders.isEmpty() && assets.isEmpty()) Text("Esta carpeta está vacía.", color = androidx.compose.ui.graphics.Color.Gray, fontSize = 10.sp)
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Cerrar") } }
    )
}
