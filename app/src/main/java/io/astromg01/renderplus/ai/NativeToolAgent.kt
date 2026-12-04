package io.astromg01.renderplus.ai

import io.astromg01.renderplus.scene.*
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.Normalizer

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
    val texturePreset: String? = null,
    val textureScale: Float? = null,
    val textureStrength: Float? = null,
    val shaderPreset: String? = null,
    val roughness: Float? = null,
    val metallic: Float? = null,
    val emissionColor: String? = null,
    val emissionStrength: Float? = null,
    val lightType: String? = null,
    val directionX: Float? = null,
    val directionY: Float? = null,
    val directionZ: Float? = null,
    val intensity: Float? = null,
    val range: Float? = null,
    val innerConeDegrees: Float? = null,
    val outerConeDegrees: Float? = null,
    val ambientColor: String? = null,
    val ambientStrength: Float? = null,
    val fogEnabled: Boolean? = null,
    val fogColor: String? = null,
    val fogDensity: Float? = null,
    val vertexWobbleValue: Float? = null,
    val meshAmount: Float? = null,
    val faceIndices: List<Int> = emptyList(),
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
        "configure_material" -> "Configure procedural texture and shader material on " + (target ?: "object")
        "add_light" -> "Add " + (lightType ?: "scene") + " light: " + (name ?: "Light")
        "update_light" -> "Update light " + (target ?: "light")
        "delete_light" -> "Delete light " + (target ?: "light")
        "configure_render_settings" -> "Configure ambient light, fog and PSX vertex wobble"
        "make_editable_mesh" -> "Convert " + (target ?: "object") + " to editable polygon topology"
        "select_mesh_faces" -> "Select polygon faces on " + (target ?: "mesh")
        "extrude_mesh" -> "Extrude selected faces on " + (target ?: "mesh")
        "inset_mesh" -> "Inset selected faces on " + (target ?: "mesh")
        "subdivide_mesh" -> "Triangulate selected faces on " + (target ?: "mesh")
        "set_visibility" -> "Set " + (target ?: "object") + " visibility"
        "set_modifier" -> "Set " + (modifier ?: "modifier") + " on " + (target ?: "object")
        "apply_animation" -> "Apply " + (animation ?: "animation") + " to " + (target ?: "object")
        "set_transform_keyframe" -> "Keyframe " + (target ?: "object") + " at frame " + (frame ?: 0)
        "set_camera_keyframe" -> "Keyframe camera at frame " + (frame ?: 0)
        "configure_animation_clip" -> "Configure timeline clip " + (clipId ?: "active")
        "delete_object" -> "Delete " + (target ?: "object")
        "build_film" -> "Build film: " + (title ?: "untitled") + " (" + shots.size + " shots)"
        "apply_creation_finish" -> "Apply requested visual finish, lighting and motion to created objects"
        else -> "Unsupported native tool: " + tool
    }
}

data class NativeCreationPlan(val title: String, val message: String, val operations: List<NativeToolAction>)

internal object NativePlanIntentCompleter {
    fun complete(prompt: String, plan: NativeCreationPlan): NativeCreationPlan {
        if (plan.operations.any { it.tool == "apply_creation_finish" }) return plan
        val normalized = Normalizer.normalize(prompt, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase()
        fun containsAny(vararg terms: String): Boolean = terms.any(normalized::contains)

        val wantsPsx = containsAny("psx", "ps1", "playstation 1", "pixel art", "pixelado", "retro")
        val wantsLighting = containsAny("ilumin", "luz", "lighting", "light", "bright")
        val wantsAbandonedMood = containsAny("abandon", "ruin", "decad", "deserted", "desolate")
        val wantsAnimation = containsAny("anim", "movimento", "moving", "walk", "run", "idle")
        if (!wantsPsx && !wantsLighting && !wantsAbandonedMood && !wantsAnimation) return plan

        val finish = NativeToolAction(
            tool = "apply_creation_finish",
            preset = if (wantsAbandonedMood) "ABANDONED" else null,
            texturePreset = if (wantsPsx) "PSX_CHECKER" else null,
            shaderPreset = if (wantsPsx) "PSX_DITHER" else null,
            lightType = if (wantsLighting) "SPOT" else null,
            ambientColor = if (wantsLighting) "#A3B4D1" else null,
            ambientStrength = if (wantsLighting) 0.38f else null,
            fogEnabled = if (wantsAbandonedMood) true else null,
            fogColor = if (wantsAbandonedMood) "#222B3B" else null,
            fogDensity = if (wantsAbandonedMood) 0.028f else null,
            vertexWobbleValue = if (wantsPsx) 0.018f else null,
            animation = if (wantsAnimation) "PSX_IDLE" else null
        )
        return plan.copy(operations = plan.operations + finish)
    }
}
data class NativeExecutionResult(
    val document: SceneDocument,
    val selectedObjectId: String?,
    val animationClipId: String?,
    val appliedActions: Int,
    val report: String
)

object NativeToolCatalog {
    const val MAX_MODEL_ACTIONS = 24
    const val MAX_ACTIONS = 25

    fun describeForModel(): String = buildString {
        appendLine("NATIVE TOOLS IMPLEMENTED IN RENDERPLUS:")
        appendLine("create_primitive(arguments: primitive, name?, x?, y?, z?, rotationX?, rotationY?, rotationZ?, scale?, scaleX?, scaleY?, scaleZ?, material?). primitive=" + PrimitiveType.values().joinToString { it.name } + "; material=" + SceneMaterialPreset.values().joinToString { it.name } + ". Creates one editable native object. Set operation ref for later targeting.")
        appendLine("add_resource_kit(arguments: preset). preset=" + SceneResourcePreset.values().joinToString { it.name } + ". Creates editable blockout objects. Known components: PSX_LAB=[Lab Floor, Lab Back Wall, Lab Left Wall, Lab Right Wall, Main Console, Console Screen, Side Console, Server Rack A, Server Rack B, Server Rack C, Reactor Base, Reactor Core, Reactor Cap, Ceiling Pipe A, Ceiling Pipe B]; PSX_ROOM=[Floor, Back Wall, Left Wall, Right Wall, Table Top, Table Leg A, Table Leg B, Lamp]; PSX_CORRIDOR=[Corridor Floor, Left Corridor Wall, Right Corridor Wall, End Wall, Ceiling Beam A, Ceiling Beam B, Pipe A, Pipe B]; PSX_FOREST=[Clearing Ground, Tree Trunk A, Tree Crown A, Tree Trunk B, Tree Crown B, Tree Trunk C, Tree Crown C, Stone A, Stone B]; PSX_CRYPT=[Crypt Floor, Crypt Back Wall, Crypt Side Wall A, Crypt Side Wall B, Crypt Pillar A, Crypt Pillar B, Crypt Pillar C, Crypt Pillar D, Sarcophagus Base, Sarcophagus Lid, Crypt Altar, Candle A, Candle B]; PSX_STREET=[Street Road, Left Sidewalk, Right Sidewalk, Left Building, Right Building, Left Shop Sign, Right Shop Sign, Street Lamp A, Street Lamp B, Car Body, Car Cabin, Car Wheel A, Car Wheel B, Car Wheel C, Car Wheel D]. Set ref on the action and target a part as ref/Exact Object Name, for example lab/Reactor Core.")
        appendLine("duplicate_object(arguments: target).")
        appendLine("rename_object(arguments: target, name).")
        appendLine("transform_object(arguments: target, x?, y?, z?, rotationX?, rotationY?, rotationZ?, scale?, scaleX?, scaleY?, scaleZ?).")
        appendLine("set_material(arguments: target, preset). preset=" + SceneMaterialPreset.values().joinToString { it.name } + ".")
        appendLine("set_material_color(arguments: target, color). Sets an editable hex base color (#RRGGBB).")
        appendLine("configure_material(arguments: target, color?, texturePreset?, textureScale?, textureStrength?, shaderPreset?, roughness?, metallic?, emissionColor?, emissionStrength?, vertexWobble?). texturePreset=" + SceneTexturePreset.values().joinToString { it.name } + "; shaderPreset=" + SceneShaderPreset.values().joinToString { it.name } + ". Adds procedural UV-based surface patterns, built-in GLSL lighting styles, specular response and emission.")
        appendLine("add_light(arguments: type, name?, x?, y?, z?, directionX?, directionY?, directionZ?, color?, intensity?, range?, innerConeDegrees?, outerConeDegrees?, enabled?). type=" + SceneLightType.values().joinToString { it.name } + ". Creates a real scene light used by the OpenGL per-fragment lighting pipeline. Preview supports up to four enabled lights at once.")
        appendLine("update_light(arguments: target, type?, x?, y?, z?, directionX?, directionY?, directionZ?, color?, intensity?, range?, innerConeDegrees?, outerConeDegrees?, enabled?).")
        appendLine("delete_light(arguments: target).")
        appendLine("configure_render_settings(arguments: ambientColor?, ambientStrength?, fogEnabled?, fogColor?, fogDensity?, vertexWobble?). Configures scene ambient light, distance fog and PSX vertex-wobble preview effect.")
        appendLine("make_editable_mesh(arguments: target). Converts Cube, Plane, Pyramid or Octahedron to persisted editable polygon topology.")
        appendLine("select_mesh_faces(arguments: target, faceIndices). Selects exact zero-based polygon face indices on an editable mesh.")
        appendLine("extrude_mesh(arguments: target, amount). Extrudes selected faces and creates real side-wall and cap polygons; amount must be non-zero and within -20..20.")
        appendLine("inset_mesh(arguments: target, amount). Insets exactly one selected polygon at a time with a ratio from 0.02 to 0.45. Multiple-face region inset is not implemented yet.")
        appendLine("subdivide_mesh(arguments: target). Splits selected polygons into editable triangles around center vertices. This is face triangulation, not Catmull-Clark subdivision.")
        appendLine("set_visibility(arguments: target, visible).")
        appendLine("set_modifier(arguments: target, modifier, enabled?). modifier=" + SceneModifierType.values().joinToString { it.name } + ". ARRAY_X is the fixed three-copy array.")
        appendLine("apply_animation(arguments: target, animation, clipId?). animation=" + AnimationPreset.values().joinToString { it.name } + ". Applies an implemented editable transform preset.")
        appendLine("set_transform_keyframe(arguments: target, clipId?, frame, x?, y?, z?, rotationX?, rotationY?, rotationZ?, scale?, scaleX?, scaleY?, scaleZ?, interpolation?). Writes one actual editable transform keyframe. interpolation=LINEAR,EASE_IN_OUT,CONSTANT. Use multiple frames for custom whole-object animation.")
        appendLine("set_camera_keyframe(arguments: clipId?, frame, yaw?, pitch?, distance?, targetX?, targetY?, targetZ?, interpolation?). Writes an actual editable preview-camera keyframe.")
        appendLine("configure_animation_clip(arguments: clipId?, fps?, startFrame?, endFrame?, loop?). Sets the real timeline frame range, playback speed and looping.")
        appendLine("delete_object(arguments: target). Removes an editable object and cleans its animation/storyboard references.")
        appendLine("apply_creation_finish(arguments: preset?, texturePreset?, shaderPreset?, lightType?, ambientColor?, ambientStrength?, fogEnabled?, fogColor?, fogDensity?, vertexWobble?, animation?). Internal native finish action: use existing material, lighting, render and timeline systems on objects created by this plan.")
        appendLine("build_film(arguments: title, logline, shots). shots=3..8; each shot has title, description, durationSeconds 3..12, environment, palette, animation, cameraMove. environment=" + SceneResourcePreset.values().joinToString { it.name } + "; palette=" + SceneMaterialPreset.values().joinToString { it.name } + "; animation=" + AnimationPreset.values().joinToString { it.name } + "; cameraMove=" + CameraMovePreset.values().joinToString { it.name } + ".")
        appendLine("All actions operate on the current Renderplus scene. target can be an object ID/name from the scene inventory or a ref alias created earlier. Never invent tools or claim unsupported features.")
    }
}

object AiNativeCreator {
    fun createPlan(
        prompt: String,
        settings: AiConnectionSettings,
        scene: SceneDocument,
        onProgress: (String) -> Unit = {}
    ): NativeCreationPlan {
        onProgress("Checking the request and provider settings")
        require(prompt.isNotBlank()) { "Describe what you want to create first." }
        require(prompt.length <= 3_000) { "Keep the creation brief under 3,000 characters." }
        require(settings.apiKey.isNotBlank()) { "Connect an AI provider first." }

        val systemPrompt = """
            You are the native creative operator inside Renderplus, an Android 3D editor.
            You do not write code, scripts, shaders, or project files. You operate only the real native tools listed below.
            Return a plan containing valid tool operations. Renderplus validates every operation and executes it with its own editor systems.
            Never claim a resource exists unless it appears in the tool catalog. Never silently substitute an unsupported feature.
            Basic editable polygon topology is available for Cube, Plane, Pyramid and Octahedron through make_editable_mesh, select_mesh_faces, extrude_mesh, inset_mesh and subdivide_mesh. These are real vertex/face edits, but not a complete mesh editor.
            When asked for a character or creature, assemble an actual low-poly multi-part model from separate named native objects (torso, head, ears, muzzle, eyes, limbs, tail and accessories) using registered primitives, transforms and materials. Do not pretend one cube or sphere is a finished character. Keep parts separately editable. For simple motion, keyframe individual object transforms; never claim skeletal rigging or skinning.
            When face editing is useful, convert supported primitives to editable topology, select explicit face indices from the supplied mesh inventory, and perform extrude/inset/triangulation only on those faces. Inset currently accepts one selected face at a time.
            If a request needs unavailable features such as armatures, skeletal animation, skin weights, IK, shape keys, sculpting, vertex/edge selection, manual UV editing, imported image textures, material node graphs, shadow maps, physics, audio or final video export, state the limitation and build only supported parts. Directional, point and spot lights, procedural textures and built-in shader modes are available native tools.
            Establish the environment first, then focal objects, then transforms/materials/modifiers/animation. Space objects so they do not overlap.
            Use build_film for short films (3 to 8 shots). Use create_primitive and add_resource_kit for scenes and assets.
            Use operation ref aliases on created objects before targeting them in later operations.
            For custom object motion, use set_transform_keyframe several times on the same target and clip with increasing frames.
            For custom camera motion, use set_camera_keyframe several times with increasing frames.
            For atmospheric scenes, configure coherent procedural materials on focal surfaces and add directional, point or spot lights as appropriate. Use restrained distance fog when it fits the request. Procedural textures are not imported image textures; never claim image painting, authored UV unwrapping or full material-node graphs.
            For ordinary animation requests (not short films), create an environment or scene objects first, animate multiple meaningful props with editable keyframes, and include camera keyframes when the user asks for camera movement.
            Use build_film only when the user explicitly asks for a short film, movie, screenplay sequence or storyboard. A build_film operation must come first; after it creates the shot blockouts, continue with configure_material actions for focal objects, add_light, configure_render_settings and additional object/camera keyframes.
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

        onProgress("Preparing the scene inventory and native tools")
        val firstResponse = requestPlan(settings, systemPrompt, prompt, scene, maxTokens = 7_000, onProgress = onProgress)
        var firstPayload: NativeProviderPayload? = null
        val firstPlan = runCatching {
            firstPayload = NativePlanJsonParser.providerPayload(firstResponse)
            NativePlanIntentCompleter.complete(prompt, NativePlanJsonParser.parsePlan(firstPayload!!.content))
        }
        if (firstPlan.isSuccess) {
            return firstPlan.getOrThrow().also { onProgress("Plan validated: " + it.operations.size + " native operations") }
        }

        val firstError = firstPlan.exceptionOrNull() ?: IllegalStateException("The provider returned an unreadable plan.")
        if (!isRetryablePlanOutputError(firstError)) throw firstError

        onProgress("The provider response was incomplete. Retrying once with a shorter JSON plan.")
        val compactRetryPrompt = systemPrompt + """

            IMPORTANT RETRY:
            The previous output was cut off or did not follow the JSON contract. Return one complete, compact JSON object.
            Use at most 16 operations and only the required arguments for each operation. Keep title under 60 characters and message under 140 characters.
            Do not include markdown, code fences, commentary, explanations outside the JSON, or duplicate actions.
            Prioritize the requested subject, environment, materials, lights and a simple editable motion. Never invent unsupported tools.
            The operations array and the final closing braces must be present. Finish the complete JSON object.
        """.trimIndent()
        val retryResponse = try {
            requestPlan(settings, compactRetryPrompt, prompt, scene, maxTokens = 9_000, onProgress = onProgress)
        } catch (retryRequestError: Exception) {
            throw IllegalStateException(
                "The first plan was incomplete (" + (firstError.message ?: "invalid JSON") +
                    "). The automatic retry could not reach the provider: " +
                    (retryRequestError.message ?: "request failed")
            )
        }

        var retryPayload: NativeProviderPayload? = null
        val retryPlan = runCatching {
            retryPayload = NativePlanJsonParser.providerPayload(retryResponse)
            NativePlanIntentCompleter.complete(prompt, NativePlanJsonParser.parsePlan(retryPayload!!.content))
        }
        if (retryPlan.isSuccess) {
            return retryPlan.getOrThrow().also { onProgress("Plan validated after automatic retry: " + it.operations.size + " native operations") }
        }

        val retryError = retryPlan.exceptionOrNull() ?: IllegalStateException("The provider returned an unreadable plan.")
        val finishReason = retryPayload?.finishReason
        val finishDetail = if (finishReason.equals("length", ignoreCase = true)) {
            " The provider reported finish_reason=length, which means its output token limit was reached."
        } else {
            finishReason?.let { " Provider finish reason: " + it + "." }.orEmpty()
        }
        throw IllegalStateException(
            "Renderplus could not obtain a complete creation plan after one automatic retry. " +
                "First response: " + (firstError.message ?: "invalid JSON").take(180) +
                ". Retry response: " + (retryError.message ?: "invalid JSON").take(180) + "." +
                finishDetail + " Check the selected model's output-token limit or try a model with reliable JSON mode."
        )
    }

    private fun requestPlan(
        settings: AiConnectionSettings,
        systemPrompt: String,
        prompt: String,
        scene: SceneDocument,
        maxTokens: Int,
        onProgress: (String) -> Unit
    ): String {
        val body = JSONObject()
            .put("model", settings.model)
            .put("temperature", 0.1)
            .put("max_tokens", maxTokens)
            .put("stream", false)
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
            onProgress("Sending the prompt to the AI provider")
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            onProgress("Waiting for the model to prepare native operations")
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw IllegalStateException(apiError(code, responseText))
            return responseText
        } finally {
            connection.disconnect()
        }
    }

    private fun isRetryablePlanOutputError(error: Throwable): Boolean {
        val message = error.message.orEmpty().lowercase()
        return listOf(
            "incomplete json",
            "invalid json",
            "no valid operations array",
            "no usable native actions",
            "empty or null response",
            "empty action list",
            "between 1 and",
            "missing its tool name",
            "not a json object",
            "json null or another non-object"
        ).any(message::contains)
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
                .put("texturePreset", item.texturePreset.name)
                .put("shaderPreset", item.shaderPreset.name)
                .put("roughness", item.roughness)
                .put("metallic", item.metallic)
                .put("editableMesh", item.editableMesh?.let { mesh ->
                    JSONObject()
                        .put("vertexCount", mesh.vertices.size)
                        .put("faceCount", mesh.faces.size)
                        .put("selectedFaces", JSONArray(mesh.selectedFaces))
                        .put("faces", JSONArray().apply {
                            mesh.faces.take(64).forEachIndexed { index, face ->
                                put(JSONObject().put("index", index).put("vertices", JSONArray(face.vertices)))
                            }
                        })
                } ?: JSONObject.NULL)
                .put("modifiers", JSONArray(item.modifiers.map { it.type.name })))
        }
        val lights = JSONArray()
        scene.lights.take(12).forEach { light ->
            lights.put(JSONObject()
                .put("id", light.id)
                .put("name", light.name)
                .put("type", light.type.name)
                .put("position", JSONArray().put(light.x).put(light.y).put(light.z))
                .put("color", light.color)
                .put("intensity", light.intensity)
                .put("enabled", light.enabled))
        }
        val clips = JSONArray()
        scene.animations.take(20).forEach { clip ->
            clips.put(JSONObject().put("id", clip.id).put("name", clip.name)
                .put("startFrame", clip.startFrame).put("endFrame", clip.endFrame).put("fps", clip.framesPerSecond))
        }
        return JSONObject()
            .put("sceneName", scene.name)
            .put("objects", objects)
            .put("lights", lights)
            .put("renderSettings", JSONObject()
                .put("ambientColor", scene.renderSettings.ambientColor)
                .put("ambientStrength", scene.renderSettings.ambientStrength)
                .put("fogEnabled", scene.renderSettings.fogEnabled)
                .put("fogDensity", scene.renderSettings.fogDensity))
            .put("animationClips", clips)
            .put("availablePrimitives", JSONArray(PrimitiveType.values().map { it.name }))
            .put("availableResourceKits", JSONArray(SceneResourcePreset.values().map { it.name }))
            .put("availableModifiers", JSONArray(SceneModifierType.values().map { it.name }))
            .put("availableAnimations", JSONArray(AnimationPreset.values().map { it.name }))
            .put("availableTexturePresets", JSONArray(SceneTexturePreset.values().map { it.name }))
            .put("availableShaderPresets", JSONArray(SceneShaderPreset.values().map { it.name }))
            .put("availableLightTypes", JSONArray(SceneLightType.values().map { it.name }))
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
        val filmIndex = operations.indexOfFirst { it.tool == "build_film" }
        if (filmIndex >= 0) {
            require(filmIndex == 0) { "The build_film action must be first so subsequent native tools can detail its scene." }
            require(operations.count { it.tool == "build_film" } == 1) { "A creation plan may contain only one build_film action." }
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
    fun execute(
        source: SceneDocument,
        plan: NativeCreationPlan,
        preferredClipId: String?,
        onProgress: (completed: Int, total: Int, description: String) -> Unit = { _, _, _ -> }
    ): NativeExecutionResult {
        var working = source
        var selectedId: String? = null
        var activeClipId = preferredClipId?.takeIf { id -> source.animations.any { it.id == id } }
        val aliases = mutableMapOf<String, String>()
        val createdObjectIds = linkedSetOf<String>()
        val errors = mutableListOf<String>()
        var applied = 0

        val totalOperations = plan.operations.size.coerceAtMost(NativeToolCatalog.MAX_ACTIONS)
        plan.operations.take(NativeToolCatalog.MAX_ACTIONS).forEachIndexed { index, action ->
            try {
                when (action.tool) {
                    "create_primitive" -> {
                        val type = enumValue<PrimitiveType>(action.primitive, "primitive")
                        val before = working.objects.map { it.id }.toSet()
                        working = working.addPrimitive(type)
                        val created = working.objects.lastOrNull { it.id !in before } ?: error("Native primitive creation failed.")
                        createdObjectIds += created.id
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
                        createdObjectIds += created.map { it.id }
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
                        createdObjectIds += created.id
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
                    "configure_material" -> {
                        val id = resolveTarget(action.target, working, aliases)
                        val color = action.color?.trim()?.uppercase()
                        val emission = action.emissionColor?.trim()?.uppercase()
                        require(color == null || color.matches(Regex("^#[0-9A-F]{6}$"))) { "Material color must be #RRGGBB." }
                        require(emission == null || emission.matches(Regex("^#[0-9A-F]{6}$"))) { "Emission color must be #RRGGBB." }
                        val texture = action.texturePreset?.let { enumValue<SceneTexturePreset>(it, "texture preset") }
                        val shader = action.shaderPreset?.let { enumValue<SceneShaderPreset>(it, "shader preset") }
                        working = working.updateObject(id) { item ->
                            item.copy(
                                materialColor = color ?: item.materialColor,
                                texturePreset = texture ?: item.texturePreset,
                                textureScale = action.textureScale?.coerceIn(0.25f, 64f) ?: item.textureScale,
                                textureStrength = action.textureStrength?.coerceIn(0f, 1f) ?: item.textureStrength,
                                shaderPreset = shader ?: item.shaderPreset,
                                roughness = action.roughness?.coerceIn(0.02f, 1f) ?: item.roughness,
                                metallic = action.metallic?.coerceIn(0f, 1f) ?: item.metallic,
                                emissionColor = emission ?: item.emissionColor,
                                emissionStrength = action.emissionStrength?.coerceIn(0f, 12f) ?: item.emissionStrength,
                                vertexWobble = action.vertexWobbleValue?.coerceIn(0f, 0.25f) ?: item.vertexWobble
                            )
                        }
                        selectedId = id
                    }
                    "add_light" -> {
                        val type = enumValue<SceneLightType>(action.lightType, "light type")
                        require(working.lights.count { it.enabled } < 4 || action.enabled == false) {
                            "The current real-time preview supports up to four enabled scene lights."
                        }
                        working = working.addLight(type, action.name ?: "Light")
                        val created = working.lights.last()
                        working = working.updateLight(created.id) { light ->
                            light.copy(
                                x = action.x?.coerceIn(-50f, 50f) ?: light.x,
                                y = action.y?.coerceIn(-50f, 50f) ?: light.y,
                                z = action.z?.coerceIn(-50f, 50f) ?: light.z,
                                directionX = action.directionX?.coerceIn(-1f, 1f) ?: light.directionX,
                                directionY = action.directionY?.coerceIn(-1f, 1f) ?: light.directionY,
                                directionZ = action.directionZ?.coerceIn(-1f, 1f) ?: light.directionZ,
                                color = checkedColor(action.color ?: light.color, "light color"),
                                intensity = action.intensity?.coerceIn(0f, 20f) ?: light.intensity,
                                range = action.range?.coerceIn(0.5f, 100f) ?: light.range,
                                innerConeDegrees = action.innerConeDegrees?.coerceIn(1f, 88f) ?: light.innerConeDegrees,
                                outerConeDegrees = action.outerConeDegrees?.coerceIn(2f, 89f) ?: light.outerConeDegrees,
                                enabled = action.enabled ?: light.enabled
                            )
                        }
                        action.reference?.takeIf { it.isNotBlank() }?.let { aliases["light/$it"] = created.id }
                    }
                    "update_light" -> {
                        val id = resolveLightTarget(action.target, working, aliases)
                        val currentLight = working.lights.first { it.id == id }
                        require(
                            action.enabled != true ||
                                currentLight.enabled ||
                                working.lights.count { it.enabled } < 4
                        ) {
                            "The current real-time preview supports up to four enabled scene lights."
                        }
                        working = working.updateLight(id) { light ->
                            light.copy(
                                type = action.lightType?.let { enumValue<SceneLightType>(it, "light type") } ?: light.type,
                                x = action.x?.coerceIn(-50f, 50f) ?: light.x,
                                y = action.y?.coerceIn(-50f, 50f) ?: light.y,
                                z = action.z?.coerceIn(-50f, 50f) ?: light.z,
                                directionX = action.directionX?.coerceIn(-1f, 1f) ?: light.directionX,
                                directionY = action.directionY?.coerceIn(-1f, 1f) ?: light.directionY,
                                directionZ = action.directionZ?.coerceIn(-1f, 1f) ?: light.directionZ,
                                color = action.color?.let { checkedColor(it, "light color") } ?: light.color,
                                intensity = action.intensity?.coerceIn(0f, 20f) ?: light.intensity,
                                range = action.range?.coerceIn(0.5f, 100f) ?: light.range,
                                innerConeDegrees = action.innerConeDegrees?.coerceIn(1f, 88f) ?: light.innerConeDegrees,
                                outerConeDegrees = action.outerConeDegrees?.coerceIn(2f, 89f) ?: light.outerConeDegrees,
                                enabled = action.enabled ?: light.enabled
                            )
                        }
                    }
                    "delete_light" -> {
                        val id = resolveLightTarget(action.target, working, aliases)
                        working = working.removeLight(id)
                    }
                    "configure_render_settings" -> {
                        val current = working.renderSettings
                        working = working.withRenderSettings(
                            current.copy(
                                ambientColor = action.ambientColor?.let { checkedColor(it, "ambient color") } ?: current.ambientColor,
                                ambientStrength = action.ambientStrength?.coerceIn(0f, 1f) ?: current.ambientStrength,
                                fogEnabled = action.fogEnabled ?: current.fogEnabled,
                                fogColor = action.fogColor?.let { checkedColor(it, "fog color") } ?: current.fogColor,
                                fogDensity = action.fogDensity?.coerceIn(0f, 0.25f) ?: current.fogDensity,
                                vertexWobble = action.vertexWobbleValue?.coerceIn(0f, 0.25f) ?: current.vertexWobble
                            )
                        )
                    }
                    "make_editable_mesh" -> {
                        val id = resolveTarget(action.target, working, aliases)
                        working = working.makeObjectEditable(id)
                        require(working.objects.first { it.id == id }.editableMesh != null) {
                            "This primitive cannot be converted to editable polygon topology yet."
                        }
                        selectedId = id
                    }
                    "select_mesh_faces" -> {
                        val id = resolveTarget(action.target, working, aliases)
                        working = working.updateEditableMesh(id) { it.selectFaces(action.faceIndices) }
                        selectedId = id
                    }
                    "extrude_mesh" -> {
                        val id = resolveTarget(action.target, working, aliases)
                        val amount = action.meshAmount ?: error("Extrusion amount is required.")
                        working = working.updateEditableMesh(id) { it.extrudeSelected(amount) }
                        selectedId = id
                    }
                    "inset_mesh" -> {
                        val id = resolveTarget(action.target, working, aliases)
                        val amount = action.meshAmount ?: error("Inset amount is required.")
                        working = working.updateEditableMesh(id) { it.insetSelected(amount) }
                        selectedId = id
                    }
                    "subdivide_mesh" -> {
                        val id = resolveTarget(action.target, working, aliases)
                        working = working.updateEditableMesh(id) { it.triangulateSelected() }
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
                    "apply_creation_finish" -> {
                        val newObjects = working.objects.filter { it.id in createdObjectIds }
                        val abandonedMood = action.preset?.equals("ABANDONED", ignoreCase = true) == true
                        val psxStyle = action.shaderPreset?.equals("PSX_DITHER", ignoreCase = true) == true ||
                            action.texturePreset?.equals("PSX_CHECKER", ignoreCase = true) == true

                        if (psxStyle || abandonedMood) {
                            newObjects.forEach { created ->
                                working = working.updateObject(created.id) { item ->
                                    val texture = if (item.texturePreset != SceneTexturePreset.NONE) {
                                        item.texturePreset
                                    } else {
                                        creationTextureFor(item.name, abandonedMood)
                                    }
                                    val shader = if (item.shaderPreset == SceneShaderPreset.STANDARD && psxStyle) {
                                        SceneShaderPreset.PSX_DITHER
                                    } else {
                                        item.shaderPreset
                                    }
                                    item.copy(
                                        materialColor = if (item.materialColor.equals("#FFFFFF", ignoreCase = true)) {
                                            creationColorFor(item.name, abandonedMood)
                                        } else item.materialColor,
                                        texturePreset = texture,
                                        textureScale = if (item.texturePreset == SceneTexturePreset.NONE) 6.5f else item.textureScale,
                                        textureStrength = if (item.texturePreset == SceneTexturePreset.NONE) 0.48f else item.textureStrength,
                                        shaderPreset = shader,
                                        roughness = if (abandonedMood) maxOf(item.roughness, 0.88f) else item.roughness,
                                        vertexWobble = maxOf(item.vertexWobble, action.vertexWobbleValue ?: 0f)
                                    )
                                }
                            }
                        }

                        if (action.lightType != null) {
                            val bounds = newObjects
                            val centerX = bounds.map { it.x }.average().takeIf { it.isFinite() }?.toFloat() ?: 0f
                            val centerZ = bounds.map { it.z }.average().takeIf { it.isFinite() }?.toFloat() ?: 0f
                            val topY = bounds.maxOfOrNull { it.y + it.scale * maxOf(it.scaleX, it.scaleY, it.scaleZ) } ?: 1.5f
                            var nextLightIndex = 0
                            while (working.lights.count { it.enabled } < 3 && working.lights.count { it.enabled } < 4) {
                                val type = if (nextLightIndex == 0) SceneLightType.SPOT else SceneLightType.POINT
                                val lightName = if (type == SceneLightType.SPOT) "AI Mood Key" else "AI Mood Fill"
                                working = working.addLight(type, lightName)
                                val createdLight = working.lights.last()
                                working = working.updateLight(createdLight.id) { light ->
                                    if (type == SceneLightType.SPOT) {
                                        light.copy(
                                            x = centerX - 3f, y = topY + 4f, z = centerZ + 2.5f,
                                            directionX = 0.35f, directionY = -1f, directionZ = -0.25f,
                                            color = "#F2C58B", intensity = 2.8f, range = 20f,
                                            innerConeDegrees = 20f, outerConeDegrees = 38f, enabled = true
                                        )
                                    } else {
                                        light.copy(
                                            x = centerX + 3f, y = topY + 1.5f, z = centerZ - 2f,
                                            color = "#829FFF", intensity = 1.7f, range = 16f, enabled = true
                                        )
                                    }
                                }
                                nextLightIndex++
                            }
                        }

                        if (action.ambientStrength != null || action.fogEnabled != null || action.vertexWobbleValue != null) {
                            val current = working.renderSettings
                            working = working.withRenderSettings(
                                current.copy(
                                    ambientColor = action.ambientColor ?: current.ambientColor,
                                    ambientStrength = action.ambientStrength?.coerceIn(0f, 1f) ?: current.ambientStrength,
                                    fogEnabled = action.fogEnabled ?: current.fogEnabled,
                                    fogColor = action.fogColor ?: current.fogColor,
                                    fogDensity = action.fogDensity?.coerceIn(0f, 0.25f) ?: current.fogDensity,
                                    vertexWobble = maxOf(current.vertexWobble, action.vertexWobbleValue ?: 0f)
                                )
                            )
                        }

                        val requestedAnimation = action.animation?.let { enumValue<AnimationPreset>(it, "finishing animation") }
                        if (requestedAnimation != null && newObjects.isNotEmpty()) {
                            if (activeClipId == null) {
                                working = working.addAnimationClip()
                                activeClipId = working.animations.lastOrNull()?.id
                            }
                            val clipId = activeClipId
                                ?: working.animations.firstOrNull()?.id
                                ?: error("No animation clip is available for the finishing pass.")
                            val namedSubjects = newObjects.filter { isLikelyAnimatedSubject(it.name) }
                            val candidates = (namedSubjects.ifEmpty {
                                newObjects.filterNot { isEnvironmentPart(it.name) }.take(4).ifEmpty { newObjects.take(1) }
                            }).take(5)
                            candidates.forEach { item ->
                                val alreadyAnimated = working.animations
                                    .firstOrNull { it.id == clipId }
                                    ?.keyframes
                                    ?.any { it.objectId == item.id } == true
                                if (!alreadyAnimated) {
                                    working = working.applyAnimationPreset(clipId, item.id, requestedAnimation)
                                }
                            }
                        }
                    }
                    "build_film" -> {
                        val before = working.objects.map { it.id }.toSet()
                        val result = FilmSceneBuilder.build(working, buildFilm(action))
                        working = result.document
                        createdObjectIds += working.objects.filter { it.id !in before }.map { it.id }
                        activeClipId = result.animationClipId
                        selectedId = result.firstSelectedObjectId ?: selectedId
                    }
                    else -> error("This tool is not registered in Renderplus.")
                }
                applied++
            } catch (error: Exception) {
                errors += (index + 1).toString() + ". " + action.tool + ": " + (error.message ?: "operation rejected")
            }
            onProgress(index + 1, totalOperations, action.displaySummary())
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

    private fun isLikelyAnimatedSubject(name: String): Boolean {
        val value = name.lowercase()
        return listOf("kitten", "kit", "cat", "gat", "character", "creature", "animal", "body", "head", "tail", "paw", "ear", "leg", "torso", "face")
            .any(value::contains)
    }

    private fun isEnvironmentPart(name: String): Boolean {
        val value = name.lowercase()
        return listOf("floor", "wall", "ground", "road", "tree", "pillar", "stone", "ceiling", "beam", "pipe", "console", "server", "building", "sidewalk")
            .any(value::contains)
    }

    private fun creationTextureFor(name: String, abandoned: Boolean): SceneTexturePreset {
        val value = name.lowercase()
        return when {
            listOf("pipe", "metal", "server", "console", "reactor", "rail", "machine").any(value::contains) -> SceneTexturePreset.RUST
            listOf("stone", "pillar", "sarcophagus", "crypt").any(value::contains) -> SceneTexturePreset.STONE
            abandoned && listOf("wall", "floor", "ground", "road", "building").any(value::contains) -> SceneTexturePreset.GRIME
            listOf("fabric", "cloth", "coat", "shirt").any(value::contains) -> SceneTexturePreset.FABRIC
            else -> SceneTexturePreset.PSX_CHECKER
        }
    }

    private fun creationColorFor(name: String, abandoned: Boolean): String {
        val value = name.lowercase()
        return when {
            listOf("eye", "pupil").any(value::contains) -> "#24212B"
            listOf("nose", "inner ear", "paw").any(value::contains) -> "#A96F79"
            listOf("kitten", "kit", "cat", "gat", "fur", "head", "body", "tail", "ear").any(value::contains) -> "#8C745F"
            listOf("pipe", "metal", "server", "console", "reactor", "rail", "machine").any(value::contains) -> "#555B65"
            listOf("floor", "ground", "road").any(value::contains) -> if (abandoned) "#373B45" else "#55545A"
            listOf("wall", "building", "ceiling").any(value::contains) -> if (abandoned) "#50505C" else "#696A73"
            listOf("stone", "pillar", "sarcophagus", "crypt").any(value::contains) -> "#686A70"
            else -> if (abandoned) "#77736F" else "#89858B"
        }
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

    private fun checkedColor(value: String, label: String): String {
        val color = value.trim().uppercase()
        require(color.matches(Regex("^#[0-9A-F]{6}$"))) { "$label must be a six-digit hex value such as #A83B45." }
        return color
    }

    private fun resolveLightTarget(target: String?, scene: SceneDocument, aliases: Map<String, String>): String {
        require(!target.isNullOrBlank()) { "The light target is required." }
        val resolved = aliases["light/$target"] ?: target
        return scene.lights.firstOrNull { it.id == resolved }?.id
            ?: scene.lights.firstOrNull { it.name.equals(resolved, ignoreCase = true) }?.id
            ?: error("Light '" + target + "' does not exist in the current scene.")
    }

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
