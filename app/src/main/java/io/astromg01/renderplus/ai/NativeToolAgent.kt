package io.astromg01.renderplus.ai

import io.astromg01.renderplus.scene.*
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class NativeFilmShotSpec(
    val title: String,
    val description: String,
    val durationSeconds: Int,
    val environment: String,
    val palette: String,
    val animation: String,
    val cameraMove: String
)

data class NativeToolAction(
    val tool: String,
    val reference: String? = null,
    val target: String? = null,
    val primitive: String? = null,
    val preset: String? = null,
    val color: String? = null,
    val modifier: String? = null,
    val animation: String? = null,
    val name: String? = null,
    val enabled: Boolean? = null,
    val visible: Boolean? = null,
    val x: Float? = null, val y: Float? = null, val z: Float? = null,
    val rotationX: Float? = null, val rotationY: Float? = null, val rotationZ: Float? = null,
    val scale: Float? = null, val scaleX: Float? = null, val scaleY: Float? = null, val scaleZ: Float? = null,
    val clipId: String? = null,
    val frame: Int? = null,
    val interpolation: String? = null,
    val yaw: Float? = null,
    val pitch: Float? = null,
    val distance: Float? = null,
    val cameraTargetX: Float? = null,
    val cameraTargetY: Float? = null,
    val cameraTargetZ: Float? = null,
    val fps: Int? = null,
    val startFrame: Int? = null,
    val endFrame: Int? = null,
    val loop: Boolean? = null,
    val title: String? = null,
    val logline: String? = null,
    val shots: List<NativeFilmShotSpec> = emptyList()
) {
    fun displaySummary(): String = when (tool) {
        "create_primitive" -> "Create " + (primitive ?: "primitive") + ": " + (name ?: reference ?: "new object")
        "add_resource_kit" -> "Add " + (preset ?: "native resource kit")
        "duplicate_object" -> "Duplicate " + (target ?: "object")
        "rename_object" -> "Rename " + (target ?: "object") + " to " + (name ?: "new name")
        "transform_object" -> "Transform " + (target ?: "object")
        "set_material" -> "Set " + (target ?: "object") + " material to " + (preset ?: "palette")
        "set_material_color" -> "Set custom material color on " + (target ?: "object")
        "set_visibility" -> "Set " + (target ?: "object") + " visibility"
        "set_modifier" -> "Set " + (modifier ?: "modifier") + " on " + (target ?: "object")
        "apply_animation" -> "Apply " + (animation ?: "animation") + " to " + (target ?: "object")
        "set_transform_keyframe" -> "Keyframe " + (target ?: "object") + " at frame " + (frame ?: 0)
        "set_camera_keyframe" -> "Keyframe camera at frame " + (frame ?: 0)
        "configure_animation_clip" -> "Configure timeline clip " + (clipId ?: "active")
        "delete_object" -> "Delete " + (target ?: "object")
        "build_film" -> "Build film: " + (title ?: "untitled") + " (" + shots.size + " shots)"
        else -> "Unsupported native tool: " + tool
    }
}

data class NativeCreationPlan(val title: String, val message: String, val operations: List<NativeToolAction>)
data class NativeExecutionResult(
    val document: SceneDocument,
    val selectedObjectId: String?,
    val animationClipId: String?,
    val appliedActions: Int,
    val report: String
)

object NativeToolCatalog {
    const val MAX_ACTIONS = 24

    fun describeForModel(): String = buildString {
        appendLine("NATIVE TOOLS IMPLEMENTED IN RENDERPLUS:")
        appendLine("create_primitive(arguments: primitive, name?, x?, y?, z?, rotationX?, rotationY?, rotationZ?, scale?, scaleX?, scaleY?, scaleZ?, material?). primitive=" + PrimitiveType.values().joinToString { it.name } + "; material=" + SceneMaterialPreset.values().joinToString { it.name } + ". Creates one editable native object. Set operation ref for later targeting.")
        appendLine("add_resource_kit(arguments: preset). preset=" + SceneResourcePreset.values().joinToString { it.name } + ". Creates editable blockout objects. Known components: PSX_LAB=[Lab Floor, Lab Back Wall, Lab Left Wall, Lab Right Wall, Main Console, Console Screen, Side Console, Server Rack A, Server Rack B, Server Rack C, Reactor Base, Reactor Core, Reactor Cap, Ceiling Pipe A, Ceiling Pipe B]; PSX_ROOM=[Floor, Back Wall, Left Wall, Right Wall, Table Top, Table Leg A, Table Leg B, Lamp]; PSX_CORRIDOR=[Corridor Floor, Left Corridor Wall, Right Corridor Wall, End Wall, Ceiling Beam A, Ceiling Beam B, Pipe A, Pipe B]; PSX_FOREST=[Clearing Ground, Tree Trunk A, Tree Crown A, Tree Trunk B, Tree Crown B, Tree Trunk C, Tree Crown C, Stone A, Stone B]; PSX_CRYPT=[Crypt Floor, Crypt Back Wall, Crypt Side Wall A, Crypt Side Wall B, Crypt Pillar A, Crypt Pillar B, Crypt Pillar C, Crypt Pillar D, Sarcophagus Base, Sarcophagus Lid, Crypt Altar, Candle A, Candle B]; PSX_STREET=[Street Road, Left Sidewalk, Right Sidewalk, Left Building, Right Building, Left Shop Sign, Right Shop Sign, Street Lamp A, Street Lamp B, Car Body, Car Cabin, Car Wheel A, Car Wheel B, Car Wheel C, Car Wheel D]. Set ref on the action and target a part as ref/Exact Object Name, for example lab/Reactor Core.")
        appendLine("duplicate_object(arguments: target).")
        appendLine("rename_object(arguments: target, name).")
        appendLine("transform_object(arguments: target, x?, y?, z?, rotationX?, rotationY?, rotationZ?, scale?, scaleX?, scaleY?, scaleZ?).")
        appendLine("set_material(arguments: target, preset). preset=" + SceneMaterialPreset.values().joinToString { it.name } + ".")
        appendLine("set_material_color(arguments: target, color). Sets an editable hex base color (#RRGGBB) used by the current viewport material tint.")
        appendLine("set_visibility(arguments: target, visible).")
        appendLine("set_modifier(arguments: target, modifier, enabled?). modifier=" + SceneModifierType.values().joinToString { it.name } + ". ARRAY_X is the fixed three-copy array.")
        appendLine("apply_animation(arguments: target, animation, clipId?). animation=" + AnimationPreset.values().joinToString { it.name } + ". Applies an implemented editable transform preset.")
        appendLine("set_transform_keyframe(arguments: target, clipId?, frame, x?, y?, z?, rotationX?, rotationY?, rotationZ?, scale?, scaleX?, scaleY?, scaleZ?, interpolation?). Writes one actual editable transform keyframe. interpolation=LINEAR,EASE_IN_OUT,CONSTANT. Use multiple frames for custom whole-object animation.")
        appendLine("set_camera_keyframe(arguments: clipId?, frame, yaw?, pitch?, distance?, targetX?, targetY?, targetZ?, interpolation?). Writes an actual editable preview-camera keyframe.")
        appendLine("configure_animation_clip(arguments: clipId?, fps?, startFrame?, endFrame?, loop?). Sets the real timeline frame range, playback speed and looping.")
        appendLine("delete_object(arguments: target). Removes an editable object and cleans its animation/storyboard references.")
        appendLine("build_film(arguments: title, logline, shots). shots=3..8; each shot has title, description, durationSeconds 3..12, environment, palette, animation, cameraMove. environment=" + SceneResourcePreset.values().joinToString { it.name } + "; palette=" + SceneMaterialPreset.values().joinToString { it.name } + "; animation=" + AnimationPreset.values().joinToString { it.name } + "; cameraMove=" + CameraMovePreset.values().joinToString { it.name } + ".")
        appendLine("All actions operate on the current Renderplus scene. target can be an object ID/name from the scene inventory or a ref alias created earlier. Never invent tools or claim unsupported features.")
    }
}

object AiNativeCreator {
    fun createPlan(prompt: String, settings: AiConnectionSettings, scene: SceneDocument): NativeCreationPlan {
        require(prompt.isNotBlank()) { "Describe what you want to create first." }
        require(prompt.length <= 3_000) { "Keep the creation brief under 3,000 characters." }
        require(settings.apiKey.isNotBlank()) { "Connect an AI provider first." }

        val systemPrompt = """
            You are the native creative operator inside Renderplus, an Android 3D editor.
            You do not write code, scripts, shaders, or project files. You operate only the real native tools listed below.
            Return a plan containing valid tool operations. Renderplus validates every operation and executes it with its own editor systems.
            Never claim a resource exists unless it appears in the tool catalog. Never silently substitute an unsupported feature.
            If a request needs unavailable features such as bone rigging, skeletal animation, sculpting, UV editing, light objects, physics, audio or final video export, state the limitation and build only supported parts.
            Establish the environment first, then focal objects, then transforms/materials/modifiers/animation. Space objects so they do not overlap.
            Use build_film for short films (3 to 8 shots). Use create_primitive and add_resource_kit for scenes and assets.
            Use operation ref aliases on created objects before targeting them in later operations.
            For custom object motion, use set_transform_keyframe several times on the same target and clip with increasing frames.
            For custom camera motion, use set_camera_keyframe several times with increasing frames.
            For ordinary animation requests (not short films), create an environment or scene objects first, animate multiple meaningful props with editable keyframes, and include camera keyframes when the user asks for camera movement.
            Use build_film only when the user explicitly asks for a short film, movie, screenplay sequence or storyboard. A build_film operation must be the only operation in its plan; it creates its own kits, placeholders and camera/object tracks.
            Never return more than 24 operations.
            Return strict JSON only:
            {
              "title": "short name",
              "message": "what this plan creates and any unsupported limitations",
              "operations": [
                {"tool":"create_primitive","ref":"hero","arguments":{"primitive":"ICOSPHERE","name":"Hero","x":0,"y":0,"z":0,"scale":0.8,"material":"VIOLET"}},
                {"tool":"apply_animation","arguments":{"target":"hero","animation":"HOVER"}}
              ]
            }
            Native tool catalog:
        """.trimIndent() + "\n" + NativeToolCatalog.describeForModel()

        val body = JSONObject()
            .put("model", settings.model)
            .put("temperature", 0.2)
            .put("max_tokens", 5_000)
            .put("response_format", JSONObject().put("type", "json_object"))
            .put("messages", JSONArray()
                .put(JSONObject().put("role", "system").put("content", systemPrompt))
                .put(JSONObject().put("role", "user").put(
                    "content",
                    JSONObject()
                        .put("request", prompt.trim())
                        .put("currentScene", sceneSummary(scene))
                        .toString()
                ))
            )

        val connection = URL(settings.baseUrl.trimEnd('/') + "/chat/completions").openConnection() as HttpURLConnection
        val responseText: String
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 20_000
            connection.readTimeout = 90_000
            connection.doOutput = true
            connection.setRequestProperty("Authorization", "Bearer " + settings.apiKey)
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
        response.optJSONObject("error")?.let {
            throw IllegalStateException(it.optString("message", "The AI provider rejected the request."))
        }
        val content = response.optJSONArray("choices")?.optJSONObject(0)
            ?.optJSONObject("message")?.optString("content").orEmpty()
        require(content.isNotBlank()) { "The AI provider returned an empty tool plan." }
        return parsePlan(content)
    }

    private fun sceneSummary(scene: SceneDocument): JSONObject {
        val objects = JSONArray()
        scene.objects.take(60).forEach { item ->
            objects.put(JSONObject()
                .put("id", item.id)
                .put("name", item.name)
                .put("primitive", item.primitive.name)
                .put("visible", item.visible)
                .put("position", JSONArray().put(item.x).put(item.y).put(item.z))
                .put("rotation", JSONArray().put(item.rotationX).put(item.rotationY).put(item.rotationZ))
                .put("scale", JSONArray().put(item.scale).put(item.scaleX).put(item.scaleY).put(item.scaleZ))
                .put("material", item.materialColor)
                .put("modifiers", JSONArray(item.modifiers.map { it.type.name })))
        }
        val clips = JSONArray()
        scene.animations.take(20).forEach { clip ->
            clips.put(JSONObject().put("id", clip.id).put("name", clip.name)
                .put("startFrame", clip.startFrame).put("endFrame", clip.endFrame).put("fps", clip.framesPerSecond))
        }
        return JSONObject()
            .put("sceneName", scene.name)
            .put("objects", objects)
            .put("animationClips", clips)
            .put("availablePrimitives", JSONArray(PrimitiveType.values().map { it.name }))
            .put("availableResourceKits", JSONArray(SceneResourcePreset.values().map { it.name }))
            .put("availableModifiers", JSONArray(SceneModifierType.values().map { it.name }))
            .put("availableAnimations", JSONArray(AnimationPreset.values().map { it.name }))
            .put("availableAnimationSettings", JSONObject().put("fpsRange", "1..120").put("interpolation", JSONArray(listOf("LINEAR", "EASE_IN_OUT", "CONSTANT"))))
    }

    private fun parsePlan(content: String): NativeCreationPlan {
        val clean = content.trim().replace(Regex("^\\x60{3}(?:json)?"), "").replace(Regex("\\x60{3}$"), "").trim()
        val root = JSONObject(clean)
        val array = root.optJSONArray("operations") ?: JSONArray()
        require(array.length() in 1..NativeToolCatalog.MAX_ACTIONS) {
            "The AI must return between 1 and " + NativeToolCatalog.MAX_ACTIONS + " native operations."
        }
        val operations = buildList {
            for (index in 0 until array.length()) {
                val operation = array.optJSONObject(index) ?: continue
                val args = operation.optJSONObject("arguments") ?: JSONObject()
                val shotArray = args.optJSONArray("shots") ?: JSONArray()
                val shots = buildList {
                    for (shotIndex in 0 until shotArray.length()) {
                        val shot = shotArray.optJSONObject(shotIndex) ?: continue
                        add(NativeFilmShotSpec(
                            title = shot.optString("title", "Shot " + (shotIndex + 1)).trim().take(64),
                            description = shot.optString("description", "").trim().take(260),
                            durationSeconds = shot.optInt("durationSeconds", 5).coerceIn(3, 12),
                            environment = shot.optString("environment"),
                            palette = shot.optString("palette"),
                            animation = shot.optString("animation"),
                            cameraMove = shot.optString("cameraMove")
                        ))
                    }
                }
                add(NativeToolAction(
                    tool = operation.optString("tool").trim(),
                    reference = operation.optString("ref").takeIf { it.isNotBlank() },
                    target = args.stringOrNull("target"),
                    primitive = args.stringOrNull("primitive"),
                    preset = args.stringOrNull("preset") ?: args.stringOrNull("material"),
                    color = args.stringOrNull("color"),
                    modifier = args.stringOrNull("modifier"),
                    animation = args.stringOrNull("animation"),
                    name = args.stringOrNull("name"),
                    enabled = args.booleanOrNull("enabled"),
                    visible = args.booleanOrNull("visible"),
                    x = args.floatOrNull("x"), y = args.floatOrNull("y"), z = args.floatOrNull("z"),
                    rotationX = args.floatOrNull("rotationX"), rotationY = args.floatOrNull("rotationY"), rotationZ = args.floatOrNull("rotationZ"),
                    scale = args.floatOrNull("scale"), scaleX = args.floatOrNull("scaleX"), scaleY = args.floatOrNull("scaleY"), scaleZ = args.floatOrNull("scaleZ"),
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
                ))
            }
        }
        require(operations.isNotEmpty()) { "The AI returned an empty action list." }
        if (operations.any { it.tool == "build_film" }) {
            require(operations.size == 1) { "A build_film plan must contain exactly one operation." }
        }
        return NativeCreationPlan(
            title = root.optString("title", "Renderplus Creation").trim().take(72).ifBlank { "Renderplus Creation" },
            message = root.optString("message", "The native tool plan is ready.").trim().take(600),
            operations = operations
        )
    }

    private fun apiError(code: Int, body: String): String {
        val providerMessage = runCatching { JSONObject(body).optJSONObject("error")?.optString("message") }.getOrNull()
        return when (code) {
            401 -> "API key rejected (401). Check the key in AI settings."
            402 -> "The provider account has no available credits (402)."
            404 -> "Model or endpoint not found (404). Check the model ID and API URL."
            429 -> "Rate limit reached (429). Wait or choose another model."
            else -> providerMessage?.takeIf { it.isNotBlank() }?.take(220) ?: "AI provider request failed (HTTP $code)."
        }
    }

    private fun JSONObject.stringOrNull(key: String): String? =
        optString(key).takeIf { it.isNotBlank() && it != "null" }

    private fun JSONObject.booleanOrNull(key: String): Boolean? =
        if (has(key) && !isNull(key)) optBoolean(key) else null

    private fun JSONObject.intOrNull(key: String): Int? =
        if (has(key) && !isNull(key)) optInt(key) else null

    private fun JSONObject.floatOrNull(key: String): Float? {
        if (!has(key) || isNull(key)) return null
        return optDouble(key, Double.NaN).takeIf { it.isFinite() }?.toFloat()
    }
}

object NativeToolExecutor {
    fun execute(source: SceneDocument, plan: NativeCreationPlan, preferredClipId: String?): NativeExecutionResult {
        var working = source
        var selectedId: String? = null
        var activeClipId = preferredClipId?.takeIf { id -> source.animations.any { it.id == id } }
        val aliases = mutableMapOf<String, String>()
        val errors = mutableListOf<String>()
        var applied = 0

        plan.operations.take(NativeToolCatalog.MAX_ACTIONS).forEachIndexed { index, action ->
            try {
                when (action.tool) {
                    "create_primitive" -> {
                        val type = enumValue<PrimitiveType>(action.primitive, "primitive")
                        val before = working.objects.map { it.id }.toSet()
                        working = working.addPrimitive(type)
                        val created = working.objects.lastOrNull { it.id !in before } ?: error("Native primitive creation failed.")
                        working = applyTransform(working, created.id, action)
                        if (!action.name.isNullOrBlank()) working = working.renameObject(created.id, action.name)
                        if (action.preset != null) {
                            val material = enumValue<SceneMaterialPreset>(action.preset, "material")
                            working = working.updateObject(created.id) { it.copy(materialColor = material.hex) }
                        }
                        action.reference?.takeIf { it.isNotBlank() }?.let { aliases[it] = created.id }
                        if (selectedId == null) selectedId = created.id
                    }
                    "add_resource_kit" -> {
                        val preset = enumValue<SceneResourcePreset>(action.preset, "resource kit")
                        val before = working.objects.map { it.id }.toSet()
                        working = working.addResourcePreset(preset)
                        val created = working.objects.filter { it.id !in before }
                        if (created.isNotEmpty() && selectedId == null) selectedId = created.first().id
                        action.reference?.takeIf { it.isNotBlank() }?.let { alias ->
                            created.forEach { part -> aliases["$alias/${part.name}"] = part.id }
                            created.firstOrNull()?.let { aliases[alias] = it.id }
                        }
                    }
                    "duplicate_object" -> {
                        val targetId = resolveTarget(action.target, working, aliases)
                        val before = working.objects.map { it.id }.toSet()
                        working = working.duplicateObject(targetId)
                        val created = working.objects.lastOrNull { it.id !in before } ?: error("Unable to duplicate the target.")
                        action.reference?.let { aliases[it] = created.id }
                        if (selectedId == null) selectedId = created.id
                    }
                    "rename_object" -> {
                        val id = resolveTarget(action.target, working, aliases)
                        require(!action.name.isNullOrBlank()) { "A non-empty object name is required." }
                        working = working.renameObject(id, action.name)
                        selectedId = id
                    }
                    "transform_object" -> {
                        val id = resolveTarget(action.target, working, aliases)
                        require(action.hasTransform()) { "No transform values were supplied." }
                        working = applyTransform(working, id, action)
                        selectedId = id
                    }
                    "set_material" -> {
                        val id = resolveTarget(action.target, working, aliases)
                        val material = enumValue<SceneMaterialPreset>(action.preset, "material")
                        working = working.updateObject(id) { it.copy(materialColor = material.hex) }
                        selectedId = id
                    }
                    "set_material_color" -> {
                        val id = resolveTarget(action.target, working, aliases)
                        val color = action.color?.trim()?.uppercase().orEmpty()
                        require(color.matches(Regex("^#[0-9A-F]{6}$"))) { "Color must be a six-digit hex value such as #A83B45." }
                        working = working.updateObject(id) { it.copy(materialColor = color) }
                        selectedId = id
                    }
                    "set_visibility" -> {
                        val id = resolveTarget(action.target, working, aliases)
                        val visible = action.visible ?: error("The visible argument is required.")
                        working = working.updateObject(id) { it.copy(visible = visible) }
                        selectedId = id
                    }
                    "set_modifier" -> {
                        val id = resolveTarget(action.target, working, aliases)
                        val type = enumValue<SceneModifierType>(action.modifier, "modifier")
                        val enabledNow = working.objects.first { it.id == id }.modifiers.any { it.type == type && it.enabled }
                        if (enabledNow != (action.enabled ?: true)) working = working.toggleModifier(id, type)
                        selectedId = id
                    }
                    "set_transform_keyframe" -> {
                        val id = resolveTarget(action.target, working, aliases)
                        val requestedFrame = action.frame ?: error("The frame argument is required.")
                        val item = working.objects.first { it.id == id }
                        var clip = action.clipId?.takeIf { target -> working.animations.any { it.id == target } }
                            ?: activeClipId?.takeIf { target -> working.animations.any { it.id == target } }
                        if (clip == null) {
                            working = working.addAnimationClip()
                            clip = working.animations.lastOrNull()?.id
                        }
                        val resolvedClip = clip ?: error("No animation clip is available.")
                        val selectedClip = working.animations.first { it.id == resolvedClip }
                        val transform = TransformState.from(item).copy(
                            x = action.x?.coerceIn(-50f, 50f) ?: item.x,
                            y = action.y?.coerceIn(-50f, 50f) ?: item.y,
                            z = action.z?.coerceIn(-50f, 50f) ?: item.z,
                            rotationX = action.rotationX?.coerceIn(-3600f, 3600f) ?: item.rotationX,
                            rotationY = action.rotationY?.coerceIn(-3600f, 3600f) ?: item.rotationY,
                            rotationZ = action.rotationZ?.coerceIn(-3600f, 3600f) ?: item.rotationZ,
                            scale = action.scale?.coerceIn(0.05f, 20f) ?: item.scale,
                            scaleX = action.scaleX?.coerceIn(0.05f, 20f) ?: item.scaleX,
                            scaleY = action.scaleY?.coerceIn(0.05f, 20f) ?: item.scaleY,
                            scaleZ = action.scaleZ?.coerceIn(0.05f, 20f) ?: item.scaleZ
                        )
                        val frame = requestedFrame.coerceIn(selectedClip.startFrame, selectedClip.endFrame)
                        val mode = enumValue<KeyframeInterpolation>(action.interpolation ?: "EASE_IN_OUT", "keyframe interpolation")
                        val key = AnimationKeyframe(id, frame, transform, mode)
                        working = working.copy(animations = working.animations.map { current ->
                            if (current.id != resolvedClip) current else current.copy(
                                keyframes = (current.keyframes.filterNot { it.objectId == id && it.frame == frame } + key)
                                    .sortedWith(compareBy<AnimationKeyframe> { it.objectId }.thenBy { it.frame })
                            )
                        })
                        activeClipId = resolvedClip
                        selectedId = id
                    }
                    "set_camera_keyframe" -> {
                        val requestedFrame = action.frame ?: error("The frame argument is required.")
                        var id = action.clipId?.takeIf { target -> working.animations.any { it.id == target } }
                            ?: activeClipId?.takeIf { target -> working.animations.any { it.id == target } }
                        if (id == null) {
                            working = working.addAnimationClip()
                            id = working.animations.lastOrNull()?.id
                        }
                        val resolvedId = id ?: error("No animation clip is available.")
                        val clip = working.animations.first { it.id == resolvedId }
                        val frame = requestedFrame.coerceIn(clip.startFrame, clip.endFrame)
                        val current = clip.sampleCamera(frame) ?: CameraState()
                        val key = CameraKeyframe(
                            frame = frame,
                            interpolation = enumValue<KeyframeInterpolation>(action.interpolation ?: "EASE_IN_OUT", "camera interpolation"),
                            state = current.copy(
                                yaw = action.yaw?.coerceIn(-720f, 720f) ?: current.yaw,
                                pitch = action.pitch?.coerceIn(-80f, 80f) ?: current.pitch,
                                distance = action.distance?.coerceIn(2.5f, 60f) ?: current.distance,
                                targetX = action.cameraTargetX?.coerceIn(-50f, 50f) ?: current.targetX,
                                targetY = action.cameraTargetY?.coerceIn(-50f, 50f) ?: current.targetY,
                                targetZ = action.cameraTargetZ?.coerceIn(-50f, 50f) ?: current.targetZ
                            )
                        )
                        working = working.copy(animations = working.animations.map { currentClip ->
                            if (currentClip.id != resolvedId) currentClip else currentClip.copy(
                                cameraKeyframes = (currentClip.cameraKeyframes.filterNot { it.frame == frame } + key)
                                    .sortedBy { it.frame }
                            )
                        })
                        activeClipId = resolvedId
                    }
                    "configure_animation_clip" -> {
                        var id = action.clipId?.takeIf { target -> working.animations.any { it.id == target } }
                            ?: activeClipId?.takeIf { target -> working.animations.any { it.id == target } }
                            ?: working.animations.firstOrNull()?.id
                        if (id == null) {
                            working = working.addAnimationClip()
                            id = working.animations.lastOrNull()?.id
                        }
                        val resolvedId = id ?: error("No animation clip is available.")
                        working = working.copy(animations = working.animations.map { clip ->
                            if (clip.id != resolvedId) clip else {
                                val start = (action.startFrame ?: clip.startFrame).coerceIn(0, 100_000)
                                val end = (action.endFrame ?: clip.endFrame).coerceIn(start + 1, 100_001)
                                clip.copy(
                                    startFrame = start,
                                    endFrame = end,
                                    framesPerSecond = (action.fps ?: clip.framesPerSecond).coerceIn(1, 120),
                                    loop = action.loop ?: clip.loop
                                )
                            }
                        })
                        activeClipId = resolvedId
                    }
                    "delete_object" -> {
                        val id = resolveTarget(action.target, working, aliases)
                        working = working.removeObject(id)
                        if (selectedId == id) selectedId = null
                    }
                    "apply_animation" -> {
                        val id = resolveTarget(action.target, working, aliases)
                        val preset = enumValue<AnimationPreset>(action.animation, "animation")
                        var clip = action.clipId?.takeIf { target -> working.animations.any { it.id == target } }
                            ?: activeClipId?.takeIf { target -> working.animations.any { it.id == target } }
                        if (clip == null) {
                            working = working.addAnimationClip()
                            clip = working.animations.lastOrNull()?.id
                        }
                        val resolvedClip = clip ?: error("No animation clip is available.")
                        working = working.applyAnimationPreset(resolvedClip, id, preset)
                        activeClipId = resolvedClip
                        selectedId = id
                    }
                    "build_film" -> {
                        val result = FilmSceneBuilder.build(working, buildFilm(action))
                        working = result.document
                        activeClipId = result.animationClipId
                        selectedId = result.firstSelectedObjectId ?: selectedId
                    }
                    else -> error("This tool is not registered in Renderplus.")
                }
                applied++
            } catch (error: Exception) {
                errors += (index + 1).toString() + ". " + action.tool + ": " + (error.message ?: "operation rejected")
            }
        }

        val overflow = plan.operations.size - NativeToolCatalog.MAX_ACTIONS
        val report = buildString {
            append(applied.toString() + "/" + plan.operations.size.coerceAtMost(NativeToolCatalog.MAX_ACTIONS) + " native operations applied.")
            if (overflow > 0) append(" " + overflow + " extra operations were ignored by the safety limit.")
            if (errors.isNotEmpty()) append(" Rejected: " + errors.joinToString(" | "))
        }
        return NativeExecutionResult(
            document = working,
            selectedObjectId = selectedId ?: working.objects.lastOrNull()?.id,
            animationClipId = activeClipId,
            appliedActions = applied,
            report = report
        )
    }

    private fun applyTransform(source: SceneDocument, id: String, action: NativeToolAction): SceneDocument =
        source.updateObject(id) { item ->
            item.copy(
                x = action.x?.coerceIn(-50f, 50f) ?: item.x,
                y = action.y?.coerceIn(-50f, 50f) ?: item.y,
                z = action.z?.coerceIn(-50f, 50f) ?: item.z,
                rotationX = action.rotationX?.coerceIn(-3600f, 3600f) ?: item.rotationX,
                rotationY = action.rotationY?.coerceIn(-3600f, 3600f) ?: item.rotationY,
                rotationZ = action.rotationZ?.coerceIn(-3600f, 3600f) ?: item.rotationZ,
                scale = action.scale?.coerceIn(0.05f, 20f) ?: item.scale,
                scaleX = action.scaleX?.coerceIn(0.05f, 20f) ?: item.scaleX,
                scaleY = action.scaleY?.coerceIn(0.05f, 20f) ?: item.scaleY,
                scaleZ = action.scaleZ?.coerceIn(0.05f, 20f) ?: item.scaleZ
            )
        }

    private fun NativeToolAction.hasTransform(): Boolean =
        listOf(x, y, z, rotationX, rotationY, rotationZ, scale, scaleX, scaleY, scaleZ).any { it != null }

    private fun resolveTarget(target: String?, scene: SceneDocument, aliases: Map<String, String>): String {
        require(!target.isNullOrBlank()) { "The target argument is required." }
        val resolved = aliases[target] ?: target
        return scene.objects.firstOrNull { it.id == resolved }?.id
            ?: scene.objects.firstOrNull { it.name.equals(resolved, ignoreCase = true) }?.id
            ?: error("Object '" + target + "' does not exist in the current scene.")
    }

    private fun buildFilm(action: NativeToolAction): FilmProject {
        require(action.shots.size in 3..8) { "A film needs between 3 and 8 shots." }
        var frame = 0
        val shots = action.shots.mapIndexed { index, shot ->
            val duration = shot.durationSeconds.coerceIn(3, 12) * 24
            val environment = enumValue<SceneResourcePreset>(shot.environment, "film environment")
            val palette = enumValue<SceneMaterialPreset>(shot.palette, "film palette")
            val animation = enumValue<AnimationPreset>(shot.animation, "film animation")
            val cameraMove = enumValue<CameraMovePreset>(shot.cameraMove, "camera movement")
            FilmShot(
                id = "shot-" + (index + 1),
                title = shot.title.ifBlank { "Shot " + (index + 1) },
                description = shot.description.ifBlank { shot.title },
                durationFrames = duration,
                startFrame = frame,
                endFrame = frame + duration,
                environment = environment,
                palette = palette,
                animation = animation,
                cameraMove = cameraMove
            ).also { frame += duration }
        }
        return FilmProject(
            title = action.title?.takeIf { it.isNotBlank() } ?: "Renderplus Short Film",
            logline = action.logline.orEmpty(),
            framesPerSecond = 24,
            width = 640,
            height = 480,
            shots = shots,
            animationClipId = ""
        )
    }

    private inline fun <reified T : Enum<T>> enumValue(value: String?, label: String): T {
        val normalized = value?.trim()?.uppercase().orEmpty()
        return enumValues<T>().firstOrNull { it.name == normalized }
            ?: error("Unsupported " + label + ": " + (value ?: "missing") + ".")
    }
}
