
package com.eslainter.bluva

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BluvaApp()
        }
    }
}

@Composable
fun BluvaApp() {
    var selectedTool by remember { mutableStateOf("Pincel") }

    MaterialTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF101820))
                .padding(16.dp)
        ) {
            Text(
                text = "BLUVA",
                style = MaterialTheme.typography.headlineMedium,
                color = Color(0xFFB9DEFF)
            )

            Text(
                text = "2D ANIMATION STUDIO",
                color = Color.LightGray
            )

            Spacer(Modifier.height(20.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { selectedTool = "Pincel" }) {
                    Text("Pincel")
                }
                Button(onClick = { selectedTool = "Borrador" }) {
                    Text("Borrador")
                }
            }

            Spacer(Modifier.height(16.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color(0xFFF5F5F5), RoundedCornerShape(12.dp))
            ) {
                drawCircle(
                    color = Color(0xFF72BCEB),
                    radius = 35f,
                    center = Offset(size.width / 2, size.height / 2)
                )
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = "Herramienta: $selectedTool",
                color = Color.White
            )

            Text(
                text = "BLUVA · Proyecto 001",
                color = Color.LightGray
            )
        }
    }
}
