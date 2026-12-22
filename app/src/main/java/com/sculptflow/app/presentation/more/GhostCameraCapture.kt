package com.sculptflow.app.presentation.more

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.platform.ProgressPhotoStorage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

/**
 * Full-screen camera for progress photos. Her last photo shows faintly over the viewfinder so she
 * can line up the same pose, distance and angle. The guide's strength is adjustable, a 3 or 10
 * second timer helps when the phone is propped up, and nothing is saved until she taps "Use photo".
 *
 * Front-camera photos are saved the way the preview looked (like a mirror), so the next guide
 * lines up with what she sees.
 */
@Composable
fun GhostCameraCapture(
    dateIso: String,
    ghostPhotoUri: String?,
    onCaptured: (savedUri: String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnClickOutside = false
        )
    ) {
        GhostCameraContent(dateIso, ghostPhotoUri, onCaptured, onDismiss)
    }
}

private fun Context.hasCameraPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

@Composable
private fun GhostCameraContent(
    dateIso: String,
    ghostPhotoUri: String?,
    onCaptured: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val accent = LocalSplitAccent.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var hasPermission by remember { mutableStateOf(context.hasCameraPermission()) }
    var askedOnce by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
        askedOnce = true
    }
    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    var useFront by remember { mutableStateOf(false) }
    var ghostAlpha by remember { mutableFloatStateOf(0.35f) }
    var showGhost by remember { mutableStateOf(ghostPhotoUri != null) }
    var timerSeconds by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableIntStateOf(0) }
    var capturing by remember { mutableStateOf(false) }
    var captured by remember { mutableStateOf<File?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    val imageCapture = remember(useFront) {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    // Bind the camera while this screen shows and a photo isn't being reviewed.
    DisposableEffect(hasPermission, useFront, captured == null) {
        if (!hasPermission || captured != null) return@DisposableEffect onDispose { }
        val providerFuture = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        providerFuture.addListener({
            runCatching {
                val p = providerFuture.get()
                provider = p
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                val selector = if (useFront) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                p.unbindAll()
                p.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                errorText = null
            }.onFailure {
                errorText = "The camera couldn't start. Close other camera apps and try again."
            }
        }, ContextCompat.getMainExecutor(context))
        onDispose { runCatching { provider?.unbindAll() } }
    }

    fun takePicture() {
        if (capturing) return
        capturing = true
        val file = ProgressPhotoStorage.newPhotoFile(context, dateIso)
        val metadata = ImageCapture.Metadata().apply { isReversedHorizontal = useFront }
        val options = ImageCapture.OutputFileOptions.Builder(file).setMetadata(metadata).build()
        imageCapture.takePicture(
            options,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    capturing = false
                    captured = file
                }

                override fun onError(exception: ImageCaptureException) {
                    capturing = false
                    file.delete()
                    errorText = "That photo didn't save. Try again."
                }
            }
        )
    }

    fun startCapture() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (timerSeconds == 0) {
            takePicture()
            return
        }
        scope.launch {
            for (left in timerSeconds downTo 1) {
                countdown = left
                delay(1_000L)
            }
            countdown = 0
            takePicture()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val review = captured
        when {
            review != null -> {
                AsyncImage(
                    model = Uri.fromFile(review),
                    contentDescription = "Photo you just took",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            hasPermission -> {
                AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
                if (showGhost && ghostPhotoUri != null) {
                    AsyncImage(
                        model = ghostPhotoUri,
                        contentDescription = "Your last progress photo, as a guide",
                        contentScale = ContentScale.Crop,
                        alpha = ghostAlpha,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            else -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Camera access is needed to take a progress photo here.",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    if (askedOnce) {
                        Text(
                            text = "You can still pick a photo from your gallery instead.",
                            color = Color.White.copy(alpha = 0.7f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        shape = SculptShapes.PillRadius,
                        colors = ButtonDefaults.buttonColors(containerColor = accent.primary, contentColor = accent.onPrimary)
                    ) { Text("Allow camera", fontWeight = FontWeight.Bold) }
                }
            }
        }

        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CameraRoundButton(onClick = {
                // A photo taken but not used is not kept.
                captured?.delete()
                onDismiss()
            }) {
                Icon(Icons.Rounded.Close, contentDescription = "Close camera", tint = Color.White)
            }
            Spacer(modifier = Modifier.weight(1f))
            if (captured == null && hasPermission) {
                if (ghostPhotoUri != null) {
                    CameraRoundButton(onClick = { showGhost = !showGhost }) {
                        Icon(
                            if (showGhost) Icons.Rounded.Layers else Icons.Rounded.LayersClear,
                            contentDescription = if (showGhost) "Hide guide" else "Show guide",
                            tint = Color.White
                        )
                    }
                }
                CameraRoundButton(onClick = { timerSeconds = nextTimer(timerSeconds) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Timer, contentDescription = "Timer", tint = Color.White, modifier = Modifier.size(20.dp))
                        if (timerSeconds > 0) {
                            Text("${timerSeconds}s", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
                CameraRoundButton(onClick = { useFront = !useFront }) {
                    Icon(Icons.Rounded.Cameraswitch, contentDescription = "Switch camera", tint = Color.White)
                }
            }
        }

        // Countdown
        AnimatedVisibility(
            visible = countdown > 0,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Text(
                text = "$countdown",
                color = Color.White,
                fontSize = 96.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Bottom controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.35f))
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            errorText?.let { Text(it, color = Color.White, style = MaterialTheme.typography.bodyMedium) }
            if (captured != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            captured?.delete()
                            captured = null
                        },
                        shape = SculptShapes.PillRadius,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) { Text("Retake", color = Color.White, fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = {
                            val file = captured ?: return@Button
                            onCaptured(Uri.fromFile(file).toString())
                        },
                        shape = SculptShapes.PillRadius,
                        colors = ButtonDefaults.buttonColors(containerColor = accent.primary, contentColor = accent.onPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) { Text("Use photo", fontWeight = FontWeight.Bold) }
                }
            } else if (hasPermission) {
                if (showGhost && ghostPhotoUri != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Guide", color = Color.White, style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.width(12.dp))
                        Slider(
                            value = ghostAlpha,
                            onValueChange = { ghostAlpha = it },
                            valueRange = 0.1f..0.7f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = accent.primary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else if (ghostPhotoUri == null) {
                    Text(
                        text = "Your next photo will show this one as a guide.",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                // Shutter
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .border(4.dp, Color.White, CircleShape)
                        .clickable(enabled = !capturing && countdown == 0) { startCapture() }
                        .padding(8.dp)
                        .clip(CircleShape)
                        .background(if (capturing) Color.White.copy(alpha = 0.5f) else Color.White)
                )
            }
        }
    }
}

private fun nextTimer(current: Int): Int = when (current) {
    0 -> 3
    3 -> 10
    else -> 0
}

@Composable
private fun CameraRoundButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.35f),
        modifier = Modifier.padding(4.dp)
    ) {
        IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) { content() }
    }
}
