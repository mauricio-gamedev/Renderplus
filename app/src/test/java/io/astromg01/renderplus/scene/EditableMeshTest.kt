package io.astromg01.renderplus.scene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EditableMeshTest {
    @Test
    fun cubeConvertsToRealEditablePolygonTopology() {
        val mesh = EditableMesh.fromPrimitive(PrimitiveType.CUBE)
        assertEquals(8, mesh.vertices.size)
        assertEquals(6, mesh.faces.size)
        assertEquals(6, mesh.selectedFaces.size)
        assertTrue(mesh.validate().faces.all { it.vertices.size == 4 })
    }

    @Test
    fun extrudeCreatesNewVerticesCapsAndSideWalls() {
        val mesh = EditableMesh.cube().copy(selectedFaces = listOf(1))
        val result = mesh.extrudeSelected(0.4f)
        assertEquals(12, result.vertices.size)
        assertEquals(10, result.faces.size)
        assertEquals(1, result.selectedFaces.size)
        assertEquals(10, result.faces.count { it.vertices.size == 4 })
        result.validate()
    }

    @Test
    fun insetCreatesInnerCapAndBorderFaces() {
        val mesh = EditableMesh.cube().copy(selectedFaces = listOf(1))
        val result = mesh.insetSelected(0.2f)
        assertEquals(12, result.vertices.size)
        assertEquals(10, result.faces.size)
        assertEquals(1, result.selectedFaces.size)
        result.validate()
    }

    @Test
    fun triangulateCreatesEditableTrianglesAndCenterVertices() {
        val mesh = EditableMesh.cube().copy(selectedFaces = listOf(0, 1))
        val result = mesh.triangulateSelected()
        assertEquals(10, result.vertices.size)
        assertEquals(12, result.faces.size)
        assertEquals(8, result.faces.count { it.vertices.size == 3 })
        assertEquals(4, result.faces.count { it.vertices.size == 4 })
        result.validate()
    }

    @Test
    fun invalidInsetAmountIsRejected() {
        val result = runCatching { EditableMesh.cube().insetSelected(0.9f) }
        assertTrue(result.isFailure)
    }

    @Test
    fun onlyPrimitivesWithKnownTopologyCanBeConverted() {
        assertEquals(1, EditableMesh.fromPrimitive(PrimitiveType.PLANE).faces.size)
        assertEquals(5, EditableMesh.fromPrimitive(PrimitiveType.PYRAMID).faces.size)
        assertEquals(8, EditableMesh.fromPrimitive(PrimitiveType.OCTAHEDRON).faces.size)
        val result = runCatching { EditableMesh.fromPrimitive(PrimitiveType.TORUS) }
        assertTrue(result.isFailure)
    }
    @Test
    fun explicitFaceSelectionTargetsOnlyRequestedPolygons() {
        val mesh = EditableMesh.cube()
        val selected = mesh.selectFaces(listOf(1, 4))
        assertEquals(listOf(1, 4), selected.selectedFaces)
        val changed = selected.extrudeSelected(0.25f)
        assertEquals(2, changed.selectedFaces.size)
        val invalid = runCatching { mesh.selectFaces(listOf(99)) }
        assertTrue(invalid.isFailure)
    }

    @Test
    fun selectingAllFacesRestoresWholeMeshSelection() {
        val selected = EditableMesh.cube()
            .selectFaces(listOf(2))
            .selectAllFaces()
        assertEquals((0 until 6).toList(), selected.selectedFaces)
    }

    @Test
    fun adjacentFaceExtrusionBuildsOnlyTheOuterBoundaryWalls() {
        val mesh = EditableMesh.cube().copy(selectedFaces = listOf(0, 2))
        val result = mesh.extrudeSelected(0.35f)
        assertEquals(14, result.vertices.size)
        assertEquals(12, result.faces.size)
        assertEquals(2, result.selectedFaces.size)
        result.validate()
    }

    @Test
    fun multiFaceInsetIsRejectedUntilRegionInsetIsSupported() {
        val mesh = EditableMesh.cube().copy(selectedFaces = listOf(0, 1))
        val result = runCatching { mesh.insetSelected(0.15f) }
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message.orEmpty().contains("one face at a time"))
    }

}
