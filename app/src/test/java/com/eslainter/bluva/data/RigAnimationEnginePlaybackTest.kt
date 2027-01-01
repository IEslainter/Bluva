package com.eslainter.bluva.data

import org.junit.Assert.assertEquals
import org.junit.Test

class RigAnimationEnginePlaybackTest {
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
}
