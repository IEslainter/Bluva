package com.eslainter.bluva.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.eslainter.bluva.data.DrawingStroke
import com.eslainter.bluva.data.ReusableDrawing

@Composable
fun DrawingLibraryDialog(
    drawings: List<ReusableDrawing>,
    currentStrokes: List<DrawingStroke>,
    onSave: (String, String) -> Unit,
    onInsert: (ReusableDrawing) -> Unit,
    onDelete: (String) -> Unit,
    onClose: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("General") }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Biblioteca de dibujos") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Guarda dibujos completos o partes del personaje para reutilizarlos en otros fotogramas.")
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    label = { Text("Nombre del dibujo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it.take(40) },
                    label = { Text("Personaje o categoría") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(
                    enabled = name.isNotBlank() && currentStrokes.isNotEmpty(),
                    onClick = {
                        onSave(name.trim(), category.trim().ifBlank { "General" })
                        name = ""
                    }
                ) {
                    Text("Guardar dibujo actual (" + currentStrokes.size + " trazos)")
                }
                HorizontalDivider()
                Text("Dibujos guardados: " + drawings.size)
                if (drawings.isEmpty()) {
                    Text("Todavía no hay dibujos guardados.")
                } else {
                    drawings.forEach { drawing ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(drawing.name)
                            Text(drawing.category)
                            Row {
                                TextButton(onClick = { onInsert(drawing) }) {
                                    Text("Usar en este fotograma")
                                }
                                TextButton(onClick = { onDelete(drawing.id) }) {
                                    Text("Eliminar")
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) { Text("Cerrar") }
        }
    )
}
