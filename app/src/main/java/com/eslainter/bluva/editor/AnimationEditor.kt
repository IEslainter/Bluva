package com.eslainter.bluva.editor

import com.eslainter.bluva.data.AnimationFrame
import com.eslainter.bluva.data.AnimationProject
import com.eslainter.bluva.data.DrawingPoint
import com.eslainter.bluva.data.DrawingStroke
import com.eslainter.bluva.ui.bg
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AnimationEditor(
    project: AnimationProject,
    onChange: (AnimationProject) -> Unit,
    onBack: () -> Unit
) {
    var selectedFrame by remember(project.id) { mutableIntStateOf(0) }
    var selectedColor by remember(project.id) { mutableIntStateOf(0xFF2585D1.toInt()) }
    var currentPoints by remember(project.id) { mutableStateOf(emptyList<DrawingPoint>()) }

    val frame = project.frames.getOrElse(selectedFrame) { AnimationFrame() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onBack) { Text("Volver") }
            Text(project.name, color = Color.White, fontSize = 18.sp)
            Text("${project.fps} FPS", color = Color.White)
        }

        Canvas(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 12.dp)
                .background(Color.White)
                .pointerInput(project.id, selectedFrame, selectedColor) {
                    detectDragGestures(
                        onDragStart = { start ->
                            currentPoints = listOf(DrawingPoint(start.x, start.y))
                        },
                        onDrag = { change, _ ->
                            currentPoints = currentPoints + DrawingPoint(
                                change.position.x,
                                change.position.y
                            )
                            change.consume()
                        },
                        onDragEnd = {
                            if (currentPoints.isNotEmpty()) {
                                val updatedFrame = frame.copy(
                                    strokes = frame.strokes + DrawingStroke(
                                        points = currentPoints,
                                        color = selectedColor,
                                        width = 5f,
                                        type = "freehand"
                                    )
                                )
                                val updatedFrames = project.frames.toMutableList()
                                while (updatedFrames.size <= selectedFrame) {
                                    updatedFrames.add(AnimationFrame())
                                }
                                updatedFrames[selectedFrame] = updatedFrame
                                onChange(project.copy(frames = updatedFrames))
                            }
                            currentPoints = emptyList()
                        }
                    )
                }
        ) {
            frame.strokes.forEach { drawAnimationStroke(it) }
            if (currentPoints.isNotEmpty()) {
                drawAnimationStroke(
                    DrawingStroke(
                        points = currentPoints,
                        color = selectedColor,
                        width = 5f,
                        type = "freehand"
                    )
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                0xFF202020.toInt(),
                0xFF2585D1.toInt(),
                0xFFE34D59.toInt(),
                0xFF42A875.toInt(),
                0xFFFFB347.toInt(),
                0xFF9B72CF.toInt()
            ).forEach { color ->
                Button(
                    onClick = { selectedColor = color },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(color)
                    ),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.size(34.dp)
                ) {}
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(
                enabled = selectedFrame > 0,
                onClick = { selectedFrame-- }
            ) { Text("Anterior") }

            Text(
                "Fotograma ${selectedFrame + 1} / ${project.frames.size}",
                color = Color.White
            )

            TextButton(
                onClick = {
                    val frames = project.frames.toMutableList()
                    frames.add(AnimationFrame())
                    selectedFrame = frames.lastIndex
                    onChange(project.copy(frames = frames))
                }
            ) { Text("+ Fotograma") }
        }
    }
}
