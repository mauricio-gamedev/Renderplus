package io.astromg01.renderplus.ai

import org.json.JSONArray
import org.json.JSONObject

internal data class NativeProviderPayload(
    val content: String,
    val finishReason: String?
)

internal object NativePlanJsonParser {
    fun providerContent(responseText: String): String = providerPayload(responseText).content

    fun providerPayload(responseText: String): NativeProviderPayload {
        val responseTextTrimmed = responseText.trim().removePrefix("\uFEFF")
        if (!responseTextTrimmed.startsWith("{")) {
            throw IllegalStateException(
                "The provider response was not a JSON object. Check the selected model and endpoint."
            )
        }
        val response = runCatching { JSONObject(responseTextTrimmed) }
            .getOrElse { throw IllegalStateException("The provider returned invalid JSON: " + (it.message ?: "parse failed")) }
        when (val error = response.opt("error")) {
            is JSONObject -> throw IllegalStateException(error.stringOrNull("message") ?: "The AI provider rejected the request.")
            is String -> if (error.isNotBlank()) throw IllegalStateException(error.take(300))
        }
        val choices = response.opt("choices") as? JSONArray
            ?: throw IllegalStateException("The provider response has no choices array. Check model compatibility with chat completions.")
        val choice = (0 until choices.length())
            .mapNotNull { choices.opt(it) as? JSONObject }
            .firstOrNull { it.opt("message") is JSONObject }
            ?: throw IllegalStateException("The provider returned no assistant message.")
        val message = choice.opt("message") as JSONObject
        val content = when (val value = message.opt("content")) {
            is String -> value
            is JSONObject -> value.toString()
            is JSONArray -> buildString {
                for (index in 0 until value.length()) {
                    when (val part = value.opt(index)) {
                        is String -> append(part)
                        is JSONObject -> {
                            part.stringOrNull("text")?.let(::append)
                            if (part.opt("text") == null) {
                                when (val jsonPart = part.opt("json")) {
                                    is JSONObject -> append(jsonPart.toString())
                                    is String -> append(jsonPart)
                                }
                            }
                        }
                    }
                }
            }
            else -> when (val parsed = message.opt("parsed")) {
                is JSONObject -> parsed.toString()
                is String -> parsed
                else -> ""
            }
        }
        require(content.isNotBlank() && content.trim() != "null") {
            val refusal = message.stringOrNull("refusal")
            refusal?.let { "The model declined the creation request: " + it.take(240) }
                ?: "The model returned an empty response instead of a JSON creation plan. Try again or use a model with structured JSON output."
        }
        return NativeProviderPayload(
            content = content,
            finishReason = choice.stringOrNull("finish_reason")
        )
    }

    fun parsePlan(content: String): NativeCreationPlan {
        val candidate = firstJsonObject(content)
        if (!candidate.trim().startsWith("{")) {
            throw IllegalStateException(
                "The model returned JSON null or another non-object value instead of a creation plan. Try again or choose a model that follows the JSON tool format."
            )
        }
        val root = runCatching { JSONObject(candidate) }
            .getOrElse { throw IllegalArgumentException("The AI returned invalid JSON: " + (it.message ?: "parse failed")) }
        val array = root.opt("operations") as? JSONArray
            ?: throw IllegalStateException("The model response has no valid operations array. Ask it to return native operations as JSON.")
        require(array.length() in 1..NativeToolCatalog.MAX_MODEL_ACTIONS) {
            "The AI must return between 1 and " + NativeToolCatalog.MAX_MODEL_ACTIONS + " native operations."
        }
        val operations = buildList {
            for (index in 0 until array.length()) {
                val operation = array.opt(index) as? JSONObject ?: continue
                // Providers sometimes emit arguments:null or stringify the arguments object.
                val args = operation.objectOrJsonString("arguments") ?: operation
                val shotArray = args.opt("shots") as? JSONArray ?: JSONArray()
                val shots = buildList {
                    for (shotIndex in 0 until shotArray.length()) {
                        val shot = shotArray.opt(shotIndex) as? JSONObject ?: continue
                        add(
                            NativeFilmShotSpec(
                                title = shot.stringOrNull("title") ?: "Shot " + (shotIndex + 1),
                                description = shot.stringOrNull("description").orEmpty().take(260),
                                durationSeconds = shot.intOrNull("durationSeconds")?.coerceIn(3, 12) ?: 5,
                                environment = shot.stringOrNull("environment").orEmpty(),
                                palette = shot.stringOrNull("palette").orEmpty(),
                                animation = shot.stringOrNull("animation").orEmpty(),
                                cameraMove = shot.stringOrNull("cameraMove").orEmpty()
                            )
                        )
                    }
                }
                add(
                    NativeToolAction(
                        tool = operation.stringOrNull("tool").orEmpty().trim(),
                        reference = operation.stringOrNull("ref"),
                        target = args.stringOrNull("target"),
                        primitive = args.stringOrNull("primitive"),
                        preset = args.stringOrNull("preset") ?: args.stringOrNull("material"),
                        color = args.stringOrNull("color"),
                        texturePreset = args.stringOrNull("texturePreset"),
                        textureScale = args.floatOrNull("textureScale"),
                        textureStrength = args.floatOrNull("textureStrength"),
                        shaderPreset = args.stringOrNull("shaderPreset"),
                        roughness = args.floatOrNull("roughness"),
                        metallic = args.floatOrNull("metallic"),
                        emissionColor = args.stringOrNull("emissionColor"),
                        emissionStrength = args.floatOrNull("emissionStrength"),
                        lightType = args.stringOrNull("type"),
                        directionX = args.floatOrNull("directionX"),
                        directionY = args.floatOrNull("directionY"),
                        directionZ = args.floatOrNull("directionZ"),
                        intensity = args.floatOrNull("intensity"),
                        range = args.floatOrNull("range"),
                        innerConeDegrees = args.floatOrNull("innerConeDegrees"),
                        outerConeDegrees = args.floatOrNull("outerConeDegrees"),
                        ambientColor = args.stringOrNull("ambientColor"),
                        ambientStrength = args.floatOrNull("ambientStrength"),
                        fogEnabled = args.booleanOrNull("fogEnabled"),
                        fogColor = args.stringOrNull("fogColor"),
                        fogDensity = args.floatOrNull("fogDensity"),
                        vertexWobbleValue = args.floatOrNull("vertexWobble"),
                        meshAmount = args.floatOrNull("amount"),
                        faceIndices = args.intArrayOrEmpty("faceIndices"),
                        modifier = args.stringOrNull("modifier"),
                        animation = args.stringOrNull("animation"),
                        name = args.stringOrNull("name"),
                        enabled = args.booleanOrNull("enabled"),
                        visible = args.booleanOrNull("visible"),
                        x = args.floatOrNull("x"),
                        y = args.floatOrNull("y"),
                        z = args.floatOrNull("z"),
                        rotationX = args.floatOrNull("rotationX"),
                        rotationY = args.floatOrNull("rotationY"),
                        rotationZ = args.floatOrNull("rotationZ"),
                        scale = args.floatOrNull("scale"),
                        scaleX = args.floatOrNull("scaleX"),
                        scaleY = args.floatOrNull("scaleY"),
                        scaleZ = args.floatOrNull("scaleZ"),
                        clipId = args.stringOrNull("clipId"),
                        frame = args.intOrNull("frame"),
                        interpolation = args.stringOrNull("interpolation"),
                        yaw = args.floatOrNull("yaw"),
                        pitch = args.floatOrNull("pitch"),
                        distance = args.floatOrNull("distance"),
                        cameraTargetX = args.floatOrNull("targetX"),
                        cameraTargetY = args.floatOrNull("targetY"),
                        cameraTargetZ = args.floatOrNull("targetZ"),
                        fps = args.intOrNull("fps"),
                        startFrame = args.intOrNull("startFrame"),
                        endFrame = args.intOrNull("endFrame"),
                        loop = args.booleanOrNull("loop"),
                        title = args.stringOrNull("title"),
                        logline = args.stringOrNull("logline"),
                        shots = shots
                    )
                )
            }
        }
        require(operations.isNotEmpty()) {
            "The model returned no usable native actions. Retry the plan or choose a different model."
        }
        require(operations.all { it.tool.isNotBlank() }) {
            "At least one operation is missing its tool name. The model returned an incomplete plan."
        }
        val filmIndex = operations.indexOfFirst { it.tool == "build_film" }
        if (filmIndex >= 0) {
            require(filmIndex == 0) { "The build_film action must be first so subsequent native tools can detail its scene." }
            require(operations.count { it.tool == "build_film" } == 1) { "A creation plan may contain only one build_film action." }
        }
        return NativeCreationPlan(
            title = root.stringOrNull("title")?.take(72).orEmpty().ifBlank { "Renderplus Creation" },
            message = root.stringOrNull("message")?.take(600).orEmpty().ifBlank { "The native tool plan is ready." },
            operations = operations
        )
    }

    private fun firstJsonObject(content: String): String {
        val text = content.trim()
            .replace(Regex("^\\x60{3}(?:json)?", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\x60{3}$"), "")
            .trim()
        val start = text.indexOf('{')
        if (start < 0) return text
        var depth = 0
        var inString = false
        var escaped = false
        for (index in start until text.length) {
            val char = text[index]
            if (inString) {
                when {
                    escaped -> escaped = false
                    char == '\\' -> escaped = true
                    char == '"' -> inString = false
                }
            } else {
                when (char) {
                    '"' -> inString = true
                    '{' -> depth++
                    '}' -> {
                        depth--
                        if (depth == 0) return text.substring(start, index + 1)
                    }
                }
            }
        }
        throw IllegalArgumentException("The model returned an incomplete JSON object. Retry the plan.")
    }

    private fun JSONObject.objectOrJsonString(key: String): JSONObject? = when (val value = opt(key)) {
        is JSONObject -> value
        is String -> {
            val trimmed = value.trim()
            if (!trimmed.startsWith("{")) null else runCatching { JSONObject(trimmed) }.getOrNull()
        }
        else -> null
    }

    private fun JSONObject.stringOrNull(key: String): String? {
        val value = opt(key) ?: return null
        if (value === JSONObject.NULL) return null
        return value.toString().trim().takeIf { it.isNotBlank() && it != "null" }
    }

    private fun JSONObject.booleanOrNull(key: String): Boolean? = when (val value = opt(key)) {
        is Boolean -> value
        is String -> when (value.trim().lowercase()) {
            "true" -> true
            "false" -> false
            else -> null
        }
        else -> null
    }

    private fun JSONObject.intOrNull(key: String): Int? = when (val value = opt(key)) {
        is Number -> value.toInt()
        is String -> value.toIntOrNull()
        else -> null
    }

    private fun JSONObject.floatOrNull(key: String): Float? = when (val value = opt(key)) {
        is Number -> value.toFloat().takeIf { it.isFinite() }
        is String -> value.trim().toFloatOrNull()?.takeIf { it.isFinite() }
        else -> null
    }

    private fun JSONObject.intArrayOrEmpty(key: String): List<Int> =
        (opt(key) as? JSONArray)?.let { array ->
            (0 until array.length()).mapNotNull { index ->
                when (val value = array.opt(index)) {
                    is Number -> value.toInt()
                    is String -> value.toIntOrNull()
                    else -> null
                }
            }
        }.orEmpty()
}
