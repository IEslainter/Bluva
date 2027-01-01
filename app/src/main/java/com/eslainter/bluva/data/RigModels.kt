package com.eslainter.bluva.data

import java.util.UUID

data class RigVector(val x: Float = 0f, val y: Float = 0f)
data class RigTransform(val position: RigVector = RigVector(), val rotation: Float = 0f, val scaleX: Float = 1f, val scaleY: Float = 1f)
data class RigAnchor(val id: String = UUID.randomUUID().toString(), val name: String = "Anclaje", val position: RigVector = RigVector(), val connectedAnchorId: String? = null)
data class RigMeshVertex(val id: String = UUID.randomUUID().toString(), val position: RigVector = RigVector(), val weight: Float = 1f)
data class RigMesh(val columns: Int = 2, val rows: Int = 2, val vertices: List<RigMeshVertex> = emptyList(), val enabled: Boolean = false)
data class RigMaskPoint(val position: RigVector)
data class RigMask(val enabled: Boolean = false, val mode: String = "PAINT", val combination: String = "UNION", val points: List<RigMaskPoint> = emptyList(), val sharedMaskId: String? = null)
data class RigVariant(val id: String = UUID.randomUUID().toString(), val name: String = "Variante", val category: String = "Personalizada", val strokes: List<DrawingStroke> = emptyList())
data class RigPartKeyframe(val frame: Int, val transform: RigTransform = RigTransform(), val depth: Float = 0f, val visible: Boolean = true, val variantId: String? = null)
data class RigPart(
    val id: String = UUID.randomUUID().toString(), val name: String = "Pieza", val parentId: String? = null,
    val visible: Boolean = true, val locked: Boolean = false, val depth: Float = 0f,
    val pivot: RigVector = RigVector(), val transform: RigTransform = RigTransform(),
    val strokes: List<DrawingStroke> = emptyList(), val imageDataBase64: String? = null, val imageWidth: Int = 0, val imageHeight: Int = 0, val anchors: List<RigAnchor> = emptyList(),
    val mesh: RigMesh = RigMesh(), val mask: RigMask = RigMask(), val variants: List<RigVariant> = emptyList(),
    val keyframes: List<RigPartKeyframe> = emptyList(), val motionBlurAmount: Float = 0f,
    val motionBlurDirection: Float = 0f, val motionBlurSamples: Int = 4, val motionBlurDuration: Float = 1f
)
data class RigJoint(val id: String = UUID.randomUUID().toString(), val name: String = "Articulación", val partAId: String, val partBId: String, val type: String = "HINGE", val minRotation: Float = -180f, val maxRotation: Float = 180f, val restRotation: Float = 0f, val enabled: Boolean = true)
data class RigController(val id: String = UUID.randomUUID().toString(), val name: String = "Controlador", val affectedPartIds: List<String> = emptyList(), val behavior: String = "TRANSFORM", val parameters: Map<String, Float> = emptyMap(), val position: RigVector = RigVector())
data class RigPose(val id: String = UUID.randomUUID().toString(), val name: String = "Pose", val tags: List<String> = emptyList(), val transforms: Map<String, RigTransform> = emptyMap(), val variants: Map<String, String> = emptyMap())
data class RigViewSettings(val showJoints: Boolean = true, val showPivots: Boolean = true, val showOutlines: Boolean = true, val showMeshes: Boolean = false, val showControllers: Boolean = true)
data class RigCharacter(
    val id: String = UUID.randomUUID().toString(), val name: String = "Nuevo personaje",
    val description: String = "", val tags: List<String> = emptyList(), val style: String = "",
    val category: String = "", val readOnly: Boolean = false, val version: Int = 1,
    val parts: List<RigPart> = emptyList(), val joints: List<RigJoint> = emptyList(),
    val controllers: List<RigController> = emptyList(), val poses: List<RigPose> = emptyList(),
    val viewSettings: RigViewSettings = RigViewSettings(), val updatedAt: Long = System.currentTimeMillis(), val folderPath: String = ""
)
