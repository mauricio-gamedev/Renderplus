package io.astromg01.renderplus.rendering

import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import io.astromg01.renderplus.scene.SceneObject
import io.astromg01.renderplus.scene.SceneLight
import io.astromg01.renderplus.scene.SceneRenderSettings
import io.astromg01.renderplus.scene.CameraState
import kotlin.math.abs

class RenderplusGLSurfaceView(context: Context) : GLSurfaceView(context) {
    private val sceneRenderer = ScenePreviewRenderer()
    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                sceneRenderer.zoomBy(1f / detector.scaleFactor)
                return true
            }
        }
    )

    var onObjectTapped: ((String?) -> Unit)? = null

    private var previousX = 0f
    private var previousY = 0f
    private var downX = 0f
    private var downY = 0f
    private var hasPreviousTouch = false
    private var hasMoved = false
    private var previousCentroidX = 0f
    private var previousCentroidY = 0f
    private var hasPreviousCentroid = false

    init {
        setEGLContextClientVersion(2)
        setRenderer(sceneRenderer)
        renderMode = RENDERMODE_CONTINUOUSLY
        preserveEGLContextOnPause = true
    }

    fun updateScene(
        objects: List<SceneObject>,
        selectedObjectId: String?,
        lights: List<SceneLight> = listOf(SceneLight.starter()),
        settings: SceneRenderSettings = SceneRenderSettings()
    ) {
        sceneRenderer.updateScene(objects, selectedObjectId, lights, settings)
    }

    fun resetCamera() {
        sceneRenderer.resetCamera()
    }

    fun focusObject(item: SceneObject?) {
        if (item != null) sceneRenderer.focusObject(item)
    }

    fun updateCameraState(state: CameraState) {
        sceneRenderer.setCameraState(state)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                previousX = event.x
                previousY = event.y
                downX = event.x
                downY = event.y
                hasPreviousTouch = true
                hasPreviousCentroid = false
                hasMoved = false
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                updateCentroid(event)
                hasPreviousCentroid = true
                hasPreviousTouch = false
                hasMoved = true
            }

            MotionEvent.ACTION_MOVE -> {
                if (event.pointerCount >= 2) {
                    val centroid = centroid(event)
                    if (hasPreviousCentroid) {
                        val dx = centroid.first - previousCentroidX
                        val dy = centroid.second - previousCentroidY
                        if (abs(dx) + abs(dy) > 1f) hasMoved = true
                        sceneRenderer.pan(dx, dy, height)
                    }
                    previousCentroidX = centroid.first
                    previousCentroidY = centroid.second
                    hasPreviousCentroid = true
                    hasPreviousTouch = false
                } else if (!scaleDetector.isInProgress && hasPreviousTouch) {
                    val dx = event.x - previousX
                    val dy = event.y - previousY
                    if (abs(event.x - downX) + abs(event.y - downY) > 14f) {
                        hasMoved = true
                    }
                    sceneRenderer.orbit(dx, dy)
                    previousX = event.x
                    previousY = event.y
                } else if (event.pointerCount == 1) {
                    previousX = event.x
                    previousY = event.y
                    hasPreviousTouch = true
                }
            }

            MotionEvent.ACTION_POINTER_UP -> {
                hasPreviousCentroid = false
                hasPreviousTouch = false
            }

            MotionEvent.ACTION_UP -> {
                if (!hasMoved && !scaleDetector.isInProgress && event.pointerCount == 1) {
                    val selectedId = sceneRenderer.pickObject(
                        event.x,
                        event.y,
                        width.coerceAtLeast(1),
                        height.coerceAtLeast(1)
                    )
                    onObjectTapped?.invoke(selectedId)
                }
                hasPreviousTouch = false
                hasPreviousCentroid = false
            }

            MotionEvent.ACTION_CANCEL -> {
                hasPreviousTouch = false
                hasPreviousCentroid = false
                hasMoved = false
            }
        }

        return true
    }

    private fun updateCentroid(event: MotionEvent) {
        val value = centroid(event)
        previousCentroidX = value.first
        previousCentroidY = value.second
    }

    private fun centroid(event: MotionEvent): Pair<Float, Float> {
        var x = 0f
        var y = 0f
        for (index in 0 until event.pointerCount) {
            x += event.getX(index)
            y += event.getY(index)
        }
        return Pair(x / event.pointerCount, y / event.pointerCount)
    }
}
