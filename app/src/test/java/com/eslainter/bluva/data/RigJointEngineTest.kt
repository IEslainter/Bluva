package com.eslainter.bluva.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class RigJointEngineTest {
    private fun rig(joint: RigJoint): RigCharacter {
        val parent = RigPart(id = "body")
        val child = RigPart(id = "arm", parentId = "body", transform = RigTransform(rotation = 80f))
        return RigCharacter(parts = listOf(parent, child), joints = listOf(joint))
    }

    @Test
    fun hingeClampsChildRotationToConfiguredLimits() {
        val joint = RigJoint(partAId = "body", partBId = "arm", type = "HINGE", minRotation = -25f, maxRotation = 40f)
        assertEquals(40f, RigJointEngine.constrainLocalRotation(rig(joint), "arm", 80f), 0.001f)
        assertEquals(-25f, RigJointEngine.constrainLocalRotation(rig(joint), "arm", -80f), 0.001f)
    }

    @Test
    fun fixedJointUsesItsRestRotation() {
        val joint = RigJoint(partAId = "body", partBId = "arm", type = "FIXED", restRotation = 12f)
        assertEquals(12f, RigJointEngine.constrainLocalRotation(rig(joint), "arm", 80f), 0.001f)
    }

    @Test
    fun freeJointDoesNotClampRotation() {
        val joint = RigJoint(partAId = "body", partBId = "arm", type = "FREE", minRotation = -10f, maxRotation = 10f)
        assertEquals(80f, RigJointEngine.constrainLocalRotation(rig(joint), "arm", 80f), 0.001f)
    }

    @Test
    fun disabledJointDoesNotConstrain() {
        val joint = RigJoint(partAId = "body", partBId = "arm", enabled = false, maxRotation = 20f)
        assertEquals(80f, RigJointEngine.constrainLocalRotation(rig(joint), "arm", 80f), 0.001f)
    }

    @Test
    fun validationRejectsJointWithoutParentChildRelationship() {
        val joint = RigJoint(partAId = "arm", partBId = "body")
        val result = RigJointEngine.validate(rig(joint), joint)
        assertFalse(result == null)
    }

    @Test
    fun validationAcceptsValidHinge() {
        val joint = RigJoint(partAId = "body", partBId = "arm", type = "HINGE")
        assertNull(RigJointEngine.validate(rig(joint), joint))
    }

    @Test
    fun legacyRotationJointTypeStillUsesLimits() {
        val joint = RigJoint(partAId = "body", partBId = "arm", type = "ROTATION", minRotation = -15f, maxRotation = 25f)
        assertEquals(25f, RigJointEngine.constrainLocalRotation(rig(joint), "arm", 80f), 0.001f)
    }
}
