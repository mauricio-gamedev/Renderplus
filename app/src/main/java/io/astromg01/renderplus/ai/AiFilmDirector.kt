package io.astromg01.renderplus.ai

import io.astromg01.renderplus.scene.AnimationPreset
import io.astromg01.renderplus.scene.CameraMovePreset
import io.astromg01.renderplus.scene.FilmProject
import io.astromg01.renderplus.scene.FilmShot
import io.astromg01.renderplus.scene.SceneMaterialPreset
import io.astromg01.renderplus.scene.SceneResourcePreset
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object AiFilmDirector {
    fun testConnection(settings: AiConnectionSettings) {
        require(settings.apiKey.isNotBlank()) { "Add your API key first." }
        val connection = URL(settings.baseUrl.trimEnd('/') + "/models")
            .openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 15_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("Authorization", "Bearer ${settings.apiKey}")
            connection.setRequestProperty("Accept", "application/json")
            val code = connection.responseCode
            if (code !in 200..299) {
                val message = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                throw IllegalStateException(apiError(code, message))
            }
        } finally {
            connection.disconnect()
        }
    }

    fun createFilmPlan(prompt: String, settings: AiConnectionSettings): FilmProject {
        require(prompt.isNotBlank()) { "Describe the short film first." }
        require(prompt.length <= 2_000) { "Keep the film brief under 2,000 characters." }
        require(settings.apiKey.isNotBlank()) { "Connect an AI provider first." }

        val systemPrompt = """
            You are the in-app film director for Renderplus, an Android 3D creation app.
            Create a practical PS1/PSX low-poly short-film plan using ONLY the native tools listed below.
            Never write or request source code, scripts, shaders, shell commands, or external project files.
            Your output is data only. The Renderplus app will execute validated actions with its own native editor.
            Create 3 to 8 chronological shots. Each shot should have a clear visual purpose and a coherent transition.
            Keep the film achievable with editable primitive blockouts. Prefer a strong atmosphere, deliberate framing,
            readable silhouettes, and a concise story arc (setup, discovery/conflict, payoff).
            Valid environment: PSX_ROOM, PSX_CORRIDOR, PSX_FOREST.
            Valid palette: DEFAULT, STONE, SAND, MOSS, WATER, CRIMSON, VIOLET, GOLD.
            Valid animation: PSX_IDLE, TURN_360, HOVER, REVEAL, SLIDE_IN, BOUNCE.
            Valid cameraMove: STATIC, PUSH_IN, PULL_OUT, ORBIT_LEFT, ORBIT_RIGHT, PAN_LEFT, PAN_RIGHT,
            TILT_UP, TILT_DOWN, TRACK_LEFT, TRACK_RIGHT.
            durationSeconds must be between 3 and 12. Use 24 fps.
            Return strict JSON with exactly this shape:
            {
              "title": "short film title",
              "logline": "one sentence synopsis",
              "shots": [
                {
                  "title": "shot title",
                  "description": "what the audience sees",
                  "durationSeconds": 5,
                  "environment": "PSX_CORRIDOR",
                  "palette": "WATER",
                  "animation": "PSX_IDLE",
                  "cameraMove": "PUSH_IN"
                }
              ]
            }
            Do not add markdown fences or any fields not listed above.
        """.trimIndent()

        val body = JSONObject()
            .put("model", settings.model)
            .put("temperature", 0.35)
            .put("max_tokens", 2600)
            .put("response_format", JSONObject().put("type", "json_object"))
            .put(
                "messages",
                JSONArray()
                    .put(JSONObject().put("role", "system").put("content", systemPrompt))
                    .put(JSONObject().put("role", "user").put("content", prompt.trim()))
            )

        val connection = URL(settings.baseUrl.trimEnd('/') + "/chat/completions")
            .openConnection() as HttpURLConnection
        val responseText: String
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 20_000
            connection.readTimeout = 90_000
            connection.doOutput = true
            connection.setRequestProperty("Authorization", "Bearer ${settings.apiKey}")
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("HTTP-Referer", "https://github.com/mauricio-gamedev/Renderplus")
            connection.setRequestProperty("X-OpenRouter-Title", "Renderplus")
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw IllegalStateException(apiError(code, responseText))
        } finally {
            connection.disconnect()
        }

        val response = JSONObject(responseText)
        val error = response.optJSONObject("error")
        if (error != null) throw IllegalStateException(error.optString("message", "The AI provider rejected the request."))
        val choices = response.optJSONArray("choices") ?: throw IllegalStateException("The AI provider returned no choices.")
        val message = choices.optJSONObject(0)?.optJSONObject("message")
            ?: throw IllegalStateException("The AI response is missing its message.")
        val content = message.optString("content")
        if (content.isBlank()) throw IllegalStateException("The AI provider returned an empty plan.")
        return parsePlan(content)
    }

    private fun parsePlan(content: String): FilmProject {
        val clean = content.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val root = JSONObject(clean)
        val shotsJson = root.optJSONArray("shots") ?: JSONArray()
        require(shotsJson.length() in 3..8) { "The director must return between 3 and 8 shots. Try a more specific prompt." }

        var frameCursor = 0
        val shots = buildList {
            for (index in 0 until shotsJson.length()) {
                val shot = shotsJson.optJSONObject(index) ?: continue
                val durationSeconds = shot.optInt("durationSeconds", 5).coerceIn(3, 12)
                val durationFrames = durationSeconds * DEFAULT_FPS
                val environment = enumValueOrDefault(
                    shot.optString("environment"),
                    SceneResourcePreset.PSX_CORRIDOR
                )
                val palette = enumValueOrDefault(
                    shot.optString("palette"),
                    SceneMaterialPreset.STONE
                )
                val animation = enumValueOrDefault(
                    shot.optString("animation"),
                    AnimationPreset.PSX_IDLE
                )
                val cameraMove = enumValueOrDefault(
                    shot.optString("cameraMove"),
                    CameraMovePreset.PUSH_IN
                )
                val title = shot.optString("title", "Shot ${index + 1}")
                    .trim().take(64).ifBlank { "Shot ${index + 1}" }
                val description = shot.optString("description", title)
                    .trim().take(260).ifBlank { title }
                add(
                    FilmShot(
                        id = "shot-${index + 1}",
                        title = title,
                        description = description,
                        durationFrames = durationFrames,
                        startFrame = frameCursor,
                        endFrame = frameCursor + durationFrames,
                        environment = environment,
                        palette = palette,
                        animation = animation,
                        cameraMove = cameraMove
                    )
                )
                frameCursor += durationFrames
            }
        }
        require(shots.size >= 3) { "The director returned an incomplete shot list. Try generating again." }
        val title = root.optString("title", "Untitled Short Film").trim().take(72).ifBlank { "Untitled Short Film" }
        val logline = root.optString("logline", "").trim().take(320)
        return FilmProject(
            title = title,
            logline = logline,
            framesPerSecond = DEFAULT_FPS,
            width = 640,
            height = 480,
            shots = shots,
            animationClipId = ""
        )
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(value: String, fallback: T): T =
        runCatching { enumValueOf<T>(value.trim().uppercase()) }.getOrDefault(fallback)

    private fun apiError(code: Int, body: String): String {
        val providerMessage = runCatching { JSONObject(body).optJSONObject("error")?.optString("message") }.getOrNull()
        return when (code) {
            401 -> "API key rejected (401). Check the key in Director settings."
            402 -> "The provider account has no available credits (402)."
            404 -> "Model or endpoint not found (404). Check the model ID and API URL."
            429 -> "Rate limit reached (429). Wait or choose another model."
            else -> providerMessage?.takeIf { it.isNotBlank() }?.take(220)
                ?: "AI provider request failed (HTTP $code)."
        }
    }

    private const val DEFAULT_FPS = 24
}
