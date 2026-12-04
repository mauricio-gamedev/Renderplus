package io.astromg01.renderplus.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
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

@Composable
fun EditorScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val repository = remember(context) { SceneRepository(context) }
    var scene by remember { mutableStateOf(repository.load()) }
    var selectedObjectId by remember { mutableStateOf(scene.objects.firstOrNull()?.id) }
    var status by remember { mutableStateOf("Ready to create") }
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
            .background(Color(0xFF0B0D12))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Header()

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = scene.name,
                    color = Color(0xFFE9ECF4),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = status,
                    color = Color(0xFF929BAE),
                    fontSize = 11.sp
                )
            }
            Text(
                text = "${scene.objects.size} OBJECTS",
                color = Color(0xFF8EDBD2),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .height(180.dp),
            color = Color(0xFF141A25),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, Color(0xFF283243))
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

                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    color = Color(0xCC111722),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "3D VIEWPORT",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        color = Color(0xFFB8C2D6),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp
                    )
                }

                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp),
                    color = Color(0xCC111722),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Drag to orbit  •  Pinch to zoom",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        color = Color(0xFF929BAE),
                        fontSize = 10.sp
                    )
                }

                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clickable { preview?.resetCamera() },
                    color = Color(0xCC111722),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "RESET",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        color = Color(0xFF8EDBD2),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionLabel("ADD OBJECT")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PrimitiveType.values().forEach { type ->
                    Button(
                        onClick = {
                            val updated = scene.addPrimitive(type)
                            scene = updated
                            selectedObjectId = updated.objects.lastOrNull()?.id
                            status = "${type.displayName} added"
                        },
                        modifier = Modifier.weight(1f).height(42.dp),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (type == PrimitiveType.CUBE) Color(0xFF8B9BFF) else Color(0xFF202A3A),
                            contentColor = if (type == PrimitiveType.CUBE) Color(0xFF10142A) else Color(0xFFE9ECF4)
                        )
                    ) {
                        Text(type.displayName.uppercase(), fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            SectionLabel("SCENE OBJECTS")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                scene.objects.forEach { item ->
                    val isSelected = item.id == selectedObjectId
                    Surface(
                        modifier = Modifier.clickable {
                            selectedObjectId = item.id
                            status = "${item.name} selected"
                        },
                        shape = RoundedCornerShape(9.dp),
                        color = if (isSelected) Color(0xFF303B59) else Color(0xFF171D28),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) Color(0xFF8B9BFF) else Color(0xFF2B3444)
                        )
                    ) {
                        Text(
                            text = item.name,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            color = if (isSelected) Color(0xFFE9ECF4) else Color(0xFFA8B0C0),
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
                if (scene.objects.isEmpty()) {
                    Text("Add an object to begin", color = Color(0xFF929BAE), fontSize = 11.sp)
                }
            }
        }

        if (selectedObject != null) {
            TransformPanel(
                item = selectedObject,
                onChange = { updated ->
                    scene = scene.updateObject(selectedObject.id) { updated }
                },
                onDelete = {
                    scene = scene.removeObject(selectedObject.id)
                    selectedObjectId = scene.objects.firstOrNull()?.id
                    status = "Object removed"
                }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    scope.launch {
                        status = "Saving project…"
                        val snapshot = scene
                        val result = withContext(Dispatchers.IO) {
                            repository.save(snapshot)
                        }
                        status = result.fold(
                            onSuccess = { "Project saved on this device" },
                            onFailure = { "Save failed: ${it.message ?: "unknown error"}" }
                        )
                    }
                },
                modifier = Modifier.weight(1f).height(44.dp),
                shape = RoundedCornerShape(11.dp),
                border = BorderStroke(1.dp, Color(0xFF3B465B))
            ) {
                Text("SAVE PROJECT", fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }

            OutlinedButton(
                onClick = {
                    scene = repository.load()
                    selectedObjectId = scene.objects.firstOrNull()?.id
                    status = "Project reloaded"
                },
                modifier = Modifier.weight(1f).height(44.dp),
                shape = RoundedCornerShape(11.dp),
                border = BorderStroke(1.dp, Color(0xFF3B465B))
            ) {
                Text("RELOAD", fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun TransformPanel(
    item: SceneObject,
    onChange: (SceneObject) -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF141821),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color(0xFF252D3B))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TRANSFORM  •  ${item.name}",
                        color = Color(0xFFA8B0C0),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp
                    )
                    Text(
                        text = "Select a control and adjust the value",
                        color = Color(0xFF778297),
                        fontSize = 9.sp
                    )
                }
                Text(
                    text = "DELETE",
                    modifier = Modifier
                        .clickable(onClick = onDelete)
                        .padding(8.dp),
                    color = Color(0xFFE59A9A),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            TransformSlider("X", item.x, -4f..4f) { onChange(item.copy(x = it)) }
            TransformSlider("Y", item.y, -4f..4f) { onChange(item.copy(y = it)) }
            TransformSlider("Z", item.z, -4f..4f) { onChange(item.copy(z = it)) }
            TransformSlider("SIZE", item.scale, 0.25f..3f) { onChange(item.copy(scale = it)) }
            TransformSlider("ROT Y", item.rotationY, -180f..180f) { onChange(item.copy(rotationY = it)) }
        }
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
        modifier = Modifier.fillMaxWidth().height(27.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.width(47.dp),
            color = Color(0xFF929BAE),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
        Slider(
            value = value.coerceIn(range),
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = String.format(Locale.US, "%.1f", value),
            modifier = Modifier.width(38.dp),
            color = Color(0xFFE9ECF4),
            fontSize = 9.sp
        )
    }
}

@Composable
private fun SectionLabel(label: String) {
    Text(
        text = label,
        color = Color(0xFF778297),
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.9.sp
    )
}

@Composable
private fun Header() {
    Row(
        modifier = Modifier.fillMaxWidth().height(42.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(32.dp),
            color = Color(0xFF8B9BFF),
            shape = RoundedCornerShape(9.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "R",
                    color = Color(0xFF10142A),
                    fontWeight = FontWeight.Black,
                    fontSize = 19.sp
                )
            }
        }
        Spacer(modifier = Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Renderplus",
                color = Color(0xFFE9ECF4),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "3D CREATIVE STUDIO",
                color = Color(0xFF7F8BA1),
                fontSize = 8.sp,
                letterSpacing = 1.1.sp
            )
        }
        Text(
            text = "EDITOR 0.2",
            color = Color(0xFF8EDBD2),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
