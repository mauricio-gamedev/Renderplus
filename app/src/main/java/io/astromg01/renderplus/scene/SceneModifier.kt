package io.astromg01.renderplus.scene

enum class SceneModifierType {
    MIRROR_X,
    ARRAY_X
}

data class SceneModifier(
    val type: SceneModifierType,
    val enabled: Boolean = true,
    val count: Int = 3,
    val spacingX: Float = 2.2f
)

data class SceneRenderInstance(
    val offsetX: Float = 0f,
    val mirroredX: Boolean = false
)

fun SceneObject.renderInstances(): List<SceneRenderInstance> {
    var instances = listOf(SceneRenderInstance())
    val mirror = modifiers.firstOrNull { it.type == SceneModifierType.MIRROR_X && it.enabled }
    if (mirror != null) {
        instances = instances + instances.map { it.copy(mirroredX = !it.mirroredX) }
    }
    val array = modifiers.firstOrNull { it.type == SceneModifierType.ARRAY_X && it.enabled }
    if (array != null) {
        val base = instances
        instances = buildList {
            addAll(base)
            for (index in 1 until array.count.coerceIn(2, 8)) {
                base.forEach { instance ->
                    add(instance.copy(offsetX = instance.offsetX + array.spacingX * index))
                }
            }
        }
    }
    return instances
}
