package io.astromg01.renderplus.scene

data class FilmBuildResult(
    val document: SceneDocument,
    val animationClipId: String,
    val firstSelectedObjectId: String?
)

object FilmSceneBuilder {
    fun build(source: SceneDocument, plan: FilmProject): FilmBuildResult {
        require(plan.shots.size in 3..8) { "A short film needs between 3 and 8 shots." }

        var working = source.copy(
            objects = source.objects.map { it.copy(visible = false) },
            filmProject = null
        )
        val builtShots = mutableListOf<FilmShot>()
        val objectKeys = mutableListOf<AnimationKeyframe>()
        val cameraKeys = mutableListOf<CameraKeyframe>()
        var firstSelectedId: String? = null

        plan.shots.forEachIndexed { index, requestedShot ->
            val beforeIds = working.objects.map { it.id }.toSet()
            working = working.addResourcePreset(requestedShot.environment)
            val environmentIds = working.objects.filterNot { it.id in beforeIds }.map { it.id }

            working = working.addPrimitive(PrimitiveType.ICOSPHERE)
            val actor = working.objects.last()
            val actorName = "Hero - Shot ${(index + 1).toString().padStart(2, '0')}"
            val actorPosition = when (requestedShot.environment) {
                SceneResourcePreset.PSX_ROOM -> floatArrayOf(0.6f, 0.1f, 0.0f)
                SceneResourcePreset.PSX_CORRIDOR -> floatArrayOf(0f, -0.1f, -2.0f)
                SceneResourcePreset.PSX_FOREST -> floatArrayOf(0f, 0f, 0f)
                SceneResourcePreset.PSX_LAB -> floatArrayOf(0f, 0f, 2.2f)
                SceneResourcePreset.PSX_CRYPT -> floatArrayOf(0f, 0f, 2.4f)
                SceneResourcePreset.PSX_STREET -> floatArrayOf(-1.8f, 0f, -2.2f)
            }
            working = working.updateObject(actor.id) {
                it.copy(
                    x = actorPosition[0],
                    y = actorPosition[1],
                    z = actorPosition[2],
                    scale = 0.62f,
                    materialColor = requestedShot.palette.hex
                )
            }.renameObject(actor.id, actorName)

            val allShotIds = environmentIds + actor.id
            allShotIds.forEach { objectId ->
                working = working.updateObject(objectId) {
                    it.copy(materialColor = requestedShot.palette.hex)
                }
            }
            if (firstSelectedId == null) firstSelectedId = actor.id

            val duration = requestedShot.durationFrames.coerceIn(24, 24 * 12)
            val preset = requestedShot.animation
            val localKeys = preset.buildKeyframes(working.objects.first { it.id == actor.id })
            localKeys.forEach { key ->
                val frameOffset = (key.frame.toFloat() / preset.durationFrames.coerceAtLeast(1) * duration)
                    .toInt()
                objectKeys += key.copy(
                    frame = requestedShot.startFrame + frameOffset
                )
            }

            val targetX = actorPosition[0]
            val targetY = actorPosition[1]
            val targetZ = actorPosition[2]
            val cameraStart = CameraState(
                yaw = 0f,
                pitch = 14f,
                distance = 9.5f,
                targetX = targetX,
                targetY = targetY,
                targetZ = targetZ
            )
            val cameraEnd = cameraEndState(requestedShot.cameraMove, cameraStart)
            cameraKeys += CameraKeyframe(
                frame = requestedShot.startFrame,
                state = cameraStart,
                interpolation = KeyframeInterpolation.EASE_IN_OUT
            )
            cameraKeys += CameraKeyframe(
                frame = requestedShot.endFrame,
                state = cameraEnd,
                interpolation = KeyframeInterpolation.EASE_IN_OUT
            )

            builtShots += requestedShot.copy(
                durationFrames = duration,
                endFrame = requestedShot.startFrame + duration,
                objectIds = allShotIds
            )
        }

        val filmClipId = nextFilmClipId(working.animations)
        val totalFrames = builtShots.maxOfOrNull { it.endFrame } ?: 120
        val filmClip = AnimationClip(
            id = filmClipId,
            name = "Film - ${plan.title.take(32)}",
            startFrame = 0,
            endFrame = totalFrames.coerceAtLeast(1),
            framesPerSecond = plan.framesPerSecond.coerceIn(1, 60),
            loop = false,
            keyframes = objectKeys.sortedWith(compareBy<AnimationKeyframe> { it.objectId }.thenBy { it.frame }),
            cameraKeyframes = cameraKeys.sortedBy { it.frame }
        )
        val project = plan.copy(
            framesPerSecond = filmClip.framesPerSecond,
            shots = builtShots,
            animationClipId = filmClipId
        )
        val visibleIds = builtShots.firstOrNull()?.objectIds?.toSet().orEmpty()
        working = working.copy(
            objects = working.objects.map { it.copy(visible = it.id in visibleIds) },
            animations = working.animations + filmClip,
            filmProject = project
        )
        return FilmBuildResult(working, filmClipId, firstSelectedId)
    }

    private fun nextFilmClipId(clips: List<AnimationClip>): String {
        var index = 1
        while (clips.any { it.id == "film-$index" }) index++
        return "film-$index"
    }

    private fun cameraEndState(move: CameraMovePreset, start: CameraState): CameraState =
        when (move) {
            CameraMovePreset.STATIC -> start
            CameraMovePreset.PUSH_IN -> start.copy(distance = 5.8f)
            CameraMovePreset.PULL_OUT -> start.copy(distance = 13f)
            CameraMovePreset.ORBIT_LEFT -> start.copy(yaw = -52f, distance = 8f)
            CameraMovePreset.ORBIT_RIGHT -> start.copy(yaw = 52f, distance = 8f)
            CameraMovePreset.PAN_LEFT -> start.copy(targetX = start.targetX - 1.8f)
            CameraMovePreset.PAN_RIGHT -> start.copy(targetX = start.targetX + 1.8f)
            CameraMovePreset.TILT_UP -> start.copy(pitch = 34f, distance = 8.5f)
            CameraMovePreset.TILT_DOWN -> start.copy(pitch = -8f, distance = 8.5f)
            CameraMovePreset.TRACK_LEFT -> start.copy(yaw = -16f, targetX = start.targetX - 1.2f)
            CameraMovePreset.TRACK_RIGHT -> start.copy(yaw = 16f, targetX = start.targetX + 1.2f)
        }
}
