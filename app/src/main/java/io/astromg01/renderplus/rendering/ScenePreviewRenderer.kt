package io.astromg01.renderplus.rendering

import android.opengl.GLES20
import android.util.Log
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import io.astromg01.renderplus.scene.PrimitiveType
import io.astromg01.renderplus.scene.SceneObject
import io.astromg01.renderplus.scene.CameraState
import io.astromg01.renderplus.scene.SceneLight
import io.astromg01.renderplus.scene.SceneLightType
import io.astromg01.renderplus.scene.SceneRenderSettings
import io.astromg01.renderplus.scene.SceneShaderPreset
import io.astromg01.renderplus.scene.SceneTexturePreset
import io.astromg01.renderplus.scene.EditableMesh
import io.astromg01.renderplus.scene.MeshFace
import io.astromg01.renderplus.scene.MeshVertex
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

internal fun previewShaderLightCandidates(maxFragmentUniformVectors: Int): List<Int> = when {
    maxFragmentUniformVectors >= 32 -> listOf(4, 2, 0)
    maxFragmentUniformVectors >= 24 -> listOf(2, 0)
    else -> listOf(0)
}

class ScenePreviewRenderer : GLSurfaceView.Renderer {
    @Volatile
    private var sceneObjects: List<SceneObject> = emptyList()

    @Volatile
    private var selectedObjectId: String? = null

    @Volatile
    private var sceneLights: List<SceneLight> = listOf(SceneLight.starter())

    @Volatile
    private var renderSettings: SceneRenderSettings = SceneRenderSettings()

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
    private data class EditableMeshBuffer(val mesh: EditableMesh, val buffer: FloatBuffer, val vertexCount: Int)
    private val editableMeshBuffers = mutableMapOf<String, EditableMeshBuffer>()
    private lateinit var gridBuffer: FloatBuffer
    private var gridVertexCount = 0
    private var program = 0
    private var previewLightCapacity = MAX_LIGHTS
    private var usingBasicFallback = false
    private var positionHandle = 0
    private var colorHandle = 0
    private var matrixHandle = 0
    private var selectedHandle = 0
    private var materialTintHandle = 0
    private var modelMatrixHandle = 0
    private var normalMatrixHandle = 0
    private var normalHandle = 0
    private var uvHandle = 0
    private var texturePresetHandle = 0
    private var textureScaleHandle = 0
    private var textureStrengthHandle = 0
    private var shaderPresetHandle = 0
    private var roughnessHandle = 0
    private var metallicHandle = 0
    private var emissionColorHandle = 0
    private var emissionStrengthHandle = 0
    private var cameraPositionHandle = 0
    private var ambientColorHandle = 0
    private var ambientStrengthHandle = 0
    private var fogEnabledHandle = 0
    private var fogColorHandle = 0
    private var fogDensityHandle = 0
    private var timeHandle = 0
    private var wobbleHandle = 0
    private val lightPositionHandles = IntArray(MAX_LIGHTS)
    private val lightDirectionTypeHandles = IntArray(MAX_LIGHTS)
    private val lightColorIntensityHandles = IntArray(MAX_LIGHTS)
    private val lightParamsHandles = IntArray(MAX_LIGHTS)

    private val projectionMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val modelViewMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    fun updateScene(
        objects: List<SceneObject>,
        selectedId: String?,
        lights: List<SceneLight> = listOf(SceneLight.starter()),
        settings: SceneRenderSettings = SceneRenderSettings()
    ) {
        sceneObjects = objects.toList()
        selectedObjectId = selectedId
        sceneLights = lights.toList()
        renderSettings = settings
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
        editableMeshBuffers.clear()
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

        val fragmentUniformLimit = IntArray(1)
        GLES20.glGetIntegerv(GLES20.GL_MAX_FRAGMENT_UNIFORM_VECTORS, fragmentUniformLimit, 0)
        val maxFragmentUniforms = fragmentUniformLimit[0]
        val gpuName = GLES20.glGetString(GLES20.GL_RENDERER).orEmpty()
        val glVersion = GLES20.glGetString(GLES20.GL_VERSION).orEmpty()
        Log.i(
            RENDER_LOG_TAG,
            "Starting preview. GPU=$gpuName; GLES=$glVersion; fragmentUniformVectors=$maxFragmentUniforms"
        )

        val candidateLightCaps = previewShaderLightCandidates(maxFragmentUniforms)
        var lastShaderError: RuntimeException? = null
        var linked = false
        for (lightCap in candidateLightCaps) {
            try {
                program = createProgram(VERTEX_SHADER, fragmentShaderForLightCapacity(lightCap))
                previewLightCapacity = lightCap
                usingBasicFallback = false
                linked = true
                if (lightCap < MAX_LIGHTS) {
                    Log.w(
                        RENDER_LOG_TAG,
                        "Using compatible preview shader with $lightCap dynamic scene lights; GPU uniform limit=$maxFragmentUniforms"
                    )
                }
                break
            } catch (failure: RuntimeException) {
                lastShaderError = failure
                Log.e(
                    RENDER_LOG_TAG,
                    "Preview shader variant with $lightCap dynamic lights failed; trying a safer profile.",
                    failure
                )
            }
        }

        if (!linked) {
            try {
                program = createProgram(BASIC_VERTEX_SHADER, BASIC_FRAGMENT_SHADER)
                previewLightCapacity = 0
                usingBasicFallback = true
                Log.e(
                    RENDER_LOG_TAG,
                    "Advanced preview shaders are unavailable on this GPU. Basic geometry preview enabled.",
                    lastShaderError
                )
            } catch (fallbackFailure: RuntimeException) {
                Log.e(RENDER_LOG_TAG, "Unable to initialize even the basic 3D preview shader.", fallbackFailure)
                throw IllegalStateException(
                    "Renderplus could not initialize the device's OpenGL ES preview. GPU: $gpuName; GLES: $glVersion",
                    fallbackFailure
                )
            }
        }

        positionHandle = GLES20.glGetAttribLocation(program, "aPosition")
        colorHandle = GLES20.glGetAttribLocation(program, "aColor")
        normalHandle = GLES20.glGetAttribLocation(program, "aNormal")
        uvHandle = GLES20.glGetAttribLocation(program, "aUv")
        matrixHandle = GLES20.glGetUniformLocation(program, "uMvpMatrix")
        modelMatrixHandle = GLES20.glGetUniformLocation(program, "uModelMatrix")
        normalMatrixHandle = GLES20.glGetUniformLocation(program, "uNormalMatrix")
        selectedHandle = GLES20.glGetUniformLocation(program, "uSelected")
        materialTintHandle = GLES20.glGetUniformLocation(program, "uMaterialTint")
        texturePresetHandle = GLES20.glGetUniformLocation(program, "uTexturePreset")
        textureScaleHandle = GLES20.glGetUniformLocation(program, "uTextureScale")
        textureStrengthHandle = GLES20.glGetUniformLocation(program, "uTextureStrength")
        shaderPresetHandle = GLES20.glGetUniformLocation(program, "uShaderPreset")
        roughnessHandle = GLES20.glGetUniformLocation(program, "uRoughness")
        metallicHandle = GLES20.glGetUniformLocation(program, "uMetallic")
        emissionColorHandle = GLES20.glGetUniformLocation(program, "uEmissionColor")
        emissionStrengthHandle = GLES20.glGetUniformLocation(program, "uEmissionStrength")
        cameraPositionHandle = GLES20.glGetUniformLocation(program, "uCameraPosition")
        ambientColorHandle = GLES20.glGetUniformLocation(program, "uAmbientColor")
        ambientStrengthHandle = GLES20.glGetUniformLocation(program, "uAmbientStrength")
        fogEnabledHandle = GLES20.glGetUniformLocation(program, "uFogEnabled")
        fogColorHandle = GLES20.glGetUniformLocation(program, "uFogColor")
        fogDensityHandle = GLES20.glGetUniformLocation(program, "uFogDensity")
        timeHandle = GLES20.glGetUniformLocation(program, "uTime")
        wobbleHandle = GLES20.glGetUniformLocation(program, "uVertexWobble")
        for (index in 0 until MAX_LIGHTS) {
            lightPositionHandles[index] = GLES20.glGetUniformLocation(program, "uLightPositionType" + index)
            lightDirectionTypeHandles[index] = GLES20.glGetUniformLocation(program, "uLightDirection" + index)
            lightColorIntensityHandles[index] = GLES20.glGetUniformLocation(program, "uLightColorIntensity" + index)
            lightParamsHandles[index] = GLES20.glGetUniformLocation(program, "uLightParams" + index)
        }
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
        GLES20.glEnableVertexAttribArray(normalHandle)
        GLES20.glEnableVertexAttribArray(uvHandle)

        val cameraX = cameraTargetX + (sin(yaw) * cos(pitch) * distance).toFloat()
        val cameraY = cameraTargetY + (sin(pitch) * distance).toFloat()
        val cameraZ = cameraTargetZ + (cos(yaw) * cos(pitch) * distance).toFloat()
        GLES20.glUniform3f(cameraPositionHandle, cameraX, cameraY, cameraZ)
        val ambient = parseMaterialTint(renderSettings.ambientColor)
        GLES20.glUniform3f(ambientColorHandle, ambient[0], ambient[1], ambient[2])
        GLES20.glUniform1f(ambientStrengthHandle, renderSettings.ambientStrength.coerceIn(0f, 1f))
        GLES20.glUniform1f(fogEnabledHandle, if (renderSettings.fogEnabled) 1f else 0f)
        val fog = parseMaterialTint(renderSettings.fogColor)
        GLES20.glUniform3f(fogColorHandle, fog[0], fog[1], fog[2])
        GLES20.glUniform1f(fogDensityHandle, renderSettings.fogDensity.coerceIn(0f, 0.25f))
        GLES20.glUniform1f(timeHandle, (System.nanoTime() / 1_000_000_000.0).toFloat())
        GLES20.glUniform1f(wobbleHandle, 0f)
        bindLights()

        gridBuffer.position(0)
        GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, gridBuffer)
        gridBuffer.position(3)
        GLES20.glVertexAttribPointer(colorHandle, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, gridBuffer)
        gridBuffer.position(6)
        GLES20.glVertexAttribPointer(normalHandle, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, gridBuffer)
        gridBuffer.position(9)
        GLES20.glVertexAttribPointer(uvHandle, 2, GLES20.GL_FLOAT, false, STRIDE_BYTES, gridBuffer)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(modelViewMatrix, 0, viewMatrix, 0, modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, projectionMatrix, 0, modelViewMatrix, 0)
        GLES20.glUniformMatrix4fv(matrixHandle, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(modelMatrixHandle, 1, false, modelMatrix, 0)
        GLES20.glUniform1f(selectedHandle, 0f)
        GLES20.glUniform3f(materialTintHandle, 1f, 1f, 1f)
        GLES20.glUniform1i(texturePresetHandle, 0)
        GLES20.glUniform1f(textureScaleHandle, 1f)
        GLES20.glUniform1f(textureStrengthHandle, 0f)
        GLES20.glUniform1i(shaderPresetHandle, SceneShaderPreset.UNLIT.ordinal)
        GLES20.glUniform1f(roughnessHandle, 1f)
        GLES20.glUniform1f(metallicHandle, 0f)
        GLES20.glUniform3f(emissionColorHandle, 1f, 1f, 1f)
        GLES20.glUniform1f(emissionStrengthHandle, 0f)
        GLES20.glUniform1f(wobbleHandle, 0f)
        GLES20.glDrawArrays(GLES20.GL_LINES, 0, gridVertexCount)

        val activeEditableIds = sceneObjects.filter { it.visible && it.editableMesh != null }.map { it.id }.toSet()
        editableMeshBuffers.keys.retainAll(activeEditableIds)
        sceneObjects.forEach { item ->
            if (!item.visible) return@forEach
            val editable = item.editableMesh
            val custom = editable?.let { mesh ->
                val cached = editableMeshBuffers[item.id]
                if (cached == null || cached.mesh != mesh) {
                    val data = buildEditableMesh(mesh)
                    val next = EditableMeshBuffer(mesh, createBuffer(data), data.size / FLOATS_PER_VERTEX)
                    editableMeshBuffers[item.id] = next
                    next
                } else cached
            }
            val buffer = custom?.buffer ?: meshBuffers[item.primitive] ?: return@forEach
            val vertexCount = custom?.vertexCount ?: (meshVertexCounts[item.primitive] ?: 0)
            item.renderInstances().forEach { instance ->
                buffer.position(0)
                GLES20.glVertexAttribPointer(
                    positionHandle, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer
                )
                buffer.position(3)
                GLES20.glVertexAttribPointer(
                    colorHandle, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer
                )
                buffer.position(6)
                GLES20.glVertexAttribPointer(
                    normalHandle, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer
                )
                buffer.position(9)
                GLES20.glVertexAttribPointer(
                    uvHandle, 2, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer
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
                GLES20.glUniformMatrix4fv(modelMatrixHandle, 1, false, modelMatrix, 0)
                GLES20.glUniform1f(
                    selectedHandle,
                    if (item.id == selectedObjectId) 1f else 0f
                )
                val tint = parseMaterialTint(item.materialColor)
                val emission = parseMaterialTint(item.emissionColor)
                GLES20.glUniform3f(materialTintHandle, tint[0], tint[1], tint[2])
                GLES20.glUniform1i(texturePresetHandle, item.texturePreset.ordinal)
                GLES20.glUniform1f(textureScaleHandle, item.textureScale.coerceIn(0.25f, 64f))
                GLES20.glUniform1f(textureStrengthHandle, item.textureStrength.coerceIn(0f, 1f))
                GLES20.glUniform1i(shaderPresetHandle, item.shaderPreset.ordinal)
                GLES20.glUniform1f(roughnessHandle, item.roughness.coerceIn(0.02f, 1f))
                GLES20.glUniform1f(metallicHandle, item.metallic.coerceIn(0f, 1f))
                GLES20.glUniform3f(emissionColorHandle, emission[0], emission[1], emission[2])
                GLES20.glUniform1f(emissionStrengthHandle, item.emissionStrength.coerceIn(0f, 12f))
                GLES20.glUniform1f(wobbleHandle, maxOf(item.vertexWobble, renderSettings.vertexWobble).coerceIn(0f, 0.25f))
                GLES20.glDrawArrays(
                    GLES20.GL_TRIANGLES,
                    0,
                    vertexCount
                )
            }
        }

        GLES20.glDisableVertexAttribArray(positionHandle)
        GLES20.glDisableVertexAttribArray(colorHandle)
        GLES20.glDisableVertexAttribArray(normalHandle)
        GLES20.glDisableVertexAttribArray(uvHandle)
    }

    private fun buildEditableMesh(mesh: EditableMesh): FloatArray {
        val data = ArrayList<Float>()
        val selected = mesh.selectedFaces.toSet()

        fun emit(vertex: MeshVertex, normal: MeshVertex, highlighted: Boolean) {
            data.add(vertex.x)
            data.add(vertex.y)
            data.add(vertex.z)
            val color = if (highlighted) floatArrayOf(1f, 0.72f, 0.28f) else floatArrayOf(0.88f, 0.90f, 0.96f)
            data.add(color[0])
            data.add(color[1])
            data.add(color[2])
            data.add(normal.x)
            data.add(normal.y)
            data.add(normal.z)
            val absoluteX = kotlin.math.abs(normal.x)
            val absoluteY = kotlin.math.abs(normal.y)
            val absoluteZ = kotlin.math.abs(normal.z)
            val uv = when {
                absoluteX >= absoluteY && absoluteX >= absoluteZ -> Pair((vertex.z + 1f) * 0.5f, (vertex.y + 1f) * 0.5f)
                absoluteY >= absoluteX && absoluteY >= absoluteZ -> Pair((vertex.x + 1f) * 0.5f, (vertex.z + 1f) * 0.5f)
                else -> Pair((vertex.x + 1f) * 0.5f, (vertex.y + 1f) * 0.5f)
            }
            data.add(uv.first)
            data.add(uv.second)
        }

        mesh.faces.forEachIndexed { faceIndex, face ->
            if (face.vertices.size < 3 || face.vertices.any { it !in mesh.vertices.indices }) return@forEachIndexed
            val first = mesh.vertices[face.vertices[0]]
            for (index in 1 until face.vertices.lastIndex) {
                val second = mesh.vertices[face.vertices[index]]
                val third = mesh.vertices[face.vertices[index + 1]]
                val ab = second.minus(first)
                val ac = third.minus(first)
                val normal = MeshVertex(
                    ab.y * ac.z - ab.z * ac.y,
                    ab.z * ac.x - ab.x * ac.z,
                    ab.x * ac.y - ab.y * ac.x
                ).normalized()
                val highlight = faceIndex in selected
                emit(first, normal, highlight)
                emit(second, normal, highlight)
                emit(third, normal, highlight)
            }
        }
        return data.toFloatArray()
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

    private fun bindLights() {
        val lights = sceneLights.filter { it.enabled }.take(previewLightCapacity)
        for (index in 0 until MAX_LIGHTS) {
            val light = lights.getOrNull(index)
            if (light == null) {
                GLES20.glUniform4f(lightPositionHandles[index], 0f, 0f, 0f, 0f)
                GLES20.glUniform4f(lightDirectionTypeHandles[index], 0f, -1f, 0f, 0f)
                GLES20.glUniform4f(lightColorIntensityHandles[index], 0f, 0f, 0f, 0f)
                GLES20.glUniform4f(lightParamsHandles[index], 1f, 1f, 0f, 0f)
            } else {
                val color = parseMaterialTint(light.color)
                val type = when (light.type) {
                    SceneLightType.DIRECTIONAL -> 0f
                    SceneLightType.POINT -> 1f
                    SceneLightType.SPOT -> 2f
                }
                GLES20.glUniform4f(lightPositionHandles[index], light.x, light.y, light.z, type)
                GLES20.glUniform4f(lightDirectionTypeHandles[index], light.directionX, light.directionY, light.directionZ, 0f)
                GLES20.glUniform4f(lightColorIntensityHandles[index], color[0], color[1], color[2], light.intensity.coerceIn(0f, 20f))
                GLES20.glUniform4f(
                    lightParamsHandles[index],
                    light.range.coerceIn(0.5f, 100f),
                    kotlin.math.cos(Math.toRadians(light.innerConeDegrees.toDouble())).toFloat(),
                    kotlin.math.cos(Math.toRadians(light.outerConeDegrees.toDouble())).toFloat(),
                    0f
                )
            }
        }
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

    private fun createProgram(vertexSource: String, fragmentSource: String): Int {
        var vertexShader = 0
        var fragmentShader = 0
        var shaderProgram = 0
        try {
            vertexShader = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource)
            fragmentShader = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
            shaderProgram = GLES20.glCreateProgram()
            check(shaderProgram != 0) { "OpenGL ES could not allocate a shader program." }
            GLES20.glAttachShader(shaderProgram, vertexShader)
            GLES20.glAttachShader(shaderProgram, fragmentShader)
            GLES20.glLinkProgram(shaderProgram)

            val linkStatus = IntArray(1)
            GLES20.glGetProgramiv(shaderProgram, GLES20.GL_LINK_STATUS, linkStatus, 0)
            if (linkStatus[0] != GLES20.GL_TRUE) {
                val details = GLES20.glGetProgramInfoLog(shaderProgram)
                throw IllegalStateException("Unable to link the 3D preview shader: $details")
            }
            return shaderProgram
        } catch (failure: RuntimeException) {
            if (shaderProgram != 0) GLES20.glDeleteProgram(shaderProgram)
            throw failure
        } finally {
            if (vertexShader != 0) GLES20.glDeleteShader(vertexShader)
            if (fragmentShader != 0) GLES20.glDeleteShader(fragmentShader)
        }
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
            data.add(0f)
            data.add(1f)
            data.add(0f)
            data.add(x / 4f)
            data.add(z / 4f)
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
            val normal = faceNormal(a, b, c)
            vertex(a, normal, uvFor(a, normal))
            vertex(b, normal, uvFor(b, normal))
            vertex(c, normal, uvFor(c, normal))
        }

        fun quad(a: FloatArray, b: FloatArray, c: FloatArray, d: FloatArray) {
            triangle(a, b, c)
            triangle(a, c, d)
        }

        private fun vertex(point: FloatArray, normal: FloatArray, uv: FloatArray) {
            data.add(point[0])
            data.add(point[1])
            data.add(point[2])
            data.add(color[0])
            data.add(color[1])
            data.add(color[2])
            data.add(normal[0])
            data.add(normal[1])
            data.add(normal[2])
            data.add(uv[0])
            data.add(uv[1])
        }

        private fun faceNormal(a: FloatArray, b: FloatArray, c: FloatArray): FloatArray {
            val abx = b[0] - a[0]; val aby = b[1] - a[1]; val abz = b[2] - a[2]
            val acx = c[0] - a[0]; val acy = c[1] - a[1]; val acz = c[2] - a[2]
            val nx = aby * acz - abz * acy
            val ny = abz * acx - abx * acz
            val nz = abx * acy - aby * acx
            val length = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
            return floatArrayOf(nx / length, ny / length, nz / length)
        }

        private fun uvFor(point: FloatArray, normal: FloatArray): FloatArray {
            val ax = kotlin.math.abs(normal[0])
            val ay = kotlin.math.abs(normal[1])
            val az = kotlin.math.abs(normal[2])
            return when {
                ax >= ay && ax >= az -> floatArrayOf((point[2] + 1f) * 0.5f, (point[1] + 1f) * 0.5f)
                ay >= ax && ay >= az -> floatArrayOf((point[0] + 1f) * 0.5f, (point[2] + 1f) * 0.5f)
                else -> floatArrayOf((point[0] + 1f) * 0.5f, (point[1] + 1f) * 0.5f)
            }
        }

        fun build(): FloatArray = data.toFloatArray()
    }

    companion object {
        private const val FLOATS_PER_VERTEX = 11
        private const val BYTES_PER_FLOAT = 4
        private const val MAX_LIGHTS = 4
        private const val STRIDE_BYTES = FLOATS_PER_VERTEX * BYTES_PER_FLOAT

        private fun point(x: Float, y: Float, z: Float) = floatArrayOf(x, y, z)

        private const val RENDER_LOG_TAG = "RenderplusGL"

        private fun fragmentShaderForLightCapacity(lightCapacity: Int): String {
            require(lightCapacity == 0 || lightCapacity == 2 || lightCapacity == 4)
            var shader = FRAGMENT_SHADER
            val omittedIndices = when (lightCapacity) {
                4 -> emptySet()
                2 -> setOf(2, 3)
                else -> setOf(0, 1, 2, 3)
            }
            if (omittedIndices.isNotEmpty()) {
                shader = shader.lineSequence()
                    .filterNot { line ->
                        omittedIndices.any { index ->
                            line.contains("uLightPositionType" + index) ||
                                line.contains("uLightDirection" + index) ||
                                line.contains("uLightColorIntensity" + index) ||
                                line.contains("uLightParams" + index)
                        }
                    }
                    .joinToString("\n")
            }

            if (lightCapacity == 0) {
                val functionStart = shader.indexOf("            vec3 lightContribution(")
                val functionEnd = shader.indexOf("            void main()", functionStart)
                if (functionStart >= 0 && functionEnd > functionStart) {
                    shader = shader.removeRange(functionStart, functionEnd)
                }
                val emptyLightingBlock = """
                    |                if (uShaderPreset != 1 && uShaderPreset != 3) {
                    |                }
                """.trimMargin()
                val compatibleLightingBlock = """
                    |                if (uShaderPreset != 1 && uShaderPreset != 3) {
                    |                    vec3 fixedLightDirection = normalize(vec3(-0.45, 0.82, 0.35));
                    |                    float diffuse = max(dot(normal, fixedLightDirection), 0.0);
                    |                    color += base * diffuse * 0.85;
                    |                }
                """.trimMargin()
                shader = shader.replace(emptyLightingBlock, compatibleLightingBlock)
            }
            return shader
        }

        private const val BASIC_VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            attribute vec3 aPosition;
            attribute vec3 aColor;
            attribute vec3 aNormal;
            attribute vec2 aUv;
            varying vec3 vColor;
            void main() {
                vec4 worldPosition = uModelMatrix * vec4(aPosition, 1.0);
                vec3 normalHint = abs(normalize(mat3(uModelMatrix) * aNormal));
                vColor = aColor + normalHint * 0.0001 + vec3(aUv, 0.0) * 0.0001;
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
            }
        """

        private const val BASIC_FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uMaterialTint;
            uniform float uSelected;
            varying vec3 vColor;
            void main() {
                vec3 color = vColor * uMaterialTint;
                color = mix(color, vec3(1.0, 0.78, 0.38), uSelected * 0.30);
                gl_FragColor = vec4(color, 1.0);
            }
        """

        private const val VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            uniform float uTime;
            uniform float uVertexWobble;
            uniform vec3 uCameraPosition;
            attribute vec3 aPosition;
            attribute vec3 aColor;
            attribute vec3 aNormal;
            attribute vec2 aUv;
            varying vec3 vColor;
            varying vec3 vNormal;
            varying vec3 vWorldPosition;
            varying vec2 vUv;
            varying float vFogDistance;
            void main() {
                vec3 localPosition = aPosition;
                localPosition.y += sin((aPosition.x + aPosition.z) * 8.0 + uTime * 3.0)
                    * uVertexWobble;
                vec4 worldPosition = uModelMatrix * vec4(localPosition, 1.0);
                gl_Position = uMvpMatrix * vec4(localPosition, 1.0);
                vWorldPosition = worldPosition.xyz;
                vNormal = normalize(mat3(uModelMatrix) * aNormal);
                vColor = aColor;
                vUv = aUv;
                vFogDistance = length(worldPosition.xyz - uCameraPosition);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform float uSelected;
            uniform vec3 uMaterialTint;
            uniform int uTexturePreset;
            uniform float uTextureScale;
            uniform float uTextureStrength;
            uniform int uShaderPreset;
            uniform float uRoughness;
            uniform float uMetallic;
            uniform vec3 uEmissionColor;
            uniform float uEmissionStrength;
            uniform vec3 uCameraPosition;
            uniform vec3 uAmbientColor;
            uniform float uAmbientStrength;
            uniform float uFogEnabled;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec4 uLightPositionType0;
            uniform vec4 uLightPositionType1;
            uniform vec4 uLightPositionType2;
            uniform vec4 uLightPositionType3;
            uniform vec4 uLightDirection0;
            uniform vec4 uLightDirection1;
            uniform vec4 uLightDirection2;
            uniform vec4 uLightDirection3;
            uniform vec4 uLightColorIntensity0;
            uniform vec4 uLightColorIntensity1;
            uniform vec4 uLightColorIntensity2;
            uniform vec4 uLightColorIntensity3;
            uniform vec4 uLightParams0;
            uniform vec4 uLightParams1;
            uniform vec4 uLightParams2;
            uniform vec4 uLightParams3;
            varying vec3 vColor;
            varying vec3 vNormal;
            varying vec3 vWorldPosition;
            varying vec2 vUv;
            varying float vFogDistance;

            float hash21(vec2 p) {
                p = fract(p * vec2(123.34, 456.21));
                p += dot(p, p + 45.32);
                return fract(p.x * p.y);
            }

            float valueNoise(vec2 p) {
                vec2 i = floor(p);
                vec2 f = fract(p);
                f = f * f * (3.0 - 2.0 * f);
                float a = hash21(i);
                float b = hash21(i + vec2(1.0, 0.0));
                float c = hash21(i + vec2(0.0, 1.0));
                float d = hash21(i + vec2(1.0, 1.0));
                return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
            }

            vec3 applyTexture(vec3 base, vec2 uv) {
                vec2 p = uv * uTextureScale;
                float pattern = 0.5;
                float mask = 0.0;
                if (uTexturePreset == 1) {
                    float checker = mod(floor(p.x) + floor(p.y), 2.0);
                    pattern = mix(0.20, 0.88, checker);
                    mask = 1.0;
                } else if (uTexturePreset == 2) {
                    vec2 brick = vec2(p.x + mod(floor(p.y), 2.0) * 0.5, p.y);
                    vec2 cell = fract(brick);
                    float mortar = step(cell.x, 0.055) + step(cell.y, 0.06);
                    pattern = mix(0.52, 0.96, hash21(floor(brick)));
                    mask = clamp(1.0 - mortar, 0.0, 1.0);
                } else if (uTexturePreset == 3) {
                    pattern = 0.48 + valueNoise(p * 2.7) * 0.60;
                    mask = 1.0;
                } else if (uTexturePreset == 4) {
                    float fleck = valueNoise(p * 11.0);
                    pattern = mix(0.24, 1.0, fleck);
                    mask = smoothstep(0.46, 0.86, fleck);
                } else if (uTexturePreset == 5) {
                    float grain = sin(p.y * 34.0 + valueNoise(p * 3.0) * 5.0) * 0.5 + 0.5;
                    pattern = mix(0.42, 0.98, grain);
                    mask = 1.0;
                } else if (uTexturePreset == 6) {
                    pattern = 0.58 + valueNoise(p * 5.5) * 0.42;
                    mask = 1.0;
                } else if (uTexturePreset == 7) {
                    float dirt = valueNoise(vec2(p.x * 2.0, p.y * 7.0));
                    pattern = mix(0.22, 0.94, dirt);
                    mask = 1.0 - smoothstep(0.52, 0.82, dirt);
                } else if (uTexturePreset == 8) {
                    float weave = step(0.5, fract(p.x * 9.0)) * step(0.5, fract(p.y * 9.0));
                    pattern = mix(0.55, 0.94, weave);
                    mask = 1.0;
                }
                float factor = mix(1.0, pattern, uTextureStrength * mask);
                return base * factor;
            }

            vec3 lightContribution(
                vec4 positionType,
                vec4 direction,
                vec4 colorIntensity,
                vec4 params,
                vec3 normal,
                vec3 viewDirection,
                vec3 baseColor
            ) {
                if (colorIntensity.w <= 0.0) return vec3(0.0);
                vec3 lightDirection;
                float attenuation = 1.0;
                if (positionType.w < 0.5) {
                    lightDirection = normalize(-direction.xyz);
                } else {
                    vec3 delta = positionType.xyz - vWorldPosition;
                    float distanceToLight = length(delta);
                    lightDirection = delta / max(distanceToLight, 0.0001);
                    attenuation = 1.0 / (1.0 + 0.055 * distanceToLight + 0.018 * distanceToLight * distanceToLight);
                    attenuation *= 1.0 - smoothstep(params.x * 0.72, params.x, distanceToLight);
                    if (positionType.w > 1.5) {
                        float cone = dot(normalize(-lightDirection), normalize(direction.xyz));
                        attenuation *= smoothstep(params.z, params.y, cone);
                    }
                }
                float diffuse = max(dot(normal, lightDirection), 0.0);
                vec3 halfVector = normalize(lightDirection + viewDirection);
                float shininess = mix(96.0, 5.0, clamp(uRoughness, 0.0, 1.0));
                float specular = pow(max(dot(normal, halfVector), 0.0), shininess);
                vec3 specularColor = mix(vec3(0.04), baseColor, uMetallic);
                return (baseColor * diffuse + specularColor * specular * (1.0 - uRoughness * 0.72))
                    * colorIntensity.rgb * colorIntensity.w * attenuation;
            }

            void main() {
                vec3 base = applyTexture(vColor * uMaterialTint, vUv);
                vec3 normal = normalize(vNormal);
                vec3 viewDirection = normalize(uCameraPosition - vWorldPosition);
                vec3 color = base * uAmbientColor * uAmbientStrength;

                if (uShaderPreset != 1 && uShaderPreset != 3) {
                    color += lightContribution(uLightPositionType0, uLightDirection0, uLightColorIntensity0, uLightParams0, normal, viewDirection, base);
                    color += lightContribution(uLightPositionType1, uLightDirection1, uLightColorIntensity1, uLightParams1, normal, viewDirection, base);
                    color += lightContribution(uLightPositionType2, uLightDirection2, uLightColorIntensity2, uLightParams2, normal, viewDirection, base);
                    color += lightContribution(uLightPositionType3, uLightDirection3, uLightColorIntensity3, uLightParams3, normal, viewDirection, base);
                }
                if (uShaderPreset == 1) {
                    color = base;
                } else if (uShaderPreset == 2) {
                    float luminance = dot(color, vec3(0.2126, 0.7152, 0.0722));
                    float band = luminance < 0.28 ? 0.38 : (luminance < 0.68 ? 0.72 : 1.12);
                    color = base * band;
                } else if (uShaderPreset == 3) {
                    color = base;
                } else if (uShaderPreset == 4) {
                    vec2 pixel = mod(floor(gl_FragCoord.xy), 2.0);
                    float threshold = (pixel.x + pixel.y * 2.0) * 0.22;
                    color = floor(clamp(color + threshold / 4.0, 0.0, 1.0) * 5.0) / 5.0;
                } else if (uShaderPreset == 5) {
                    float rim = pow(1.0 - max(dot(normal, viewDirection), 0.0), 2.5);
                    color += rim * vec3(0.34, 0.48, 0.95);
                }
                color += uEmissionColor * uEmissionStrength;
                vec3 highlight = vec3(1.0, 0.78, 0.38);
                color = mix(color, highlight, uSelected * 0.30);
                float fogAmount = uFogEnabled * (1.0 - exp(-vFogDistance * uFogDensity));
                color = mix(color, uFogColor, clamp(fogAmount, 0.0, 1.0));
                gl_FragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
            }
        """
    }
}
