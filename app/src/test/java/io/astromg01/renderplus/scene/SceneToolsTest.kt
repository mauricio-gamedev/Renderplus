package io.astromg01.renderplus.scene

import org.junit.Assert.assertEquals
import org.junit.Test

class SceneToolsTest {
    @Test
    fun lowPolyIcosphereCanBeAddedToScene() {
        val scene = SceneDocument.empty().addPrimitive(PrimitiveType.ICOSPHERE)
        val item = scene.objects.single()

        assertEquals(PrimitiveType.ICOSPHERE, item.primitive)
        assertEquals("Icosphere", item.name)
        assertEquals("#FFFFFF", item.materialColor)
    }

    @Test
    fun renamingTrimsWhitespaceAndKeepsNamesUnique() {
        val scene = SceneDocument.starter().addPrimitive(PrimitiveType.CUBE)
        val first = scene.objects[0]
        val second = scene.objects[1]
        val renamed = scene.renameObject(first.id, "  Hero  ")
        val collision = renamed.renameObject(second.id, "hero")

        assertEquals("Hero", collision.objects.first { it.id == first.id }.name)
        assertEquals("hero 2", collision.objects.first { it.id == second.id }.name)
    }

    @Test
    fun blankRenameKeepsExistingName() {
        val scene = SceneDocument.starter()
        val original = scene.objects.single().name
        val renamed = scene.renameObject(scene.objects.single().id, "   ")

        assertEquals(original, renamed.objects.single().name)
        assertEquals(scene, renamed)
    }

    @Test
    fun mirrorAndArrayModifiersCanBeToggledWithoutBakingGeometry() {
        val scene = SceneDocument.starter()
        val id = scene.objects.single().id
        val modified = scene
            .toggleModifier(id, SceneModifierType.MIRROR_X)
            .toggleModifier(id, SceneModifierType.ARRAY_X)

        assertEquals(6, modified.objects.single().renderInstances().size)
        assertEquals(1, modified.objects.single().scale.toInt())
    }

    @Test
    fun materialTintCanBeChangedPerObject() {
        val scene = SceneDocument.starter()
        val item = scene.objects.single()
        val recolored = scene.updateObject(item.id) { it.copy(materialColor = SceneMaterialPreset.MOSS.hex) }

        assertEquals("#718B55", recolored.objects.single().materialColor)
        assertEquals("#FFFFFF", scene.objects.single().materialColor)
    }
}
