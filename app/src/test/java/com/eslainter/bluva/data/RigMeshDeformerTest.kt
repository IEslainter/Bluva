package com.eslainter.bluva.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class RigMeshDeformerTest {
    private fun regularMesh() = RigMesh(
        columns = 2,
        rows = 2,
        enabled = true,
        vertices = listOf(
            RigMeshVertex(position = RigVector(0f, 0f)),
            RigMeshVertex(position = RigVector(100f, 0f)),
            RigMeshVertex(position = RigVector(0f, 100f)),
            RigMeshVertex(position = RigVector(100f, 100f))
        )
    )

    @Test
    fun regularGridKeepsNormalizedPointUnchanged() {
        val mapped = RigMeshDeformer.mapNormalized(0.25f, 0.7f, regularMesh())
        assertEquals(0.25f, mapped.x, 0.0001f)
        assertEquals(0.7f, mapped.y, 0.0001f)
    }

    @Test
    fun displacedCornerMovesPointByBilinearInterpolation() {
        val mesh = regularMesh().copy(vertices = regularMesh().vertices.toMutableList().also {
            it[3] = it[3].copy(position = RigVector(120f, 100f))
        })
        val mapped = RigMeshDeformer.mapNormalized(0.5f, 0.5f, mesh)
        assertEquals(0.55f, mapped.x, 0.0001f)
        assertEquals(0.5f, mapped.y, 0.0001f)
    }

    @Test
    fun zeroWeightVertexDoesNotInfluenceWarp() {
        val mesh = regularMesh().copy(vertices = regularMesh().vertices.toMutableList().also {
            it[3] = it[3].copy(position = RigVector(150f, 150f), weight = 0f)
        })
        val mapped = RigMeshDeformer.mapNormalized(1f, 1f, mesh)
        assertEquals(1f, mapped.x, 0.0001f)
        assertEquals(1f, mapped.y, 0.0001f)
    }

    @Test
    fun disabledOrInvalidMeshReturnsOriginalStrokes() {
        val stroke = DrawingStroke(listOf(DrawingPoint(0f, 0f), DrawingPoint(10f, 10f)), 0xFFFFFFFF.toInt(), 2f)
        val strokes = listOf(stroke)
        assertSame(strokes, RigMeshDeformer.deformStrokes(strokes, regularMesh().copy(enabled = false)))
        assertSame(strokes, RigMeshDeformer.deformStrokes(strokes, regularMesh().copy(vertices = emptyList())))
    }

    @Test
    fun rectangleIsExpandedIntoWarpablePath() {
        val stroke = DrawingStroke(
            points = listOf(DrawingPoint(0f, 0f), DrawingPoint(10f, 10f)),
            color = 0xFFFFFFFF.toInt(), width = 2f, shape = "rectangle"
        )
        val result = RigMeshDeformer.deformStrokes(listOf(stroke), regularMesh()).single()
        assertEquals("path", result.shape)
        assertEquals(32, result.points.size)
    }
}
