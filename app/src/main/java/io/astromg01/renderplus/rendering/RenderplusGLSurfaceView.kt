package io.astromg01.renderplus.rendering

import android.content.Context
import android.opengl.GLSurfaceView
import io.astromg01.renderplus.scene.SceneObject

class RenderplusGLSurfaceView(context: Context) : GLSurfaceView(context) {
    private val sceneRenderer = ScenePreviewRenderer()

    init {
        setEGLContextClientVersion(2)
        setRenderer(sceneRenderer)
        renderMode = RENDERMODE_CONTINUOUSLY
        preserveEGLContextOnPause = true
    }

    fun updateScene(objects: List<SceneObject>) {
        sceneRenderer.updateScene(objects)
    }
}
