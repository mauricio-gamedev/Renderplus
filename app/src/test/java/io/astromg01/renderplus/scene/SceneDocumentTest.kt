package io.astromg01.renderplus.scene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SceneDocumentTest {
    @Test
    fun starterSceneContainsOneCube() {
        val scene = SceneDocument.starter()

        assertEquals(1, scene.objects.size)
        assertEquals("Cube", scene.objects.single().name)
    }

    @Test
    fun addingCubeReturnsNewDocumentAndPreservesExistingObject() {
        val initial = SceneDocument.starter()
        val updated = initial.addCube()

        assertEquals(1, initial.objects.size)
        assertEquals(2, updated.objects.size)
        assertEquals(initial.objects.first().id, updated.objects.first().id)
        assertNotEquals(updated.objects[0].id, updated.objects[1].id)
    }

    @Test
    fun emptySceneCanBeCreated() {
        assertEquals(0, SceneDocument.empty().objects.size)
    }
}
