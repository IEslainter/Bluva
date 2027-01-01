package com.eslainter.bluva.editor

import com.eslainter.bluva.*
import com.eslainter.bluva.data.*
import com.eslainter.bluva.ui.*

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
fun ColorPalette(selected: Int, onColor: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        palette.forEach { color ->
            Box(
                Modifier
                    .size(27.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(color))
                    .clickable { onColor(color) }
                    .padding(2.dp)
            ) {
                if (selected == color) {
                    Box(
                        Modifier.fillMaxSize()
                            .clip(RoundedCornerShape(50))
                            .background(Color.Transparent)
                    )
                }
            }
        }
    }
}

@Composable
fun PropertiesPanel(
    color: Int,
    onColor: (Int) -> Unit,
    size: Float,
    onSize: (Float) -> Unit,
    onion: Boolean,
    onOnion: (Boolean) -> Unit,
    fps: Int,
    onFps: () -> Unit,
    playing: Boolean,
    onPlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Column(
        Modifier.width(178.dp).fillMaxHeight()
            .clip(RoundedCornerShape(10.dp))
            .background(panel)
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("PROPIEDADES", color = Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text("Color", color = textMain, fontSize = 12.sp)
        ColorPalette(color, onColor)
        Divider(color = panel2)
        Text("Tamaño: ${size.toInt()} px", color = textMain, fontSize = 12.sp)
        Slider(value = size, onValueChange = onSize, valueRange = 1f..35f)
        Divider(color = panel2)
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text("Onion skin", color = textMain, fontSize = 11.sp)
            Spacer(Modifier.weight(1f))
            Switch(checked = onion, onCheckedChange = onOnion)
        }
        Divider(color = panel2)
        TextButton(onClick = onFps) { Text("$fps FPS") }
        Button(
            onClick = onPlay,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = accent)
        ) {
            Text(if (playing) "Pausar" else "Reproducir", color = bg)
        }
        OutlinedButton(onClick = onPrevious, modifier = Modifier.fillMaxWidth()) {
            Text("Anterior")
        }
        OutlinedButton(onClick = onNext, modifier = Modifier.fillMaxWidth()) {
            Text("Siguiente")
        }
    }
}
