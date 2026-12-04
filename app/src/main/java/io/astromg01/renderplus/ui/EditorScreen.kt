package io.astromg01.renderplus.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EditorBackground)
    ) {
        TopEditorBar(
            sceneName = scene.name,
            status = status,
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
                .padding(start = 8.dp, end = 8.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToolShelf(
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
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, PanelBorder)
            ) {
                Box {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { viewContext ->
                            RenderplusGLSurfaceView(viewContext).also {
                                preview = it
                                it.updateScene(scene.objects, selectedObjectId)
                            }
                        },
                        update = { it.updateScene(scene.objects, selectedObjectId) }
                    )

                    ViewportTag(
                        text = "3D VIEWPORT",
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    )

                    ViewportTag(
                        text = "1 FINGER ORBIT  •  2 FINGER PAN / ZOOM",
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp),
                        subdued = true
                    )

                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(9.dp)
                            .clickable {
                                preview?.resetCamera()
                                status = "View reset"
                            },
                        color = Color(0xDD111722),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFF344056))
                    ) {
                        Text(
                            text = "RESET VIEW",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            color = Color(0xFF8EDBD2),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (scene.objects.isEmpty()) {
                        Text(
                            text = "Add an object from the left toolbar to start",
                            modifier = Modifier.align(Alignment.Center),
                            color = MutedText,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            RightEditorDock(
                modifier = Modifier
                    .width(248.dp)
                    .fillMaxHeight(),
                objects = scene.objects,
                selectedObjectId = selectedObjectId,
                selectedObject = selectedObject,
                onSelect = { item ->
                    selectedObjectId = item.id
                    status = "${item.name} selected"
                },
                onTransform = { updated ->
                    val id = selectedObjectId
                    if (id != null) {
                        scene = scene.updateObject(id) { updated }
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

@Composable
private fun TopEditorBar(
    sceneName: String,
    status: String,
    onSave: () -> Unit,
    onReload: () -> Unit,
    onResetView: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        color = Color(0xFF11151D),
        border = BorderStroke(1.dp, Color(0xFF222B39))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Surface(
                modifier = Modifier.size(30.dp),
                color = Accent,
                shape = RoundedCornerShape(8.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("R", color = Color(0xFF11152D), fontSize = 18.sp, fontWeight = FontWeight.Black)
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text(
                    text = "RENDERPLUS  /  ${sceneName.uppercase(Locale.ROOT)}",
                    color = PrimaryText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = status,
                    color = MutedText,
                    fontSize = 9.sp,
                    maxLines = 1
                )
            }

            Text(
                text = "OBJECT MODE",
                color = Color(0xFF8EDBD2),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )

            OutlinedButton(
                onClick = onResetView,
                modifier = Modifier.height(34.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, PanelBorder)
            ) {
                Text("VIEW", color = PrimaryText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onReload,
                modifier = Modifier.height(34.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, PanelBorder)
            ) {
                Text("RELOAD", color = PrimaryText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = onSave,
                modifier = Modifier.height(34.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Accent,
                    contentColor = Color(0xFF10142A)
                )
            ) {
                Text("SAVE", fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ToolShelf(
    onAdd: (PrimitiveType) -> Unit,
    onResetView: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(70.dp)
            .fillMaxHeight(),
        color = PanelBackground,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, PanelBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                text = "ADD",
                color = MutedText,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            ShelfAction(symbol = "□", label = "Cube", onClick = { onAdd(PrimitiveType.CUBE) })
            ShelfAction(symbol = "○", label = "Sphere", onClick = { onAdd(PrimitiveType.SPHERE) })
            ShelfAction(symbol = "▯", label = "Cylinder", onClick = { onAdd(PrimitiveType.CYLINDER) })

            Spacer(modifier = Modifier.weight(1f))

            ShelfAction(symbol = "⌂", label = "Reset", onClick = onResetView, accent = true)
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
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clickable(onClick = onClick),
        color = if (accent) Color(0xFF28344B) else Color(0xFF1B2230),
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(1.dp, if (accent) Color(0xFF53658A) else Color(0xFF2B3547))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = symbol,
                color = if (accent) Color(0xFF8EDBD2) else Accent,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = label,
                color = PrimaryText,
                fontSize = 9.sp,
                maxLines = 1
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
    onTransform: (SceneObject) -> Unit,
    onDelete: () -> Unit
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp),
            color = PanelBackground,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, PanelBorder)
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                DockHeader(title = "OUTLINER", detail = "${objects.size}")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    objects.forEach { item ->
                        val selected = item.id == selectedObjectId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(29.dp)
                                .clickable { onSelect(item) },
                            color = if (selected) Color(0xFF303B59) else Color.Transparent,
                            shape = RoundedCornerShape(6.dp),
                            border = if (selected) BorderStroke(1.dp, Color(0xFF7F91D5)) else null
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when (item.primitive) {
                                        PrimitiveType.CUBE -> "□"
                                        PrimitiveType.SPHERE -> "○"
                                        PrimitiveType.CYLINDER -> "▯"
                                    },
                                    color = Accent,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = item.name,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = 7.dp),
                                    color = PrimaryText,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (selected) {
                                    Text("●", color = Color(0xFF8EDBD2), fontSize = 7.sp)
                                }
                            }
                        }
                    }
                    if (objects.isEmpty()) {
                        Text("Scene is empty", color = MutedText, fontSize = 10.sp)
                    }
                }
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            color = PanelBackground,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, PanelBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                DockHeader(
                    title = "PROPERTIES",
                    detail = selectedObject?.name?.uppercase(Locale.ROOT) ?: "—"
                )

                if (selectedObject != null) {
                    TransformSlider("X", selectedObject.x, -10f..10f) {
                        onTransform(selectedObject.copy(x = it))
                    }
                    TransformSlider("Y", selectedObject.y, -10f..10f) {
                        onTransform(selectedObject.copy(y = it))
                    }
                    TransformSlider("Z", selectedObject.z, -10f..10f) {
                        onTransform(selectedObject.copy(z = it))
                    }
                    TransformSlider("SIZE", selectedObject.scale, 0.25f..3f) {
                        onTransform(selectedObject.copy(scale = it))
                    }
                    TransformSlider("ROT Y", selectedObject.rotationY, -180f..180f) {
                        onTransform(selectedObject.copy(rotationY = it))
                    }

                    OutlinedButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .padding(top = 2.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFF6A414D))
                    ) {
                        Text("DELETE SELECTED", color = Color(0xFFE59A9A), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Text(
                        text = "Select an object in the Outliner to edit its transform.",
                        color = MutedText,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun DockHeader(title: String, detail: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(23.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            color = MutedText,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp
        )
        Text(
            text = detail,
            color = Color(0xFF8EDBD2),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TransformSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.width(42.dp),
            color = MutedText,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
        Slider(
            value = value.coerceIn(range),
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier
                .weight(1f)
                .height(30.dp)
        )
        Text(
            text = String.format(Locale.US, "%.1f", value),
            modifier = Modifier.width(34.dp),
            color = PrimaryText,
            fontSize = 9.sp
        )
    }
}

@Composable
private fun ViewportTag(
    text: String,
    modifier: Modifier = Modifier,
    subdued: Boolean = false
) {
    Surface(
        modifier = modifier,
        color = Color(0xCC111722),
        shape = RoundedCornerShape(7.dp),
        border = BorderStroke(1.dp, Color(0x332F3B50))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            color = if (subdued) MutedText else Color(0xFFB8C2D6),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp
        )
    }
}

@Composable
private fun EditorStatusBar(
    objectCount: Int,
    selectedName: String,
    status: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(23.dp),
        color = Color(0xFF11151D),
        border = BorderStroke(1.dp, Color(0xFF222B39))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("SCENE", color = Color(0xFF8EDBD2), fontSize = 8.sp, fontWeight = FontWeight.Bold)
            Text("  •  $objectCount OBJECTS", color = MutedText, fontSize = 8.sp)
            Text(
                text = "  •  $selectedName",
                modifier = Modifier.weight(1f),
                color = MutedText,
                fontSize = 8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(status.uppercase(Locale.ROOT), color = Color(0xFF78869D), fontSize = 8.sp, maxLines = 1)
        }
    }
}
