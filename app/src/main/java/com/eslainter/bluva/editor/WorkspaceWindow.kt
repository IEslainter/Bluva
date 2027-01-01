package com.eslainter.bluva.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.eslainter.bluva.ui.accent
import com.eslainter.bluva.ui.panel
import com.eslainter.bluva.ui.panel2
import com.eslainter.bluva.ui.textMain
import kotlin.math.roundToInt

@Composable
fun WorkspaceWindow(
    title: String,
    initialOffset: IntOffset,
    initialWidth: androidx.compose.ui.unit.Dp,
    initialHeight: androidx.compose.ui.unit.Dp,
    onClose: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    val density = LocalDensity.current
    var offset by remember(title) { mutableStateOf(initialOffset) }
    var width by remember(title) { mutableStateOf(initialWidth) }
    var height by remember(title) { mutableStateOf(initialHeight) }

    Column(
        Modifier.offset { offset }
            .width(width.coerceAtLeast(190.dp))
            .height(height.coerceAtLeast(100.dp))
            .clip(RoundedCornerShape(9.dp))
            .background(panel)
    ) {
        Row(
            Modifier.fillMaxWidth().height(30.dp).background(panel2)
                .pointerInput(title) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        offset = IntOffset(offset.x + drag.x.roundToInt(), offset.y + drag.y.roundToInt())
                    }
                }.padding(start = 9.dp, end = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, color = textMain, modifier = Modifier.weight(1f), maxLines = 1)
            androidx.compose.material3.TextButton(
                onClick = onClose,
                contentPadding = PaddingValues(horizontal = 5.dp, vertical = 0.dp)
            ) { Text("×", color = accent) }
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(5.dp), content = content)
        Box(
            Modifier.align(Alignment.End).size(22.dp)
                .pointerInput(title) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        with(density) {
                            width = (width + drag.x.toDp()).coerceAtLeast(190.dp)
                            height = (height + drag.y.toDp()).coerceAtLeast(100.dp)
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Text("◢", color = Color.Gray)
        }
    }
}
