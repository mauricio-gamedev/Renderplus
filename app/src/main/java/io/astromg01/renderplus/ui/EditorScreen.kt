package io.astromg01.renderplus.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import io.astromg01.renderplus.scene.PrimitiveType
import io.astromg01.renderplus.scene.SceneDocument
import io.astromg01.renderplus.scene.SceneObject
import io.astromg01.renderplus.scene.SceneRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val EditorBackground = Color(0xFF0B0D12)
private val PanelBackground = Color(0xFF141A25)
private val PanelBorder = Color(0xFF293346)
private val Accent = Color(0xFF8B9BFF)
private val MutedText = Color(0xFF929BAE)
private val PrimaryText = Color(0xFFE9ECF4)

@Composable
fun EditorScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val repository = remember(context) { SceneRepository(context) }
    var scene by remember { mutableStateOf(repository.load()) }
    var selectedObjectId by remember { mutableStateOf(scene.objects.firstOrNull()?.id) }
    var status by remember { mutableStateOf("Ready") }
    var preview by remember { mutableStateOf<RenderplusGLSurfaceView?>(null) }
    val scope = rememberCoroutineScope()
    val selectedObject = scene.objects.firstOrNull { it.id == selectedObjectId }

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
            .background(EditorBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val dockWidth = (maxWidth * 0.25f).coerceIn(190.dp, 226.dp)
        Column(modifier = Modifier.fillMaxSize()) {
            TopEditorBar(
                sceneName = scene.name,
                status = status,
                selectedObject = selectedObject,
                onFocus = {
                    preview?.focusObject(selectedObject)
                    status = selectedObject?.let { "Focused on ${it.name}" } ?: "Nothing selected"
                },
                onSave = {
                    scope.launch {
                        status = "Saving…"
                        val snapshot = scene
                        val result = withContext(Dispatchers.IO) { repository.save(snapshot) }
                        status = result.fold(
                            onSuccess = { "Saved on this device" },
                            onFailure = { "Save failed: ${it.message ?: "unknown error"}" }
                        )
                    }
                },
                onReload = {
                    scope.launch {
                        status = "Loading…"
                        val loaded = withContext(Dispatchers.IO) { repository.load() }
                        scene = loaded
                        selectedObjectId = loaded.objects.firstOrNull()?.id
                        status = "Project reloaded"
                    }
                },
                onResetView = {
                    preview?.resetCamera()
                    status = "View reset"
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ToolShelf(
                    modifier = Modifier
                        .width(66.dp)
                        .fillMaxHeight(),
                    onAdd = { type ->
                        val updated = scene.addPrimitive(type)
                        scene = updated
                        selectedObjectId = updated.objects.lastOrNull()?.id
                        status = "${type.displayName} added"
                    },
                    onResetView = {
                        preview?.resetCamera()
                        status = "View reset"
                    }
                )

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    color = PanelBackground,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, PanelBorder)
                ) {
                    Box {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { viewContext ->
                                RenderplusGLSurfaceView(viewContext).also {
                                    preview = it
                                    it.onObjectTapped = { tappedId ->
                                        selectedObjectId = tappedId
                                        val tapped = scene.objects.firstOrNull { item -> item.id == tappedId }
                                        status = tapped?.let { item -> "${item.name} selected" } ?: "Selection cleared"
                                    }
                                    it.updateScene(scene.objects, selectedObjectId)
                                }
                            },
                            update = { view ->
                                view.onObjectTapped = { tappedId ->
                                    selectedObjectId = tappedId
                                    val tapped = scene.objects.firstOrNull { item -> item.id == tappedId }
                                    status = tapped?.let { item -> "${item.name} selected" } ?: "Selection cleared"
                                }
                                view.updateScene(scene.objects, selectedObjectId)
                            }
                        )

                        ViewportTag(
                            text = "3D VIEWPORT",
                            modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                        )

                        ViewportTag(
                            text = "DRAG ORBIT  •  PINCH ZOOM  •  TWO FINGERS PAN",
                            modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                            subdued = true
                        )

                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .clickable {
                                    preview?.resetCamera()
                                    status = "View reset"
                                },
                            color = Color(0xDD111722),
                            shape = RoundedCornerShape(7.dp),
                            border = BorderStroke(1.dp, Color(0xFF344056))
                        ) {
                            Text(
                                "RESET",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                color = Color(0xFF8EDBD2),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (scene.objects.isEmpty()) {
                            Text(
                                "Choose an object from the left shelf to start",
                                modifier = Modifier.align(Alignment.Center),
                                color = MutedText,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                RightEditorDock(
                    modifier = Modifier
                        .width(dockWidth)
                        .fillMaxHeight(),
                    objects = scene.objects,
                    selectedObjectId = selectedObjectId,
                    selectedObject = selectedObject,
                    onSelect = { item ->
                        selectedObjectId = item.id
                        preview?.focusObject(item)
                        status = "${item.name} selected"
                    },
                    onToggleVisibility = { item ->
                        scene = scene.toggleVisibility(item.id)
                        status = if (item.visible) "${item.name} hidden" else "${item.name} shown"
                    },
                    onTransform = { updated ->
                        val id = selectedObjectId
                        if (id != null) scene = scene.updateObject(id) { updated }
                    },
                    onDuplicate = {
                        val id = selectedObjectId
                        if (id != null) {
                            val updated = scene.duplicateObject(id)
                            scene = updated
                            selectedObjectId = updated.objects.lastOrNull()?.id
                            status = "Object duplicated"
                        }
                    },
                    onResetTransform = {
                        val id = selectedObjectId
                        if (id != null) {
                            scene = scene.updateObject(id) {
                                it.copy(
                                    x = 0f, y = 0f, z = 0f,
                                    scale = 1f, scaleX = 1f, scaleY = 1f, scaleZ = 1f,
                                    rotationX = 0f, rotationY = 0f, rotationZ = 0f
                                )
                            }
                            status = "Transform reset"
                        }
                    },
                    onDelete = {
                        val id = selectedObjectId
                        if (id != null) {
                            scene = scene.removeObject(id)
                            selectedObjectId = scene.objects.firstOrNull()?.id
                            status = "Object deleted"
                        }
                    }
                )
            }

            EditorStatusBar(
                objectCount = scene.objects.size,
                selectedName = selectedObject?.name ?: "Nothing selected",
                status = status
            )
        }
    }
}

@Composable
private fun TopEditorBar(
    sceneName: String,
    status: String,
    selectedObject: SceneObject?,
    onFocus: () -> Unit,
    onSave: () -> Unit,
    onReload: () -> Unit,
    onResetView: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(44.dp),
        color = Color(0xFF11151D),
        border = BorderStroke(1.dp, Color(0xFF222B39))
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                modifier = Modifier.size(28.dp),
                color = Accent,
                shape = RoundedCornerShape(7.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("R", color = Color(0xFF11152D), fontSize = 17.sp, fontWeight = FontWeight.Black)
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text(
                    text = "RENDERPLUS  /  ${sceneName.uppercase(Locale.ROOT)}",
                    color = PrimaryText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(status, color = MutedText, fontSize = 8.sp, maxLines = 1)
            }

            Text(
                text = "OBJECT MODE",
                color = Color(0xFF8EDBD2),
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )

            CompactToolbarButton("FOCUS", onFocus, enabled = selectedObject != null)
            CompactToolbarButton("VIEW", onResetView)
            CompactToolbarButton("LOAD", onReload)
            CompactToolbarButton("SAVE", onSave, filled = true)
        }
    }
}

@Composable
private fun CompactToolbarButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    filled: Boolean = false
) {
    if (filled) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.height(31.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
            shape = RoundedCornerShape(7.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Accent,
                contentColor = Color(0xFF10142A),
                disabledContainerColor = Color(0xFF293044),
                disabledContentColor = MutedText
            )
        ) {
            Text(label, fontSize = 8.sp, fontWeight = FontWeight.Bold)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.height(31.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            shape = RoundedCornerShape(7.dp),
            border = BorderStroke(1.dp, PanelBorder)
        ) {
            Text(label, color = if (enabled) PrimaryText else MutedText, fontSize = 8.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ToolShelf(
    modifier: Modifier,
    onAdd: (PrimitiveType) -> Unit,
    onResetView: () -> Unit
) {
    Surface(
        modifier = modifier,
        color = PanelBackground,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, PanelBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 5.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text("CREATE", color = MutedText, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            PrimitiveType.values().forEach { type ->
                ShelfAction(
                    symbol = when (type) {
                        PrimitiveType.CUBE -> "□"
                        PrimitiveType.SPHERE -> "○"
                        PrimitiveType.CYLINDER -> "▯"
                        PrimitiveType.PLANE -> "▱"
                        PrimitiveType.CONE -> "△"
                        PrimitiveType.TORUS -> "◎"
                        PrimitiveType.ICOSPHERE -> "⬡"
                        PrimitiveType.PYRAMID -> "△"
                        PrimitiveType.OCTAHEDRON -> "◇"
                        PrimitiveType.CAPSULE -> "▱"
                    },
                    label = type.displayName.uppercase(Locale.ROOT),
                    onClick = { onAdd(type) }
                )
            }
            Spacer(modifier = Modifier.height(5.dp))
            ShelfAction(symbol = "⌂", label = "RESET", onClick = onResetView, accent = true)
        }
    }
}

@Composable
private fun ShelfAction(
    symbol: String,
    label: String,
    onClick: () -> Unit,
    accent: Boolean = false
) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(49.dp).clickable(onClick = onClick),
        color = if (accent) Color(0xFF28344B) else Color(0xFF1B2230),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (accent) Color(0xFF53658A) else Color(0xFF2B3547))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                symbol,
                color = if (accent) Color(0xFF8EDBD2) else Accent,
                fontSize = 16.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                label,
                color = PrimaryText,
                fontSize = 7.sp,
                lineHeight = 8.sp,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun RightEditorDock(
    modifier: Modifier,
    objects: List<SceneObject>,
    selectedObjectId: String?,
    selectedObject: SceneObject?,
    onSelect: (SceneObject) -> Unit,
    onToggleVisibility: (SceneObject) -> Unit,
    onTransform: (SceneObject) -> Unit,
    onDuplicate: () -> Unit,
    onResetTransform: () -> Unit,
    onDelete: () -> Unit
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth().weight(0.32f, fill = false),
            color = PanelBackground,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, PanelBorder)
        ) {
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                DockHeader("OUTLINER", "${objects.size}")
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    objects.forEach { item ->
                        val selected = item.id == selectedObjectId
                        Surface(
                            modifier = Modifier.fillMaxWidth().height(27.dp),
                            color = if (selected) Color(0xFF303B59) else Color.Transparent,
                            shape = RoundedCornerShape(6.dp),
                            border = if (selected) BorderStroke(1.dp, Color(0xFF7F91D5)) else null
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    when (item.primitive) {
                                        PrimitiveType.CUBE -> "□"
                                        PrimitiveType.SPHERE -> "○"
                                        PrimitiveType.CYLINDER -> "▯"
                                        PrimitiveType.PLANE -> "▱"
                                        PrimitiveType.CONE -> "△"
                                        PrimitiveType.TORUS -> "◎"
                                        PrimitiveType.ICOSPHERE -> "⬡"
                                        PrimitiveType.PYRAMID -> "△"
                                        PrimitiveType.OCTAHEDRON -> "◇"
                                        PrimitiveType.CAPSULE -> "▱"
                                    },
                                    color = Accent,
                                    fontSize = 11.sp
                                )
                                Text(
                                    item.name,
                                    modifier = Modifier.weight(1f).clickable { onSelect(item) }.padding(start = 4.dp),
                                    color = if (item.visible) PrimaryText else MutedText,
                                    fontSize = 8.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    if (item.visible) "◉" else "○",
                                    modifier = Modifier.clickable { onToggleVisibility(item) }.padding(horizontal = 3.dp, vertical = 4.dp),
                                    color = if (item.visible) Color(0xFF8EDBD2) else MutedText,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                    if (objects.isEmpty()) Text("Scene is empty", color = MutedText, fontSize = 9.sp)
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            color = PanelBackground,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, PanelBorder)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                DockHeader("PROPERTIES", selectedObject?.name?.uppercase(Locale.ROOT) ?: "—")
                if (selectedObject != null) {
                    TransformSlider("POS X", selectedObject.x, -10f..10f) { onTransform(selectedObject.copy(x = it)) }
                    TransformSlider("POS Y", selectedObject.y, -10f..10f) { onTransform(selectedObject.copy(y = it)) }
                    TransformSlider("POS Z", selectedObject.z, -10f..10f) { onTransform(selectedObject.copy(z = it)) }
                    PropertyDivider()
                    TransformSlider("ROT X", selectedObject.rotationX, -180f..180f) { onTransform(selectedObject.copy(rotationX = it)) }
                    TransformSlider("ROT Y", selectedObject.rotationY, -180f..180f) { onTransform(selectedObject.copy(rotationY = it)) }
                    TransformSlider("ROT Z", selectedObject.rotationZ, -180f..180f) { onTransform(selectedObject.copy(rotationZ = it)) }
                    PropertyDivider()
                    TransformSlider("SIZE", selectedObject.scale, 0.1f..4f) { onTransform(selectedObject.copy(scale = it)) }
                    TransformSlider("SCALE X", selectedObject.scaleX, 0.1f..3f) { onTransform(selectedObject.copy(scaleX = it)) }
                    TransformSlider("SCALE Y", selectedObject.scaleY, 0.1f..3f) { onTransform(selectedObject.copy(scaleY = it)) }
                    TransformSlider("SCALE Z", selectedObject.scaleZ, 0.1f..3f) { onTransform(selectedObject.copy(scaleZ = it)) }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                        DockActionButton("DUPLICATE", onDuplicate, modifier = Modifier.weight(1f))
                        DockActionButton("RESET", onResetTransform, modifier = Modifier.weight(1f))
                    }
                    DockActionButton("DELETE OBJECT", onDelete, danger = true)
                } else {
                    Text("Tap an object in the viewport or Outliner.", color = MutedText, fontSize = 9.sp)
                }
            }
        }
    }
}

@Composable
private fun DockHeader(title: String, detail: String) {
    Row(
        modifier = Modifier.fillMaxWidth().height(21.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            modifier = Modifier.weight(1f),
            color = MutedText,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            maxLines = 1
        )
        Text(detail, color = Color(0xFF8EDBD2), fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun PropertyDivider() {
    Spacer(
        modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF293346)).padding(vertical = 2.dp)
    )
}

@Composable
private fun TransformSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(29.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            modifier = Modifier.width(43.dp),
            color = MutedText,
            fontSize = 7.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Slider(
            value = value.coerceIn(range),
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.weight(1f).height(27.dp)
        )
        Text(
            String.format(Locale.US, "%.1f", value),
            modifier = Modifier.width(28.dp),
            color = PrimaryText,
            fontSize = 7.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun DockActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    danger: Boolean = false
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(31.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
        shape = RoundedCornerShape(7.dp),
        border = BorderStroke(1.dp, if (danger) Color(0xFF6A414D) else PanelBorder)
    ) {
        Text(
            label,
            color = if (danger) Color(0xFFE59A9A) else PrimaryText,
            fontSize = 7.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun ViewportTag(text: String, modifier: Modifier = Modifier, subdued: Boolean = false) {
    Surface(
        modifier = modifier,
        color = Color(0xCC111722),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, Color(0x332F3B50))
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            color = if (subdued) MutedText else Color(0xFFB8C2D6),
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.3.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun EditorStatusBar(objectCount: Int, selectedName: String, status: String) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(20.dp),
        color = Color(0xFF11151D),
        border = BorderStroke(1.dp, Color(0xFF222B39))
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("SCENE", color = Color(0xFF8EDBD2), fontSize = 7.sp, fontWeight = FontWeight.Bold)
            Text("  •  $objectCount OBJECTS", color = MutedText, fontSize = 7.sp)
            Text(
                "  •  $selectedName",
                modifier = Modifier.weight(1f),
                color = MutedText,
                fontSize = 7.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(status.uppercase(Locale.ROOT), color = Color(0xFF78869D), fontSize = 7.sp, maxLines = 1)
        }
    }
}
