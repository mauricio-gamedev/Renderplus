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
            )
        }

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
            animationsJson.put(
                JSONObject()
                    .put("id", clip.id)
                    .put("name", clip.name)
                    .put("startFrame", clip.startFrame)
                    .put("endFrame", clip.endFrame)
                    .put("fps", clip.framesPerSecond)
                    .put("loop", clip.loop)
                    .put("keyframes", keysJson)
            )
        }

        val root = JSONObject()
            .put("format", "renderplus-scene")
            .put("version", 5)
            .put("name", document.name)
            .put("objects", objectsJson)
            .put("animations", animationsJson)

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
                            materialColor = item.optString("materialColor", "#FFFFFF")
                        )
                    )
                }
            }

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
                    add(
                        AnimationClip(
                            id = clipJson.optString("id", "take-${clipIndex + 1}"),
                            name = clipJson.optString("name", "Take ${clipIndex + 1}"),
                            startFrame = clipJson.optInt("startFrame", 0),
                            endFrame = clipJson.optInt("endFrame", 120).coerceAtLeast(1),
                            framesPerSecond = clipJson.optInt("fps", 24).coerceIn(1, 120),
                            loop = clipJson.optBoolean("loop", true),
                            keyframes = keys
                        )
                    )
                }
            }

            SceneDocument(
                name = root.optString("name", "Untitled Scene"),
                objects = objects,
                animations = animations.ifEmpty { listOf(AnimationClip.starter()) }
            )
        }.getOrElse {
            SceneDocument.starter()
        }
    }
}
