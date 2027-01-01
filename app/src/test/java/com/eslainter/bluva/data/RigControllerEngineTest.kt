package com.eslainter.bluva.data

import org.junit.Assert.assertEquals
import org.junit.Test

class RigControllerEngineTest {
    @Test
    fun rotationControllerOverridesOnlyItsTargetParts() {
        val arm = RigPart(id = "arm", transform = RigTransform(rotation = 10f))
        val leg = RigPart(id = "leg", transform = RigTransform(rotation = 20f))
        val rig = RigCharacter(
            parts = listOf(arm, leg),
            controllers = listOf(RigController(
                id = "turn-arm",
                affectedPartIds = listOf("arm"),
                behavior = "ROTATION",
                parameters = mapOf("value" to 75f)
            ))
        )
        val result = RigControllerEngine.apply(rig)
        assertEquals(75f, result.parts.first { it.id == "arm" }.transform.rotation, 0.001f)
        assertEquals(20f, result.parts.first { it.id == "leg" }.transform.rotation, 0.001f)
        assertEquals(10f, rig.parts.first { it.id == "arm" }.transform.rotation, 0.001f)
    }

    @Test
    fun positionAndScaleControllersApplyTheirValues() {
        val part = RigPart(id = "body")
        val rig = RigCharacter(
            parts = listOf(part),
            controllers = listOf(
                RigController(id = "x", affectedPartIds = listOf("body"), behavior = "MOVE_X", parameters = mapOf("value" to 42f)),
                RigController(id = "s", affectedPartIds = listOf("body"), behavior = "SCALE", parameters = mapOf("value" to 1.5f))
            )
        )
        val result = RigControllerEngine.apply(rig).parts.single().transform
        assertEquals(42f, result.position.x, 0.001f)
        assertEquals(1.5f, result.scaleX, 0.001f)
        assertEquals(1.5f, result.scaleY, 0.001f)
    }
}
