package io.astromg01.renderplus.scene

import io.astromg01.renderplus.ai.NativeCreationPlan
import io.astromg01.renderplus.ai.NativeFilmShotSpec
import io.astromg01.renderplus.ai.NativeToolAction
import io.astromg01.renderplus.ai.NativePlanIntentCompleter
import io.astromg01.renderplus.ai.NativeToolExecutor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NativeToolAgentTest {
    @Test
    fun registeredNativeToolsCreateTransformMaterializeAndAnimateRealObjects() {
        val source = SceneDocument.starter()
        val plan = NativeCreationPlan(
            title = "PSX Signal Beacon",
            message = "Create a beacon and animate it.",
            operations = listOf(
                NativeToolAction(
                    tool = "create_primitive",
                    reference = "beacon",
                    primitive = "ICOSPHERE",
                    name = "Signal Beacon",
                    x = 1.5f,
                    y = 0.8f,
                    z = -2f,
                    scale = 0.7f,
                    preset = "CRIMSON"
                ),
                NativeToolAction(
                    tool = "set_modifier",
                    target = "beacon",
                    modifier = "MIRROR_X",
                    enabled = true
                ),
                NativeToolAction(
                    tool = "apply_animation",
                    target = "beacon",
                    animation = "HOVER"
                )
            )
        )

        val result = NativeToolExecutor.execute(source, plan, "take-01")
        val beacon = result.document.objects.single { it.name == "Signal Beacon" }
        val clip = result.document.animations.single { it.id == "take-01" }

        assertEquals(3, result.appliedActions)
        assertEquals(1.5f, beacon.x, 0.001f)
        assertEquals(0.8f, beacon.y, 0.001f)
        assertEquals("#A94F58", beacon.materialColor)
        assertEquals(SceneModifierType.MIRROR_X, beacon.modifiers.single().type)
        assertTrue(clip.keyframes.any { it.objectId == beacon.id })
        assertEquals("take-01", result.animationClipId)
    }

    @Test
    fun resourceKitToolCreatesEditableObjectsForAllRegisteredKits() {
        SceneResourcePreset.values().forEach { preset ->
            val result = NativeToolExecutor.execute(
                SceneDocument.empty(),
                NativeCreationPlan(
                    title = preset.title,
                    message = preset.description,
                    operations = listOf(NativeToolAction(tool = "add_resource_kit", preset = preset.name))
                ),
                null
            )

            assertTrue("Kit $preset should create objects", result.document.objects.size >= 6)
            assertEquals(
                "Kit $preset should use unique IDs",
                result.document.objects.size,
                result.document.objects.map { it.id }.distinct().size
            )
            assertEquals(
                "Kit $preset should use unique names",
                result.document.objects.size,
                result.document.objects.map { it.name }.distinct().size
            )
        }
    }

    @Test
    fun unsupportedToolIsRejectedWithoutInventingAnObject() {
        val source = SceneDocument.starter()
        val result = NativeToolExecutor.execute(
            source,
            NativeCreationPlan(
                title = "Unsupported",
                message = "Do not fabricate tools.",
                operations = listOf(NativeToolAction(tool = "generate_skeletal_rig"))
            ),
            "take-01"
        )

        assertEquals(0, result.appliedActions)
        assertEquals(source.objects, result.document.objects)
        assertTrue(result.report.contains("not registered"))
    }

    @Test
    fun buildFilmToolUsesNativeKitsAndCreatesCameraAndObjectTracks() {
        val plan = NativeCreationPlan(
            title = "The Last Experiment",
            message = "A PSX horror short.",
            operations = listOf(
                NativeToolAction(
                    tool = "build_film",
                    title = "The Last Experiment",
                    logline = "A signal awakens below an abandoned lab.",
                    shots = listOf(
                        NativeFilmShotSpec("Arrival", "A deserted entrance.", 4, "PSX_LAB", "STONE", "PSX_IDLE", "PUSH_IN"),
                        NativeFilmShotSpec("Discovery", "A reactor begins to glow.", 5, "PSX_CRYPT", "VIOLET", "HOVER", "ORBIT_LEFT"),
                        NativeFilmShotSpec("Escape", "The signal follows the explorer.", 4, "PSX_STREET", "CRIMSON", "BOUNCE", "PULL_OUT")
                    )
                )
            )
        )

        val result = NativeToolExecutor.execute(SceneDocument.empty(), plan, null)
        val film = result.document.filmProject!!
        val clip = result.document.animations.first { it.id == film.animationClipId }

        assertEquals(3, film.shots.size)
        assertTrue(result.document.objects.any { it.name == "Lab Floor" })
        assertTrue(result.document.objects.any { it.name == "Crypt Floor" })
        assertTrue(result.document.objects.any { it.name == "Street Road" })
        assertTrue(clip.cameraKeyframes.isNotEmpty())
        assertTrue(clip.keyframes.isNotEmpty())
        assertEquals(1, result.appliedActions)
    }

    @Test
    fun transformValuesAreClampedToSafeEditorRanges() {
        val source = SceneDocument.starter()
        val objectId = source.objects.single().id
        val result = NativeToolExecutor.execute(
            source,
            NativeCreationPlan(
                title = "Bounds",
                message = "",
                operations = listOf(
                    NativeToolAction(
                        tool = "transform_object",
                        target = objectId,
                        x = 999f,
                        scale = -10f
                    )
                )
            ),
            "take-01"
        )

        val updated = result.document.objects.single()
        assertEquals(50f, updated.x, 0.001f)
        assertEquals(0.05f, updated.scale, 0.001f)
        assertFalse(result.report.contains("Rejected"))
    }
    @Test
    fun customTransformKeyframesCreateRealEditableMotionBetweenFrames() {
        val source = SceneDocument.starter()
        val objectId = source.objects.single().id
        val plan = NativeCreationPlan(
            title = "Custom motion",
            message = "A native keyframed move.",
            operations = listOf(
                NativeToolAction(
                    tool = "set_transform_keyframe",
                    target = objectId,
                    clipId = "take-01",
                    frame = 0,
                    x = 0f,
                    interpolation = "LINEAR"
                ),
                NativeToolAction(
                    tool = "set_transform_keyframe",
                    target = objectId,
                    clipId = "take-01",
                    frame = 48,
                    x = 4f,
                    y = 2f,
                    rotationY = 180f,
                    interpolation = "LINEAR"
                )
            )
        )

        val result = NativeToolExecutor.execute(source, plan, "take-01")
        val clip = result.document.animations.single { it.id == "take-01" }
        val item = result.document.objects.single()

        assertEquals(2, clip.keyframes.count { it.objectId == objectId })
        assertEquals(2f, clip.sample(item, 24).x, 0.001f)
        assertEquals(1f, clip.sample(item, 24).y, 0.001f)
        assertEquals("take-01", result.animationClipId)
        assertEquals(2, result.appliedActions)
    }

    @Test
    fun deleteToolRemovesObjectAndItsAnimationTracks() {
        val source = SceneDocument.starter()
        val objectId = source.objects.single().id
        val keyed = source.addKeyframe("take-01", objectId, 12)
        val result = NativeToolExecutor.execute(
            keyed,
            NativeCreationPlan(
                title = "Delete object",
                message = "Remove an object.",
                operations = listOf(
                    NativeToolAction(tool = "delete_object", target = objectId)
                )
            ),
            "take-01"
        )

        assertTrue(result.document.objects.none { it.id == objectId })
        assertTrue(result.document.animations.single().keyframes.none { it.objectId == objectId })
        assertEquals(1, result.appliedActions)
    }

    @Test
    fun environmentKitAliasCanAnimateAnExactCreatedPart() {
        val result = NativeToolExecutor.execute(
            SceneDocument.empty(),
            NativeCreationPlan(
                title = "Animated abandoned laboratory",
                message = "Build an abandoned laboratory and animate its reactor.",
                operations = listOf(
                    NativeToolAction(tool = "add_resource_kit", preset = "PSX_LAB", reference = "lab"),
                    NativeToolAction(
                        tool = "set_transform_keyframe",
                        target = "lab/Reactor Core",
                        clipId = "take-01",
                        frame = 0,
                        y = 0.6f,
                        interpolation = "LINEAR"
                    ),
                    NativeToolAction(
                        tool = "set_transform_keyframe",
                        target = "lab/Reactor Core",
                        clipId = "take-01",
                        frame = 48,
                        y = 1.3f,
                        interpolation = "LINEAR"
                    )
                )
            ),
            "take-01"
        )

        val reactor = result.document.objects.single { it.name == "Reactor Core" }
        val clip = result.document.animations.single { it.id == "take-01" }

        assertEquals(3, result.appliedActions)
        assertEquals(2, clip.keyframes.count { it.objectId == reactor.id })
        assertEquals(0.95f, clip.sample(reactor, 24).y, 0.001f)
    }

    @Test
    fun cameraKeyframesAndClipSettingsAreNativeEditableTracks() {
        val result = NativeToolExecutor.execute(
            SceneDocument.starter(),
            NativeCreationPlan(
                title = "Camera move",
                message = "Animate the camera and configure the timeline.",
                operations = listOf(
                    NativeToolAction(
                        tool = "configure_animation_clip",
                        clipId = "take-01",
                        fps = 30,
                        startFrame = 0,
                        endFrame = 60,
                        loop = false
                    ),
                    NativeToolAction(
                        tool = "set_camera_keyframe",
                        clipId = "take-01",
                        frame = 0,
                        yaw = 0f,
                        pitch = 10f,
                        distance = 12f,
                        interpolation = "LINEAR"
                    ),
                    NativeToolAction(
                        tool = "set_camera_keyframe",
                        clipId = "take-01",
                        frame = 60,
                        yaw = 90f,
                        pitch = 25f,
                        distance = 7f,
                        cameraTargetX = 1.5f,
                        interpolation = "LINEAR"
                    )
                )
            ),
            "take-01"
        )

        val clip = result.document.animations.single { it.id == "take-01" }
        val middle = clip.sampleCamera(30)!!

        assertEquals(3, result.appliedActions)
        assertEquals(30, clip.framesPerSecond)
        assertEquals(60, clip.endFrame)
        assertFalse(clip.loop)
        assertEquals(2, clip.cameraKeyframes.size)
        assertEquals(45f, middle.yaw, 0.001f)
        assertEquals(17.5f, middle.pitch, 0.001f)
        assertEquals(9.5f, middle.distance, 0.001f)
        assertEquals(0.75f, middle.targetX, 0.001f)
    }

    @Test
    fun allNativeMeshPrimitivesCanBeCreatedForAiPlans() {
        PrimitiveType.values().forEach { primitive ->
            val result = NativeToolExecutor.execute(
                SceneDocument.empty(),
                NativeCreationPlan(
                    title = primitive.displayName,
                    message = "Create editable native mesh.",
                    operations = listOf(
                        NativeToolAction(
                            tool = "create_primitive",
                            primitive = primitive.name,
                            name = "AI ${primitive.displayName}"
                        )
                    )
                ),
                null
            )

            assertEquals(1, result.appliedActions)
            assertEquals(primitive, result.document.objects.single().primitive)
        }
    }

    @Test
    fun customMaterialHexColorIsValidatedAndAppliedToRealObject() {
        val source = SceneDocument.starter()
        val objectId = source.objects.single().id
        val result = NativeToolExecutor.execute(
            source,
            NativeCreationPlan(
                title = "Rust material",
                message = "Apply a custom rust base color.",
                operations = listOf(
                    NativeToolAction(
                        tool = "set_material_color",
                        target = objectId,
                        color = "#A83B45"
                    )
                )
            ),
            "take-01"
        )

        assertEquals(1, result.appliedActions)
        assertEquals("#A83B45", result.document.objects.single().materialColor)
        assertFalse(result.report.contains("Rejected"))
    }

    @Test
    fun invalidCustomMaterialColorIsRejectedWithoutChangingScene() {
        val source = SceneDocument.starter()
        val objectId = source.objects.single().id
        val result = NativeToolExecutor.execute(
            source,
            NativeCreationPlan(
                title = "Invalid material",
                message = "Invalid short color.",
                operations = listOf(
                    NativeToolAction(tool = "set_material_color", target = objectId, color = "red")
                )
            ),
            "take-01"
        )

        assertEquals(0, result.appliedActions)
        assertEquals("#FFFFFF", result.document.objects.single().materialColor)
        assertTrue(result.report.contains("six-digit hex"))
    }

    @Test
    fun nativeMaterialToolAssignsProceduralTextureShaderAndSurfaceResponse() {
        val source = SceneDocument.starter()
        val objectId = source.objects.single().id
        val result = NativeToolExecutor.execute(
            source,
            NativeCreationPlan(
                title = "Weathered reactor",
                message = "Use an aged industrial material.",
                operations = listOf(
                    NativeToolAction(
                        tool = "configure_material",
                        target = objectId,
                        color = "#647B79",
                        texturePreset = "RUST",
                        textureScale = 7.5f,
                        textureStrength = 0.82f,
                        shaderPreset = "TOON",
                        roughness = 0.94f,
                        metallic = 0.72f,
                        emissionColor = "#ECA55C",
                        emissionStrength = 0.15f
                    )
                )
            ),
            "take-01"
        )

        val material = result.document.objects.single()
        assertEquals(1, result.appliedActions)
        assertEquals("#647B79", material.materialColor)
        assertEquals(SceneTexturePreset.RUST, material.texturePreset)
        assertEquals(7.5f, material.textureScale, 0.001f)
        assertEquals(0.82f, material.textureStrength, 0.001f)
        assertEquals(SceneShaderPreset.TOON, material.shaderPreset)
        assertEquals(0.94f, material.roughness, 0.001f)
        assertEquals(0.72f, material.metallic, 0.001f)
        assertEquals("#ECA55C", material.emissionColor)
        assertEquals(0.15f, material.emissionStrength, 0.001f)
    }

    @Test
    fun nativeLightToolsCreateUpdateAndRemoveSceneLights() {
        val source = SceneDocument.empty().copy(lights = emptyList())
        val result = NativeToolExecutor.execute(
            source,
            NativeCreationPlan(
                title = "Abandoned room lighting",
                message = "Add a red spotlight and warm fill.",
                operations = listOf(
                    NativeToolAction(
                        tool = "add_light",
                        reference = "redSpot",
                        lightType = "SPOT",
                        name = "Red Warning Spot",
                        x = 2f,
                        y = 4f,
                        z = -1f,
                        directionX = -0.4f,
                        directionY = -1f,
                        directionZ = 0f,
                        color = "#FF3348",
                        intensity = 3.5f,
                        range = 16f,
                        innerConeDegrees = 18f,
                        outerConeDegrees = 35f
                    ),
                    NativeToolAction(
                        tool = "update_light",
                        target = "redSpot",
                        intensity = 5f,
                        enabled = true
                    ),
                    NativeToolAction(
                        tool = "configure_render_settings",
                        ambientColor = "#65718A",
                        ambientStrength = 0.18f,
                        fogEnabled = true,
                        fogColor = "#283040",
                        fogDensity = 0.045f,
                        vertexWobbleValue = 0.035f
                    )
                )
            ),
            null
        )

        val spotlight = result.document.lights.single()
        assertEquals(3, result.appliedActions)
        assertEquals(SceneLightType.SPOT, spotlight.type)
        assertEquals("#FF3348", spotlight.color)
        assertEquals(5f, spotlight.intensity, 0.001f)
        assertEquals(16f, spotlight.range, 0.001f)
        assertTrue(result.document.renderSettings.fogEnabled)
        assertEquals("#283040", result.document.renderSettings.fogColor)
        assertEquals(0.045f, result.document.renderSettings.fogDensity, 0.001f)
        assertEquals(0.035f, result.document.renderSettings.vertexWobble, 0.001f)

        val deleted = NativeToolExecutor.execute(
            result.document,
            NativeCreationPlan(
                title = "Remove spotlight",
                message = "",
                operations = listOf(NativeToolAction(tool = "delete_light", target = "Red Warning Spot"))
            ),
            null
        )
        assertTrue(deleted.document.lights.isEmpty())
    }

    @Test
    fun unsupportedMaterialColorCannotCorruptAnExistingSurface() {
        val source = SceneDocument.starter()
        val objectId = source.objects.single().id
        val result = NativeToolExecutor.execute(
            source,
            NativeCreationPlan(
                title = "Invalid surface",
                message = "",
                operations = listOf(
                    NativeToolAction(
                        tool = "configure_material",
                        target = objectId,
                        color = "ultraviolet",
                        texturePreset = "BRICK"
                    )
                )
            ),
            null
        )

        assertEquals(0, result.appliedActions)
        assertEquals(SceneTexturePreset.NONE, result.document.objects.single().texturePreset)
        assertTrue(result.report.contains("Material color must be #RRGGBB"))
    }

    @Test
    fun filmBuildCanContinueWithNativeSurfaceAndLightingOperations() {
        val result = NativeToolExecutor.execute(
            SceneDocument.empty().copy(lights = emptyList()),
            NativeCreationPlan(
                title = "The Abandoned Signal",
                message = "Build a short and finish its surfaces and light.",
                operations = listOf(
                    NativeToolAction(
                        tool = "build_film",
                        title = "The Abandoned Signal",
                        shots = listOf(
                            NativeFilmShotSpec(
                                "Reactor Room",
                                "A damaged reactor pulses in the dark.",
                                5,
                                "PSX_LAB",
                                "STONE",
                                "PSX_IDLE",
                                "PUSH_IN"
                            ),
                            NativeFilmShotSpec(
                                "The Signal",
                                "A warning signal awakens.",
                                5,
                                "PSX_CRYPT",
                                "CRIMSON",
                                "HOVER",
                                "ORBIT_LEFT"
                            ),
                            NativeFilmShotSpec(
                                "Escape",
                                "The camera retreats from the threat.",
                                5,
                                "PSX_STREET",
                                "VIOLET",
                                "BOUNCE",
                                "PULL_OUT"
                            )
                        )
                    ),
                    NativeToolAction(
                        tool = "configure_material",
                        target = "Lab Floor",
                        texturePreset = "CONCRETE",
                        shaderPreset = "PSX_DITHER",
                        roughness = 0.9f
                    ),
                    NativeToolAction(
                        tool = "add_light",
                        lightType = "SPOT",
                        name = "Reactor Warning",
                        color = "#E44C46",
                        intensity = 4f,
                        range = 18f
                    ),
                    NativeToolAction(
                        tool = "configure_render_settings",
                        fogEnabled = true,
                        fogColor = "#151B2A",
                        fogDensity = 0.035f
                    )
                )
            ),
            null
        )

        val floor = result.document.objects.single { it.name == "Lab Floor" }
        assertEquals(4, result.appliedActions)
        assertEquals(SceneTexturePreset.CONCRETE, floor.texturePreset)
        assertEquals(SceneShaderPreset.PSX_DITHER, floor.shaderPreset)
        assertEquals(1, result.document.lights.size)
        assertEquals(SceneLightType.SPOT, result.document.lights.single().type)
        assertTrue(result.document.renderSettings.fogEnabled)
        assertTrue(result.document.animations.any { it.cameraKeyframes.isNotEmpty() })
    }

    @Test
    fun nativeExecutorRejectsEnablingMoreThanFourPreviewLights() {
        val fiveLights = (1..5).map { index ->
            SceneLight(
                id = "light-" + index,
                name = "Light " + index,
                type = SceneLightType.POINT,
                enabled = index < 5
            )
        }
        val source = SceneDocument.empty().copy(lights = fiveLights)
        val result = NativeToolExecutor.execute(
            source,
            NativeCreationPlan(
                title = "Enable fifth light",
                message = "",
                operations = listOf(
                    NativeToolAction(
                        tool = "update_light",
                        target = "Light 5",
                        enabled = true
                    )
                )
            ),
            null
        )

        assertEquals(0, result.appliedActions)
        assertFalse(result.document.lights.single { it.id == "light-5" }.enabled)
        assertTrue(result.report.contains("up to four enabled"))
    }

    @Test
    fun nativeMeshToolsConvertExtrudeAndInsetRealSceneGeometryWithProgress() {
        val source = SceneDocument.starter()
        val objectId = source.objects.single().id
        val progress = mutableListOf<String>()
        val result = NativeToolExecutor.execute(
            source,
            NativeCreationPlan(
                title = "Editable cat body",
                message = "Build the base mesh.",
                operations = listOf(
                    NativeToolAction(tool = "make_editable_mesh", target = objectId),
                    NativeToolAction(tool = "extrude_mesh", target = objectId, meshAmount = 0.3f),
                    NativeToolAction(tool = "select_mesh_faces", target = objectId, faceIndices = listOf(0)),
                    NativeToolAction(tool = "inset_mesh", target = objectId, meshAmount = 0.12f),
                    NativeToolAction(tool = "subdivide_mesh", target = objectId)
                )
            ),
            null
        ) { completed, total, description ->
            progress += "$completed/$total:$description"
        }

        val edited = result.document.objects.single().editableMesh
        assertEquals(5, result.appliedActions)
        assertTrue(edited != null)
        assertTrue(edited!!.vertices.size > 8)
        assertTrue(edited.faces.size > 6)
        assertEquals(5, progress.size)
        assertTrue(progress.last().startsWith("5/5:"))
        edited.validate()
    }

    @Test
    fun nativeToolAgentCanSelectSpecificMeshFacesBeforeExtrusion() {
        val source = SceneDocument.starter()
        val objectId = source.objects.single().id
        val result = NativeToolExecutor.execute(
            source,
            NativeCreationPlan(
                title = "Select a face",
                message = "",
                operations = listOf(
                    NativeToolAction(tool = "make_editable_mesh", target = objectId),
                    NativeToolAction(tool = "select_mesh_faces", target = objectId, faceIndices = listOf(2)),
                    NativeToolAction(tool = "extrude_mesh", target = objectId, meshAmount = 0.25f)
                )
            ),
            null
        )
        val mesh = result.document.objects.single().editableMesh
        assertEquals(3, result.appliedActions)
        assertEquals(1, mesh?.selectedFaces?.size)
        assertTrue(mesh!!.vertices.size > 8)
        assertEquals(10, mesh.faces.size)
    }


    @Test
    fun requestedPsxLightingAnimationAndAbandonedMoodAlwaysAddNativeFinishAction() {
        val original = NativeCreationPlan(
            title = "Abandoned kitten",
            message = "Create the scene.",
            operations = listOf(
                NativeToolAction(tool = "add_resource_kit", preset = "PSX_CRYPT", reference = "crypt"),
                NativeToolAction(tool = "create_primitive", primitive = "ICOSPHERE", name = "KittenHead", reference = "kittenHead")
            )
        )
        val completed = NativePlanIntentCompleter.complete(
            "crie um gatinho poligonal com gráfico psx animado ambiente iluminado e abandonado",
            original
        )
        val finish = completed.operations.last()
        assertEquals(original.operations.size + 1, completed.operations.size)
        assertEquals("apply_creation_finish", finish.tool)
        assertEquals("PSX_DITHER", finish.shaderPreset)
        assertEquals("SPOT", finish.lightType)
        assertEquals(true, finish.fogEnabled)
        assertEquals("PSX_IDLE", finish.animation)
    }

    @Test
    fun creationFinishAppliesPsxSurfacesLightsFogAndAnimationToCreatedObjects() {
        val source = SceneDocument.starter()
        val result = NativeToolExecutor.execute(
            source,
            NativeCreationPlan(
                title = "Abandoned PSX kitten",
                message = "Complete the scene with PSX finish.",
                operations = listOf(
                    NativeToolAction(tool = "add_resource_kit", preset = "PSX_CRYPT", reference = "crypt"),
                    NativeToolAction(tool = "create_primitive", reference = "kittenBody", primitive = "CAPSULE", name = "KittenBody", x = 0f, y = 0.8f, z = 0f),
                    NativeToolAction(tool = "create_primitive", reference = "kittenHead", primitive = "ICOSPHERE", name = "KittenHead", x = 0f, y = 1.45f, z = 0f),
                    NativeToolAction(tool = "create_primitive", reference = "kittenTail", primitive = "CONE", name = "KittenTail", x = 0.4f, y = 0.8f, z = -0.5f),
                    NativeToolAction(
                        tool = "apply_creation_finish",
                        preset = "ABANDONED",
                        texturePreset = "PSX_CHECKER",
                        shaderPreset = "PSX_DITHER",
                        lightType = "SPOT",
                        ambientColor = "#A3B4D1",
                        ambientStrength = 0.38f,
                        fogEnabled = true,
                        fogColor = "#222B3B",
                        fogDensity = 0.028f,
                        vertexWobbleValue = 0.018f,
                        animation = "PSX_IDLE"
                    )
                )
            ),
            "take-01"
        )
        val created = result.document.objects.filter { it.id != source.objects.single().id }
        val head = created.single { it.name == "KittenHead" }
        val body = created.single { it.name == "KittenBody" }
        val clip = result.document.animations.single { it.id == "take-01" }

        assertTrue(created.all { it.shaderPreset == SceneShaderPreset.PSX_DITHER })
        assertTrue(created.all { it.texturePreset != SceneTexturePreset.NONE })
        assertTrue(created.all { it.vertexWobble >= 0.018f })
        assertEquals(3, result.document.lights.count { it.enabled })
        assertTrue(result.document.lights.any { it.type == SceneLightType.SPOT && it.name == "AI Mood Key" })
        assertTrue(result.document.renderSettings.fogEnabled)
        assertEquals(0.028f, result.document.renderSettings.fogDensity, 0.001f)
        assertTrue(clip.keyframes.any { it.objectId == head.id })
        assertTrue(clip.keyframes.any { it.objectId == body.id })
        assertEquals(5, clip.keyframes.count { it.objectId == head.id })
        assertEquals(5, clip.keyframes.count { it.objectId == body.id })
        assertTrue(result.report.contains("5/5 native operations applied"))
    }

    @Test
    fun promptWithoutVisualOrMotionRequirementsDoesNotAddFinishingAction() {
        val plan = NativeCreationPlan("Plain cube", "Create a cube.", listOf(
            NativeToolAction(tool = "create_primitive", primitive = "CUBE", name = "Cube")
        ))
        val completed = NativePlanIntentCompleter.complete("create a plain cube", plan)
        assertEquals(plan.operations, completed.operations)
    }


    @Test
    fun modelSuppliedInternalFinishActionIsReplacedAndMovedToTheEnd() {
        val plan = NativeCreationPlan(
            "PSX creature",
            "",
            listOf(
                NativeToolAction(tool = "apply_creation_finish"),
                NativeToolAction(tool = "create_primitive", primitive = "ICOSPHERE", name = "CreatureHead")
            )
        )
        val completed = NativePlanIntentCompleter.complete("create a PSX animated creature", plan)
        assertEquals("create_primitive", completed.operations.first().tool)
        assertEquals("apply_creation_finish", completed.operations.last().tool)
        assertEquals(2, completed.operations.size)
        assertEquals("PSX_DITHER", completed.operations.last().shaderPreset)
    }

}
