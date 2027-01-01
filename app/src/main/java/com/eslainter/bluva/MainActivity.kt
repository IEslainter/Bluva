
package com.eslainter.bluva

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            BluvaApp()
        }
    }
}

data class DrawingStroke(
    val path: Path,
    val color: Color,
    val width: Float
)

@Composable
fun BluvaApp() {
    val strokes = remember { mutableStateListOf<DrawingStroke>() }
    var currentStroke by remember { mutableStateOf<Path?>(null) }
    var selectedTool by remember { mutableStateOf("Pincel") }

    val currentColor =
        if (selectedTool == "Borrador") Color.White
        else Color(0xFF2585D1)

    MaterialTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF101820))
                .padding(16.dp)
        ) {
            Text(
                "BLUVA",
                style = MaterialTheme.typography.headlineMedium,
                color = Color(0xFFB9DEFF)
            )

            Text(
                "2D ANIMATION STUDIO",
                color = Color.LightGray
            )

            Spacer(Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = {
                    selectedTool = "Pincel"
                }) {
                    Text("Pincel")
                }

                Button(onClick = {
                    selectedTool = "Borrador"
                }) {
                    Text("Borrador")
                }

                Button(onClick = {
                    strokes.clear()
                    currentStroke = null
                }) {
                    Text("Limpiar")
                }
            }

            Spacer(Modifier.height(16.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color.White, RoundedCornerShape(12.dp))
                    .pointerInput(selectedTool) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                val path = Path().apply {
                                    moveTo(offset.x, offset.y)
                                }

                                currentStroke = path
                            },
                            onDrag = { change, _ ->
                                currentStroke?.lineTo(
                                    change.position.x,
                                    change.position.y
                                )
                                change.consume()
                            },
                            onDragEnd = {
                                currentStroke?.let { path ->
                                    strokes.add(
                                        DrawingStroke(
                                            path = path,
                                            color = currentColor,
                                            width = if (
                                                selectedTool == "Borrador"
                                            ) 30f else 5f
                                        )
                                    )
                                }

                                currentStroke = null
                            }
                        )
                    }
            ) {
                strokes.forEach { stroke ->
                    drawPath(
                        path = stroke.path,
                        color = stroke.color,
                        style = Stroke(width = stroke.width)
                    )
                }

                currentStroke?.let { path ->
                    drawPath(
                        path = path,
                        color = currentColor,
                        style = Stroke(
                            width = if (
                                selectedTool == "Borrador"
                            ) 30f else 5f
                        )
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                "Herramienta: $selectedTool",
                color = Color.White
            )
        }
    }
}
