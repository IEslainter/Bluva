package com.eslainter.bluva.data

/**
 * Applies absolute, additive and multiplicative controller values to a render snapshot.
 * The source character is immutable; controller values never accumulate between evaluations.
 */
object RigControllerEngine {
    fun apply(rig: RigCharacter): RigCharacter {
        val partsById = rig.parts.associateBy { it.id }.toMutableMap()
        rig.controllers.forEach { controller ->
            val value = controller.parameters["value"] ?: 0f
            controller.affectedPartIds.forEach { id ->
                val part = partsById[id]
                if (part != null) {
                    val transform = when (controller.behavior.uppercase()) {
                        "ROTATION" -> part.transform.copy(rotation = value)
                        "ROTATION_OFFSET" -> part.transform.copy(rotation = part.transform.rotation + value)
                        "MOVE_X" -> part.transform.copy(position = part.transform.position.copy(x = value))
                        "MOVE_X_OFFSET" -> part.transform.copy(position = part.transform.position.copy(x = part.transform.position.x + value))
                        "MOVE_Y" -> part.transform.copy(position = part.transform.position.copy(y = value))
                        "MOVE_Y_OFFSET" -> part.transform.copy(position = part.transform.position.copy(y = part.transform.position.y + value))
                        "SCALE" -> part.transform.copy(scaleX = value.coerceAtLeast(0.05f), scaleY = value.coerceAtLeast(0.05f))
                        "SCALE_MULTIPLY" -> part.transform.copy(
                            scaleX = (part.transform.scaleX * value).coerceIn(0.05f, 20f),
                            scaleY = (part.transform.scaleY * value).coerceIn(0.05f, 20f)
                        )
                        else -> part.transform
                    }
                    partsById[id] = part.copy(transform = transform)
                }
            }
        }
        return rig.copy(parts = rig.parts.map { partsById[it.id] ?: it })
    }
}
