package io.astromg01.renderplus.scene

enum class SceneTexturePreset(val description: String) {
    NONE("No procedural texture"),
    PSX_CHECKER("Low-resolution PSX checker pattern"),
    BRICK("Aged brick and mortar"),
    STONE("Weathered stone and chipped speckles"),
    RUST("Oxidized metal and rust flecks"),
    WOOD("Low-poly wood grain"),
    CONCRETE("Noisy concrete surface"),
    GRIME("Uneven dirt and grime"),
    FABRIC("Coarse woven fabric")
}

enum class SceneShaderPreset(val description: String) {
    STANDARD("Diffuse and specular real-time lighting"),
    UNLIT("Unlit base color"),
    TOON("Three-band cel shading"),
    EMISSIVE("Self-illuminated surface"),
    PSX_DITHER("PSX-style ordered color dithering"),
    RIM("Standard lighting with an edge-rim highlight")
}

enum class SceneLightType {
    DIRECTIONAL,
    POINT,
    SPOT
}

data class SceneLight(
    val id: String,
    val name: String,
    val type: SceneLightType = SceneLightType.POINT,
    val x: Float = 0f,
    val y: Float = 4f,
    val z: Float = 0f,
    val directionX: Float = 0f,
    val directionY: Float = -1f,
    val directionZ: Float = 0f,
    val color: String = "#FFFFFF",
    val intensity: Float = 1.4f,
    val range: Float = 12f,
    val innerConeDegrees: Float = 22f,
    val outerConeDegrees: Float = 38f,
    val enabled: Boolean = true
) {
    companion object {
        fun starter() = SceneLight(
            id = "light-1",
            name = "Key Sun",
            type = SceneLightType.DIRECTIONAL,
            directionX = -0.45f,
            directionY = -1f,
            directionZ = -0.32f,
            color = "#F3E3C6",
            intensity = 0.85f,
            range = 30f
        )
    }
}

data class SceneRenderSettings(
    val ambientColor: String = "#A3B4D1",
    val ambientStrength: Float = 0.32f,
    val fogEnabled: Boolean = false,
    val fogColor: String = "#202738",
    val fogDensity: Float = 0.025f,
    val vertexWobble: Float = 0f
)
