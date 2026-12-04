package io.astromg01.renderplus.scene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FilmDirectorBuildTest {
    @Test
    fun cameraKeyframesInterpolateMovementBetweenShotFrames() {
        val clip = AnimationClip(
            id = "film-test",
            name = "Film Test",
            endFrame = 100,
            cameraKeyframes = listOf(
                CameraKeyframe(0, CameraState(distance = 10f), KeyframeInterpolation.LINEAR),
                CameraKeyframe(100, CameraState(distance = 4f))
            )
        )

        assertEquals(7f, clip.sampleCamera(50)?.distance ?: -1f, 0.001f)
    }

    @Test
    fun duplicateCameraKeysAtCutFrameUseTheNextShotStart() {
        val clip = AnimationClip(
            id = "film-test",
            name = "Film Test",
            endFrame = 100,
            cameraKeyframes = listOf(
                CameraKeyframe(0, CameraState(yaw = 0f)),
                CameraKeyframe(50, CameraState(yaw = 25f)),
                CameraKeyframe(50, CameraState(yaw = 90f)),
                CameraKeyframe(100, CameraState(yaw = 120f))
            )
        )

        assertEquals(90f, clip.sampleCamera(50)?.yaw ?: -1f, 0.001f)
        assertEquals(105f, clip.sampleCamera(75)?.yaw ?: -1f, 0.001f)
    }

    @Test
    fun mirrorAndArrayModifiersCreateEditableRenderInstances() {
        val objectItem = SceneDocument.starter().objects.single()
        val mirrored = objectItem.copy(
            modifiers = listOf(SceneModifier(SceneModifierType.MIRROR_X))
        )
        val mirroredAndArrayed = mirrored.copy(
            modifiers = mirrored.modifiers + SceneModifier(SceneModifierType.ARRAY_X, count = 3, spacingX = 2f)
        )

        assertEquals(1, objectItem.renderInstances().size)
        assertEquals(2, mirrored.renderInstances().size)
        assertEquals(6, mirroredAndArrayed.renderInstances().size)
        assertTrue(mirroredAndArrayed.renderInstances().any { it.mirroredX && it.offsetX == 4f })
    }

    @Test
    fun modifierCanBeAddedAndRemovedWithoutChangingBaseTransform() {
        val scene = SceneDocument.starter()
        val id = scene.objects.single().id
        val withMirror = scene.toggleModifier(id, SceneModifierType.MIRROR_X)
        val withoutMirror = withMirror.toggleModifier(id, SceneModifierType.MIRROR_X)

        assertEquals(1f, withMirror.objects.single().scale, 0.001f)
        assertEquals(SceneModifierType.MIRROR_X, withMirror.objects.single().modifiers.single().type)
        assertTrue(withoutMirror.objects.single().modifiers.isEmpty())
    }

    @Test
    fun filmBuilderCreatesEditableShotsWithCameraAndObjectAnimation() {
        val plan = FilmProject(
            title = "The Last Signal",
            logline = "An explorer follows a signal through a deserted facility.",
            shots = listOf(
                filmShot(1, 0, SceneResourcePreset.PSX_CORRIDOR, CameraMovePreset.PUSH_IN),
                filmShot(2, 120, SceneResourcePreset.PSX_ROOM, CameraMovePreset.ORBIT_LEFT),
                filmShot(3, 240, SceneResourcePreset.PSX_FOREST, CameraMovePreset.PULL_OUT)
            ),
            animationClipId = ""
        )

        val built = FilmSceneBuilder.build(SceneDocument.starter(), plan)
        val project = built.document.filmProject
        val clip = built.document.animations.first { it.id == built.animationClipId }

        assertNotNull(project)
        assertEquals(3, project?.shots?.size)
        assertEquals(360, clip.endFrame)
        assertEquals(3, clip.cameraKeyframes.size / 2)
        assertTrue(clip.cameraKeyframes.size >= 6)
        assertTrue(clip.keyframes.any { it.objectId == built.firstSelectedObjectId })
        assertTrue(built.document.objects.first { it.id == built.firstSelectedObjectId }.visible)
        assertFalse(built.document.objects.any { it.id == project?.shots?.get(1)?.objectIds?.lastOrNull() && it.visible })
    }

    @Test
    fun deletingShotObjectRemovesItsStoryboardReference() {
        val plan = FilmProject(
            title = "A Small Journey",
            logline = "A test short.",
            shots = listOf(
                filmShot(1, 0, SceneResourcePreset.PSX_ROOM, CameraMovePreset.STATIC),
                filmShot(2, 120, SceneResourcePreset.PSX_CORRIDOR, CameraMovePreset.PUSH_IN),
                filmShot(3, 240, SceneResourcePreset.PSX_FOREST, CameraMovePreset.PULL_OUT)
            ),
            animationClipId = ""
        )
        val built = FilmSceneBuilder.build(SceneDocument.empty(), plan)
        val target = built.document.filmProject!!.shots.first().objectIds.last()
        val updated = built.document.removeObject(target)

        assertFalse(updated.filmProject!!.shots.first().objectIds.contains(target))
    }

    private fun filmShot(
        number: Int,
        startFrame: Int,
        environment: SceneResourcePreset,
        cameraMove: CameraMovePreset
    ) = FilmShot(
        id = "shot-$number",
        title = "Shot $number",
        description = "Native scene test shot $number",
        durationFrames = 120,
        startFrame = startFrame,
        endFrame = startFrame + 120,
        environment = environment,
        palette = SceneMaterialPreset.STONE,
        animation = AnimationPreset.HOVER,
        cameraMove = cameraMove
    )
}
