package io.astromg01.renderplus.scene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneDocumentTest {
    @Test
    fun starterSceneContainsOneCube() {
        val scene = SceneDocument.starter()

        assertEquals(1, scene.objects.size)
        assertEquals("Cube", scene.objects.single().name)
        assertEquals(PrimitiveType.CUBE, scene.objects.single().primitive)
    }

    @Test
    fun addingPrimitiveReturnsNewDocumentAndPreservesExistingObjects() {
        val initial = SceneDocument.starter()
        val updated = initial.addPrimitive(PrimitiveType.SPHERE)

        assertEquals(1, initial.objects.size)
        assertEquals(2, updated.objects.size)
        assertEquals(initial.objects.first().id, updated.objects.first().id)
        assertNotEquals(updated.objects[0].id, updated.objects[1].id)
        assertEquals(PrimitiveType.SPHERE, updated.objects.last().primitive)
    }

    @Test
    fun addingDifferentPrimitiveTypesCreatesStableNamesAndIds() {
        val scene = SceneDocument.empty()
            .addPrimitive(PrimitiveType.CYLINDER)
            .addPrimitive(PrimitiveType.CYLINDER)

        assertEquals("Cylinder", scene.objects[0].name)
        assertEquals("Cylinder 2", scene.objects[1].name)
        assertNotEquals(scene.objects[0].id, scene.objects[1].id)
    }

    @Test
    fun updatingObjectDoesNotMutateOtherObjects() {
        val scene = SceneDocument.starter().addPrimitive(PrimitiveType.SPHERE)
        val firstId = scene.objects.first().id
        val secondId = scene.objects.last().id
        val originalSecondX = scene.objects.last().x

        val updated = scene.updateObject(secondId) { it.copy(x = 2.5f, rotationY = 45f) }

        assertEquals(0f, updated.objects.first { it.id == firstId }.x)
        assertEquals(2.5f, updated.objects.first { it.id == secondId }.x)
        assertEquals(45f, updated.objects.first { it.id == secondId }.rotationY)
        assertEquals(originalSecondX, scene.objects.last().x)
    }

    @Test
    fun removingObjectLeavesOtherObjectsIntact() {
        val scene = SceneDocument.starter().addPrimitive(PrimitiveType.SPHERE)
        val remainingId = scene.objects.first().id

        val updated = scene.removeObject(scene.objects.last().id)

        assertEquals(1, updated.objects.size)
        assertEquals(remainingId, updated.objects.single().id)
    }

    @Test
    fun emptySceneCanBeCreated() {
        assertTrue(SceneDocument.empty().objects.isEmpty())
    }
}
