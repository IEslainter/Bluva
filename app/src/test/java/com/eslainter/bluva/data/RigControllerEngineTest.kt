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

    @Test
    fun offsetControllersAddToAnimatedTransformWithoutMutatingSource() {
        val part = RigPart(id = "arm", transform = RigTransform(position = RigVector(10f, 20f), rotation = 30f))
        val rig = RigCharacter(parts = listOf(part), controllers = listOf(
            RigController(id = "r", affectedPartIds = listOf("arm"), behavior = "ROTATION_OFFSET", parameters = mapOf("value" to 15f)),
            RigController(id = "x", affectedPartIds = listOf("arm"), behavior = "MOVE_X_OFFSET", parameters = mapOf("value" to 5f)),
            RigController(id = "y", affectedPartIds = listOf("arm"), behavior = "MOVE_Y_OFFSET", parameters = mapOf("value" to -2f))
        ))
        val result = RigControllerEngine.apply(rig).parts.single().transform
        assertEquals(45f, result.rotation, 0.001f)
        assertEquals(15f, result.position.x, 0.001f)
        assertEquals(18f, result.position.y, 0.001f)
        assertEquals(30f, rig.parts.single().transform.rotation, 0.001f)
    }

    @Test
    fun multiplicativeScaleControllerScalesCurrentValues() {
        val part = RigPart(id = "body", transform = RigTransform(scaleX = 2f, scaleY = 0.5f))
        val rig = RigCharacter(parts = listOf(part), controllers = listOf(
            RigController(id = "scale", affectedPartIds = listOf("body"), behavior = "SCALE_MULTIPLY", parameters = mapOf("value" to 1.5f))
        ))
        val result = RigControllerEngine.apply(rig).parts.single().transform
        assertEquals(3f, result.scaleX, 0.001f)
        assertEquals(0.75f, result.scaleY, 0.001f)
    }
}
