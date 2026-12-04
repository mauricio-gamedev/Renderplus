package io.astromg01.renderplus.rendering

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import io.astromg01.renderplus.scene.SceneObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos

class ScenePreviewRenderer : GLSurfaceView.Renderer {
    @Volatile
    private var sceneObjects: List<SceneObject> = emptyList()

    private lateinit var vertexBuffer: FloatBuffer
    private var program = 0
    private var positionHandle = 0
    private var colorHandle = 0
    private var matrixHandle = 0
    private val projectionMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val modelViewMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private var surfaceWidth = 1
    private var surfaceHeight = 1

    fun updateScene(objects: List<SceneObject>) {
        sceneObjects = objects.toList()
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.055f, 0.067f, 0.09f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)

        vertexBuffer = ByteBuffer
            .allocateDirect(CUBE_VERTICES.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(CUBE_VERTICES)
                position(0)
            }

        val vertexShader = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fragmentShader = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        program = GLES20.glCreateProgram().also { shaderProgram ->
            GLES20.glAttachShader(shaderProgram, vertexShader)
            GLES20.glAttachShader(shaderProgram, fragmentShader)
            GLES20.glLinkProgram(shaderProgram)

            val linkStatus = IntArray(1)
            GLES20.glGetProgramiv(shaderProgram, GLES20.GL_LINK_STATUS, linkStatus, 0)
            check(linkStatus[0] == GLES20.GL_TRUE) {
                "Unable to link the 3D preview shader program"
            }
        }

        GLES20.glDeleteShader(vertexShader)
        GLES20.glDeleteShader(fragmentShader)

        positionHandle = GLES20.glGetAttribLocation(program, "aPosition")
        colorHandle = GLES20.glGetAttribLocation(program, "aColor")
        matrixHandle = GLES20.glGetUniformLocation(program, "uMvpMatrix")
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceWidth = width.coerceAtLeast(1)
        surfaceHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, surfaceWidth, surfaceHeight)
        Matrix.perspectiveM(
            projectionMatrix,
            0,
            42f,
            surfaceWidth.toFloat() / surfaceHeight.toFloat(),
            0.1f,
            100f
        )
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        if (program == 0) return

        GLES20.glUseProgram(program)
        Matrix.setLookAtM(
            viewMatrix, 0,
            0f, 0.2f, 7.2f,
            0f, 0f, 0f,
            0f, 1f, 0f
        )

        val elapsedSeconds = System.nanoTime() / 1_000_000_000f
        val rotation = (elapsedSeconds * 18f) % 360f
        vertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(positionHandle)
        GLES20.glEnableVertexAttribArray(colorHandle)
        GLES20.glVertexAttribPointer(
            positionHandle, 3, GLES20.GL_FLOAT, false, 24, vertexBuffer
        )
        vertexBuffer.position(3)
        GLES20.glVertexAttribPointer(
            colorHandle, 3, GLES20.GL_FLOAT, false, 24, vertexBuffer
        )

        sceneObjects.forEach { item ->
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, item.x, item.y, item.z)
            Matrix.rotateM(modelMatrix, 0, rotation, 0.35f, 1f, 0.15f)
            Matrix.scaleM(modelMatrix, 0, item.scale, item.scale, item.scale)
            Matrix.multiplyMM(modelViewMatrix, 0, viewMatrix, 0, modelMatrix, 0)
            Matrix.multiplyMM(mvpMatrix, 0, projectionMatrix, 0, modelViewMatrix, 0)

            GLES20.glUniformMatrix4fv(matrixHandle, 1, false, mvpMatrix, 0)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, VERTEX_COUNT)
        }

        GLES20.glDisableVertexAttribArray(positionHandle)
        GLES20.glDisableVertexAttribArray(colorHandle)
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)

        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        check(status[0] == GLES20.GL_TRUE) {
            "Unable to compile the 3D preview shader"
        }
        return shader
    }

    companion object {
        private const val VERTEX_COUNT = 36

        private const val VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            attribute vec3 aPosition;
            attribute vec3 aColor;
            varying vec3 vColor;
            void main() {
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
                vColor = aColor;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            varying vec3 vColor;
            void main() {
                gl_FragColor = vec4(vColor, 1.0);
            }
        """

        private val CUBE_VERTICES = buildList {
            val white = floatArrayOf(0.78f, 0.82f, 1f)
            val blue = floatArrayOf(0.38f, 0.48f, 0.98f)
            val cyan = floatArrayOf(0.34f, 0.83f, 0.83f)
            val violet = floatArrayOf(0.62f, 0.43f, 0.95f)
            val teal = floatArrayOf(0.28f, 0.65f, 0.70f)
            val pale = floatArrayOf(0.83f, 0.87f, 0.96f)

            val p000 = floatArrayOf(-1f, -1f, -1f)
            val p001 = floatArrayOf(-1f, -1f, 1f)
            val p010 = floatArrayOf(-1f, 1f, -1f)
            val p011 = floatArrayOf(-1f, 1f, 1f)
            val p100 = floatArrayOf(1f, -1f, -1f)
            val p101 = floatArrayOf(1f, -1f, 1f)
            val p110 = floatArrayOf(1f, 1f, -1f)
            val p111 = floatArrayOf(1f, 1f, 1f)

            fun vertex(point: FloatArray, color: FloatArray) {
                add(point[0])
                add(point[1])
                add(point[2])
                add(color[0])
                add(color[1])
                add(color[2])
            }

            fun face(a: FloatArray, b: FloatArray, c: FloatArray, d: FloatArray, color: FloatArray) {
                vertex(a, color); vertex(b, color); vertex(c, color)
                vertex(a, color); vertex(c, color); vertex(d, color)
            }

            face(p001, p101, p111, p011, cyan)
            face(p100, p000, p010, p110, blue)
            face(p000, p001, p011, p010, violet)
            face(p101, p100, p110, p111, teal)
            face(p010, p011, p111, p110, pale)
            face(p000, p100, p101, p001, white)
        }.toFloatArray()
    }
}
