package com.eslainter.bluva.data

/**
 * Evaluates joint constraints in the child part's local coordinate space.
 * Joint limits are applied before hierarchy composition, so descendants inherit
 * the constrained result rather than an unconstrained visual pose.
 */
object RigJointEngine {
    fun constrainLocalRotation(rig: RigCharacter, childPartId: String, requestedRotation: Float): Float {
        val joint = rig.joints.firstOrNull {
            it.enabled && it.partBId == childPartId &&
                rig.parts.any { part -> part.id == it.partAId } &&
                rig.parts.firstOrNull { part -> part.id == childPartId }?.parentId == it.partAId
        } ?: return requestedRotation

        return when (joint.type.uppercase()) {
            "FIXED" -> joint.restRotation
            "FREE" -> requestedRotation
            "HINGE", "ROTATION", "LIMIT" -> requestedRotation.coerceIn(
                minOf(joint.minRotation, joint.maxRotation),
                maxOf(joint.minRotation, joint.maxRotation)
            )
            else -> requestedRotation
        }
    }

    fun validate(rig: RigCharacter, joint: RigJoint): String? {
        if (joint.partAId == joint.partBId) return "Una articulación no puede conectar una pieza consigo misma."
        val parent = rig.parts.firstOrNull { it.id == joint.partAId }
            ?: return "La pieza principal de la articulación no existe."
        val child = rig.parts.firstOrNull { it.id == joint.partBId }
            ?: return "La pieza secundaria de la articulación no existe."
        if (child.parentId != parent.id) return "La pieza secundaria debe ser hija de la pieza principal."
        if (joint.type.uppercase() !in setOf("HINGE", "ROTATION", "LIMIT", "FIXED", "FREE")) {
            return "Tipo de articulación no compatible."
        }
        return null
    }
}
