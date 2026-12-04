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
    fun allSupportedPrimitiveTypesCanBeAdded() {
        val scene = PrimitiveType.values().fold(SceneDocument.empty()) { current, type ->
            current.addPrimitive(type)
        }

        assertEquals(PrimitiveType.values().size, scene.objects.size)
        assertEquals(PrimitiveType.values().toSet(), scene.objects.map { it.primitive }.toSet())
        assertEquals(scene.objects.size, scene.objects.map { it.id }.toSet().size)
    }

    @Test
    fun addingDifferentPrimitiveTypesCreatesUniqueNamesAndIds() {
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
    fun duplicateCreatesAnEditableIndependentObject() {
        val initial = SceneDocument.starter()
        val original = initial.objects.single()
        val duplicated = initial.duplicateObject(original.id)

        assertEquals(1, initial.objects.size)
        assertEquals(2, duplicated.objects.size)
        assertNotEquals(original.id, duplicated.objects.last().id)
        assertEquals("Cube Copy", duplicated.objects.last().name)
        assertEquals(original.x + 1.25f, duplicated.objects.last().x)
        assertEquals(original.scale, duplicated.objects.last().scale)
    }

    @Test
    fun visibilityCanBeToggledWithoutRemovingObject() {
        val initial = SceneDocument.starter()
        val id = initial.objects.single().id

        val hidden = initial.toggleVisibility(id)
        val shown = hidden.toggleVisibility(id)

        assertEquals(1, hidden.objects.size)
        assertTrue(!hidden.objects.single().visible)
        assertTrue(shown.objects.single().visible)
    }

    @Test
    fun emptySceneCanBeCreated() {
        assertTrue(SceneDocument.empty().objects.isEmpty())
    }
}
