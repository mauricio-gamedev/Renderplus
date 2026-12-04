package io.astromg01.renderplus.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.astromg01.renderplus.rendering.RenderplusGLSurfaceView
import io.astromg01.renderplus.scene.AnimationClip
import io.astromg01.renderplus.scene.AnimationPreset
import io.astromg01.renderplus.scene.PrimitiveType
import io.astromg01.renderplus.scene.SceneDocument
import io.astromg01.renderplus.scene.SceneMaterialPreset
import io.astromg01.renderplus.scene.SceneObject
import io.astromg01.renderplus.scene.SceneRepository
import io.astromg01.renderplus.scene.SceneResourcePreset
import io.astromg01.renderplus.scene.addResourcePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val StudioBackground = Color(0xFF0B0D12)
private val StudioPanel = Color(0xFF141A25)
private val StudioBorder = Color(0xFF293346)
private val StudioAccent = Color(0xFF8B9BFF)
private val StudioMuted = Color(0xFF929BAE)
private val StudioText = Color(0xFFE9ECF4)

@Composable
fun RenderplusStudioScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val repository = remember(context) { SceneRepository(context) }
    var scene by remember { mutableStateOf(repository.load()) }
    var selectedObjectId by remember { mutableStateOf(scene.objects.firstOrNull()?.id) }
    var clipId by remember { mutableStateOf(scene.animations.firstOrNull()?.id) }
    var playhead by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Ready") }
    var preview by remember { mutableStateOf<RenderplusGLSurfaceView?>(null) }
    var showQuickBuild by remember { mutableStateOf(false) }
    var showRenameObject by remember { mutableStateOf(false) }
    var renameText by remember { mutableStateOf("") }
    var userScale by remember { mutableFloatStateOf(1f) }
    var undoHistory by remember { mutableStateOf<List<SceneDocument>>(emptyList()) }
    var redoHistory by remember { mutableStateOf<List<SceneDocument>>(emptyList()) }
    var transformGestureActive by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun commitScene(next: SceneDocument) {
        if (next != scene) {
            undoHistory = (undoHistory + scene).takeLast(40)
            redoHistory = emptyList()
            transformGestureActive = false
            scene = next
        }
    }

    fun updateTransform(next: SceneDocument) {
        if (next != scene) {
            if (!transformGestureActive) {
                undoHistory = (undoHistory + scene).takeLast(40)
                redoHistory = emptyList()
                transformGestureActive = true
            }
            scene = next
        }
    }

    fun undoScene() {
        val previous = undoHistory.lastOrNull() ?: return
        redoHistory = (redoHistory + scene).takeLast(40)
        undoHistory = undoHistory.dropLast(1)
        transformGestureActive = false
        scene = previous
        if (selectedObjectId != null && previous.objects.none { it.id == selectedObjectId }) {
            selectedObjectId = previous.objects.firstOrNull()?.id
        }
        status = "Undo"
    }

    fun redoScene() {
        val next = redoHistory.lastOrNull() ?: return
        undoHistory = (undoHistory + scene).takeLast(40)
        redoHistory = redoHistory.dropLast(1)
        transformGestureActive = false
        scene = next
        if (selectedObjectId != null && next.objects.none { it.id == selectedObjectId }) {
            selectedObjectId = next.objects.firstOrNull()?.id
        }
        status = "Redo"
    }

    val selectedObject = scene.objects.firstOrNull { it.id == selectedObjectId }
    val activeClip = scene.animations.firstOrNull { it.id == clipId }
        ?: scene.animations.firstOrNull()
    val animatedObjects = remember(scene.objects, activeClip, playhead) {
        scene.animatedObjects(activeClip?.id, playhead)
    }

    LaunchedEffect(isPlaying, activeClip?.id, activeClip?.framesPerSecond, activeClip?.endFrame, activeClip?.loop) {
        val clip = activeClip
        if (isPlaying && clip != null) {
            while (isActive) {
                delay((1000L / clip.framesPerSecond.coerceAtLeast(1)).coerceAtLeast(16L))
                if (playhead >= clip.endFrame) {
                    if (clip.loop) {
                        playhead = clip.startFrame
                    } else {
                        playhead = clip.endFrame
                        isPlaying = false
                    }
                } else {
                    playhead += 1
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner, preview) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> preview?.onResume()
                Lifecycle.Event.ON_PAUSE -> preview?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            preview?.onPause()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val automaticScale = minOf(maxWidth / 860.dp, maxHeight / 470.dp).coerceIn(0.78f, 1f)
        val uiScale = (automaticScale * userScale).coerceIn(0.78f, 1.12f)
        val dockWidth = (maxWidth * 0.22f).coerceIn(158.dp, 220.dp)
        val shelfWidth = 56.dp * uiScale
        val timelineHeight = (if (maxHeight < 430.dp) 86.dp else 98.dp) * uiScale

        Column(modifier = Modifier.fillMaxSize()) {
            StudioTopBar(
                sceneName = scene.name,
                status = status,
                selectedObject = selectedObject,
                uiScale = uiScale,
                onScaleDown = { userScale = (userScale - 0.05f).coerceAtLeast(0.88f) },
                onScaleUp = { userScale = (userScale + 0.05f).coerceAtMost(1.18f) },
                onFocus = {
                    preview?.focusObject(selectedObject)
                    status = selectedObject?.let { "Focused: ${it.name}" } ?: "Nothing selected"
                },
                onResetView = {
                    preview?.resetCamera()
                    status = "View reset"
                },
                onReload = {
                    scope.launch {
                        status = "Loading project…"
                        val loaded = withContext(Dispatchers.IO) { repository.load() }
                        scene = loaded
                        undoHistory = emptyList()
                        redoHistory = emptyList()
                        transformGestureActive = false
                        selectedObjectId = loaded.objects.firstOrNull()?.id
                        clipId = loaded.animations.firstOrNull()?.id
                        playhead = 0
                        isPlaying = false
                        status = "Project loaded"
                    }
                },
                onSave = {
                    scope.launch {
                        isPlaying = false
                        status = "Saving…"
                        val snapshot = scene
                        val result = withContext(Dispatchers.IO) { repository.save(snapshot) }
                        status = result.fold(
                            onSuccess = { "Project saved" },
                            onFailure = { "Save failed: ${it.message ?: "unknown error"}" }
                        )
                    }
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 5.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                StudioToolShelf(
                    modifier = Modifier.width(shelfWidth).fillMaxHeight(),
                    uiScale = uiScale,
                    undoEnabled = undoHistory.isNotEmpty(),
                    redoEnabled = redoHistory.isNotEmpty(),
                    onUndo = { undoScene() },
                    onRedo = { redoScene() },
                    onAdd = { type ->
                        val updated = scene.addPrimitive(type)
                        commitScene(updated)
                        selectedObjectId = updated.objects.lastOrNull()?.id
                        status = "${type.displayName} added"
                    },
                    onQuickBuild = { showQuickBuild = true },
                    onResetView = {
                        preview?.resetCamera()
                        status = "View reset"
                    }
                )

                Surface(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    color = StudioPanel,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StudioBorder)
                ) {
                    Box {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { viewContext ->
                                RenderplusGLSurfaceView(viewContext).also { view ->
                                    preview = view
                                    view.onObjectTapped = { tappedId ->
                                        selectedObjectId = tappedId
                                        status = scene.objects.firstOrNull { it.id == tappedId }
                                            ?.let { "${it.name} selected" } ?: "Selection cleared"
                                    }
                                    view.updateScene(animatedObjects, selectedObjectId)
                                }
                            },
                            update = { view ->
                                view.onObjectTapped = { tappedId ->
                                    selectedObjectId = tappedId
                                    status = scene.objects.firstOrNull { it.id == tappedId }
                                        ?.let { "${it.name} selected" } ?: "Selection cleared"
                                }
                                view.updateScene(animatedObjects, selectedObjectId)
                            }
                        )
                        ViewportLabel(
                            text = "3D SCENE",
                            modifier = Modifier.align(Alignment.TopStart).padding(7.dp)
                        )
                        ViewportLabel(
                            text = "ORBIT  •  PINCH ZOOM  •  TWO-FINGER PAN",
                            modifier = Modifier.align(Alignment.BottomStart).padding(7.dp),
                            subdued = true
                        )
                        if (scene.objects.isEmpty()) {
                            Text(
                                "Add an object or generate a Quick Build kit",
                                modifier = Modifier.align(Alignment.Center),
                                color = StudioMuted,
                                fontSize = (10f * uiScale).sp
                            )
                        }
                    }
                }

                StudioSceneDock(
                    modifier = Modifier.width(dockWidth).fillMaxHeight(),
                    uiScale = uiScale,
                    objects = scene.objects,
                    selectedObjectId = selectedObjectId,
                    selectedObject = selectedObject,
                    onSelect = { item ->
                        selectedObjectId = item.id
                        preview?.focusObject(item)
                        status = "${item.name} selected"
                    },
                    onToggleVisibility = { item ->
                        commitScene(scene.toggleVisibility(item.id))
                        status = if (item.visible) "${item.name} hidden" else "${item.name} shown"
                    },
                    onTransform = { updated ->
                        val id = selectedObjectId
                        if (id != null) updateTransform(scene.updateObject(id) { updated })
                    },
                    onTransformFinished = { transformGestureActive = false },
                    onMaterialColor = { color ->
                        selectedObjectId?.let { id ->
                            commitScene(scene.updateObject(id) { it.copy(materialColor = color) })
                            status = "Material updated"
                        }
                    },
                    onRename = {
                        renameText = selectedObject?.name.orEmpty()
                        showRenameObject = selectedObject != null
                    },
                    onDuplicate = {
                        selectedObjectId?.let { id ->
                            commitScene(scene.duplicateObject(id))
                            selectedObjectId = scene.objects.lastOrNull()?.id
                            status = "Object duplicated"
                        }
                    },
                    onResetTransform = {
                        selectedObjectId?.let { id ->
                            commitScene(scene.updateObject(id) {
                                it.copy(
                                    x = 0f, y = 0f, z = 0f,
                                    scale = 1f, scaleX = 1f, scaleY = 1f, scaleZ = 1f,
                                    rotationX = 0f, rotationY = 0f, rotationZ = 0f
                                )
                            })
                            status = "Transform reset"
                        }
                    },
                    onDelete = {
                        selectedObjectId?.let { id ->
                            commitScene(scene.removeObject(id))
                            selectedObjectId = scene.objects.firstOrNull()?.id
                            status = "Object deleted"
                        }
                    }
                )
            }

            AnimationTimelinePanel(
                modifier = Modifier.fillMaxWidth().height(timelineHeight).padding(horizontal = 5.dp),
                clip = activeClip,
                selectedObject = selectedObject,
                playhead = playhead,
                isPlaying = isPlaying,
                uiScale = uiScale,
                onPlayPause = { isPlaying = !isPlaying },
                onSeek = { frame ->
                    playhead = frame
                    if (isPlaying) isPlaying = false
                },
                onNewTake = {
                    commitScene(scene.addAnimationClip())
                    clipId = scene.animations.lastOrNull()?.id
                    playhead = 0
                    isPlaying = false
                    status = "New animation take created"
                },
                onAddKeyframe = {
                    val target = selectedObject
                    val clip = activeClip
                    if (target != null && clip != null) {
                        commitScene(scene.addKeyframe(clip.id, target.id, playhead))
                        status = "Keyframe added at ${playhead}"
                    }
                },
                onRemoveKeyframe = {
                    val target = selectedObject
                    val clip = activeClip
                    if (target != null && clip != null) {
                        commitScene(scene.removeKeyframe(clip.id, target.id, playhead))
                        status = "Keyframe removed at ${playhead}"
                    }
                },
                onApplyPreset = { preset ->
                    val target = selectedObject
                    val clip = activeClip
                    if (target != null && clip != null) {
                        commitScene(scene.applyAnimationPreset(clip.id, target.id, preset))
                        playhead = 0
                        isPlaying = false
                        status = "${preset.title} applied to ${target.name}"
                    }
                }
            )

            StudioStatusBar(
                objectCount = scene.objects.size,
                selectedName = selectedObject?.name ?: "Nothing selected",
                clipName = activeClip?.name ?: "No take",
                frame = playhead,
                status = status,
                uiScale = uiScale
            )
        }

        if (showRenameObject) {
            AlertDialog(
                onDismissRequest = { showRenameObject = false },
                title = { Text("Rename object", color = StudioText) },
                text = {
                    OutlinedTextField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        singleLine = true,
                        label = { Text("Object name") }
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        selectedObjectId?.let { id ->
                            val next = scene.renameObject(id, renameText)
                            commitScene(next)
                            status = "Object renamed"
                        }
                        showRenameObject = false
                    }) { Text("Rename", color = StudioAccent) }
                },
                dismissButton = {
                    TextButton(onClick = { showRenameObject = false }) {
                        Text("Cancel", color = StudioMuted)
                    }
                },
                containerColor = StudioPanel
            )
        }

        if (showQuickBuild) {
            AlertDialog(
                onDismissRequest = { showQuickBuild = false },
                title = { Text("Quick Build", color = StudioText) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            "Generate an editable PSX-style blockout from scene objects.",
                            color = StudioMuted,
                            fontSize = 12.sp
                        )
                        SceneResourcePreset.values().forEach { preset ->
                            Surface(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    commitScene(scene.addResourcePreset(preset))
                                    selectedObjectId = scene.objects.lastOrNull()?.id
                                    showQuickBuild = false
                                    status = "${preset.title} generated"
                                },
                                color = Color(0xFF1B2230),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, StudioBorder)
                            ) {
                                Column(modifier = Modifier.padding(9.dp)) {
                                    Text(preset.title, color = StudioText, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text(preset.description, color = StudioMuted, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showQuickBuild = false }) {
                        Text("Close", color = StudioAccent)
                    }
                },
                containerColor = StudioPanel
            )
        }
    }
}

@Composable
private fun StudioTopBar(
    sceneName: String,
    status: String,
    selectedObject: SceneObject?,
    uiScale: Float,
    onScaleDown: () -> Unit,
    onScaleUp: () -> Unit,
    onFocus: () -> Unit,
    onResetView: () -> Unit,
    onReload: () -> Unit,
    onSave: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(42.dp * uiScale),
        color = Color(0xFF11151D),
        border = BorderStroke(1.dp, Color(0xFF222B39))
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                modifier = Modifier.size(27.dp * uiScale),
                color = StudioAccent,
                shape = RoundedCornerShape(6.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("R", color = Color(0xFF11152D), fontSize = (16f * uiScale).sp, fontWeight = FontWeight.Black)
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text(
                    "RENDERPLUS  /  ${sceneName.uppercase(Locale.ROOT)}",
                    color = StudioText,
                    fontSize = (9.5f * uiScale).sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(status, color = StudioMuted, fontSize = (8.5f * uiScale).sp, maxLines = 1)
            }
            TinyAction("A−", onScaleDown, uiScale)
            TinyAction("A+", onScaleUp, uiScale)
            TinyAction("FOCUS", onFocus, uiScale, enabled = selectedObject != null)
            TinyAction("VIEW", onResetView, uiScale)
            TinyAction("LOAD", onReload, uiScale)
            TinyAction("SAVE", onSave, uiScale, filled = true)
        }
    }
}

@Composable
private fun TinyAction(
    label: String,
    onClick: () -> Unit,
    uiScale: Float,
    enabled: Boolean = true,
    filled: Boolean = false
) {
    if (filled) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.height(29.dp * uiScale),
            contentPadding = PaddingValues(horizontal = 7.dp * uiScale, vertical = 0.dp),
            shape = RoundedCornerShape(6.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = StudioAccent,
                contentColor = Color(0xFF10142A),
                disabledContainerColor = Color(0xFF293044),
                disabledContentColor = StudioMuted
            )
        ) {
            Text(label, fontSize = (8f * uiScale).sp, fontWeight = FontWeight.Bold)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.height(29.dp * uiScale),
            contentPadding = PaddingValues(horizontal = 6.dp * uiScale, vertical = 0.dp),
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(1.dp, StudioBorder)
        ) {
            Text(label, color = if (enabled) StudioText else StudioMuted, fontSize = (7.5f * uiScale).sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun StudioToolShelf(
    modifier: Modifier,
    uiScale: Float,
    undoEnabled: Boolean,
    redoEnabled: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onAdd: (PrimitiveType) -> Unit,
    onQuickBuild: () -> Unit,
    onResetView: () -> Unit
) {
    Surface(
        modifier = modifier,
        color = StudioPanel,
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(1.dp, StudioBorder)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("ADD", color = StudioMuted, fontSize = (8f * uiScale).sp, fontWeight = FontWeight.Bold)
            PrimitiveType.values().forEach { type ->
                val symbol = when (type) {
                    PrimitiveType.CUBE -> "□"
                    PrimitiveType.SPHERE -> "○"
                    PrimitiveType.CYLINDER -> "▯"
                    PrimitiveType.PLANE -> "▱"
                    PrimitiveType.CONE -> "△"
                    PrimitiveType.TORUS -> "◎"
                    PrimitiveType.ICOSPHERE -> "⬡"
                }
                ShelfTool(symbol, type.displayName.uppercase(Locale.ROOT), uiScale, onClick = { onAdd(type) })
            }
            Spacer(modifier = Modifier.height(2.dp))
            ShelfTool("✦", "QUICK", uiScale, onClick = onQuickBuild, accent = true)
            ShelfTool("⌂", "VIEW", uiScale, onClick = onResetView)
            ShelfTool("↶", "UNDO", uiScale, onClick = onUndo, enabled = undoEnabled)
            ShelfTool("↷", "REDO", uiScale, onClick = onRedo, enabled = redoEnabled)
        }
    }
}

@Composable
private fun ShelfTool(
    symbol: String,
    label: String,
    uiScale: Float,
    onClick: () -> Unit,
    accent: Boolean = false,
    enabled: Boolean = true
) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(40.dp * uiScale).clickable(enabled = enabled, onClick = onClick),
        color = if (accent) Color(0xFF28344B) else if (enabled) Color(0xFF1B2230) else Color(0xFF111722),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, if (accent) Color(0xFF53658A) else Color(0xFF2B3547))
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(symbol, color = if (accent) Color(0xFF8EDBD2) else if (enabled) StudioAccent else StudioMuted, fontSize = (15f * uiScale).sp, lineHeight = (16f * uiScale).sp)
            Text(label, color = if (enabled) StudioText else StudioMuted, fontSize = (8f * uiScale).sp, lineHeight = (9f * uiScale).sp, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun StudioSceneDock(
    modifier: Modifier,
    uiScale: Float,
    objects: List<SceneObject>,
    selectedObjectId: String?,
    selectedObject: SceneObject?,
    onSelect: (SceneObject) -> Unit,
    onToggleVisibility: (SceneObject) -> Unit,
    onTransform: (SceneObject) -> Unit,
    onTransformFinished: () -> Unit,
    onMaterialColor: (String) -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onResetTransform: () -> Unit,
    onDelete: () -> Unit
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth().weight(0.38f),
            color = StudioPanel,
            shape = RoundedCornerShape(9.dp),
            border = BorderStroke(1.dp, StudioBorder)
        ) {
            Column(modifier = Modifier.padding(6.dp)) {
                DockTitle("OUTLINER", "${objects.size}", uiScale)
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    objects.forEach { item ->
                        val selected = item.id == selectedObjectId
                        Surface(
                            modifier = Modifier.fillMaxWidth().height(25.dp * uiScale),
                            color = if (selected) Color(0xFF303B59) else Color.Transparent,
                            shape = RoundedCornerShape(5.dp),
                            border = if (selected) BorderStroke(1.dp, Color(0xFF7F91D5)) else null
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("◆", color = StudioAccent, fontSize = (8f * uiScale).sp)
                                Text(
                                    item.name,
                                    modifier = Modifier.weight(1f).clickable { onSelect(item) }.padding(start = 4.dp),
                                    color = if (item.visible) StudioText else StudioMuted,
                                    fontSize = (8f * uiScale).sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    if (item.visible) "●" else "○",
                                    modifier = Modifier.clickable { onToggleVisibility(item) }.padding(horizontal = 2.dp),
                                    color = if (item.visible) Color(0xFF8EDBD2) else StudioMuted,
                                    fontSize = (8f * uiScale).sp
                                )
                            }
                        }
                    }
                    if (objects.isEmpty()) Text("Empty scene", color = StudioMuted, fontSize = 9.sp)
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth().weight(0.62f),
            color = StudioPanel,
            shape = RoundedCornerShape(9.dp),
            border = BorderStroke(1.dp, StudioBorder)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                DockTitle("TRANSFORM", selectedObject?.name ?: "—", uiScale)
                if (selectedObject != null) {
                    StudioTransformSlider("X", selectedObject.x, -15f..15f, uiScale, onTransformFinished) { onTransform(selectedObject.copy(x = it)) }
                    StudioTransformSlider("Y", selectedObject.y, -15f..15f, uiScale, onTransformFinished) { onTransform(selectedObject.copy(y = it)) }
                    StudioTransformSlider("Z", selectedObject.z, -15f..15f, uiScale, onTransformFinished) { onTransform(selectedObject.copy(z = it)) }
                    StudioTransformSlider("ROT X", selectedObject.rotationX, -360f..360f, uiScale, onTransformFinished) { onTransform(selectedObject.copy(rotationX = it)) }
                    StudioTransformSlider("ROT Y", selectedObject.rotationY, -360f..360f, uiScale, onTransformFinished) { onTransform(selectedObject.copy(rotationY = it)) }
                    StudioTransformSlider("ROT Z", selectedObject.rotationZ, -360f..360f, uiScale, onTransformFinished) { onTransform(selectedObject.copy(rotationZ = it)) }
                    StudioTransformSlider("SIZE", selectedObject.scale, 0.05f..4f, uiScale, onTransformFinished) { onTransform(selectedObject.copy(scale = it)) }
                    StudioTransformSlider("SCALE X", selectedObject.scaleX, 0.1f..4f, uiScale, onTransformFinished) { onTransform(selectedObject.copy(scaleX = it)) }
                    StudioTransformSlider("SCALE Y", selectedObject.scaleY, 0.1f..4f, uiScale, onTransformFinished) { onTransform(selectedObject.copy(scaleY = it)) }
                    StudioTransformSlider("SCALE Z", selectedObject.scaleZ, 0.1f..4f, uiScale, onTransformFinished) { onTransform(selectedObject.copy(scaleZ = it)) }
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                        TinyAction("DUP", onDuplicate, uiScale)
                        TinyAction("NAME", onRename, uiScale)
                        TinyAction("RESET", onResetTransform, uiScale)
                        TinyAction("DEL", onDelete, uiScale)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    DockTitle("MATERIAL", "PSX PALETTE", uiScale)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        SceneMaterialPreset.values().forEach { preset ->
                            Column(
                                modifier = Modifier.width(34.dp * uiScale).clickable {
                                    onMaterialColor(preset.hex)
                                },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    modifier = Modifier.size(21.dp * uiScale),
                                    color = colorFromHex(preset.hex),
                                    shape = RoundedCornerShape(5.dp),
                                    border = BorderStroke(
                                        if (selectedObject.materialColor.equals(preset.hex, ignoreCase = true)) 2.dp else 1.dp,
                                        if (selectedObject.materialColor.equals(preset.hex, ignoreCase = true)) StudioAccent else StudioBorder
                                    )
                                ) {}
                                Text(
                                    preset.title.uppercase(Locale.ROOT),
                                    color = StudioMuted,
                                    fontSize = (5.5f * uiScale).sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                } else {
                    Text("Select an object to edit transforms.", color = StudioMuted, fontSize = (8f * uiScale).sp)
                }
            }
        }
    }
}

@Composable
private fun DockTitle(title: String, detail: String, uiScale: Float) {
    Row(
        modifier = Modifier.fillMaxWidth().height(20.dp * uiScale),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, modifier = Modifier.weight(1f), color = StudioMuted, fontSize = (7.5f * uiScale).sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(detail, color = Color(0xFF8EDBD2), fontSize = (7.5f * uiScale).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StudioTransformSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    uiScale: Float,
    onValueChangeFinished: () -> Unit = {},
    onValueChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(25.dp * uiScale),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.width(36.dp * uiScale), color = StudioMuted, fontSize = (7f * uiScale).sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Slider(
            value = value.coerceIn(range),
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = range,
            modifier = Modifier.weight(1f).height(23.dp * uiScale)
        )
        Text(
            String.format(Locale.US, "%.1f", value),
            modifier = Modifier.width(27.dp * uiScale),
            color = StudioText,
            fontSize = (7f * uiScale).sp,
            maxLines = 1
        )
    }
}

@Composable
private fun AnimationTimelinePanel(
    modifier: Modifier,
    clip: AnimationClip?,
    selectedObject: SceneObject?,
    playhead: Int,
    isPlaying: Boolean,
    uiScale: Float,
    onPlayPause: () -> Unit,
    onSeek: (Int) -> Unit,
    onNewTake: () -> Unit,
    onAddKeyframe: () -> Unit,
    onRemoveKeyframe: () -> Unit,
    onApplyPreset: (AnimationPreset) -> Unit
) {
    Surface(
        modifier = modifier,
        color = StudioPanel,
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(1.dp, StudioBorder)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 7.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(26.dp * uiScale),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("TIMELINE", color = Color(0xFF8EDBD2), fontSize = (8f * uiScale).sp, fontWeight = FontWeight.Bold)
                Text(
                    clip?.name ?: "No take",
                    modifier = Modifier.weight(1f),
                    color = StudioText,
                    fontSize = (8f * uiScale).sp,
                    maxLines = 1
                )
                TinyAction("NEW TAKE", onNewTake, uiScale)
                TinyAction(if (isPlaying) "PAUSE" else "PLAY", onPlayPause, uiScale, enabled = clip != null, filled = true)
                TinyAction("KEY +", onAddKeyframe, uiScale, enabled = selectedObject != null && clip != null)
                TinyAction("KEY −", onRemoveKeyframe, uiScale, enabled = selectedObject != null && clip != null)
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(24.dp * uiScale),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    "F ${playhead.toString().padStart(3, '0')} / ${clip?.endFrame ?: 0}",
                    color = StudioText,
                    fontSize = (8f * uiScale).sp,
                    fontWeight = FontWeight.Bold
                )
                Slider(
                    value = playhead.toFloat().coerceIn(
                        (clip?.startFrame ?: 0).toFloat(),
                        (clip?.endFrame ?: 120).toFloat()
                    ),
                    onValueChange = { onSeek(it.toInt()) },
                    valueRange = (clip?.startFrame ?: 0).toFloat()..(clip?.endFrame ?: 120).toFloat().coerceAtLeast(1f),
                    modifier = Modifier.weight(1f).height(22.dp * uiScale),
                    enabled = clip != null
                )
                val count = clip?.keyframes?.count { it.objectId == selectedObject?.id } ?: 0
                Text("${count} KEYS", color = StudioMuted, fontSize = (7.5f * uiScale).sp)
            }
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f).horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AnimationPreset.values().forEach { preset ->
                    OutlinedButton(
                        onClick = { onApplyPreset(preset) },
                        enabled = selectedObject != null && clip != null,
                        modifier = Modifier.height(24.dp * uiScale),
                        contentPadding = PaddingValues(horizontal = 7.dp * uiScale, vertical = 0.dp),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, StudioBorder)
                    ) {
                        Text(preset.title, color = StudioText, fontSize = (7.5f * uiScale).sp, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun ViewportLabel(text: String, modifier: Modifier = Modifier, subdued: Boolean = false) {
    Surface(
        modifier = modifier,
        color = Color(0xCC111722),
        shape = RoundedCornerShape(5.dp),
        border = BorderStroke(1.dp, Color(0x332F3B50))
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            color = if (subdued) StudioMuted else Color(0xFFB8C2D6),
            fontSize = 7.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

private fun colorFromHex(value: String): Color {
    val packed = value.removePrefix("#").toLongOrNull(16) ?: 0xFFFFFFL
    val rgb = (packed and 0xFFFFFFL).toInt()
    return Color(
        red = ((rgb shr 16) and 0xFF) / 255f,
        green = ((rgb shr 8) and 0xFF) / 255f,
        blue = (rgb and 0xFF) / 255f,
        alpha = 1f
    )
}

@Composable
private fun StudioStatusBar(
    objectCount: Int,
    selectedName: String,
    clipName: String,
    frame: Int,
    status: String,
    uiScale: Float
) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(24.dp * uiScale),
        color = Color(0xFF11151D),
        border = BorderStroke(1.dp, Color(0xFF222B39))
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("SCENE", color = Color(0xFF8EDBD2), fontSize = (8f * uiScale).sp, fontWeight = FontWeight.Bold)
            Text("  •  ${objectCount} OBJECTS", color = StudioMuted, fontSize = (8f * uiScale).sp)
            Text(
                "  •  ${selectedName}  •  ${clipName}  •  F${frame}",
                modifier = Modifier.weight(1f),
                color = StudioMuted,
                fontSize = (8f * uiScale).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(status.uppercase(Locale.ROOT), color = Color(0xFF78869D), fontSize = (7f * uiScale).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
