package io.astromg01.renderplus.scene

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class SceneRepository(context: Context) {
    private val projectFile = File(File(context.filesDir, "projects"), "untitled.renderplus.json")

    fun save(document: SceneDocument): Result<File> = runCatching {
        check(projectFile.parentFile?.mkdirs() != false || projectFile.parentFile?.exists() == true) {
            "Unable to create the project folder"
        }

        val objectsJson = JSONArray()
        document.objects.forEach { item ->
            val meshJson = item.editableMesh?.let { mesh ->
                JSONObject()
                    .put("vertices", JSONArray().apply {
                        mesh.vertices.forEach { vertex ->
                            put(JSONArray().put(vertex.x.toDouble()).put(vertex.y.toDouble()).put(vertex.z.toDouble()))
                        }
                    })
                    .put("faces", JSONArray().apply {
                        mesh.faces.forEach { face -> put(JSONArray(face.vertices)) }
                    })
                    .put("selectedFaces", JSONArray(mesh.selectedFaces))
            }
            objectsJson.put(
                JSONObject()
                    .put("id", item.id)
                    .put("name", item.name)
                    .put("primitive", item.primitive.name)
                    .put("x", item.x.toDouble()).put("y", item.y.toDouble()).put("z", item.z.toDouble())
                    .put("scale", item.scale.toDouble())
                    .put("rotationX", item.rotationX.toDouble())
                    .put("rotationY", item.rotationY.toDouble())
                    .put("rotationZ", item.rotationZ.toDouble())
                    .put("scaleX", item.scaleX.toDouble())
                    .put("scaleY", item.scaleY.toDouble())
                    .put("scaleZ", item.scaleZ.toDouble())
                    .put("visible", item.visible)
                    .put("materialColor", item.materialColor)
                    .put("texturePreset", item.texturePreset.name)
                    .put("textureScale", item.textureScale.toDouble())
                    .put("textureStrength", item.textureStrength.toDouble())
                    .put("shaderPreset", item.shaderPreset.name)
                    .put("roughness", item.roughness.toDouble())
                    .put("metallic", item.metallic.toDouble())
                    .put("emissionColor", item.emissionColor)
                    .put("emissionStrength", item.emissionStrength.toDouble())
                    .put("vertexWobble", item.vertexWobble.toDouble())
                    .put("editableMesh", meshJson ?: JSONObject.NULL)
                    .put("modifiers", JSONArray().apply {
                        item.modifiers.forEach { modifier ->
                            put(
                                JSONObject()
                                    .put("type", modifier.type.name)
                                    .put("enabled", modifier.enabled)
                                    .put("count", modifier.count)
                                    .put("spacingX", modifier.spacingX.toDouble())
                            )
                        }
                    })
            )
        }

        val lightsJson = JSONArray()
        document.lights.forEach { light ->
            lightsJson.put(
                JSONObject()
                    .put("id", light.id)
                    .put("name", light.name)
                    .put("type", light.type.name)
                    .put("x", light.x.toDouble()).put("y", light.y.toDouble()).put("z", light.z.toDouble())
                    .put("directionX", light.directionX.toDouble())
                    .put("directionY", light.directionY.toDouble())
                    .put("directionZ", light.directionZ.toDouble())
                    .put("color", light.color)
                    .put("intensity", light.intensity.toDouble())
                    .put("range", light.range.toDouble())
                    .put("innerConeDegrees", light.innerConeDegrees.toDouble())
                    .put("outerConeDegrees", light.outerConeDegrees.toDouble())
                    .put("enabled", light.enabled)
            )
        }

        val settings = document.renderSettings
        val renderSettingsJson = JSONObject()
            .put("ambientColor", settings.ambientColor)
            .put("ambientStrength", settings.ambientStrength.toDouble())
            .put("fogEnabled", settings.fogEnabled)
            .put("fogColor", settings.fogColor)
            .put("fogDensity", settings.fogDensity.toDouble())
            .put("vertexWobble", settings.vertexWobble.toDouble())

        val animationsJson = JSONArray()
        document.animations.forEach { clip ->
            val keysJson = JSONArray()
            clip.keyframes.forEach { key ->
                val value = key.transform
                keysJson.put(
                    JSONObject()
                        .put("objectId", key.objectId)
                        .put("frame", key.frame)
                        .put("interpolation", key.interpolation.name)
                        .put("x", value.x.toDouble()).put("y", value.y.toDouble()).put("z", value.z.toDouble())
                        .put("scale", value.scale.toDouble())
                        .put("scaleX", value.scaleX.toDouble()).put("scaleY", value.scaleY.toDouble())
                        .put("scaleZ", value.scaleZ.toDouble())
                        .put("rotationX", value.rotationX.toDouble())
                        .put("rotationY", value.rotationY.toDouble())
                        .put("rotationZ", value.rotationZ.toDouble())
                )
            }
            val cameraKeysJson = JSONArray()
            clip.cameraKeyframes.forEach { key ->
                cameraKeysJson.put(
                    JSONObject()
                        .put("frame", key.frame)
                        .put("interpolation", key.interpolation.name)
                        .put("yaw", key.state.yaw.toDouble())
                        .put("pitch", key.state.pitch.toDouble())
                        .put("distance", key.state.distance.toDouble())
                        .put("targetX", key.state.targetX.toDouble())
                        .put("targetY", key.state.targetY.toDouble())
                        .put("targetZ", key.state.targetZ.toDouble())
                )
            }
            animationsJson.put(
                JSONObject()
                    .put("id", clip.id)
                    .put("name", clip.name)
                    .put("startFrame", clip.startFrame)
                    .put("endFrame", clip.endFrame)
                    .put("fps", clip.framesPerSecond)
                    .put("loop", clip.loop)
                    .put("keyframes", keysJson)
                    .put("cameraKeyframes", cameraKeysJson)
            )
        }

        val filmJson = document.filmProject?.let { film ->
            val shotsJson = JSONArray()
            film.shots.forEach { shot ->
                val objectIds = JSONArray()
                shot.objectIds.forEach { objectId -> objectIds.put(objectId) }
                shotsJson.put(
                    JSONObject()
                        .put("id", shot.id)
                        .put("title", shot.title)
                        .put("description", shot.description)
                        .put("durationFrames", shot.durationFrames)
                        .put("startFrame", shot.startFrame)
                        .put("endFrame", shot.endFrame)
                        .put("environment", shot.environment.name)
                        .put("palette", shot.palette.name)
                        .put("animation", shot.animation.name)
                        .put("cameraMove", shot.cameraMove.name)
                        .put("objectIds", objectIds)
                )
            }
            JSONObject()
                .put("title", film.title)
                .put("logline", film.logline)
                .put("fps", film.framesPerSecond)
                .put("width", film.width)
                .put("height", film.height)
                .put("animationClipId", film.animationClipId)
                .put("shots", shotsJson)
        }

        val root = JSONObject()
            .put("format", "renderplus-scene")
            .put("version", 9)
            .put("name", document.name)
            .put("objects", objectsJson)
            .put("lights", lightsJson)
            .put("renderSettings", renderSettingsJson)
            .put("animations", animationsJson)
            .put("filmProject", filmJson ?: JSONObject.NULL)

        val tempFile = File(projectFile.parentFile, projectFile.name + ".tmp")
        tempFile.writeText(root.toString(2))
        if (!tempFile.renameTo(projectFile)) {
            projectFile.writeText(tempFile.readText())
            tempFile.delete()
        }
        projectFile
    }

    fun load(): SceneDocument {
        if (!projectFile.exists()) return SceneDocument.starter()
        return runCatching {
            val root = JSONObject(projectFile.readText())
            require(root.optString("format") == "renderplus-scene") {
                "Unsupported Renderplus project format"
            }

            val objectsArray = root.optJSONArray("objects") ?: JSONArray()
            val objects = buildList {
                for (index in 0 until objectsArray.length()) {
                    val item = objectsArray.optJSONObject(index) ?: continue
                    val primitive = runCatching {
                        PrimitiveType.valueOf(item.optString("primitive", "CUBE"))
                    }.getOrDefault(PrimitiveType.CUBE)
                    val legacyScale = item.optDouble("scale", 1.0).toFloat()
                    add(
                        SceneObject(
                            id = item.optString("id", "object-$index"),
                            name = item.optString("name", "Object $index"),
                            x = item.optDouble("x", 0.0).toFloat(),
                            y = item.optDouble("y", 0.0).toFloat(),
                            z = item.optDouble("z", 0.0).toFloat(),
                            scale = legacyScale,
                            rotationX = item.optDouble("rotationX", 0.0).toFloat(),
                            rotationY = item.optDouble("rotationY", 0.0).toFloat(),
                            rotationZ = item.optDouble("rotationZ", 0.0).toFloat(),
                            primitive = primitive,
                            scaleX = item.optDouble("scaleX", 1.0).toFloat(),
                            scaleY = item.optDouble("scaleY", 1.0).toFloat(),
                            scaleZ = item.optDouble("scaleZ", 1.0).toFloat(),
                            visible = item.optBoolean("visible", true),
                            materialColor = item.optString("materialColor", "#FFFFFF"),
                            texturePreset = runCatching { SceneTexturePreset.valueOf(item.optString("texturePreset", "NONE")) }
                                .getOrDefault(SceneTexturePreset.NONE),
                            textureScale = item.optDouble("textureScale", 3.0).toFloat().coerceIn(0.25f, 64f),
                            textureStrength = item.optDouble("textureStrength", 0.55).toFloat().coerceIn(0f, 1f),
                            shaderPreset = runCatching { SceneShaderPreset.valueOf(item.optString("shaderPreset", "STANDARD")) }
                                .getOrDefault(SceneShaderPreset.STANDARD),
                            roughness = item.optDouble("roughness", 0.78).toFloat().coerceIn(0.02f, 1f),
                            metallic = item.optDouble("metallic", 0.0).toFloat().coerceIn(0f, 1f),
                            emissionColor = item.optString("emissionColor", "#FFFFFF"),
                            emissionStrength = item.optDouble("emissionStrength", 0.0).toFloat().coerceIn(0f, 12f),
                            vertexWobble = item.optDouble("vertexWobble", 0.0).toFloat().coerceIn(0f, 0.25f),
                            editableMesh = item.optJSONObject("editableMesh")?.let { meshJson ->
                                runCatching {
                                    val vertexArray = meshJson.optJSONArray("vertices") ?: JSONArray()
                                    val meshVertices = buildList {
                                        for (vertexIndex in 0 until vertexArray.length()) {
                                            val vertex = vertexArray.optJSONArray(vertexIndex) ?: continue
                                            if (vertex.length() < 3) continue
                                            add(
                                                MeshVertex(
                                                    vertex.optDouble(0, 0.0).toFloat(),
                                                    vertex.optDouble(1, 0.0).toFloat(),
                                                    vertex.optDouble(2, 0.0).toFloat()
                                                )
                                            )
                                        }
                                    }
                                    val faceArray = meshJson.optJSONArray("faces") ?: JSONArray()
                                    val meshFaces = buildList {
                                        for (faceIndex in 0 until faceArray.length()) {
                                            val face = faceArray.optJSONArray(faceIndex) ?: continue
                                            add(MeshFace((0 until face.length()).map { face.optInt(it, -1) }))
                                        }
                                    }
                                    val selectedArray = meshJson.optJSONArray("selectedFaces") ?: JSONArray()
                                    val selectedFaces = (0 until selectedArray.length()).map { selectedArray.optInt(it, -1) }
                                    EditableMesh(meshVertices, meshFaces, selectedFaces).validate()
                                }.getOrNull()
                            },
                            modifiers = (item.optJSONArray("modifiers") ?: JSONArray()).let { array ->
                                buildList {
                                    for (modifierIndex in 0 until array.length()) {
                                        val modifierJson = array.optJSONObject(modifierIndex) ?: continue
                                        val type = runCatching {
                                            SceneModifierType.valueOf(modifierJson.optString("type"))
                                        }.getOrNull() ?: continue
                                        add(
                                            SceneModifier(
                                                type = type,
                                                enabled = modifierJson.optBoolean("enabled", true),
                                                count = modifierJson.optInt("count", 3).coerceIn(2, 8),
                                                spacingX = modifierJson.optDouble("spacingX", 2.2).toFloat().coerceIn(0.25f, 20f)
                                            )
                                        )
                                    }
                                }
                            }
                        )
                    )
                }
            }

            val lightsArray = root.optJSONArray("lights") ?: JSONArray()
            val lights = buildList {
                for (index in 0 until lightsArray.length()) {
                    val light = lightsArray.optJSONObject(index) ?: continue
                    val type = runCatching { SceneLightType.valueOf(light.optString("type", "POINT")) }
                        .getOrDefault(SceneLightType.POINT)
                    add(
                        SceneLight(
                            id = light.optString("id", "light-" + index),
                            name = light.optString("name", "Light " + (index + 1)),
                            type = type,
                            x = light.optDouble("x", 0.0).toFloat(),
                            y = light.optDouble("y", 4.0).toFloat(),
                            z = light.optDouble("z", 0.0).toFloat(),
                            directionX = light.optDouble("directionX", 0.0).toFloat(),
                            directionY = light.optDouble("directionY", -1.0).toFloat(),
                            directionZ = light.optDouble("directionZ", 0.0).toFloat(),
                            color = light.optString("color", "#FFFFFF"),
                            intensity = light.optDouble("intensity", 1.4).toFloat().coerceIn(0f, 20f),
                            range = light.optDouble("range", 12.0).toFloat().coerceIn(0.5f, 100f),
                            innerConeDegrees = light.optDouble("innerConeDegrees", 22.0).toFloat().coerceIn(1f, 89f),
                            outerConeDegrees = light.optDouble("outerConeDegrees", 38.0).toFloat().coerceIn(2f, 89f),
                            enabled = light.optBoolean("enabled", true)
                        )
                    )
                }
            }
            val settingsJson = root.optJSONObject("renderSettings")
            val renderSettings = SceneRenderSettings(
                ambientColor = settingsJson?.optString("ambientColor", "#A3B4D1") ?: "#A3B4D1",
                ambientStrength = settingsJson?.optDouble("ambientStrength", 0.32)?.toFloat()?.coerceIn(0f, 1f) ?: 0.32f,
                fogEnabled = settingsJson?.optBoolean("fogEnabled", false) ?: false,
                fogColor = settingsJson?.optString("fogColor", "#202738") ?: "#202738",
                fogDensity = settingsJson?.optDouble("fogDensity", 0.025)?.toFloat()?.coerceIn(0f, 0.25f) ?: 0.025f,
                vertexWobble = settingsJson?.optDouble("vertexWobble", 0.0)?.toFloat()?.coerceIn(0f, 0.25f) ?: 0f
            )

            val animationsArray = root.optJSONArray("animations") ?: JSONArray()
            val animations = buildList {
                for (clipIndex in 0 until animationsArray.length()) {
                    val clipJson = animationsArray.optJSONObject(clipIndex) ?: continue
                    val keysArray = clipJson.optJSONArray("keyframes") ?: JSONArray()
                    val keys = buildList {
                        for (keyIndex in 0 until keysArray.length()) {
                            val keyJson = keysArray.optJSONObject(keyIndex) ?: continue
                            val interpolation = runCatching {
                                KeyframeInterpolation.valueOf(
                                    keyJson.optString("interpolation", KeyframeInterpolation.EASE_IN_OUT.name)
                                )
                            }.getOrDefault(KeyframeInterpolation.EASE_IN_OUT)
                            add(
                                AnimationKeyframe(
                                    objectId = keyJson.optString("objectId"),
                                    frame = keyJson.optInt("frame", 0),
                                    interpolation = interpolation,
                                    transform = TransformState(
                                        x = keyJson.optDouble("x", 0.0).toFloat(),
                                        y = keyJson.optDouble("y", 0.0).toFloat(),
                                        z = keyJson.optDouble("z", 0.0).toFloat(),
                                        scale = keyJson.optDouble("scale", 1.0).toFloat(),
                                        scaleX = keyJson.optDouble("scaleX", 1.0).toFloat(),
                                        scaleY = keyJson.optDouble("scaleY", 1.0).toFloat(),
                                        scaleZ = keyJson.optDouble("scaleZ", 1.0).toFloat(),
                                        rotationX = keyJson.optDouble("rotationX", 0.0).toFloat(),
                                        rotationY = keyJson.optDouble("rotationY", 0.0).toFloat(),
                                        rotationZ = keyJson.optDouble("rotationZ", 0.0).toFloat()
                                    )
                                )
                            )
                        }
                    }
                    val cameraKeysArray = clipJson.optJSONArray("cameraKeyframes") ?: JSONArray()
                    val cameraKeys = buildList {
                        for (cameraIndex in 0 until cameraKeysArray.length()) {
                            val cameraJson = cameraKeysArray.optJSONObject(cameraIndex) ?: continue
                            val interpolation = runCatching {
                                KeyframeInterpolation.valueOf(
                                    cameraJson.optString("interpolation", KeyframeInterpolation.EASE_IN_OUT.name)
                                )
                            }.getOrDefault(KeyframeInterpolation.EASE_IN_OUT)
                            add(
                                CameraKeyframe(
                                    frame = cameraJson.optInt("frame", 0),
                                    interpolation = interpolation,
                                    state = CameraState(
                                        yaw = cameraJson.optDouble("yaw", 0.0).toFloat(),
                                        pitch = cameraJson.optDouble("pitch", 12.0).toFloat(),
                                        distance = cameraJson.optDouble("distance", 9.0).toFloat(),
                                        targetX = cameraJson.optDouble("targetX", 0.0).toFloat(),
                                        targetY = cameraJson.optDouble("targetY", 0.0).toFloat(),
                                        targetZ = cameraJson.optDouble("targetZ", 0.0).toFloat()
                                    )
                                )
                            )
                        }
                    }
                    add(
                        AnimationClip(
                            id = clipJson.optString("id", "take-${clipIndex + 1}"),
                            name = clipJson.optString("name", "Take ${clipIndex + 1}"),
                            startFrame = clipJson.optInt("startFrame", 0),
                            endFrame = clipJson.optInt("endFrame", 120).coerceAtLeast(1),
                            framesPerSecond = clipJson.optInt("fps", 24).coerceIn(1, 120),
                            loop = clipJson.optBoolean("loop", true),
                            keyframes = keys,
                            cameraKeyframes = cameraKeys
                        )
                    )
                }
            }

            val filmJson = root.optJSONObject("filmProject")
            val filmProject = filmJson?.let { film ->
                val shotsArray = film.optJSONArray("shots") ?: JSONArray()
                val shots = buildList {
                    for (shotIndex in 0 until shotsArray.length()) {
                        val shotJson = shotsArray.optJSONObject(shotIndex) ?: continue
                        val idsArray = shotJson.optJSONArray("objectIds") ?: JSONArray()
                        val ids = buildList {
                            for (idIndex in 0 until idsArray.length()) {
                                add(idsArray.optString(idIndex))
                            }
                        }
                        add(
                            FilmShot(
                                id = shotJson.optString("id", "shot-${shotIndex + 1}"),
                                title = shotJson.optString("title", "Shot ${shotIndex + 1}"),
                                description = shotJson.optString("description", ""),
                                durationFrames = shotJson.optInt("durationFrames", 120).coerceIn(24, 24 * 60),
                                startFrame = shotJson.optInt("startFrame", 0).coerceAtLeast(0),
                                endFrame = shotJson.optInt("endFrame", 120).coerceAtLeast(1),
                                environment = runCatching {
                                    SceneResourcePreset.valueOf(shotJson.optString("environment"))
                                }.getOrDefault(SceneResourcePreset.PSX_CORRIDOR),
                                palette = runCatching {
                                    SceneMaterialPreset.valueOf(shotJson.optString("palette"))
                                }.getOrDefault(SceneMaterialPreset.STONE),
                                animation = runCatching {
                                    AnimationPreset.valueOf(shotJson.optString("animation"))
                                }.getOrDefault(AnimationPreset.PSX_IDLE),
                                cameraMove = runCatching {
                                    CameraMovePreset.valueOf(shotJson.optString("cameraMove"))
                                }.getOrDefault(CameraMovePreset.STATIC),
                                objectIds = ids
                            )
                        )
                    }
                }
                FilmProject(
                    title = film.optString("title", "Untitled Short Film"),
                    logline = film.optString("logline", ""),
                    framesPerSecond = film.optInt("fps", 24).coerceIn(1, 120),
                    width = film.optInt("width", 640).coerceAtLeast(1),
                    height = film.optInt("height", 480).coerceAtLeast(1),
                    shots = shots,
                    animationClipId = film.optString("animationClipId", "")
                )
            }
            SceneDocument(
                name = root.optString("name", "Untitled Scene"),
                objects = objects,
                animations = animations.ifEmpty { listOf(AnimationClip.starter()) },
                filmProject = filmProject,
                lights = if (root.has("lights")) lights else listOf(SceneLight.starter()),
                renderSettings = renderSettings
            )
        }.getOrElse {
            SceneDocument.starter()
        }
    }
}
