package com.eslainter.bluva.editor

import androidx.compose.runtime.*
import androidx.compose.ui.text.font.FontWeight
import com.eslainter.bluva.*
import com.eslainter.bluva.data.*
import com.eslainter.bluva.ui.*

import com.eslainter.bluva.ui.*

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

@Composable
fun EditorTopBar(project: AnimationProject, onBack: () -> Unit, onFps: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(42.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 8.dp)) {
            Text("← Proyectos")
        }
        Text(project.name, color = textMain, fontWeight = FontWeight.SemiBold)
        TextButton(onClick = onFps, contentPadding = PaddingValues(horizontal = 8.dp)) {
            Text("${project.fps} FPS", color = accent)
        }
    }
}

@Composable
fun ToolRail(
    selectedTool: String,
    onTool: (String) -> Unit,
    onUndo: () -> Unit
) {
    Column(
        Modifier.width(62.dp).fillMaxHeight()
            .clip(RoundedCornerShape(10.dp))
            .background(panel)
            .padding(5.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        listOf("Lápiz", "Pincel", "Marcador", "Borrador", "Línea").forEach {
            ToolButton(it, selectedTool == it) { onTool(it) }
        }
        Divider(color = panel2)
        ToolButton("Deshacer", false, onUndo)
    }
}

@Composable
fun ToolButton(name: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(if (selected) Color(0xFF315D86) else panel2)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 9.dp),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        Text(
            name,
            color = if (selected) Color.White else textMain,
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}
