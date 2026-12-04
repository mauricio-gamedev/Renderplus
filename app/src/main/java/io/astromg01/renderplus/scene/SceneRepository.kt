package io.astromg01.renderplus.scene

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class SceneRepository(context: Context) {
    private val projectFile = File(
        File(context.filesDir, "projects"),
        "untitled.renderplus.json"
    )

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
                    .put("x", item.x.toDouble())
                    .put("y", item.y.toDouble())
                    .put("z", item.z.toDouble())
                    .put("scale", item.scale.toDouble())
                    .put("rotationX", item.rotationX.toDouble())
                    .put("rotationY", item.rotationY.toDouble())
                    .put("rotationZ", item.rotationZ.toDouble())
                    .put("scaleX", item.scaleX.toDouble())
                    .put("scaleY", item.scaleY.toDouble())
                    .put("scaleZ", item.scaleZ.toDouble())
                    .put("visible", item.visible)
            )
        }

        val root = JSONObject()
            .put("format", "renderplus-scene")
            .put("version", 3)
            .put("name", document.name)
            .put("objects", objectsJson)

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

            val array = root.optJSONArray("objects") ?: JSONArray()
            val objects = buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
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
                            visible = item.optBoolean("visible", true)
                        )
                    )
                }
            }

            SceneDocument(
                name = root.optString("name", "Untitled Scene"),
                objects = objects
            )
        }.getOrElse {
            SceneDocument.starter()
        }
    }
}
