package com.eslainter.bluva.data

import com.eslainter.bluva.*

data class DrawingPoint(val x: Float, val y: Float)

data class DrawingStroke(
    val points: List<DrawingPoint>,
    val color: Int,
    val width: Float,
    val isEraser: Boolean = false
)

data class AnimationFrame(
    val strokes: List<DrawingStroke> = emptyList()
)

data class AnimationProject(
    val id: String,
    val name: String,
    val fps: Int = 12,
    val frames: List<AnimationFrame> = listOf(AnimationFrame()),
    val brushSize: Float = 5f,
    val selectedColor: Int = 0xFF2585D1.toInt(),
    val selectedTool: String = "Lápiz",
    val onionSkin: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)
