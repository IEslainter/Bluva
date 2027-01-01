package com.eslainter.bluva.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import com.eslainter.bluva.data.AnimationProject
import com.eslainter.bluva.ui.*

@Composable
fun EditorTopBar(
    project: AnimationProject,
    onBack: () -> Unit,
    onFps: () -> Unit,
    onSettings: () -> Unit,
    playing: Boolean,
    frameIndex: Int,
    frameCount: Int,
    onPlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().height(38.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 5.dp, vertical = 2.dp)) {
            Text("← Proyectos", fontSize = 11.sp)
        }
        Text(project.name, color = textMain, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            TextButton(onClick = onPrevious, contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)) { Text("◀", color = textMain, fontSize = 10.sp) }
            TextButton(onClick = onPlay, contentPadding = PaddingValues(horizontal = 3.dp, vertical = 2.dp)) { Text(if (playing) "Ⅱ" else "▶", color = accent, fontSize = 13.sp) }
            TextButton(onClick = onNext, contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)) { Text("▶|", color = textMain, fontSize = 10.sp) }
            Text("${frameIndex + 1}/$frameCount", color = Color.Gray, fontSize = 8.sp)
            TextButton(onClick = onFps, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)) { Text("${project.fps} FPS", color = accent, fontSize = 9.sp) }
            TextButton(onClick = onSettings, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)) { Text("⚙", color = textMain, fontSize = 13.sp) }
        }
    }
}

@Composable
fun ToolRail(
    selectedTool: String,
    onTool: (String) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit
) {
    Column(
        Modifier.width(58.dp).fillMaxHeight().clip(RoundedCornerShape(10.dp))
            .background(panel).padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        listOf("Lápiz", "Pincel", "Marcador", "Borrador", "Línea", "Rectángulo", "Elipse").forEach {
            ToolButton(it, selectedTool == it) { onTool(it) }
        }
        Divider(color = panel2)
        ToolButton("Deshacer", false, onUndo)
        ToolButton("Rehacer", false, onRedo)
    }
}

@Composable
fun ToolButton(name: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(7.dp))
            .background(if (selected) accent else panel2)
            .clickable(onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 8.dp),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        Text(
            when (name) {
                "Rectángulo" -> "Rect."
                "Deshacer" -> "Undo"
                "Rehacer" -> "Redo"
                else -> name
            },
            color = if (selected) Color.White else textMain,
            fontSize = 9.sp,
            maxLines = 1
        )
    }
}
