package io.astromg01.renderplus.scene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimationSystemTest {
    @Test
    fun keyframeAtCurrentFrameCapturesSelectedObjectTransform() {
        val scene = SceneDocument.starter()
        val item = scene.objects.single().copy(x = 2f, rotationY = 45f)
        val updated = scene.updateObject(item.id) { item }.addKeyframe("take-01", item.id, 12)
        val key = updated.animations.single().keyframes.single()

        assertEquals(12, key.frame)
        assertEquals(2f, key.transform.x, 0.001f)
        assertEquals(45f, key.transform.rotationY, 0.001f)
    }

    @Test
    fun addingKeyframeAtSameFrameReplacesExistingKeyframe() {
        val scene = SceneDocument.starter()
        val id = scene.objects.single().id
        val first = scene.addKeyframe("take-01", id, 10)
        val moved = first.updateObject(id) { it.copy(x = 4f) }
        val replaced = moved.addKeyframe("take-01", id, 10)

        assertEquals(1, replaced.animations.single().keyframes.size)
        assertEquals(4f, replaced.animations.single().keyframes.single().transform.x, 0.001f)
    }

    @Test
    fun linearInterpolationSamplesMidpoint() {
        val item = SceneDocument.starter().objects.single()
        val clip = AnimationClip(
            id = "test",
            name = "Test",
            endFrame = 20,
            keyframes = listOf(
                AnimationKeyframe(item.id, 0, TransformState.from(item), KeyframeInterpolation.LINEAR),
                AnimationKeyframe(item.id, 20, TransformState.from(item).copy(x = 10f))
            )
        )
        assertEquals(5f, clip.sample(item, 10).x, 0.001f)
    }

    @Test
    fun constantInterpolationHoldsUntilNextKeyframe() {
        val item = SceneDocument.starter().objects.single()
        val clip = AnimationClip(
            id = "test",
            name = "Test",
            endFrame = 20,
            keyframes = listOf(
                AnimationKeyframe(item.id, 0, TransformState.from(item), KeyframeInterpolation.CONSTANT),
                AnimationKeyframe(item.id, 20, TransformState.from(item).copy(y = 8f))
            )
        )
        assertEquals(0f, clip.sample(item, 10).y, 0.001f)
        assertEquals(8f, clip.sample(item, 20).y, 0.001f)
    }

    @Test
    fun psxIdlePresetCreatesLoopingEditableKeyframes() {
        val scene = SceneDocument.starter()
        val item = scene.objects.single()
        val updated = scene.applyAnimationPreset("take-01", item.id, AnimationPreset.PSX_IDLE)
        val clip = updated.animations.single()

        assertTrue(clip.loop)
        assertEquals(48, clip.endFrame)
        assertEquals(5, clip.keyframes.count { it.objectId == item.id })
    }

    @Test
    fun removingObjectAlsoRemovesItsAnimationTrack() {
        val scene = SceneDocument.starter()
        val id = scene.objects.single().id
        val animated = scene.applyAnimationPreset("take-01", id, AnimationPreset.TURN_360)
        val removed = animated.removeObject(id)

        assertTrue(removed.animations.single().keyframes.isEmpty())
    }

    @Test
    fun scenePresetBuildsEditablePsxCorridorObjects() {
        val scene = SceneDocument.empty().addResourcePreset(SceneResourcePreset.PSX_CORRIDOR)

        assertTrue(scene.objects.size >= 6)
        assertTrue(scene.objects.any { it.name == "Corridor Floor" })
        assertEquals(scene.objects.size, scene.objects.map { it.id }.toSet().size)
    }

    @Test
    fun animationSamplingDoesNotMutateSourceScene() {
        val scene = SceneDocument.starter()
        val id = scene.objects.single().id
        val animated = scene.applyAnimationPreset("take-01", id, AnimationPreset.TURN_360)
        val middle = animated.animatedObjects("take-01", 60).single()

        assertEquals(180f, middle.rotationY, 0.01f)
        assertEquals(0f, animated.objects.single().rotationY, 0.001f)
    }
}
