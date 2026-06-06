package com.example.myapplication.ui.monitor

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.camera.core.ImageAnalysis
import androidx.camera.view.PreviewView
import com.example.myapplication.camera.CameraController
import com.example.myapplication.camera.toBitmapCompat
import com.example.myapplication.detection.DetectionResult
import com.example.myapplication.detection.PersonDetector
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun CameraPreview(
    personConfidence: Float,
    onDetections: (List<DetectionResult>) -> Unit,
    onFrameBitmap: (Bitmap) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val controller = remember(context) { CameraController(context) }
    val detector = remember(context) { PersonDetector(context.applicationContext, minScore = personConfidence) }
    val isDetecting = remember { AtomicBoolean(false) }
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasPermission = it
    }

    DisposableEffect(Unit) {
        onDispose {
            controller.shutdown()
            detector.close()
        }
    }

    LaunchedEffect(personConfidence) {
        detector.setMinScore(personConfidence)
    }

    if (!hasPermission) {
        Column(
            modifier = modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }) {
                Icon(Icons.Outlined.PhotoCamera, contentDescription = null)
                Text("允許相機")
            }
        }
        return
    }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { viewContext ->
            PreviewView(viewContext).also { previewView ->
                previewView.scaleType = PreviewView.ScaleType.FILL_CENTER
                controller.bindCamera(
                    lifecycleOwner = lifecycleOwner,
                    previewView = previewView,
                    analyzer = ImageAnalysis.Analyzer { imageProxy ->
                        if (!isDetecting.compareAndSet(false, true)) {
                            imageProxy.close()
                            return@Analyzer
                        }

                        val bitmap = runCatching { imageProxy.toBitmapCompat() }.getOrNull()
                        imageProxy.close()

                        if (bitmap == null) {
                            isDetecting.set(false)
                            return@Analyzer
                        }

                        scope.launch {
                            onFrameBitmap(bitmap)
                            onDetections(detector.detect(bitmap))
                            isDetecting.set(false)
                        }
                    }
                )
            }
        }
    )
}
