package io.astromg01.renderplus.scene

enum class PrimitiveType(val displayName: String) {
    CUBE("Cube"),
    SPHERE("Sphere"),
    CYLINDER("Cylinder"),
    PLANE("Plane"),
    CONE("Cone"),
    TORUS("Torus"),
    ICOSPHERE("Icosphere"),
    PYRAMID("Pyramid"),
    OCTAHEDRON("Octahedron"),
    CAPSULE("Capsule")
}

enum class SceneMaterialPreset(val title: String, val hex: String) {
    DEFAULT("Default", "#FFFFFF"),
    STONE("Stone", "#AAA9A2"),
    SAND("Sand", "#D0AE77"),
    MOSS("Moss", "#718B55"),
    WATER("Water", "#4D9AA7"),
    CRIMSON("Crimson", "#A94F58"),
    VIOLET("Violet", "#8273B8"),
    GOLD("Gold", "#D3A84F")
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
    val visible: Boolean = true,
    val materialColor: String = "#FFFFFF",
    val texturePreset: SceneTexturePreset = SceneTexturePreset.NONE,
    val textureScale: Float = 3f,
    val textureStrength: Float = 0.55f,
    val shaderPreset: SceneShaderPreset = SceneShaderPreset.STANDARD,
    val roughness: Float = 0.78f,
    val metallic: Float = 0f,
    val emissionColor: String = "#FFFFFF",
    val emissionStrength: Float = 0f,
    val vertexWobble: Float = 0f,
    val modifiers: List<SceneModifier> = emptyList(),
    val editableMesh: EditableMesh? = null
)

data class SceneDocument(
    val name: String = "Untitled Scene",
    val objects: List<SceneObject> = listOf(
        SceneObject(id = "cube-1", name = "Cube", x = 0f, y = 0f, z = 0f)
    ),
    val animations: List<AnimationClip> = listOf(AnimationClip.starter()),
    val filmProject: FilmProject? = null,
    val lights: List<SceneLight> = listOf(SceneLight.starter()),
    val renderSettings: SceneRenderSettings = SceneRenderSettings()
) {
    fun addPrimitive(type: PrimitiveType): SceneDocument {
        val nextNumber = nextObjectNumber()
        val slot = objects.size + 1
        val column = (slot % 3) - 1
        val row = slot / 3
        val item = SceneObject(
            id = "${type.name.lowercase()}-$nextNumber",
            name = if (objects.none { it.name == type.displayName }) type.displayName else "${type.displayName} $nextNumber",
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
        copy(objects = objects.map { item -> if (item.id == id) transform(item) else item })

    fun makeObjectEditable(id: String): SceneDocument {
        val target = objects.firstOrNull { it.id == id } ?: return this
        if (target.editableMesh != null) return this
        val mesh = EditableMesh.fromPrimitive(target.primitive)
        return updateObject(id) { it.copy(editableMesh = mesh) }
    }

    fun updateEditableMesh(id: String, transform: (EditableMesh) -> EditableMesh): SceneDocument =
        updateObject(id) { item ->
            val mesh = item.editableMesh ?: EditableMesh.fromPrimitive(item.primitive)
            item.copy(editableMesh = transform(mesh).validate())
        }

    fun addLight(
        type: SceneLightType,
        name: String = type.name.lowercase().replaceFirstChar { it.uppercase() }
    ): SceneDocument {
        if (lights.count { it.enabled } >= 4) return this
        val next = (lights.mapNotNull { it.id.substringAfterLast('-').toIntOrNull() }.maxOrNull() ?: 0) + 1
        val item = SceneLight(
            id = "light-$next",
            name = name.trim().ifBlank { "Light $next" },
            type = type,
            x = 0f,
            y = if (type == SceneLightType.DIRECTIONAL) 4f else 2.5f,
            z = 0f,
            directionX = -0.3f,
            directionY = -1f,
            directionZ = -0.25f
        )
        return copy(lights = lights + item)
    }

    fun updateLight(id: String, transform: (SceneLight) -> SceneLight): SceneDocument =
        copy(lights = lights.map { light -> if (light.id == id) transform(light) else light })

    fun removeLight(id: String): SceneDocument =
        copy(lights = lights.filterNot { it.id == id })

    fun withRenderSettings(settings: SceneRenderSettings): SceneDocument =
        copy(renderSettings = settings)

    fun toggleVisibility(id: String): SceneDocument =
        updateObject(id) { it.copy(visible = !it.visible) }

    fun toggleModifier(id: String, modifierType: SceneModifierType): SceneDocument =
        updateObject(id) { item ->
            val existing = item.modifiers.firstOrNull { it.type == modifierType }
            if (existing == null) {
                val modifier = when (modifierType) {
                    SceneModifierType.MIRROR_X -> SceneModifier(SceneModifierType.MIRROR_X)
                    SceneModifierType.ARRAY_X -> SceneModifier(SceneModifierType.ARRAY_X, count = 3, spacingX = 2.2f)
                }
                item.copy(modifiers = item.modifiers + modifier)
            } else {
                item.copy(modifiers = item.modifiers.filterNot { it.type == modifierType })
            }
        }

    fun renameObject(id: String, requestedName: String): SceneDocument {
        val source = objects.firstOrNull { it.id == id } ?: return this
        val baseName = requestedName.trim().ifBlank { source.name }
        var uniqueName = baseName
        var suffix = 2
        while (objects.any { it.id != id && it.name.equals(uniqueName, ignoreCase = true) }) {
            uniqueName = "$baseName $suffix"
            suffix += 1
        }
        return updateObject(id) { it.copy(name = uniqueName) }
    }

    fun removeObject(id: String): SceneDocument =
        copy(
            objects = objects.filterNot { it.id == id },
            animations = animations.map { clip ->
                clip.copy(keyframes = clip.keyframes.filterNot { it.objectId == id })
            },
            filmProject = filmProject?.copy(
                shots = filmProject.shots.map { shot ->
                    shot.copy(objectIds = shot.objectIds.filterNot { it == id })
                }
            )
        )

    fun addKeyframe(clipId: String, objectId: String, frame: Int): SceneDocument {
        val item = objects.firstOrNull { it.id == objectId } ?: return this
        return copy(animations = animations.map { clip ->
            if (clip.id != clipId) clip else {
                val key = AnimationKeyframe(
                    objectId = objectId,
                    frame = frame.coerceIn(clip.startFrame, clip.endFrame),
                    transform = TransformState.from(item)
                )
                clip.copy(
                    keyframes = (clip.keyframes.filterNot {
                        it.objectId == objectId && it.frame == key.frame
                    } + key).sortedWith(compareBy<AnimationKeyframe> { it.objectId }.thenBy { it.frame })
                )
            }
        })
    }

    fun removeKeyframe(clipId: String, objectId: String, frame: Int): SceneDocument =
        copy(animations = animations.map { clip ->
            if (clip.id != clipId) clip else clip.copy(
                keyframes = clip.keyframes.filterNot {
                    it.objectId == objectId && it.frame == frame
                }
            )
        })

    fun applyAnimationPreset(clipId: String, objectId: String, preset: AnimationPreset): SceneDocument {
        val item = objects.firstOrNull { it.id == objectId } ?: return this
        val generated = preset.buildKeyframes(item)
        return copy(animations = animations.map { clip ->
            if (clip.id != clipId) clip else clip.copy(
                endFrame = preset.durationFrames,
                loop = preset.loops,
                keyframes = (clip.keyframes.filterNot { it.objectId == objectId } + generated)
                    .sortedWith(compareBy<AnimationKeyframe> { it.objectId }.thenBy { it.frame })
            )
        })
    }

    fun addAnimationClip(): SceneDocument {
        val number = (animations.mapNotNull { it.id.substringAfterLast('-').toIntOrNull() }.maxOrNull() ?: 0) + 1
        return copy(animations = animations + AnimationClip(
            id = "take-$number",
            name = "Take ${number.toString().padStart(2, '0')}"
        ))
    }

    fun animatedObjects(clipId: String?, frame: Int): List<SceneObject> {
        val clip = animations.firstOrNull { it.id == clipId } ?: return objects
        return objects.map { item -> clip.sample(item, frame) }
    }

    private fun nextObjectNumber(): Int =
        (objects.mapNotNull { it.id.substringAfterLast('-').toIntOrNull() }.maxOrNull() ?: 0) + 1

    companion object {
        fun starter() = SceneDocument()
        fun empty() = SceneDocument(objects = emptyList())
    }
}
