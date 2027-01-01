package com.eslainter.bluva.data

import kotlin.math.cos
import kotlin.math.sin

/**
 * Resolves local part transforms into canvas/world transforms.
 * A part's pivot is its local rotation/scale origin. The returned position
 * is the world position of the part's local (0, 0) point.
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

            val joint = rig.joints.firstOrNull {
                it.enabled && it.partAId == parentId && it.partBId == id
            }
            val local = if (joint == null) part.transform else part.transform.copy(
                rotation = part.transform.rotation.coerceIn(
                    minOf(joint.minRotation, joint.maxRotation),
                    maxOf(joint.minRotation, joint.maxRotation)
                )
            )
            if (parent == null) return withPivotOrigin(local, part.pivot)

            val childOriginInParent = pivotAdjustedOrigin(local, part.pivot)
            val worldOrigin = transformPoint(parent, parts[parentId]?.pivot ?: RigVector(), childOriginInParent)
            return RigTransform(
                position = worldOrigin,
                rotation = parent.rotation + local.rotation,
                scaleX = parent.scaleX * local.scaleX,
                scaleY = parent.scaleY * local.scaleY
            )
        }
        return resolve(partId)
    }

    /** Maps a point expressed in the part's local drawing coordinates to world space. */
    fun worldPoint(rig: RigCharacter, partId: String, point: RigVector): RigVector {
        val part = rig.parts.firstOrNull { it.id == partId } ?: return point
        val world = worldTransform(rig, partId)
        return mapPoint(world, point)
    }

    private fun withPivotOrigin(transform: RigTransform, pivot: RigVector): RigTransform =
        transform.copy(position = pivotAdjustedOrigin(transform, pivot))

    private fun pivotAdjustedOrigin(transform: RigTransform, pivot: RigVector): RigVector {
        val pivotOffset = rotateScale(pivot, transform.rotation, transform.scaleX, transform.scaleY)
        return RigVector(
            transform.position.x + pivot.x - pivotOffset.x,
            transform.position.y + pivot.y - pivotOffset.y
        )
    }

    private fun transformPoint(parent: RigTransform, parentPivot: RigVector, point: RigVector): RigVector {
        val adjusted = RigVector(point.x - parentPivot.x, point.y - parentPivot.y)
        val scaledRotated = rotateScale(adjusted, parent.rotation, parent.scaleX, parent.scaleY)
        return RigVector(
            parent.position.x + parentPivot.x + scaledRotated.x,
            parent.position.y + parentPivot.y + scaledRotated.y
        )
    }

    private fun mapPoint(transform: RigTransform, point: RigVector): RigVector {
        val offset = rotateScale(point, transform.rotation, transform.scaleX, transform.scaleY)
        return RigVector(transform.position.x + offset.x, transform.position.y + offset.y)
    }

    private fun rotateScale(point: RigVector, rotation: Float, scaleX: Float, scaleY: Float): RigVector {
        val radians = Math.toRadians(rotation.toDouble())
        val x = point.x * scaleX
        val y = point.y * scaleY
        return RigVector(
            x * cos(radians).toFloat() - y * sin(radians).toFloat(),
            x * sin(radians).toFloat() + y * cos(radians).toFloat()
        )
    }

    /**
     * Converts a desired canvas/world origin position into the part's local
     * translation, accounting for both the parent transform and this part's pivot.
     */
    fun localPositionForWorld(rig: RigCharacter, partId: String, worldPosition: RigVector): RigVector {
        val part = rig.parts.firstOrNull { it.id == partId } ?: return worldPosition
        val parentId = part.parentId ?: return inversePivotOrigin(part.transform, part.pivot, worldPosition)
        val parentPart = rig.parts.firstOrNull { it.id == parentId }
            ?: return inversePivotOrigin(part.transform, part.pivot, worldPosition)
        val parent = worldTransform(rig, parentId)
        val dx = worldPosition.x - parent.position.x - parentPart.pivot.x
        val dy = worldPosition.y - parent.position.y - parentPart.pivot.y
        val radians = Math.toRadians(parent.rotation.toDouble())
        val cosine = cos(radians).toFloat()
        val sine = sin(radians).toFloat()
        val unrotatedX = dx * cosine + dy * sine
        val unrotatedY = -dx * sine + dy * cosine
        val localX = if (kotlin.math.abs(parent.scaleX) < 0.0001f) 0f else unrotatedX / parent.scaleX
        val localY = if (kotlin.math.abs(parent.scaleY) < 0.0001f) 0f else unrotatedY / parent.scaleY
        val pivotOffset = rotateScale(part.pivot, part.transform.rotation, part.transform.scaleX, part.transform.scaleY)
        return RigVector(localX - part.pivot.x + pivotOffset.x, localY - part.pivot.y + pivotOffset.y)
    }

    private fun inversePivotOrigin(transform: RigTransform, pivot: RigVector, worldPosition: RigVector): RigVector {
        val offset = rotateScale(pivot, transform.rotation, transform.scaleX, transform.scaleY)
        return RigVector(
            worldPosition.x - pivot.x + offset.x,
            worldPosition.y - pivot.y + offset.y
        )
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
