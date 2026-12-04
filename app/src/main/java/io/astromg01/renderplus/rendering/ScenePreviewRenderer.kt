package io.astromg01.renderplus.rendering

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import io.astromg01.renderplus.scene.PrimitiveType
import io.astromg01.renderplus.scene.SceneObject
import io.astromg01.renderplus.scene.CameraState
import io.astromg01.renderplus.scene.renderInstances
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

class ScenePreviewRenderer : GLSurfaceView.Renderer {
    @Volatile
    private var sceneObjects: List<SceneObject> = emptyList()

    @Volatile
    private var selectedObjectId: String? = null

    @Volatile
    private var cameraYaw = 0f

    @Volatile
    private var cameraPitch = 12f

    @Volatile
    private var cameraDistance = 9f

    @Volatile
    private var cameraTargetX = 0f

    @Volatile
    private var cameraTargetY = 0f

    @Volatile
    private var cameraTargetZ = 0f

    private val meshBuffers = mutableMapOf<PrimitiveType, FloatBuffer>()
    private val meshVertexCounts = mutableMapOf<PrimitiveType, Int>()
    private lateinit var gridBuffer: FloatBuffer
    private var gridVertexCount = 0
    private var program = 0
    private var positionHandle = 0
    private var colorHandle = 0
    private var matrixHandle = 0
    private var selectedHandle = 0
    private var materialTintHandle = 0

    private val projectionMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val modelViewMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    fun updateScene(objects: List<SceneObject>, selectedId: String?) {
        sceneObjects = objects.toList()
        selectedObjectId = selectedId
    }

    fun orbit(deltaX: Float, deltaY: Float) {
        cameraYaw = (cameraYaw - deltaX * 0.35f) % 360f
        cameraPitch = (cameraPitch + deltaY * 0.28f).coerceIn(-75f, 75f)
    }

    fun zoomBy(factor: Float) {
        if (factor.isFinite() && factor > 0f) {
            cameraDistance = (cameraDistance * factor).coerceIn(3.2f, 40f)
        }
    }

    fun pan(deltaX: Float, deltaY: Float, viewportHeight: Int) {
        val pixels = viewportHeight.coerceAtLeast(1).toFloat()
        val unitsPerPixel = cameraDistance * 1.35f / pixels
        val yaw = Math.toRadians(cameraYaw.toDouble())
        val pitch = Math.toRadians(cameraPitch.toDouble())
        val moveRight = -deltaX * unitsPerPixel
        val moveUp = deltaY * unitsPerPixel

        val rightX = cos(yaw).toFloat()
        val rightZ = -sin(yaw).toFloat()
        val upX = (-sin(pitch) * sin(yaw)).toFloat()
        val upY = cos(pitch).toFloat()
        val upZ = (-sin(pitch) * cos(yaw)).toFloat()

        cameraTargetX += moveRight * rightX + moveUp * upX
        cameraTargetY += moveUp * upY
        cameraTargetZ += moveRight * rightZ + moveUp * upZ
    }

    fun focusObject(item: SceneObject) {
        cameraTargetX = item.x
        cameraTargetY = item.y
        cameraTargetZ = item.z
    }

    fun setCameraState(state: CameraState) {
        cameraYaw = state.yaw
        cameraPitch = state.pitch.coerceIn(-80f, 80f)
        cameraDistance = state.distance.coerceIn(2.5f, 60f)
        cameraTargetX = state.targetX
        cameraTargetY = state.targetY
        cameraTargetZ = state.targetZ
    }

    fun resetCamera() {
        cameraYaw = 0f
        cameraPitch = 12f
        cameraDistance = 9f
        cameraTargetX = 0f
        cameraTargetY = 0f
        cameraTargetZ = 0f
    }

    fun pickObject(screenX: Float, screenY: Float, viewportWidth: Int, viewportHeight: Int): String? {
        val width = viewportWidth.coerceAtLeast(1)
        val height = viewportHeight.coerceAtLeast(1)
        val yaw = Math.toRadians(cameraYaw.toDouble())
        val pitch = Math.toRadians(cameraPitch.toDouble())
        val distance = cameraDistance

        val eyeX = cameraTargetX + (sin(yaw) * cos(pitch) * distance).toFloat()
        val eyeY = cameraTargetY + (sin(pitch) * distance).toFloat()
        val eyeZ = cameraTargetZ + (cos(yaw) * cos(pitch) * distance).toFloat()

        val view = FloatArray(16)
        val projection = FloatArray(16)
        val viewProjection = FloatArray(16)
        Matrix.setLookAtM(
            view, 0,
            eyeX, eyeY, eyeZ,
            cameraTargetX, cameraTargetY, cameraTargetZ,
            0f, 1f, 0f
        )
        Matrix.perspectiveM(projection, 0, 42f, width.toFloat() / height.toFloat(), 0.1f, 100f)
        Matrix.multiplyMM(viewProjection, 0, projection, 0, view, 0)

        var bestId: String? = null
        var bestDepth = Float.POSITIVE_INFINITY

        sceneObjects.filter { it.visible }.forEach { item ->
            val world = floatArrayOf(item.x, item.y, item.z, 1f)
            val clip = FloatArray(4)
            Matrix.multiplyMV(clip, 0, viewProjection, 0, world, 0)
            if (clip[3] <= 0f) return@forEach

            val ndcX = clip[0] / clip[3]
            val ndcY = clip[1] / clip[3]
            if (ndcX !in -1.2f..1.2f || ndcY !in -1.2f..1.2f) return@forEach

            val objectX = (ndcX * 0.5f + 0.5f) * width
            val objectY = (1f - (ndcY * 0.5f + 0.5f)) * height
            val dx = objectX - screenX
            val dy = objectY - screenY
            val worldScale = item.scale * maxOf(item.scaleX, item.scaleY, item.scaleZ)
            val radius = (
                (height * 0.5f) / tan(Math.toRadians(21.0)).toFloat() *
                    worldScale / clip[3]
                ).coerceIn(20f, height * 0.3f)
            val distanceFromCenter = dx * dx + dy * dy

            if (distanceFromCenter <= radius * radius && clip[3] < bestDepth) {
                bestDepth = clip[3]
                bestId = item.id
            }
        }
        return bestId
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.055f, 0.067f, 0.09f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        meshBuffers.clear()
        meshVertexCounts.clear()
        PrimitiveType.values().forEach { primitive ->
            val data = when (primitive) {
                PrimitiveType.CUBE -> createCubeMesh()
                PrimitiveType.SPHERE -> createSphereMesh()
                PrimitiveType.CYLINDER -> createCylinderMesh()
                PrimitiveType.PLANE -> createPlaneMesh()
                PrimitiveType.CONE -> createConeMesh()
                PrimitiveType.TORUS -> createTorusMesh()
                PrimitiveType.ICOSPHERE -> createIcosphereMesh()
                PrimitiveType.PYRAMID -> createPyramidMesh()
                PrimitiveType.OCTAHEDRON -> createOctahedronMesh()
                PrimitiveType.CAPSULE -> createCapsuleMesh()
            }
            meshBuffers[primitive] = createBuffer(data)
            meshVertexCounts[primitive] = data.size / FLOATS_PER_VERTEX
        }

        val grid = createGridMesh()
        gridBuffer = createBuffer(grid)
        gridVertexCount = grid.size / FLOATS_PER_VERTEX

        val vertexShader = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fragmentShader = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        program = GLES20.glCreateProgram().also { shaderProgram ->
            GLES20.glAttachShader(shaderProgram, vertexShader)
            GLES20.glAttachShader(shaderProgram, fragmentShader)
            GLES20.glLinkProgram(shaderProgram)

            val linkStatus = IntArray(1)
            GLES20.glGetProgramiv(shaderProgram, GLES20.GL_LINK_STATUS, linkStatus, 0)
            if (linkStatus[0] != GLES20.GL_TRUE) {
                val error = GLES20.glGetProgramInfoLog(shaderProgram)
                GLES20.glDeleteProgram(shaderProgram)
                error("Unable to link the 3D preview shader: $error")
            }
        }

        GLES20.glDeleteShader(vertexShader)
        GLES20.glDeleteShader(fragmentShader)

        positionHandle = GLES20.glGetAttribLocation(program, "aPosition")
        colorHandle = GLES20.glGetAttribLocation(program, "aColor")
        matrixHandle = GLES20.glGetUniformLocation(program, "uMvpMatrix")
        selectedHandle = GLES20.glGetUniformLocation(program, "uSelected")
        materialTintHandle = GLES20.glGetUniformLocation(program, "uMaterialTint")
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width.coerceAtLeast(1), height.coerceAtLeast(1))
        Matrix.perspectiveM(
            projectionMatrix,
            0,
            42f,
            width.coerceAtLeast(1).toFloat() / height.coerceAtLeast(1).toFloat(),
            0.1f,
            100f
        )
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        if (program == 0) return

        val yaw = Math.toRadians(cameraYaw.toDouble())
        val pitch = Math.toRadians(cameraPitch.toDouble())
        val distance = cameraDistance
        val eyeX = cameraTargetX + (sin(yaw) * cos(pitch) * distance).toFloat()
        val eyeY = cameraTargetY + (sin(pitch) * distance).toFloat()
        val eyeZ = cameraTargetZ + (cos(yaw) * cos(pitch) * distance).toFloat()

        Matrix.setLookAtM(
            viewMatrix, 0,
            eyeX, eyeY, eyeZ,
            cameraTargetX, cameraTargetY, cameraTargetZ,
            0f, 1f, 0f
        )

        GLES20.glUseProgram(program)
        GLES20.glEnableVertexAttribArray(positionHandle)
        GLES20.glEnableVertexAttribArray(colorHandle)

        gridBuffer.position(0)
        GLES20.glVertexAttribPointer(
            positionHandle, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, gridBuffer
        )
        gridBuffer.position(3)
        GLES20.glVertexAttribPointer(
            colorHandle, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, gridBuffer
        )
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(modelViewMatrix, 0, viewMatrix, 0, modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, projectionMatrix, 0, modelViewMatrix, 0)
        GLES20.glUniformMatrix4fv(matrixHandle, 1, false, mvpMatrix, 0)
        GLES20.glUniform1f(selectedHandle, 0f)
        GLES20.glUniform3f(materialTintHandle, 1f, 1f, 1f)
        GLES20.glDrawArrays(GLES20.GL_LINES, 0, gridVertexCount)

        sceneObjects.forEach { item ->
            if (!item.visible) return@forEach
            val buffer = meshBuffers[item.primitive] ?: return@forEach
            item.renderInstances().forEach { instance ->
                buffer.position(0)
                GLES20.glVertexAttribPointer(
                    positionHandle, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer
                )
                buffer.position(3)
                GLES20.glVertexAttribPointer(
                    colorHandle, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer
                )
                buffer.position(0)

                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, item.x + instance.offsetX, item.y, item.z)
                Matrix.rotateM(modelMatrix, 0, item.rotationX, 1f, 0f, 0f)
                Matrix.rotateM(modelMatrix, 0, item.rotationY, 0f, 1f, 0f)
                Matrix.rotateM(modelMatrix, 0, item.rotationZ, 0f, 0f, 1f)
                val mirrorScale = if (instance.mirroredX) -1f else 1f
                Matrix.scaleM(
                    modelMatrix, 0,
                    item.scale * item.scaleX * mirrorScale,
                    item.scale * item.scaleY,
                    item.scale * item.scaleZ
                )

                Matrix.multiplyMM(modelViewMatrix, 0, viewMatrix, 0, modelMatrix, 0)
                Matrix.multiplyMM(mvpMatrix, 0, projectionMatrix, 0, modelViewMatrix, 0)

                GLES20.glUniformMatrix4fv(matrixHandle, 1, false, mvpMatrix, 0)
                GLES20.glUniform1f(
                    selectedHandle,
                    if (item.id == selectedObjectId) 1f else 0f
                )
                val tint = parseMaterialTint(item.materialColor)
                GLES20.glUniform3f(materialTintHandle, tint[0], tint[1], tint[2])
                GLES20.glDrawArrays(
                    GLES20.GL_TRIANGLES,
                    0,
                    meshVertexCounts[item.primitive] ?: 0
                )
            }
        }

        GLES20.glDisableVertexAttribArray(positionHandle)
        GLES20.glDisableVertexAttribArray(colorHandle)
    }

    private fun createPyramidMesh(): FloatArray {
        val builder = MeshBuilder(floatArrayOf(0.88f, 0.58f, 0.30f))
        val tip = point(0f, 1f, 0f)
        val a = point(-1f, -1f, -1f)
        val b = point(1f, -1f, -1f)
        val c = point(1f, -1f, 1f)
        val d = point(-1f, -1f, 1f)
        builder.triangle(a, b, tip)
        builder.triangle(b, c, tip)
        builder.triangle(c, d, tip)
        builder.triangle(d, a, tip)
        builder.quad(d, c, b, a)
        return builder.build()
    }

    private fun createOctahedronMesh(): FloatArray {
        val builder = MeshBuilder(floatArrayOf(0.64f, 0.78f, 0.94f))
        val top = point(0f, 1f, 0f)
        val bottom = point(0f, -1f, 0f)
        val north = point(0f, 0f, -1f)
        val east = point(1f, 0f, 0f)
        val south = point(0f, 0f, 1f)
        val west = point(-1f, 0f, 0f)
        builder.triangle(top, north, east)
        builder.triangle(top, east, south)
        builder.triangle(top, south, west)
        builder.triangle(top, west, north)
        builder.triangle(bottom, east, north)
        builder.triangle(bottom, south, east)
        builder.triangle(bottom, west, south)
        builder.triangle(bottom, north, west)
        return builder.build()
    }

    private fun createCapsuleMesh(): FloatArray {
        val builder = MeshBuilder(floatArrayOf(0.34f, 0.78f, 0.70f))
        val segments = 20
        val hemisphereSteps = 6
        val radius = 0.58f
        val halfCylinder = 0.42f
        val rings = ArrayList<Pair<Float, Float>>()
        for (step in 0..hemisphereSteps) {
            val angle = -PI / 2.0 + (PI / 2.0) * step / hemisphereSteps
            rings += Pair(
                -halfCylinder + (radius * kotlin.math.sin(angle)).toFloat(),
                (radius * kotlin.math.cos(angle)).toFloat()
            )
        }
        rings += Pair(halfCylinder, radius)
        for (step in 1..hemisphereSteps) {
            val angle = (PI / 2.0) * step / hemisphereSteps
            rings += Pair(
                halfCylinder + (radius * kotlin.math.sin(angle)).toFloat(),
                (radius * kotlin.math.cos(angle)).toFloat()
            )
        }

        for (ringIndex in 0 until rings.lastIndex) {
            val (y0, r0) = rings[ringIndex]
            val (y1, r1) = rings[ringIndex + 1]
            for (segment in 0 until segments) {
                val angle0 = 2.0 * PI * segment / segments
                val angle1 = 2.0 * PI * (segment + 1) / segments
                val a = point((kotlin.math.cos(angle0) * r0).toFloat(), y0, (kotlin.math.sin(angle0) * r0).toFloat())
                val b = point((kotlin.math.cos(angle1) * r0).toFloat(), y0, (kotlin.math.sin(angle1) * r0).toFloat())
                val c = point((kotlin.math.cos(angle1) * r1).toFloat(), y1, (kotlin.math.sin(angle1) * r1).toFloat())
                val d = point((kotlin.math.cos(angle0) * r1).toFloat(), y1, (kotlin.math.sin(angle0) * r1).toFloat())
                builder.quad(a, b, c, d)
            }
        }
        return builder.build()
    }

    private fun createIcosphereMesh(): FloatArray {
        val goldenRatio = ((1.0 + sqrt(5.0)) / 2.0).toFloat()
        val raw = listOf(
            point(-1f, goldenRatio, 0f), point(1f, goldenRatio, 0f),
            point(-1f, -goldenRatio, 0f), point(1f, -goldenRatio, 0f),
            point(0f, -1f, goldenRatio), point(0f, 1f, goldenRatio),
            point(0f, -1f, -goldenRatio), point(0f, 1f, -goldenRatio),
            point(goldenRatio, 0f, -1f), point(goldenRatio, 0f, 1f),
            point(-goldenRatio, 0f, -1f), point(-goldenRatio, 0f, 1f)
        )
        fun normalize(value: FloatArray): FloatArray {
            val length = sqrt(
                value[0] * value[0] + value[1] * value[1] + value[2] * value[2]
            ).coerceAtLeast(0.0001f)
            return point(value[0] / length, value[1] / length, value[2] / length)
        }
        val vertices = raw.map(::normalize)
        val faces = arrayOf(
            intArrayOf(0,11,5), intArrayOf(0,5,1), intArrayOf(0,1,7), intArrayOf(0,7,10), intArrayOf(0,10,11),
            intArrayOf(1,5,9), intArrayOf(5,11,4), intArrayOf(11,10,2), intArrayOf(10,7,6), intArrayOf(7,1,8),
            intArrayOf(3,9,4), intArrayOf(3,4,2), intArrayOf(3,2,6), intArrayOf(3,6,8), intArrayOf(3,8,9),
            intArrayOf(4,9,5), intArrayOf(2,4,11), intArrayOf(6,2,10), intArrayOf(8,6,7), intArrayOf(9,8,1)
        )
        val builder = MeshBuilder(floatArrayOf(0.72f, 0.76f, 0.88f))
        fun midpoint(a: FloatArray, b: FloatArray) = normalize(point(
            (a[0] + b[0]) * 0.5f,
            (a[1] + b[1]) * 0.5f,
            (a[2] + b[2]) * 0.5f
        ))
        faces.forEach { face ->
            val a = vertices[face[0]]
            val b = vertices[face[1]]
            val c = vertices[face[2]]
            val ab = midpoint(a, b)
            val bc = midpoint(b, c)
            val ca = midpoint(c, a)
            builder.triangle(a, ab, ca)
            builder.triangle(b, bc, ab)
            builder.triangle(c, ca, bc)
            builder.triangle(ab, bc, ca)
        }
        return builder.build()
    }

    private fun parseMaterialTint(hex: String): FloatArray {
        val packed = hex.removePrefix("#").toLongOrNull(16) ?: 0xFFFFFFL
        val value = (packed and 0xFFFFFFL).toInt()
        return floatArrayOf(
            ((value shr 16) and 0xFF) / 255f,
            ((value shr 8) and 0xFF) / 255f,
            (value and 0xFF) / 255f
        )
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)

        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] != GLES20.GL_TRUE) {
            val error = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            error("Unable to compile the 3D preview shader: $error")
        }
        return shader
    }

    private fun createBuffer(vertices: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(vertices.size * BYTES_PER_FLOAT)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(vertices)
                position(0)
            }

    private fun createGridMesh(): FloatArray {
        val data = ArrayList<Float>()

        fun vertex(x: Float, z: Float, color: FloatArray) {
            data.add(x)
            data.add(-1.035f)
            data.add(z)
            data.add(color[0])
            data.add(color[1])
            data.add(color[2])
        }

        fun line(x1: Float, z1: Float, x2: Float, z2: Float, color: FloatArray) {
            vertex(x1, z1, color)
            vertex(x2, z2, color)
        }

        val minor = floatArrayOf(0.16f, 0.19f, 0.25f)
        for (coordinate in -12..12) {
            if (coordinate == 0) continue
            val value = coordinate.toFloat()
            line(-12f, value, 12f, value, minor)
            line(value, -12f, value, 12f, minor)
        }

        line(-12f, 0f, 12f, 0f, floatArrayOf(0.72f, 0.32f, 0.40f))
        line(0f, -12f, 0f, 12f, floatArrayOf(0.34f, 0.62f, 0.82f))
        return data.toFloatArray()
    }

    private fun createCubeMesh(): FloatArray {
        val builder = MeshBuilder(floatArrayOf(0.40f, 0.52f, 0.98f))
        val p000 = point(-1f, -1f, -1f)
        val p001 = point(-1f, -1f, 1f)
        val p010 = point(-1f, 1f, -1f)
        val p011 = point(-1f, 1f, 1f)
        val p100 = point(1f, -1f, -1f)
        val p101 = point(1f, -1f, 1f)
        val p110 = point(1f, 1f, -1f)
        val p111 = point(1f, 1f, 1f)

        builder.quad(p001, p101, p111, p011)
        builder.quad(p100, p000, p010, p110)
        builder.quad(p000, p001, p011, p010)
        builder.quad(p101, p100, p110, p111)
        builder.quad(p010, p011, p111, p110)
        builder.quad(p000, p100, p101, p001)
        return builder.build()
    }

    private fun createSphereMesh(): FloatArray {
        val builder = MeshBuilder(floatArrayOf(0.30f, 0.78f, 0.75f))
        val stacks = 14
        val sectors = 20

        fun spherePoint(v: Float, u: Float): FloatArray {
            val theta = v * PI
            val phi = u * 2.0 * PI
            val ring = sin(theta)
            return point(
                (ring * cos(phi)).toFloat(),
                cos(theta).toFloat(),
                (ring * sin(phi)).toFloat()
            )
        }

        for (stack in 0 until stacks) {
            val v0 = stack.toFloat() / stacks
            val v1 = (stack + 1).toFloat() / stacks
            for (sector in 0 until sectors) {
                val u0 = sector.toFloat() / sectors
                val u1 = (sector + 1).toFloat() / sectors
                val a = spherePoint(v0, u0)
                val b = spherePoint(v1, u0)
                val c = spherePoint(v1, u1)
                val d = spherePoint(v0, u1)
                builder.triangle(a, b, c)
                builder.triangle(a, c, d)
            }
        }
        return builder.build()
    }

    private fun createCylinderMesh(): FloatArray {
        val builder = MeshBuilder(floatArrayOf(0.66f, 0.43f, 0.91f))
        val segments = 24
        val radius = 0.78f
        val bottomY = -1f
        val topY = 1f
        val bottomCenter = point(0f, bottomY, 0f)
        val topCenter = point(0f, topY, 0f)

        for (index in 0 until segments) {
            val angle0 = 2.0 * PI * index / segments
            val angle1 = 2.0 * PI * (index + 1) / segments
            val bottom0 = point((cos(angle0) * radius).toFloat(), bottomY, (sin(angle0) * radius).toFloat())
            val top0 = point((cos(angle0) * radius).toFloat(), topY, (sin(angle0) * radius).toFloat())
            val bottom1 = point((cos(angle1) * radius).toFloat(), bottomY, (sin(angle1) * radius).toFloat())
            val top1 = point((cos(angle1) * radius).toFloat(), topY, (sin(angle1) * radius).toFloat())

            builder.quad(bottom0, bottom1, top1, top0)
            builder.triangle(bottomCenter, bottom1, bottom0)
            builder.triangle(topCenter, top0, top1)
        }
        return builder.build()
    }

    private fun createPlaneMesh(): FloatArray {
        val builder = MeshBuilder(floatArrayOf(0.38f, 0.66f, 0.88f))
        val a = point(-1f, 0f, -1f)
        val b = point(1f, 0f, -1f)
        val c = point(1f, 0f, 1f)
        val d = point(-1f, 0f, 1f)
        builder.quad(a, b, c, d)
        return builder.build()
    }

    private fun createConeMesh(): FloatArray {
        val builder = MeshBuilder(floatArrayOf(0.90f, 0.57f, 0.34f))
        val tip = point(0f, 1f, 0f)
        val center = point(0f, -1f, 0f)
        val segments = 28
        for (index in 0 until segments) {
            val a0 = 2.0 * PI * index / segments
            val a1 = 2.0 * PI * (index + 1) / segments
            val p0 = point(cos(a0).toFloat(), -1f, sin(a0).toFloat())
            val p1 = point(cos(a1).toFloat(), -1f, sin(a1).toFloat())
            builder.triangle(p0, p1, tip)
            builder.triangle(center, p1, p0)
        }
        return builder.build()
    }

    private fun createTorusMesh(): FloatArray {
        val builder = MeshBuilder(floatArrayOf(0.76f, 0.50f, 0.92f))
        val majorSegments = 32
        val minorSegments = 12
        val majorRadius = 0.72
        val minorRadius = 0.28

        fun torusPoint(major: Int, minor: Int): FloatArray {
            val u = 2.0 * PI * major / majorSegments
            val v = 2.0 * PI * minor / minorSegments
            val ring = majorRadius + minorRadius * cos(v)
            return point(
                (ring * cos(u)).toFloat(),
                (minorRadius * sin(v)).toFloat(),
                (ring * sin(u)).toFloat()
            )
        }

        for (major in 0 until majorSegments) {
            for (minor in 0 until minorSegments) {
                val a = torusPoint(major, minor)
                val b = torusPoint((major + 1) % majorSegments, minor)
                val c = torusPoint((major + 1) % majorSegments, (minor + 1) % minorSegments)
                val d = torusPoint(major, (minor + 1) % minorSegments)
                builder.quad(a, b, c, d)
            }
        }
        return builder.build()
    }

    private class MeshBuilder(private val color: FloatArray) {
        private val data = ArrayList<Float>()

        fun triangle(a: FloatArray, b: FloatArray, c: FloatArray) {
            vertex(a)
            vertex(b)
            vertex(c)
        }

        fun quad(a: FloatArray, b: FloatArray, c: FloatArray, d: FloatArray) {
            triangle(a, b, c)
            triangle(a, c, d)
        }

        private fun vertex(point: FloatArray) {
            data.add(point[0])
            data.add(point[1])
            data.add(point[2])
            data.add(color[0])
            data.add(color[1])
            data.add(color[2])
        }

        fun build(): FloatArray = data.toFloatArray()
    }

    companion object {
        private const val FLOATS_PER_VERTEX = 6
        private const val BYTES_PER_FLOAT = 4
        private const val STRIDE_BYTES = FLOATS_PER_VERTEX * BYTES_PER_FLOAT

        private fun point(x: Float, y: Float, z: Float) = floatArrayOf(x, y, z)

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
            uniform float uSelected;
            uniform vec3 uMaterialTint;
            varying vec3 vColor;
            void main() {
                vec3 tintedColor = vColor * uMaterialTint;
                vec3 highlight = vec3(1.0, 0.78, 0.38);
                vec3 color = mix(tintedColor, highlight, uSelected * 0.30);
                gl_FragColor = vec4(color, 1.0);
            }
        """
    }
}
