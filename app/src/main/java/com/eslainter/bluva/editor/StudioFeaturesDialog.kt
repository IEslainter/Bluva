package com.eslainter.bluva.editor

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eslainter.bluva.data.AnimationProject
import com.eslainter.bluva.data.AudioTimelineEngine

@Composable
fun StudioFeaturesDialog(
    project: AnimationProject,
    selectedFrame: Int,
    onProjectChange: (AnimationProject) -> Unit,
    onChooseAudio: () -> Unit,
    onToggleAudioPreview: () -> Unit,
    audioPlaying: Boolean,
    onExportSequence: () -> Unit,
    onExportSpriteSheet: () -> Unit,
    onClose: () -> Unit
) {
    var section by remember { mutableStateOf("Pinceles") }
    val cues = listOf("A", "E", "I", "O", "U", "M-B-P", "F-V", "L", "Sonrisa", "Cerrada", "Abierta")
    val presets = listOf("Lápiz", "Suave", "Texturizado", "Tinta")
    val activeCue = project.lipSyncCues[selectedFrame]
    var selectedAudioClipId by remember(project.id) {
        mutableStateOf(project.audioClips.firstOrNull()?.id.orEmpty())
    }
    val selectedAudioClip = project.audioClips.firstOrNull { it.id == selectedAudioClipId }
        ?: project.audioClips.firstOrNull()

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Herramientas de producción") },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("Pinceles", "Audio", "Labios", "Exportar").forEach { tab ->
                        FilterChip(
                            selected = section == tab,
                            onClick = { section = tab },
                            label = { Text(tab, fontSize = 9.sp) }
                        )
                    }
                }
                when (section) {
                    "Pinceles" -> {
                        Text("BIBLIOTECA DE PINCELES", style = MaterialTheme.typography.labelMedium)
                        Text("Elige una base y ajusta sus parámetros. La selección queda guardada en este proyecto.", fontSize = 11.sp)
                        presets.forEach { preset ->
                            FilterChip(
                                selected = project.brushPreset == preset,
                                onClick = { onProjectChange(project.copy(brushPreset = preset)) },
                                label = { Text(preset) }
                            )
                        }
                        Text("Tamaño: ${project.brushSize.toInt()} px", fontSize = 11.sp)
                        Slider(
                            value = project.brushSize,
                            onValueChange = { onProjectChange(project.copy(brushSize = it)) },
                            valueRange = 0.5f..100f
                        )
                        Text("Estabilizador: ${project.stabilizer}%", fontSize = 11.sp)
                        Slider(
                            value = project.stabilizer.toFloat(),
                            onValueChange = { onProjectChange(project.copy(stabilizer = it.toInt())) },
                            valueRange = 0f..100f,
                            steps = 99
                        )
                        Text("Los pinceles personalizados con textura propia y presión avanzada se incorporarán en una iteración posterior.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    "Audio" -> {
                        Text("PISTAS DE AUDIO", style = MaterialTheme.typography.labelMedium)
                        Text(if (project.audioName.isBlank()) "No hay audio seleccionado" else project.audioName, fontSize = 12.sp)
                        Text("${project.audioClips.size} clips · edición no destructiva", fontSize = 10.sp)
                        project.audioClips.forEach { clip ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                FilterChip(
                                    selected = selectedAudioClip?.id == clip.id,
                                    onClick = { selectedAudioClipId = clip.id },
                                    label = { Text("${clip.name} · ${clip.timelineStartMs} ms", fontSize = 9.sp) }
                                )
                                TextButton(onClick = {
                                    onProjectChange(project.copy(audioClips = project.audioClips - clip))
                                    if (selectedAudioClipId == clip.id) selectedAudioClipId = ""
                                }) { Text("Quitar") }
                            }
                        }
                        selectedAudioClip?.let { clip ->
                            Text("Posición: ${clip.timelineStartMs} ms", fontSize = 10.sp)
                            Slider(
                                value = clip.timelineStartMs.toFloat().coerceIn(0f, 600000f),
                                onValueChange = { value ->
                                    val moved = AudioTimelineEngine.move(clip, value.toLong())
                                    onProjectChange(project.copy(audioClips = AudioTimelineEngine.normalize(
                                        project.audioClips.map { if (it.id == clip.id) moved else it }
                                    )))
                                },
                                valueRange = 0f..600000f
                            )
                            Text("Entrada: ${clip.sourceStartMs} ms", fontSize = 10.sp)
                            Slider(
                                value = clip.sourceStartMs.toFloat().coerceIn(0f, (clip.sourceEndMs - 1L).toFloat()),
                                onValueChange = { value ->
                                    AudioTimelineEngine.trimStart(clip, value.toLong())?.let { trimmed ->
                                        onProjectChange(project.copy(audioClips = project.audioClips.map { if (it.id == clip.id) trimmed else it }))
                                    }
                                },
                                valueRange = 0f..(clip.sourceEndMs - 1L).coerceAtLeast(1L).toFloat()
                            )
                            Text("Salida: ${clip.sourceEndMs} ms", fontSize = 10.sp)
                            Slider(
                                value = clip.sourceEndMs.toFloat().coerceIn((clip.sourceStartMs + 1L).toFloat(), 3_600_000f),
                                onValueChange = { value ->
                                    AudioTimelineEngine.trimEnd(clip, value.toLong())?.let { trimmed ->
                                        onProjectChange(project.copy(audioClips = project.audioClips.map { if (it.id == clip.id) trimmed else it }))
                                    }
                                },
                                valueRange = (clip.sourceStartMs + 1L).toFloat()..maxOf(clip.sourceEndMs.toFloat(), (clip.sourceStartMs + 1L).toFloat())
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(
                                    onClick = {
                                        AudioTimelineEngine.split(clip, clip.sourceStartMs + AudioTimelineEngine.durationMs(clip) / 2L)
                                            ?.let { (left, right) ->
                                                onProjectChange(project.copy(audioClips = AudioTimelineEngine.normalize(
                                                    project.audioClips.filterNot { it.id == clip.id } + left + right
                                                )))
                                                selectedAudioClipId = right.id
                                            }
                                    },
                                    enabled = AudioTimelineEngine.durationMs(clip) > 1L
                                ) { Text("Dividir al medio") }
                                TextButton(onClick = {
                                    onProjectChange(project.copy(audioClips = project.audioClips.map {
                                        if (it.id == clip.id) it.copy(muted = !it.muted) else it
                                    }))
                                }) { Text(if (clip.muted) "Activar clip" else "Silenciar clip") }
                            }
                            Text("Volumen del clip: ${(clip.volume * 100).toInt()}%", fontSize = 10.sp)
                            Slider(
                                value = clip.volume,
                                onValueChange = { volume ->
                                    onProjectChange(project.copy(audioClips = project.audioClips.map {
                                        if (it.id == clip.id) it.copy(volume = volume) else it
                                    }))
                                },
                                valueRange = 0f..1f
                            )
                            Text("Duración: ${AudioTimelineEngine.durationMs(clip)} ms", fontSize = 10.sp)
                        }
                        Button(onClick = onChooseAudio, modifier = Modifier.fillMaxWidth()) {
                            Text(if (project.audioUri.isBlank()) "Importar audio" else "Cambiar audio")
                        }
                        OutlinedButton(
                            onClick = onToggleAudioPreview,
                            enabled = project.audioUri.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (audioPlaying) "Pausar vista previa" else "Reproducir vista previa") }
                        Text("Desplazamiento: ${project.audioOffsetMs} ms", fontSize = 11.sp)
                        Slider(
                            value = project.audioOffsetMs.toFloat(),
                            onValueChange = { onProjectChange(project.copy(audioOffsetMs = it.toInt())) },
                            valueRange = -10000f..10000f
                        )
                        Text("Volumen: ${(project.audioVolume * 100).toInt()}%", fontSize = 11.sp)
                        Slider(
                            value = project.audioVolume,
                            onValueChange = { onProjectChange(project.copy(audioVolume = it)) },
                            valueRange = 0f..1f
                        )
                        Text("Admite archivos de audio compatibles con Android, como WAV y MP3. El audio se conserva como referencia del archivo seleccionado.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    "Labios" -> {
                        Text("SINCRONIZACIÓN LABIAL MANUAL", style = MaterialTheme.typography.labelMedium)
                        Text("Fotograma ${selectedFrame + 1}", fontSize = 12.sp)
                        Text("Selecciona la forma de boca que corresponde al diálogo:", fontSize = 10.sp)
                        cues.chunked(3).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                row.forEach { cue ->
                                    FilterChip(
                                        selected = activeCue == cue,
                                        onClick = {
                                            onProjectChange(project.copy(lipSyncCues = project.lipSyncCues + (selectedFrame to cue)))
                                        },
                                        label = { Text(cue, fontSize = 9.sp) }
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                onProjectChange(project.copy(lipSyncCues = project.lipSyncCues - selectedFrame))
                            }) { Text("Quitar marca") }
                            Text("Marcas guardadas: ${project.lipSyncCues.size}", fontSize = 10.sp)
                        }
                        Text("Las marcas quedan asociadas a cada fotograma y sirven como guía de poses; no se generan automáticamente.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    else -> {
                        Text("EXPORTACIÓN", style = MaterialTheme.typography.labelMedium)
                        Text("Secuencia de imágenes PNG", fontSize = 13.sp)
                        Text("${project.frames.size} fotogramas · ${project.canvasWidth} × ${project.canvasHeight} · ${project.fps} FPS", fontSize = 10.sp)
                        Button(onClick = onExportSequence, modifier = Modifier.fillMaxWidth()) {
                            Text("Exportar secuencia PNG (.zip)")
                        }
                        OutlinedButton(onClick = onExportSpriteSheet, modifier = Modifier.fillMaxWidth()) {
                            Text("Exportar hoja de sprites (.png)")
                        }
                        Text("La secuencia guarda un PNG por fotograma. La hoja de sprites coloca todos los fotogramas en una sola imagen transparente y reduce su escala si hace falta para no superar 4096 px. El audio no se incluye.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Divider()
                        Text("El formato de proyecto .bluva sigue disponible desde la biblioteca. La exportación directa a GIF y MP4 aún no está implementada.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Cerrar") } }
    )
}
