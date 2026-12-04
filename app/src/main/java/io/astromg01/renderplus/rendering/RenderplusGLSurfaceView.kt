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
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                hasPreviousTouch = false
            }

            MotionEvent.ACTION_MOVE -> {
                if (!scaleDetector.isInProgress && event.pointerCount == 1 && hasPreviousTouch) {
                    val deltaX = event.x - previousX
                    val deltaY = event.y - previousY
                    sceneRenderer.orbit(deltaX, deltaY)
                }

                if (event.pointerCount == 1) {
                    previousX = event.x
                    previousY = event.y
                    hasPreviousTouch = true
                } else {
                    hasPreviousTouch = false
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                hasPreviousTouch = false
            }
        }

        return true
    }
}
