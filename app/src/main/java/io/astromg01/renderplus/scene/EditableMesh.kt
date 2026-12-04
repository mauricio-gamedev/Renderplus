package io.astromg01.renderplus.scene

import kotlin.math.sqrt

data class MeshVertex(val x: Float, val y: Float, val z: Float) {
    fun plus(other: MeshVertex) = MeshVertex(x + other.x, y + other.y, z + other.z)
    fun minus(other: MeshVertex) = MeshVertex(x - other.x, y - other.y, z - other.z)
    fun times(value: Float) = MeshVertex(x * value, y * value, z * value)
    fun normalized(): MeshVertex {
        val length = sqrt(x * x + y * y + z * z).coerceAtLeast(0.0001f)
        return MeshVertex(x / length, y / length, z / length)
    }
}

data class MeshFace(val vertices: List<Int>)

data class EditableMesh(
    val vertices: List<MeshVertex>,
    val faces: List<MeshFace>,
    val selectedFaces: List<Int> = faces.indices.toList()
) {
    fun validate(): EditableMesh {
        require(vertices.size in 3..20_000) { "Editable mesh must contain 3 to 20,000 vertices." }
        require(faces.isNotEmpty() && faces.size <= 20_000) { "Editable mesh must contain 1 to 20,000 faces." }
        faces.forEachIndexed { faceIndex, face ->
            require(face.vertices.size >= 3) { "Face $faceIndex must contain at least three vertices." }
            require(face.vertices.all { it in vertices.indices }) { "Face $faceIndex contains an invalid vertex index." }
        }
        require(selectedFaces.distinct().all { it in faces.indices }) { "Mesh face selection contains an invalid index." }
        return this
    }

    fun selectFaces(indices: List<Int>): EditableMesh {
        require(indices.isNotEmpty()) { "Select at least one face." }
        require(indices.distinct().all { it in faces.indices }) { "Face selection contains an invalid face index." }
        return copy(selectedFaces = indices.distinct().sorted())
    }

    fun selectAllFaces(): EditableMesh = copy(selectedFaces = faces.indices.toList())

    fun extrudeSelected(distance: Float): EditableMesh {
        require(distance.isFinite() && distance in -20f..20f && distance != 0f) {
            "Extrusion distance must be between -20 and 20 and cannot be zero."
        }
        val selected = selectedFaces.toSet()
        require(selected.isNotEmpty()) { "Select at least one face before extruding." }

        // Average selected face normals per vertex so adjacent selected faces share
        // the same extruded vertex instead of producing internal duplicate walls.
        val normalSums = mutableMapOf<Int, MeshVertex>()
        selected.sorted().forEach { faceIndex ->
            val face = faces[faceIndex]
            val normal = faceNormal(face)
            face.vertices.forEach { vertexIndex ->
                val previous = normalSums[vertexIndex] ?: MeshVertex(0f, 0f, 0f)
                normalSums[vertexIndex] = previous.plus(normal)
            }
        }

        val outputVertices = vertices.toMutableList()
        val duplicated = mutableMapOf<Int, Int>()
        normalSums.toSortedMap().forEach { (vertexIndex, normalSum) ->
            val next = vertices[vertexIndex].plus(normalSum.normalized().times(distance))
            outputVertices += next
            duplicated[vertexIndex] = outputVertices.lastIndex
        }

        val outputFaces = faces.filterIndexed { index, _ -> index !in selected }.toMutableList()
        val capIndices = mutableListOf<Int>()
        val selectedEdges = linkedMapOf<Pair<Int, Int>, Pair<Pair<Int, Int>, Int>>()

        selected.sorted().forEach { faceIndex ->
            val face = faces[faceIndex]
            outputFaces += MeshFace(face.vertices.map { duplicated.getValue(it) })
            capIndices += outputFaces.lastIndex

            face.vertices.indices.forEach { index ->
                val edgeStart = face.vertices[index]
                val edgeEnd = face.vertices[(index + 1) % face.vertices.size]
                val key = if (edgeStart < edgeEnd) edgeStart to edgeEnd else edgeEnd to edgeStart
                val previous = selectedEdges[key]
                selectedEdges[key] = if (previous == null) {
                    (edgeStart to edgeEnd) to 1
                } else {
                    previous.first to (previous.second + 1)
                }
            }
        }

        // Only boundary edges of the selected region receive side walls.
        selectedEdges.values.filter { it.second == 1 }.forEach { (edge, _) ->
            val edgeStart = edge.first
            val edgeEnd = edge.second
            outputFaces += MeshFace(
                listOf(
                    edgeStart,
                    edgeEnd,
                    duplicated.getValue(edgeEnd),
                    duplicated.getValue(edgeStart)
                )
            )
        }
        return EditableMesh(outputVertices, outputFaces, capIndices).validate()
    }

    fun insetSelected(amount: Float): EditableMesh {
        require(amount.isFinite() && amount in 0.02f..0.45f) {
            "Inset amount must be between 0.02 and 0.45."
        }
        val selected = selectedFaces.toSet()
        require(selected.isNotEmpty()) { "Select at least one face before insetting." }
        require(selected.size == 1) {
            "Inset currently operates on one face at a time. Use NEXT FACE to select a single polygon."
        }
        val outputVertices = vertices.toMutableList()
        val outputFaces = faces.filterIndexed { index, _ -> index !in selected }.toMutableList()
        val innerFaces = mutableListOf<Int>()

        selected.sorted().forEach { faceIndex ->
            val face = faces[faceIndex]
            val center = face.vertices
                .map { vertices[it] }
                .reduce(MeshVertex::plus)
                .times(1f / face.vertices.size)
            val inner = face.vertices.map { vertexIndex ->
                val source = vertices[vertexIndex]
                val point = source.times(1f - amount).plus(center.times(amount))
                outputVertices += point
                outputVertices.lastIndex
            }
            face.vertices.indices.forEach { index ->
                val nextIndex = (index + 1) % face.vertices.size
                outputFaces += MeshFace(
                    listOf(face.vertices[index], face.vertices[nextIndex], inner[nextIndex], inner[index])
                )
            }
            outputFaces += MeshFace(inner)
            innerFaces += outputFaces.lastIndex
        }
        return EditableMesh(outputVertices, outputFaces, innerFaces).validate()
    }

    fun triangulateSelected(): EditableMesh {
        val selected = selectedFaces.toSet()
        require(selected.isNotEmpty()) { "Select at least one face before subdividing." }
        val outputFaces = faces.filterIndexed { index, _ -> index !in selected }.toMutableList()
        val centerVertexIndices = mutableListOf<Int>()
        val outputVertices = vertices.toMutableList()

        selected.sorted().forEach { faceIndex ->
            val face = faces[faceIndex]
            val center = face.vertices
                .map { vertices[it] }
                .reduce(MeshVertex::plus)
                .times(1f / face.vertices.size)
            outputVertices += center
            val centerIndex = outputVertices.lastIndex
            face.vertices.indices.forEach { index ->
                val nextIndex = (index + 1) % face.vertices.size
                outputFaces += MeshFace(listOf(face.vertices[index], face.vertices[nextIndex], centerIndex))
                centerVertexIndices += outputFaces.lastIndex
            }
        }
        return EditableMesh(outputVertices, outputFaces, centerVertexIndices).validate()
    }

    private fun faceNormal(face: MeshFace): MeshVertex {
        val a = vertices[face.vertices[0]]
        val b = vertices[face.vertices[1]]
        val c = vertices[face.vertices[2]]
        val ab = b.minus(a)
        val ac = c.minus(a)
        return MeshVertex(
            ab.y * ac.z - ab.z * ac.y,
            ab.z * ac.x - ab.x * ac.z,
            ab.x * ac.y - ab.y * ac.x
        ).normalized()
    }

    companion object {
        fun fromPrimitive(type: PrimitiveType): EditableMesh = when (type) {
            PrimitiveType.CUBE -> cube()
            PrimitiveType.PLANE -> plane()
            PrimitiveType.PYRAMID -> pyramid()
            PrimitiveType.OCTAHEDRON -> octahedron()
            else -> throw IllegalArgumentException(
                type.displayName + " conversion to editable topology is not available yet. Cube, Plane, Pyramid and Octahedron are supported in this modeling increment."
            )
        }

        fun cube() = EditableMesh(
            vertices = listOf(
                MeshVertex(-1f, -1f, -1f), MeshVertex(1f, -1f, -1f),
                MeshVertex(1f, 1f, -1f), MeshVertex(-1f, 1f, -1f),
                MeshVertex(-1f, -1f, 1f), MeshVertex(1f, -1f, 1f),
                MeshVertex(1f, 1f, 1f), MeshVertex(-1f, 1f, 1f)
            ),
            faces = listOf(
                MeshFace(listOf(0, 4, 5, 1)),
                MeshFace(listOf(3, 2, 6, 7)),
                MeshFace(listOf(0, 1, 2, 3)),
                MeshFace(listOf(5, 4, 7, 6)),
                MeshFace(listOf(4, 0, 3, 7)),
                MeshFace(listOf(1, 5, 6, 2))
            )
        )

        fun plane() = EditableMesh(
            vertices = listOf(
                MeshVertex(-1f, 0f, -1f), MeshVertex(1f, 0f, -1f),
                MeshVertex(1f, 0f, 1f), MeshVertex(-1f, 0f, 1f)
            ),
            faces = listOf(MeshFace(listOf(0, 1, 2, 3)))
        )

        fun pyramid() = EditableMesh(
            vertices = listOf(
                MeshVertex(-1f, -1f, -1f), MeshVertex(1f, -1f, -1f),
                MeshVertex(1f, -1f, 1f), MeshVertex(-1f, -1f, 1f),
                MeshVertex(0f, 1f, 0f)
            ),
            faces = listOf(
                MeshFace(listOf(0, 1, 4)), MeshFace(listOf(1, 2, 4)),
                MeshFace(listOf(2, 3, 4)), MeshFace(listOf(3, 0, 4)),
                MeshFace(listOf(3, 2, 1, 0))
            )
        )

        fun octahedron() = EditableMesh(
            vertices = listOf(
                MeshVertex(0f, 1f, 0f), MeshVertex(0f, -1f, 0f),
                MeshVertex(0f, 0f, -1f), MeshVertex(1f, 0f, 0f),
                MeshVertex(0f, 0f, 1f), MeshVertex(-1f, 0f, 0f)
            ),
            faces = listOf(
                MeshFace(listOf(0, 2, 3)), MeshFace(listOf(0, 3, 4)),
                MeshFace(listOf(0, 4, 5)), MeshFace(listOf(0, 5, 2)),
                MeshFace(listOf(1, 3, 2)), MeshFace(listOf(1, 4, 3)),
                MeshFace(listOf(1, 5, 4)), MeshFace(listOf(1, 2, 5))
            )
        )
    }
}
