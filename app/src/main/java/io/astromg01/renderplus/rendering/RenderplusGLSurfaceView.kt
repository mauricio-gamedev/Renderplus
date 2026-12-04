package io.astromg01.renderplus.rendering

import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import io.astromg01.renderplus.scene.SceneObject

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

    private var previousX = 0f
    private var previousY = 0f
    private var hasPreviousTouch = false
    private var previousCentroidX = 0f
    private var previousCentroidY = 0f
    private var hasPreviousCentroid = false

    init {
        setEGLContextClientVersion(2)
        setRenderer(sceneRenderer)
        renderMode = RENDERMODE_CONTINUOUSLY
        preserveEGLContextOnPause = true
    }

    fun updateScene(objects: List<SceneObject>, selectedObjectId: String?) {
        sceneRenderer.updateScene(objects, selectedObjectId)
    }

    fun resetCamera() {
        sceneRenderer.resetCamera()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                previousX = event.x
                previousY = event.y
                hasPreviousTouch = true
                hasPreviousCentroid = false
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                updateCentroid(event)
                hasPreviousCentroid = true
                hasPreviousTouch = false
            }

            MotionEvent.ACTION_MOVE -> {
                if (event.pointerCount >= 2) {
                    val centroid = centroid(event)
                    if (hasPreviousCentroid) {
                        sceneRenderer.pan(
                            centroid.first - previousCentroidX,
                            centroid.second - previousCentroidY,
                            height
                        )
                    }
                    previousCentroidX = centroid.first
                    previousCentroidY = centroid.second
                    hasPreviousCentroid = true
                    hasPreviousTouch = false
                } else if (!scaleDetector.isInProgress && hasPreviousTouch) {
                    sceneRenderer.orbit(event.x - previousX, event.y - previousY)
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

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                hasPreviousTouch = false
                hasPreviousCentroid = false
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
