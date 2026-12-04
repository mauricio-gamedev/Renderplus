package io.astromg01.renderplus.scene

enum class SceneResourcePreset(
    val title: String,
    val description: String
) {
    PSX_ROOM("PSX Room Blockout", "A small room with walls, floor, table and lamp"),
    PSX_CORRIDOR("PSX Corridor Blockout", "A narrow atmospheric corridor layout"),
    PSX_FOREST("PSX Forest Clearing", "A clearing with low-poly tree placeholders"),
    PSX_LAB("Abandoned PSX Lab", "Research room with consoles, server racks and a central reactor"),
    PSX_CRYPT("PSX Crypt", "A stone crypt with pillars, sarcophagus and candles"),
    PSX_STREET("PSX Night Street", "A low-poly street with buildings, street lamps and a parked car")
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
        SceneResourcePreset.PSX_LAB -> listOf(
            ScenePart("Lab Floor", PrimitiveType.PLANE, 0f, -1f, 0f, 6f, 1f, 5f),
            ScenePart("Lab Back Wall", PrimitiveType.CUBE, 0f, 1.4f, -5f, 6f, 2.5f, 0.15f),
            ScenePart("Lab Left Wall", PrimitiveType.CUBE, -6f, 1.4f, 0f, 0.15f, 2.5f, 5f),
            ScenePart("Lab Right Wall", PrimitiveType.CUBE, 6f, 1.4f, 0f, 0.15f, 2.5f, 5f),
            ScenePart("Main Console", PrimitiveType.CUBE, -2.8f, -0.2f, -2.6f, 1.2f, 0.7f, 0.55f),
            ScenePart("Console Screen", PrimitiveType.CUBE, -2.8f, 0.65f, -2.9f, 0.82f, 0.58f, 0.08f),
            ScenePart("Side Console", PrimitiveType.CUBE, 2.8f, -0.2f, -2.6f, 1.2f, 0.7f, 0.55f),
            ScenePart("Server Rack A", PrimitiveType.CUBE, -4.8f, 0.4f, 1.7f, 0.55f, 1.4f, 0.55f),
            ScenePart("Server Rack B", PrimitiveType.CUBE, -3.5f, 0.4f, 1.7f, 0.55f, 1.4f, 0.55f),
            ScenePart("Server Rack C", PrimitiveType.CUBE, 4.8f, 0.4f, 1.7f, 0.55f, 1.4f, 0.55f),
            ScenePart("Reactor Base", PrimitiveType.CYLINDER, 0f, -0.55f, 0.4f, 1.0f, 0.35f, 1.0f),
            ScenePart("Reactor Core", PrimitiveType.CYLINDER, 0f, 0.6f, 0.4f, 0.52f, 1.2f, 0.52f),
            ScenePart("Reactor Cap", PrimitiveType.SPHERE, 0f, 1.9f, 0.4f, 0.72f, 0.42f, 0.72f),
            ScenePart("Ceiling Pipe A", PrimitiveType.CYLINDER, -1.5f, 3.6f, -1f, 0.12f, 0.12f, 4f, 90f),
            ScenePart("Ceiling Pipe B", PrimitiveType.CYLINDER, 1.5f, 3.6f, -1f, 0.12f, 0.12f, 4f, 90f)
        )
        SceneResourcePreset.PSX_CRYPT -> listOf(
            ScenePart("Crypt Floor", PrimitiveType.PLANE, 0f, -1f, 0f, 6f, 1f, 6f),
            ScenePart("Crypt Back Wall", PrimitiveType.CUBE, 0f, 1.5f, -5.5f, 6f, 2.5f, 0.2f),
            ScenePart("Crypt Side Wall A", PrimitiveType.CUBE, -5.8f, 1.5f, 0f, 0.2f, 2.5f, 5.5f),
            ScenePart("Crypt Side Wall B", PrimitiveType.CUBE, 5.8f, 1.5f, 0f, 0.2f, 2.5f, 5.5f),
            ScenePart("Crypt Pillar A", PrimitiveType.CYLINDER, -3.8f, 0.4f, -1f, 0.35f, 1.4f, 0.35f),
            ScenePart("Crypt Pillar B", PrimitiveType.CYLINDER, 3.8f, 0.4f, -1f, 0.35f, 1.4f, 0.35f),
            ScenePart("Crypt Pillar C", PrimitiveType.CYLINDER, -3.8f, 0.4f, 3f, 0.35f, 1.4f, 0.35f),
            ScenePart("Crypt Pillar D", PrimitiveType.CYLINDER, 3.8f, 0.4f, 3f, 0.35f, 1.4f, 0.35f),
            ScenePart("Sarcophagus Base", PrimitiveType.CUBE, 0f, -0.45f, 0.2f, 1.5f, 0.45f, 2.6f),
            ScenePart("Sarcophagus Lid", PrimitiveType.CUBE, 0f, 0.05f, 0.2f, 1.6f, 0.16f, 2.7f),
            ScenePart("Crypt Altar", PrimitiveType.CUBE, 0f, -0.35f, -3.6f, 1.4f, 0.55f, 0.6f),
            ScenePart("Candle A", PrimitiveType.CYLINDER, -2.3f, -0.35f, -3.6f, 0.12f, 0.42f, 0.12f),
            ScenePart("Candle B", PrimitiveType.CYLINDER, 2.3f, -0.35f, -3.6f, 0.12f, 0.42f, 0.12f)
        )
        SceneResourcePreset.PSX_STREET -> listOf(
            ScenePart("Street Road", PrimitiveType.PLANE, 0f, -1f, 0f, 12f, 1f, 8f),
            ScenePart("Left Sidewalk", PrimitiveType.CUBE, -5.4f, -0.82f, 0f, 1.1f, 0.18f, 8f),
            ScenePart("Right Sidewalk", PrimitiveType.CUBE, 5.4f, -0.82f, 0f, 1.1f, 0.18f, 8f),
            ScenePart("Left Building", PrimitiveType.CUBE, -8f, 2.2f, -1f, 1.3f, 3.2f, 7f),
            ScenePart("Right Building", PrimitiveType.CUBE, 8f, 2.2f, 1f, 1.3f, 3.2f, 7f),
            ScenePart("Left Shop Sign", PrimitiveType.CUBE, -6.5f, 2.4f, -2.2f, 0.12f, 0.55f, 1.4f),
            ScenePart("Right Shop Sign", PrimitiveType.CUBE, 6.5f, 2.4f, 2.2f, 0.12f, 0.55f, 1.4f),
            ScenePart("Street Lamp A", PrimitiveType.CYLINDER, -4.4f, 1.2f, -4.2f, 0.12f, 2.2f, 0.12f),
            ScenePart("Street Lamp B", PrimitiveType.CYLINDER, 4.4f, 1.2f, 4.2f, 0.12f, 2.2f, 0.12f),
            ScenePart("Car Body", PrimitiveType.CUBE, 0.8f, -0.1f, 2.4f, 1.55f, 0.48f, 2.0f),
            ScenePart("Car Cabin", PrimitiveType.CUBE, 0.8f, 0.45f, 2.2f, 1.05f, 0.42f, 1.0f),
            ScenePart("Car Wheel A", PrimitiveType.CYLINDER, -0.25f, -0.55f, 1.0f, 0.38f, 0.2f, 0.38f, 0f, 0f, 90f),
            ScenePart("Car Wheel B", PrimitiveType.CYLINDER, 1.85f, -0.55f, 1.0f, 0.38f, 0.2f, 0.38f, 0f, 0f, 90f),
            ScenePart("Car Wheel C", PrimitiveType.CYLINDER, -0.25f, -0.55f, 3.8f, 0.38f, 0.2f, 0.38f, 0f, 0f, 90f),
            ScenePart("Car Wheel D", PrimitiveType.CYLINDER, 1.85f, -0.55f, 3.8f, 0.38f, 0.2f, 0.38f, 0f, 0f, 90f)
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
