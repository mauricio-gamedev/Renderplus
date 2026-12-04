package io.astromg01.renderplus.scene

enum class CameraMovePreset(val title: String) {
    STATIC("Static"),
    PUSH_IN("Push In"),
    PULL_OUT("Pull Out"),
    ORBIT_LEFT("Orbit Left"),
    ORBIT_RIGHT("Orbit Right"),
    PAN_LEFT("Pan Left"),
    PAN_RIGHT("Pan Right"),
    TILT_UP("Tilt Up"),
    TILT_DOWN("Tilt Down"),
    TRACK_LEFT("Track Left"),
    TRACK_RIGHT("Track Right")
}

data class FilmShot(
    val id: String,
    val title: String,
    val description: String,
    val durationFrames: Int,
    val startFrame: Int,
    val endFrame: Int,
    val environment: SceneResourcePreset,
    val palette: SceneMaterialPreset,
    val animation: AnimationPreset,
    val cameraMove: CameraMovePreset,
    val objectIds: List<String> = emptyList()
)

data class FilmProject(
    val title: String,
    val logline: String,
    val framesPerSecond: Int = 24,
    val width: Int = 640,
    val height: Int = 480,
    val shots: List<FilmShot> = emptyList(),
    val animationClipId: String
)
