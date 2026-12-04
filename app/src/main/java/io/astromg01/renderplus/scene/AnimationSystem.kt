package io.astromg01.renderplus.scene

enum class KeyframeInterpolation {
    LINEAR,
    EASE_IN_OUT,
    CONSTANT
}

data class TransformState(
    val x: Float,
    val y: Float,
    val z: Float,
    val scale: Float,
    val scaleX: Float,
    val scaleY: Float,
    val scaleZ: Float,
    val rotationX: Float,
    val rotationY: Float,
    val rotationZ: Float
) {
    companion object {
        fun from(item: SceneObject) = TransformState(
            item.x, item.y, item.z, item.scale,
            item.scaleX, item.scaleY, item.scaleZ,
            item.rotationX, item.rotationY, item.rotationZ
        )
    }

    fun applyTo(item: SceneObject) = item.copy(
        x = x, y = y, z = z, scale = scale,
        scaleX = scaleX, scaleY = scaleY, scaleZ = scaleZ,
        rotationX = rotationX, rotationY = rotationY, rotationZ = rotationZ
    )
}

data class AnimationKeyframe(
    val objectId: String,
    val frame: Int,
    val transform: TransformState,
    val interpolation: KeyframeInterpolation = KeyframeInterpolation.EASE_IN_OUT
)

data class AnimationClip(
    val id: String,
    val name: String,
    val startFrame: Int = 0,
    val endFrame: Int = 120,
    val framesPerSecond: Int = 24,
    val loop: Boolean = true,
    val keyframes: List<AnimationKeyframe> = emptyList(),
    val cameraKeyframes: List<CameraKeyframe> = emptyList()
) {
    val durationSeconds: Float
        get() = (endFrame - startFrame).coerceAtLeast(1).toFloat() / framesPerSecond.coerceAtLeast(1)

    fun sample(item: SceneObject, frame: Int): SceneObject {
        val track = keyframes.filter { it.objectId == item.id }.sortedBy { it.frame }
        if (track.isEmpty()) return item
        if (frame <= track.first().frame) return track.first().transform.applyTo(item)
        if (frame >= track.last().frame) return track.last().transform.applyTo(item)

        val rightIndex = track.indexOfFirst { it.frame >= frame }
        val left = track[rightIndex - 1]
        val right = track[rightIndex]
        val span = (right.frame - left.frame).coerceAtLeast(1)
        var amount = ((frame - left.frame).toFloat() / span).coerceIn(0f, 1f)
        amount = when (left.interpolation) {
            KeyframeInterpolation.LINEAR -> amount
            KeyframeInterpolation.EASE_IN_OUT -> amount * amount * (3f - 2f * amount)
            KeyframeInterpolation.CONSTANT -> 0f
        }
        return interpolate(left.transform, right.transform, amount).applyTo(item)
    }

    private fun interpolate(from: TransformState, to: TransformState, amount: Float) = TransformState(
        x = lerp(from.x, to.x, amount),
        y = lerp(from.y, to.y, amount),
        z = lerp(from.z, to.z, amount),
        scale = lerp(from.scale, to.scale, amount),
        scaleX = lerp(from.scaleX, to.scaleX, amount),
        scaleY = lerp(from.scaleY, to.scaleY, amount),
        scaleZ = lerp(from.scaleZ, to.scaleZ, amount),
        rotationX = lerp(from.rotationX, to.rotationX, amount),
        rotationY = lerp(from.rotationY, to.rotationY, amount),
        rotationZ = lerp(from.rotationZ, to.rotationZ, amount)
    )

    companion object {
        fun starter() = AnimationClip(id = "take-01", name = "Take 01")
    }
}

private fun lerp(from: Float, to: Float, amount: Float): Float =
    from + ((to - from) * amount)

enum class AnimationPreset(
    val title: String,
    val description: String,
    val durationFrames: Int,
    val loops: Boolean
) {
    PSX_IDLE("PSX Idle", "Subtle looping object bob", 48, true),
    TURN_360("360 Turn", "A complete constant-speed turn", 120, true),
    HOVER("Hover", "Gentle floating motion", 48, true),
    REVEAL("Dramatic Reveal", "Scale from small to full size", 24, false),
    SLIDE_IN("Slide In", "Move into the scene", 30, false),
    BOUNCE("Bounce", "A two-stage bounce", 30, false);

    fun buildKeyframes(item: SceneObject): List<AnimationKeyframe> {
        val base = TransformState.from(item)
        fun key(
            frame: Int,
            transform: TransformState,
            interpolation: KeyframeInterpolation = KeyframeInterpolation.EASE_IN_OUT
        ) = AnimationKeyframe(item.id, frame, transform, interpolation)

        return when (this) {
            PSX_IDLE -> listOf(
                key(0, base), key(12, base.copy(y = base.y + 0.10f)),
                key(24, base.copy(y = base.y + 0.04f)),
                key(36, base.copy(y = base.y + 0.12f)), key(48, base)
            )
            TURN_360 -> listOf(
                key(0, base, KeyframeInterpolation.LINEAR),
                key(120, base.copy(rotationY = base.rotationY + 360f))
            )
            HOVER -> listOf(
                key(0, base), key(24, base.copy(y = base.y + 0.35f)), key(48, base)
            )
            REVEAL -> listOf(
                key(0, base.copy(scale = base.scale * 0.08f)),
                key(10, base.copy(scale = base.scale * 0.88f)), key(24, base)
            )
            SLIDE_IN -> listOf(
                key(0, base.copy(x = base.x - 2.5f)), key(20, base), key(30, base)
            )
            BOUNCE -> listOf(
                key(0, base), key(7, base.copy(y = base.y + 1.1f)),
                key(15, base), key(22, base.copy(y = base.y + 0.28f)), key(30, base)
            )
        }
    }
}
