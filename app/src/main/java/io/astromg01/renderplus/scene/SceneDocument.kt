package io.astromg01.renderplus.scene

enum class PrimitiveType(val displayName: String) {
    CUBE("Cube"),
    SPHERE("Sphere"),
    CYLINDER("Cylinder"),
    PLANE("Plane"),
    CONE("Cone"),
    TORUS("Torus")
}

data class SceneObject(
    val id: String,
    val name: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val scale: Float = 1f,
    val rotationX: Float = 0f,
    val rotationY: Float = 0f,
    val rotationZ: Float = 0f,
    val primitive: PrimitiveType = PrimitiveType.CUBE,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val scaleZ: Float = 1f,
    val visible: Boolean = true
)

data class SceneDocument(
    val name: String = "Untitled Scene",
    val objects: List<SceneObject> = listOf(
        SceneObject(
            id = "cube-1",
            name = "Cube",
            x = 0f,
            y = 0f,
            z = 0f
        )
    )
) {
    fun addPrimitive(type: PrimitiveType): SceneDocument {
        val nextNumber = nextObjectNumber()
        val slot = objects.size + 1
        val column = (slot % 3) - 1
        val row = slot / 3

        val item = SceneObject(
            id = "${type.name.lowercase()}-$nextNumber",
            name = if (objects.none { it.name == type.displayName }) {
                type.displayName
            } else {
                "${type.displayName} $nextNumber"
            },
            x = column * 2.15f,
            y = (row % 2) * 1.75f,
            z = -(row / 2) * 2.15f,
            primitive = type
        )

        return copy(objects = objects + item)
    }

    fun duplicateObject(id: String): SceneDocument {
        val source = objects.firstOrNull { it.id == id } ?: return this
        val nextNumber = nextObjectNumber()
        val baseName = "${source.name} Copy"
        var copyName = baseName
        var suffix = 2
        while (objects.any { it.name == copyName }) {
            copyName = "$baseName $suffix"
            suffix++
        }

        val duplicate = source.copy(
            id = "${source.primitive.name.lowercase()}-$nextNumber",
            name = copyName,
            x = source.x + 1.25f,
            z = source.z + 1.25f
        )
        return copy(objects = objects + duplicate)
    }

    fun updateObject(id: String, transform: (SceneObject) -> SceneObject): SceneDocument =
        copy(objects = objects.map { item ->
            if (item.id == id) transform(item) else item
        })

    fun toggleVisibility(id: String): SceneDocument =
        updateObject(id) { it.copy(visible = !it.visible) }

    fun removeObject(id: String): SceneDocument =
        copy(objects = objects.filterNot { it.id == id })

    private fun nextObjectNumber(): Int =
        (objects.mapNotNull {
            it.id.substringAfterLast('-').toIntOrNull()
        }.maxOrNull() ?: 0) + 1

    companion object {
        fun starter() = SceneDocument()
        fun empty() = SceneDocument(objects = emptyList())
    }
}
