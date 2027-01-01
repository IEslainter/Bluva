
package com.eslainter.bluva

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BluvaApp()
        }
    }
}

data class DrawingStroke(
    val points: List<Offset>,
    val color: Color,
    val width: Float
)

data class AnimationFrame(
    val strokes: List<DrawingStroke> = emptyList()
)

@Composable
fun BluvaApp() {
    val frames = remember {
        mutableStateListOf(AnimationFrame())
    }

    val currentPoints = remember {
        mutableStateListOf<Offset>()
    }

    var selectedFrame by remember { mutableIntStateOf(0) }
    var selectedTool by remember { mutableStateOf("Pincel") }
    var isPlaying by remember { mutableStateOf(false) }
    var fps by remember { mutableIntStateOf(12) }

    val backgroundColor = Color(0xFFF8F9FC)
    val darkColor = Color(0xFF111827)
    val accentColor = Color(0xFF69A9E8)

    LaunchedEffect(isPlaying, fps) {
        while (isPlaying) {
            delay(1000L / fps)
            selectedFrame = (selectedFrame + 1) % frames.size
        }
    }

    MaterialTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(darkColor)
                .padding(14.dp)
        ) {
            // CABECERA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        "BLUVA",
                        color = Color(0xFFB9DEFF),
                        style = MaterialTheme.typography.headlineMedium
                    )

                    Text(
                        "2D ANIMATION STUDIO",
                        color = Color.LightGray,
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                Text(
                    "PROJECT 01",
                    color = Color.Gray,
                    style = MaterialTheme.typography.labelMedium
                )
            }

            Spacer(Modifier.height(18.dp))

            Text(
                "HERRAMIENTAS",
                color = Color.Gray,
                style = MaterialTheme.typography.labelSmall
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                ToolButton(
                    text = "Pincel",
                    selected = selectedTool == "Pincel",
                    modifier = Modifier.weight(1f)
                ) {
                    selectedTool = "Pincel"
                }

                ToolButton(
                    text = "Borrador",
                    selected = selectedTool == "Borrador",
                    modifier = Modifier.weight(1f)
                ) {
                    selectedTool = "Borrador"
                }

                OutlinedButton(
                    onClick = {
                        val strokes = frames[selectedFrame].strokes

                        if (strokes.isNotEmpty()) {
                            frames[selectedFrame] =
                                frames[selectedFrame].copy(
                                    strokes = strokes.dropLast(1)
                                )
                        }
                    },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(4.dp)
                ) {
                    Text("Deshacer")
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "LIENZO",
                    color = Color.Gray,
                    style = MaterialTheme.typography.labelSmall
                )

                Text(
                    "Fotograma ${selectedFrame + 1}",
                    color = Color.LightGray,
                    style = MaterialTheme.typography.labelSmall
                )
            }

            Spacer(Modifier.height(8.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(backgroundColor)
                    .pointerInput(selectedTool, selectedFrame) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                currentPoints.clear()
                                currentPoints.add(offset)
                            },
                            onDrag = { change, _ ->
                                currentPoints.add(change.position)
                                change.consume()
                            },
                            onDragEnd = {
                                if (currentPoints.isNotEmpty()) {
                                    val color =
                                        if (selectedTool == "Borrador") {
                                            backgroundColor
                                        } else {
                                            Color(0xFF2585D1)
                                        }

                                    val width =
                                        if (selectedTool == "Borrador") {
                                            28f
                                        } else {
                                            5f
                                        }

                                    val newStroke = DrawingStroke(
                                        points = currentPoints.toList(),
                                        color = color,
                                        width = width
                                    )

                                    frames[selectedFrame] =
                                        frames[selectedFrame].copy(
                                            strokes = frames[selectedFrame]
                                                .strokes + newStroke
                                        )
                                }

                                currentPoints.clear()
                            },
                            onDragCancel = {
                                currentPoints.clear()
                            }
                        )
                    }
            ) {
                val frame = frames[selectedFrame]

                fun drawStroke(stroke: DrawingStroke) {
                    if (stroke.points.isEmpty()) return

                    if (stroke.points.size == 1) {
                        drawCircle(
                            color = stroke.color,
                            radius = stroke.width * density / 2,
                            center = stroke.points.first()
                        )
                    } else {
                        val path = Path().apply {
                            moveTo(
                                stroke.points.first().x,
                                stroke.points.first().y
                            )

                            stroke.points.drop(1).forEach { point ->
                                lineTo(point.x, point.y)
                            }
                        }

                        drawPath(
                            path = path,
                            color = stroke.color,
                            style = Stroke(
                                width = stroke.width * density
                            )
                        )
                    }
                }

                frame.strokes.forEach { stroke ->
                    drawStroke(stroke)
                }

                if (currentPoints.isNotEmpty()) {
                    drawStroke(
                        DrawingStroke(
                            points = currentPoints.toList(),
                            color = if (selectedTool == "Borrador") {
                                backgroundColor
                            } else {
                                Color(0xFF2585D1)
                            },
                            width = if (selectedTool == "Borrador") {
                                28f
                            } else {
                                5f
                            }
                        )
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // TIMELINE
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "FOTOGRAMAS",
                    color = Color.Gray,
                    style = MaterialTheme.typography.labelSmall
                )

                Text(
                    "${frames.size} frames • $fps FPS",
                    color = Color.LightGray,
                    style = MaterialTheme.typography.labelSmall
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                frames.forEachIndexed { index, item ->
                    Column(
                        modifier = Modifier
                            .width(62.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                if (selectedFrame == index) {
                                    Color(0xFF294C70)
                                } else {
                                    Color(0xFF263244)
                                }
                            )
                            .clickable {
                                isPlaying = false
                                currentPoints.clear()
                                selectedFrame = index
                            }
                            .padding(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(43.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(backgroundColor)
                        ) {
                            Canvas(Modifier.fillMaxSize()) {
                                item.strokes.forEach { stroke ->
                                    if (stroke.points.isNotEmpty()) {
                                        val path = Path().apply {
                                            moveTo(
                                                stroke.points.first().x / 4,
                                                stroke.points.first().y / 4
                                            )

                                            stroke.points.drop(1).forEach {
                                                lineTo(
                                                    it.x / 4,
                                                    it.y / 4
                                                )
                                            }
                                        }

                                        drawPath(
                                            path = path,
                                            color = stroke.color,
                                            style = Stroke(
                                                width = stroke.width / 2
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(5.dp))

                        Text(
                            "${index + 1}",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                Button(
                    onClick = {
                        isPlaying = false
                        currentPoints.clear()
                        frames.add(AnimationFrame())
                        selectedFrame = frames.lastIndex
                    },
                    modifier = Modifier
                        .width(62.dp)
                        .height(76.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("+")
                }
            }

            Spacer(Modifier.height(12.dp))

            // REPRODUCCIÓN
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        isPlaying = !isPlaying
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor
                    )
                ) {
                    Text(
                        if (isPlaying) "Pausar" else "Reproducir",
                        color = darkColor
                    )
                }

                OutlinedButton(
                    onClick = {
                        isPlaying = false
                        currentPoints.clear()

                        frames.removeAt(selectedFrame)

                        if (frames.isEmpty()) {
                            frames.add(AnimationFrame())
                        }

                        selectedFrame = selectedFrame.coerceAtMost(
                            frames.lastIndex
                        )
                    },
                    enabled = frames.size > 1,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Eliminar frame")
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "VELOCIDAD",
                    color = Color.Gray,
                    style = MaterialTheme.typography.labelSmall
                )

                Text(
                    "$fps FPS",
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall
                )
            }

            Slider(
                value = fps.toFloat(),
                onValueChange = {
                    fps = it.toInt().coerceIn(1, 24)
                },
                valueRange = 1f..24f,
                steps = 22
            )
        }
    }
}

@Composable
fun ToolButton(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(4.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) {
                Color(0xFF315D86)
            } else {
                Color(0xFF263244)
            }
        )
    ) {
        Text(text)
    }
}
