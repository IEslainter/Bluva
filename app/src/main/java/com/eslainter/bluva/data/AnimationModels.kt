package com.eslainter.bluva.data

import java.util.UUID

data class DrawingPoint(val x: Float, val y: Float)

data class DrawingStroke(
    val points: List<DrawingPoint>,
    val color: Int,
    val width: Float,
    val isEraser: Boolean = false,
    val normalized: Boolean = false,
    val shape: String = "path",
    val brushPreset: String = "Lápiz"
)

data class AnimationFrame(
    // Kept for backwards compatibility with projects created before the layer system.
    val strokes: List<DrawingStroke> = emptyList(),
    val exposure: Int = 1
)

data class AnimationLayer(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Capa",
    val visible: Boolean = true,
    val locked: Boolean = false,
    val opacity: Float = 1f,
    // 0 = foreground, 100 = background. Used by the multiplane preview.
    val depth: Float = 0f,
    // One cel drawing per timeline frame. Empty list means a blank cel.
    val strokesByFrame: List<List<DrawingStroke>> = emptyList(),
    val imagePathsByFrame: List<String?> = emptyList()
)

data class AudioClip(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Audio",
    val uri: String,
    val timelineStartMs: Long = 0L,
    val sourceStartMs: Long = 0L,
    val sourceEndMs: Long = 1L,
    val volume: Float = 1f,
    val muted: Boolean = false
)

data class ReusableDrawing(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val category: String = "General",
    val strokes: List<DrawingStroke> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)

data class AnimationProject(
    val id: String,
    val name: String,
    val fps: Int = 12,
    val frames: List<AnimationFrame> = listOf(AnimationFrame()),
    val brushSize: Float = 5f,
    val stabilizer: Int = 0,
    val selectedColor: Int = 0xFF2585D1.toInt(),
    val selectedTool: String = "Lápiz",
    val onionSkin: Boolean = true,
    val layers: List<AnimationLayer> = emptyList(),
    val onionPrevious: Int = 1,
    val onionNext: Int = 1,
    val onionOpacity: Float = 0.28f,
    val cameraZoom: Float = 1f,
    val cameraOffsetX: Float = 0f,
    val cameraOffsetY: Float = 0f,
    val playbackMode: String = "LOOP",
    val playbackStartFrame: Int = 0,
    val canvasWidth: Int = 1920,
    val canvasHeight: Int = 1080,
    val showGrid: Boolean = false,
    val audioUri: String = "",
    val audioName: String = "",
    val audioOffsetMs: Int = 0,
    val audioVolume: Float = 1f,
    val audioClips: List<AudioClip> = emptyList(),
    val lipSyncCues: Map<Int, String> = emptyMap(),
    val brushPreset: String = "Lápiz",
    val updatedAt: Long = System.currentTimeMillis(),
    val drawingLibrary: List<ReusableDrawing> = emptyList()
)
