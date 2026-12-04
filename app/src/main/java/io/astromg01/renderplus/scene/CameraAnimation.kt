package io.astromg01.renderplus.scene

data class CameraState(
    val yaw: Float = 0f,
    val pitch: Float = 12f,
    val distance: Float = 9f,
    val targetX: Float = 0f,
    val targetY: Float = 0f,
    val targetZ: Float = 0f
)

data class CameraKeyframe(
    val frame: Int,
    val state: CameraState,
    val interpolation: KeyframeInterpolation = KeyframeInterpolation.EASE_IN_OUT
)

fun AnimationClip.sampleCamera(frame: Int): CameraState? {
    val track = cameraKeyframes.sortedBy { it.frame }
    if (track.isEmpty()) return null
    track.lastOrNull { it.frame == frame }?.let { return it.state }
    if (frame < track.first().frame) return track.first().state
    if (frame > track.last().frame) return track.last().state

    val left = track.lastOrNull { it.frame < frame } ?: return track.first().state
    val right = track.firstOrNull { it.frame > frame } ?: return track.last().state
    val span = (right.frame - left.frame).coerceAtLeast(1)
    var amount = ((frame - left.frame).toFloat() / span).coerceIn(0f, 1f)
    amount = when (left.interpolation) {
        KeyframeInterpolation.LINEAR -> amount
        KeyframeInterpolation.EASE_IN_OUT -> amount * amount * (3f - 2f * amount)
        KeyframeInterpolation.CONSTANT -> 0f
    }

    fun lerp(a: Float, b: Float) = a + (b - a) * amount
    return CameraState(
        yaw = lerp(left.state.yaw, right.state.yaw),
        pitch = lerp(left.state.pitch, right.state.pitch),
        distance = lerp(left.state.distance, right.state.distance).coerceIn(2.5f, 60f),
        targetX = lerp(left.state.targetX, right.state.targetX),
        targetY = lerp(left.state.targetY, right.state.targetY),
        targetZ = lerp(left.state.targetZ, right.state.targetZ)
    )
}
