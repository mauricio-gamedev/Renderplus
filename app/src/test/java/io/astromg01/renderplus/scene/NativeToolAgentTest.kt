package io.astromg01.renderplus.scene

import io.astromg01.renderplus.ai.NativeCreationPlan
import io.astromg01.renderplus.ai.NativeFilmShotSpec
import io.astromg01.renderplus.ai.NativeToolAction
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

}
