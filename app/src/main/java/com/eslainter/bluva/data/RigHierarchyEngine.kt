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
