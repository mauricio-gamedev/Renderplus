package io.astromg01.renderplus.scene

data class SceneObject(
    val id: String,
    val name: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val scale: Float = 1f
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
    fun addCube(): SceneDocument {
        val nextNumber = (objects.size + 1).coerceAtLeast(1)
        val column = (objects.size % 3) - 1
        val row = objects.size / 3

        val cube = SceneObject(
            id = "cube-$nextNumber",
            name = "Cube $nextNumber",
            x = column * 2.25f,
            y = (row % 2) * 1.6f - 0.4f,
            z = 0f
        )

        return copy(objects = objects + cube)
    }

    companion object {
        fun starter() = SceneDocument()
        fun empty() = SceneDocument(objects = emptyList())
    }
}
