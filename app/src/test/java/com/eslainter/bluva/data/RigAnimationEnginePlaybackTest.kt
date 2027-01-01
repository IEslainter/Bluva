package com.eslainter.bluva.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RigAnimationEngineTest {

    private fun character(keys: List<RigPartKeyframe>): RigCharacter =
        RigCharacter(parts = listOf(RigPart(name = "Brazo", keyframes = keys)))

    @Test
    fun evaluatesLinearPositionAtMiddleFrame() {
        val rig = character(listOf(
            RigPartKeyframe(frame = 0, transform = RigTransform(position = RigVector(0f, 10f))),
            RigPartKeyframe(frame = 10, transform = RigTransform(position = RigVector(100f, 30f)))
        ))
        val result = RigAnimationEngine.evaluate(rig, 5).single()
        assertEquals(50f, result.transform.position.x, 0.001f)
        assertEquals(20f, result.transform.position.y, 0.001f)
    }

    @Test
    fun rotationUsesShortestArc() {
        val rig = character(listOf(
            RigPartKeyframe(frame = 0, transform = RigTransform(rotation = 350f)),
            RigPartKeyframe(frame = 10, transform = RigTransform(rotation = 10f))
        ))
        val rotation = RigAnimationEngine.evaluate(rig, 5).single().transform.rotation
        assertTrue(rotation < 1f || rotation > 359f)
    }

    @Test
    fun holdKeepsPreviousKeyframeUntilNextKey() {
        val rig = character(listOf(
            RigPartKeyframe(frame = 0, transform = RigTransform(position = RigVector(5f, 0f))),
            RigPartKeyframe(frame = 8, transform = RigTransform(position = RigVector(80f, 0f)))
        ))
        val result = RigAnimationEngine.evaluate(rig, 4, RigInterpolation.HOLD).single()
        assertEquals(5f, result.transform.position.x, 0.001f)
    }

    @Test
    fun beforeFirstKeyUsesBasePose() {
        val rig = RigCharacter(parts = listOf(
            RigPart(
                name = "Cabeza",
                transform = RigTransform(position = RigVector(12f, 18f)),
                keyframes = listOf(RigPartKeyframe(frame = 5, transform = RigTransform(position = RigVector(90f, 90f))))
            )
        ))
        val result = RigAnimationEngine.evaluate(rig, 2).single()
        assertEquals(12f, result.transform.position.x, 0.001f)
    }

    @Test
    fun evaluateCharacterAppliesInterpolatedTransformsWithoutChangingSource() {
        val part = RigPart(
            name = "Brazo",
            keyframes = listOf(
                RigPartKeyframe(frame = 0, transform = RigTransform(position = RigVector(0f, 0f))),
                RigPartKeyframe(frame = 10, transform = RigTransform(position = RigVector(100f, 20f)))
            )
        )
        val source = RigCharacter(parts = listOf(part))
        val rendered = RigAnimationEngine.evaluateCharacter(source, 5)
        assertEquals(50f, rendered.parts.single().transform.position.x, 0.001f)
        assertEquals(0f, source.parts.single().transform.position.x, 0.001f)
    }

    @Test
    fun visibilityChangesAtNextKeyframe() {
        val rig = character(listOf(
            RigPartKeyframe(frame = 0, visible = true),
            RigPartKeyframe(frame = 6, visible = false)
        ))
        assertTrue(RigAnimationEngine.evaluate(rig, 5).single().visible)
        assertFalse(RigAnimationEngine.evaluate(rig, 6).single().visible)
    }
}
