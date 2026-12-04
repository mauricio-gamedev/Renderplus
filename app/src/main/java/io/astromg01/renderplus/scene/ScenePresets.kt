package io.astromg01.renderplus.scene

enum class SceneResourcePreset(
    val title: String,
    val description: String
) {
    PSX_ROOM("PSX Room Blockout", "A small room with walls, floor, table and lamp"),
    PSX_CORRIDOR("PSX Corridor Blockout", "A narrow atmospheric corridor layout"),
    PSX_FOREST("PSX Forest Clearing", "A clearing with low-poly tree placeholders")
}

private data class ScenePart(
    val name: String,
    val primitive: PrimitiveType,
    val x: Float,
    val y: Float,
    val z: Float,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val scaleZ: Float = 1f,
    val rotationX: Float = 0f,
    val rotationY: Float = 0f,
    val rotationZ: Float = 0f
) {
    fun toObject() = SceneObject(
        id = "template-$name",
        name = name,
        x = x,
        y = y,
        z = z,
        primitive = primitive,
        scaleX = scaleX,
        scaleY = scaleY,
        scaleZ = scaleZ,
        rotationX = rotationX,
        rotationY = rotationY,
        rotationZ = rotationZ
    )
}

fun SceneDocument.addResourcePreset(preset: SceneResourcePreset): SceneDocument {
    val parts = when (preset) {
        SceneResourcePreset.PSX_ROOM -> listOf(
            ScenePart("Floor", PrimitiveType.PLANE, 0f, -1f, 0f, 4f, 1f, 3.5f),
            ScenePart("Back Wall", PrimitiveType.CUBE, 0f, 1f, -3.4f, 4f, 2f, 0.15f),
            ScenePart("Left Wall", PrimitiveType.CUBE, -4f, 1f, 0f, 0.15f, 2f, 3.5f),
            ScenePart("Right Wall", PrimitiveType.CUBE, 4f, 1f, 0f, 0.15f, 2f, 3.5f),
            ScenePart("Table Top", PrimitiveType.CUBE, 0.7f, -0.1f, 0.3f, 1.4f, 0.12f, 0.8f),
            ScenePart("Table Leg A", PrimitiveType.CUBE, -0.45f, -0.58f, -0.35f, 0.12f, 0.5f, 0.12f),
            ScenePart("Table Leg B", PrimitiveType.CUBE, 1.85f, -0.58f, -0.35f, 0.12f, 0.5f, 0.12f),
            ScenePart("Lamp", PrimitiveType.SPHERE, 0.7f, 0.2f, 0.3f, 0.22f, 0.22f, 0.22f)
        )
        SceneResourcePreset.PSX_CORRIDOR -> listOf(
            ScenePart("Corridor Floor", PrimitiveType.PLANE, 0f, -1f, 0f, 2.3f, 1f, 7f),
            ScenePart("Left Corridor Wall", PrimitiveType.CUBE, -2.35f, 1f, 0f, 0.12f, 2f, 7f),
            ScenePart("Right Corridor Wall", PrimitiveType.CUBE, 2.35f, 1f, 0f, 0.12f, 2f, 7f),
            ScenePart("End Wall", PrimitiveType.CUBE, 0f, 1f, -7f, 2.35f, 2f, 0.12f),
            ScenePart("Ceiling Beam A", PrimitiveType.CUBE, 0f, 3f, -2f, 2.35f, 0.12f, 0.16f),
            ScenePart("Ceiling Beam B", PrimitiveType.CUBE, 0f, 3f, 2f, 2.35f, 0.12f, 0.16f),
            ScenePart("Pipe A", PrimitiveType.CYLINDER, -1.7f, 2.65f, -1f, 0.12f, 0.12f, 5f, 90f),
            ScenePart("Pipe B", PrimitiveType.CYLINDER, 1.7f, 2.65f, -1f, 0.12f, 0.12f, 5f, 90f)
        )
        SceneResourcePreset.PSX_FOREST -> listOf(
            ScenePart("Clearing Ground", PrimitiveType.PLANE, 0f, -1f, 0f, 9f, 1f, 9f),
            ScenePart("Tree Trunk A", PrimitiveType.CYLINDER, -3f, 0f, -2f, 0.35f, 1.8f, 0.35f),
            ScenePart("Tree Crown A", PrimitiveType.CONE, -3f, 2f, -2f, 1.3f, 1.5f, 1.3f),
            ScenePart("Tree Trunk B", PrimitiveType.CYLINDER, 3f, 0f, -3f, 0.35f, 1.8f, 0.35f),
            ScenePart("Tree Crown B", PrimitiveType.CONE, 3f, 2f, -3f, 1.3f, 1.5f, 1.3f),
            ScenePart("Tree Trunk C", PrimitiveType.CYLINDER, 4f, 0f, 3f, 0.35f, 1.8f, 0.35f),
            ScenePart("Tree Crown C", PrimitiveType.CONE, 4f, 2f, 3f, 1.3f, 1.5f, 1.3f),
            ScenePart("Stone A", PrimitiveType.SPHERE, -1.5f, -0.55f, 1.5f, 0.6f, 0.35f, 0.5f),
            ScenePart("Stone B", PrimitiveType.SPHERE, 1.3f, -0.6f, 2.4f, 0.4f, 0.25f, 0.35f)
        )
    }

    var number = (objects.mapNotNull { it.id.substringAfterLast('-').toIntOrNull() }.maxOrNull() ?: 0) + 1
    val usedNames = objects.map { it.name }.toMutableSet()
    val created = parts.map { part ->
        val baseName = part.name
        var name = baseName
        var suffix = 2
        while (name in usedNames) {
            name = "$baseName $suffix"
            suffix++
        }
        usedNames.add(name)
        part.toObject().copy(id = "preset-${number++}", name = name)
    }
    return copy(objects = objects + created)
}
