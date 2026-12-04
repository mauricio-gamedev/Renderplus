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
        projectFile.parentFile?.mkdirs()

        val objectsJson = JSONArray()
        document.objects.forEach { item ->
            objectsJson.put(
                JSONObject()
                    .put("id", item.id)
                    .put("name", item.name)
                    .put("x", item.x.toDouble())
                    .put("y", item.y.toDouble())
                    .put("z", item.z.toDouble())
                    .put("scale", item.scale.toDouble())
            )
        }

        val root = JSONObject()
            .put("format", "renderplus-scene")
            .put("version", 1)
            .put("name", document.name)
            .put("objects", objectsJson)

        projectFile.writeText(root.toString(2))
        projectFile
    }

    fun load(): SceneDocument {
        if (!projectFile.exists()) return SceneDocument.starter()

        return runCatching {
            val root = JSONObject(projectFile.readText())
            val array = root.optJSONArray("objects") ?: JSONArray()
            val objects = buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    add(
                        SceneObject(
                            id = item.optString("id", "object-$index"),
                            name = item.optString("name", "Object $index"),
                            x = item.optDouble("x", 0.0).toFloat(),
                            y = item.optDouble("y", 0.0).toFloat(),
                            z = item.optDouble("z", 0.0).toFloat(),
                            scale = item.optDouble("scale", 1.0).toFloat()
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
