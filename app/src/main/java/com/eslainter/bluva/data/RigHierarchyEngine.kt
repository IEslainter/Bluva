package com.eslainter.bluva.data

import kotlin.math.cos
import kotlin.math.sin

/**
 * Resolves local part transforms into canvas/world transforms.
 * Parent chains are guarded against cycles and missing parent IDs.
 */
object RigHierarchyEngine {
    fun worldTransform(rig: RigCharacter, partId: String): RigTransform {
        val parts = rig.parts.associateBy { it.id }
        val visiting = mutableSetOf<String>()

        fun resolve(id: String): RigTransform {
            val part = parts[id] ?: return RigTransform()
            if (!visiting.add(id)) return part.transform
            val parentId = part.parentId
            val parent = parentId?.takeIf { it in parts && it !in visiting }?.let(::resolve)
            visiting.remove(id)
            if (parent == null) return part.transform
            val joint = rig.joints.firstOrNull {
                it.enabled && it.partAId == parentId && it.partBId == id
            }
            val constrainedLocal = if (joint == null) part.transform else part.transform.copy(
                rotation = part.transform.rotation.coerceIn(
                    minOf(joint.minRotation, joint.maxRotation),
                    maxOf(joint.minRotation, joint.maxRotation)
                )
            )
            return compose(parent, constrainedLocal)
        }
        return resolve(partId)
    }

    private fun compose(parent: RigTransform, child: RigTransform): RigTransform {
        val scaledX = child.position.x * parent.scaleX
        val scaledY = child.position.y * parent.scaleY
        val radians = Math.toRadians(parent.rotation.toDouble())
        val x = scaledX * cos(radians).toFloat() - scaledY * sin(radians).toFloat()
        val y = scaledX * sin(radians).toFloat() + scaledY * cos(radians).toFloat()
        return RigTransform(
            position = RigVector(parent.position.x + x, parent.position.y + y),
            rotation = parent.rotation + child.rotation,
            scaleX = parent.scaleX * child.scaleX,
            scaleY = parent.scaleY * child.scaleY
        )
    }

    /**
     * Converts a desired canvas/world position into the part's local position.
     * This lets dragging a child keep its parent relationship intact.
     */
    fun localPositionForWorld(rig: RigCharacter, partId: String, worldPosition: RigVector): RigVector {
        val part = rig.parts.firstOrNull { it.id == partId } ?: return worldPosition
        val parentId = part.parentId ?: return worldPosition
        if (rig.parts.none { it.id == parentId }) return worldPosition

        val parent = worldTransform(rig, parentId)
        val dx = worldPosition.x - parent.position.x
        val dy = worldPosition.y - parent.position.y
        val radians = Math.toRadians(parent.rotation.toDouble())
        val cosine = cos(radians).toFloat()
        val sine = sin(radians).toFloat()
        val unrotatedX = dx * cosine + dy * sine
        val unrotatedY = -dx * sine + dy * cosine

        val localX = if (kotlin.math.abs(parent.scaleX) < 0.0001f) 0f else unrotatedX / parent.scaleX
        val localY = if (kotlin.math.abs(parent.scaleY) < 0.0001f) 0f else unrotatedY / parent.scaleY
        return RigVector(localX, localY)
    }

    /** Converts a desired world rotation to the part's local rotation. */
    fun localRotationForWorld(rig: RigCharacter, partId: String, worldRotation: Float): Float {
        val parentId = rig.parts.firstOrNull { it.id == partId }?.parentId ?: return worldRotation
        if (rig.parts.none { it.id == parentId }) return worldRotation
        return worldRotation - worldTransform(rig, parentId).rotation
    }

    fun canParent(rig: RigCharacter, childId: String, parentId: String?): Boolean {
        if (childId == parentId) return false
        if (parentId == null) return true
        val parts = rig.parts.associateBy { it.id }
        if (childId !in parts || parentId !in parts) return false
        var current: String? = parentId
        val visited = mutableSetOf<String>()
        while (current != null && visited.add(current)) {
            if (current == childId) return false
            current = parts[current]?.parentId
        }
        return current == null
    }
}
