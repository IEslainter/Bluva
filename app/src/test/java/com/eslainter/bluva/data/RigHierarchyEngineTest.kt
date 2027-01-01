package com.eslainter.bluva.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RigHierarchyEngineTest {
    @Test
    fun childPositionIsRotatedAndScaledByParent() {
        val parent = RigPart(id = "body", transform = RigTransform(
            position = RigVector(10f, 20f), rotation = 90f, scaleX = 2f, scaleY = 2f
        ))
        val child = RigPart(id = "arm", parentId = "body", transform = RigTransform(position = RigVector(5f, 0f)))
        val world = RigHierarchyEngine.worldTransform(RigCharacter(parts = listOf(parent, child)), "arm")
        assertEquals(10f, world.position.x, 0.01f)
        assertEquals(30f, world.position.y, 0.01f)
        assertEquals(90f, world.rotation, 0.01f)
        assertEquals(2f, world.scaleX, 0.01f)
    }

    @Test
    fun convertsWorldPositionBackToChildLocalPosition() {
        val parent = RigPart(id = "body", transform = RigTransform(
            position = RigVector(10f, 20f), rotation = 90f, scaleX = 2f, scaleY = 2f
        ))
        val child = RigPart(id = "arm", parentId = "body", transform = RigTransform(position = RigVector(5f, 0f)))
        val rig = RigCharacter(parts = listOf(parent, child))
        val local = RigHierarchyEngine.localPositionForWorld(rig, "arm", RigVector(10f, 40f))
        assertEquals(10f, local.x, 0.01f)
        assertEquals(0f, local.y, 0.01f)
    }

    @Test
    fun rootPartWorldPositionIsAlreadyLocalPosition() {
        val rig = RigCharacter(parts = listOf(RigPart(id = "root")))
        val local = RigHierarchyEngine.localPositionForWorld(rig, "root", RigVector(12f, -4f))
        assertEquals(12f, local.x, 0.001f)
        assertEquals(-4f, local.y, 0.001f)
    }

    @Test
    fun convertsWorldRotationToLocalRotationForChild() {
        val parent = RigPart(id = "body", transform = RigTransform(rotation = 35f))
        val child = RigPart(id = "arm", parentId = "body", transform = RigTransform(rotation = 15f))
        val rig = RigCharacter(parts = listOf(parent, child))
        assertEquals(40f, RigHierarchyEngine.localRotationForWorld(rig, "arm", 75f), 0.001f)
    }

    @Test
    fun rootWorldRotationIsAlreadyLocalRotation() {
        val rig = RigCharacter(parts = listOf(RigPart(id = "root")))
        assertEquals(75f, RigHierarchyEngine.localRotationForWorld(rig, "root", 75f), 0.001f)
    }

    @Test
    fun rejectsSelfParentingAndCycles() {
        val root = RigPart(id = "root")
        val child = RigPart(id = "child", parentId = "root")
        val rig = RigCharacter(parts = listOf(root, child))
        assertFalse(RigHierarchyEngine.canParent(rig, "root", "root"))
        assertFalse(RigHierarchyEngine.canParent(rig, "root", "child"))
        assertTrue(RigHierarchyEngine.canParent(rig, "child", null))
    }

    @Test
    fun connectedJointClampsChildRotation() {
        val parent = RigPart(id = "body")
        val child = RigPart(id = "arm", parentId = "body", transform = RigTransform(rotation = 80f))
        val joint = RigJoint(name = "Codo", partAId = "body", partBId = "arm", minRotation = -30f, maxRotation = 45f)
        val world = RigHierarchyEngine.worldTransform(RigCharacter(parts = listOf(parent, child), joints = listOf(joint)), "arm")
        assertEquals(45f, world.rotation, 0.001f)
    }

    @Test
    fun missingParentLeavesPartInLocalSpace() {
        val child = RigPart(id = "child", parentId = "missing", transform = RigTransform(position = RigVector(7f, 9f)))
        val world = RigHierarchyEngine.worldTransform(RigCharacter(parts = listOf(child)), "child")
        assertEquals(7f, world.position.x, 0.001f)
        assertEquals(9f, world.position.y, 0.001f)
    }

    @Test
    fun fixedJointConstrainsChildBeforeWorldComposition() {
        val parent = RigPart(id = "body", transform = RigTransform(rotation = 25f))
        val child = RigPart(id = "arm", parentId = "body", transform = RigTransform(rotation = 80f))
        val joint = RigJoint(partAId = "body", partBId = "arm", type = "FIXED", restRotation = 10f)
        val world = RigHierarchyEngine.worldTransform(RigCharacter(parts = listOf(parent, child), joints = listOf(joint)), "arm")
        assertEquals(35f, world.rotation, 0.001f)
    }
}
