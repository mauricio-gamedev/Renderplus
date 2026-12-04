package io.astromg01.renderplus.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import io.astromg01.renderplus.scene.SceneDocument
import io.astromg01.renderplus.scene.SceneRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun EditorScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val repository = remember(context) { SceneRepository(context) }
    var scene by remember { mutableStateOf(repository.load()) }
    var status by remember { mutableStateOf("Ready to create") }
    var preview by remember { mutableStateOf<RenderplusGLSurfaceView?>(null) }
    val scope = rememberCoroutineScope()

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
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                text = scene.objects.size.toString() + " OBJECTS",
                color = Color(0xFF8EDBD2),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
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
                            it.updateScene(scene.objects)
                        }
                    },
                    update = { it.updateScene(scene.objects) }
                )

                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    color = Color(0xCC111722),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "3D VIEWPORT  •  PERSPECTIVE",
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
                        .padding(12.dp),
                    color = Color(0xCC111722),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Drag controls coming next",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        color = Color(0xFF929BAE),
                        fontSize = 10.sp
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    scene = scene.addCube()
                    status = "Added a cube"
                },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF8B9BFF),
                    contentColor = Color(0xFF10142A)
                )
            ) {
                Text("+  ADD CUBE", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }

            OutlinedButton(
                onClick = {
                    scope.launch {
                        status = "Saving project…"
                        val result = withContext(Dispatchers.IO) {
                            repository.save(scene)
                        }
                        status = result.fold(
                            onSuccess = { "Saved to app storage" },
                            onFailure = { "Save failed: " + (it.message ?: "unknown error") }
                        )
                    }
                },
                modifier = Modifier.width(112.dp).height(48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFF3B465B))
            ) {
                Text("SAVE", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF141821),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Color(0xFF252D3B))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SCENE OBJECTS",
                        color = Color(0xFFA8B0C0),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "Local project",
                        color = Color(0xFF778297),
                        fontSize = 10.sp
                    )
                }
                Text(
                    text = if (scene.objects.isEmpty()) "No objects yet" else
                        scene.objects.joinToString("   •   ") { it.name },
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun Header() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(34.dp),
            color = Color(0xFF8B9BFF),
            shape = RoundedCornerShape(10.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "R",
                    color = Color(0xFF10142A),
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Renderplus",
                color = Color(0xFFE9ECF4),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "3D CREATIVE STUDIO",
                color = Color(0xFF7F8BA1),
                fontSize = 9.sp,
                letterSpacing = 1.1.sp
            )
        }
        Text(
            text = "PREVIEW 0.1",
            color = Color(0xFF8EDBD2),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
