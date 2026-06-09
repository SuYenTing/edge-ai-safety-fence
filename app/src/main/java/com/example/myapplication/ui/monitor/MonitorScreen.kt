package com.example.myapplication.ui.monitor

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.myapplication.alarm.AlarmPlayer
import com.example.myapplication.camera.PhotoCaptureManager
import com.example.myapplication.detection.DetectionResult
import com.example.myapplication.detection.IntrusionEngine
import com.example.myapplication.fence.FencePolygon
import com.example.myapplication.model.IntrusionOutput
import com.example.myapplication.model.IntrusionState
import com.example.myapplication.model.MonitorMode
import com.example.myapplication.model.MonitoringSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MonitorScreen(
    fence: FencePolygon?,
    eventCount: Int,
    settings: MonitoringSettings,
    onSaveFence: suspend (FencePolygon) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenInfo: () -> Unit,
    onIntrusion: suspend (MonitorMode, String, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val alarmPlayer = remember { AlarmPlayer() }
    val photoCaptureManager = remember(context) { PhotoCaptureManager(context) }
    val scope = rememberCoroutineScope()
    var isEditing by remember { mutableStateOf(false) }
    var recognitionEnabled by remember { mutableStateOf(false) }
    var cameraFps by remember { mutableStateOf(0f) }
    var draftPoints by remember(fence?.id, fence?.points) { mutableStateOf(fence?.points.orEmpty()) }
    var detections by remember { mutableStateOf<List<DetectionResult>>(emptyList()) }
    var latestCameraFrame by remember { mutableStateOf<Bitmap?>(null) }
    var output by remember {
        mutableStateOf(IntrusionOutput(IntrusionState.IDLE, false, false))
    }
    var isAlarmDialogVisible by remember { mutableStateOf(false) }
    val engine = remember(fence?.points, settings) {
        IntrusionEngine(
            requiredDurationMs = settings.intrusionDurationMs,
            cooldownMs = settings.cooldownMs,
            minScore = settings.personConfidence,
            minOverlapRatio = settings.overlapThreshold
        )
    }
    val displayedFence = remember(isEditing, draftPoints, fence) {
        if (isEditing) {
            FencePolygon(id = fence?.id ?: 0L, name = fence?.name ?: "Camera Fence", points = draftPoints)
        } else {
            fence
        }
    }

    DisposableEffect(Unit) {
        onDispose { alarmPlayer.release() }
    }

    LaunchedEffect(recognitionEnabled) {
        if (!recognitionEnabled) {
            detections = emptyList()
            output = IntrusionOutput(IntrusionState.IDLE, false, false)
            alarmPlayer.stop()
            isAlarmDialogVisible = false
        }
    }

    LaunchedEffect(fence, settings, recognitionEnabled) {
        while (true) {
            if (!recognitionEnabled) {
                output = IntrusionOutput(IntrusionState.IDLE, false, false)
                delay(300L)
                continue
            }
            output = engine.update(detections, fence, System.currentTimeMillis())
            if (output.shouldTriggerAlarm) {
                alarmPlayer.play()
                isAlarmDialogVisible = true
                val snapshotPath = photoCaptureManager.saveBitmap(
                    createAlarmSnapshot(latestCameraFrame, detections, fence),
                    MonitorMode.CAMERA
                )
                onIntrusion(
                    MonitorMode.CAMERA,
                    snapshotPath,
                    output.currentConfidence ?: 0f
                )
            }
            delay(300L)
        }
    }

    if (isAlarmDialogVisible) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("告警發生") },
            text = { Text("偵測到人員進入圍籬範圍。按下確認後停止告警聲音。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        alarmPlayer.stop()
                        isAlarmDialogVisible = false
                    }
                ) {
                    Text("確認")
                }
            }
        )
    }

    val isPortrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT
    val onBackFromEditing = {
        draftPoints = fence?.points.orEmpty()
        isEditing = false
    }
    val onSaveEditedFence = {
        if (draftPoints.size >= 3) {
            scope.launch {
                onSaveFence(
                    FencePolygon(
                        id = fence?.id ?: 0L,
                        name = fence?.name ?: "Camera Fence",
                        points = draftPoints
                    )
                )
                isEditing = false
            }
        }
    }

    if (isPortrait) {
        Column(modifier = modifier.fillMaxSize().background(Color.Black)) {
            CameraWorkspace(
                settings = settings,
                detections = detections,
                fence = displayedFence,
                isEditing = isEditing,
                recognitionEnabled = recognitionEnabled,
                fps = cameraFps,
                output = output,
                onDetections = { detections = it },
                onFrameBitmap = { latestCameraFrame = it },
                onFpsChanged = { cameraFps = it },
                onAddFencePoint = { point ->
                    if (draftPoints.size < 8) draftPoints = draftPoints + point
                },
                modifier = Modifier.weight(1f).fillMaxWidth()
            )

            if (isEditing) {
                FenceEditToolbar(
                    isPortrait = true,
                    canUndo = draftPoints.isNotEmpty(),
                    canSave = draftPoints.size >= 3,
                    onBack = onBackFromEditing,
                    onUndoPoint = {
                        if (draftPoints.isNotEmpty()) draftPoints = draftPoints.dropLast(1)
                    },
                    onClearFence = { draftPoints = emptyList() },
                    onSaveFence = onSaveEditedFence
                )
            } else {
                MainToolbar(
                    isPortrait = true,
                    eventCount = eventCount,
                    recognitionEnabled = recognitionEnabled,
                    onToggleRecognition = { recognitionEnabled = !recognitionEnabled },
                    onEditFence = {
                        draftPoints = fence?.points.orEmpty()
                        isEditing = true
                    },
                    onOpenHistory = onOpenHistory,
                    onOpenSettings = onOpenSettings,
                    onOpenInfo = onOpenInfo
                )
            }
        }
    } else {
        Row(modifier = modifier.fillMaxSize().background(Color.Black)) {
            CameraWorkspace(
                settings = settings,
                detections = detections,
                fence = displayedFence,
                isEditing = isEditing,
                recognitionEnabled = recognitionEnabled,
                fps = cameraFps,
                output = output,
                onDetections = { detections = it },
                onFrameBitmap = { latestCameraFrame = it },
                onFpsChanged = { cameraFps = it },
                onAddFencePoint = { point ->
                    if (draftPoints.size < 8) draftPoints = draftPoints + point
                },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )

            if (isEditing) {
                FenceEditToolbar(
                    isPortrait = false,
                    canUndo = draftPoints.isNotEmpty(),
                    canSave = draftPoints.size >= 3,
                    onBack = onBackFromEditing,
                    onUndoPoint = {
                        if (draftPoints.isNotEmpty()) draftPoints = draftPoints.dropLast(1)
                    },
                    onClearFence = { draftPoints = emptyList() },
                    onSaveFence = onSaveEditedFence
                )
            } else {
                MainToolbar(
                    isPortrait = false,
                    eventCount = eventCount,
                    recognitionEnabled = recognitionEnabled,
                    onToggleRecognition = { recognitionEnabled = !recognitionEnabled },
                    onEditFence = {
                        draftPoints = fence?.points.orEmpty()
                        isEditing = true
                    },
                    onOpenHistory = onOpenHistory,
                    onOpenSettings = onOpenSettings,
                    onOpenInfo = onOpenInfo
                )
            }
        }
    }
}

@Composable
private fun CameraWorkspace(
    settings: MonitoringSettings,
    detections: List<DetectionResult>,
    fence: FencePolygon?,
    isEditing: Boolean,
    recognitionEnabled: Boolean,
    fps: Float,
    output: IntrusionOutput,
    onDetections: (List<DetectionResult>) -> Unit,
    onFrameBitmap: (Bitmap) -> Unit,
    onFpsChanged: (Float) -> Unit,
    onAddFencePoint: (com.example.myapplication.fence.FencePoint) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        CameraPreview(
            personConfidence = settings.personConfidence,
            recognitionEnabled = recognitionEnabled,
            onDetections = onDetections,
            onFrameBitmap = onFrameBitmap,
            onFpsChanged = onFpsChanged,
            modifier = Modifier.fillMaxSize()
        )
        OverlayCanvas(
            detections = detections,
            fence = fence,
            isEditing = isEditing,
            onAddFencePoint = onAddFencePoint
        )

        CameraStatusPill(
            isEditing = isEditing,
            recognitionEnabled = recognitionEnabled,
            state = output.state,
            fps = fps,
            pointCount = fence?.points?.size ?: 0,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
        )
    }
}

@Composable
private fun CameraStatusPill(
    isEditing: Boolean,
    recognitionEnabled: Boolean,
    state: IntrusionState,
    fps: Float,
    pointCount: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = Color(0xCC111827),
        contentColor = Color.White,
        shape = RoundedCornerShape(8.dp)
    ) {
        val statusText = if (isEditing) {
            "畫面狀態：圍籬編輯 ($pointCount/8)"
        } else {
            state.displayText()
        }
        val text = "辨識：${recognitionEnabled.displayRecognitionState()}  $statusText  FPS：${fps.displayFps()}"
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1
        )
    }
}

private fun IntrusionState.displayText(): String =
    when (this) {
        IntrusionState.IDLE -> "畫面狀態：監控中"
        IntrusionState.PENDING -> "畫面狀態：偵測確認中"
        IntrusionState.ACTIVE -> "畫面狀態：告警中"
        IntrusionState.COOLDOWN -> "畫面狀態：告警冷卻中"
    }

private fun Float.displayFps(): String =
    if (this > 0f) "%.1f".format(this) else "--"

private fun Boolean.displayRecognitionState(): String =
    if (this) "開啟" else "關閉"

@Composable
private fun MainToolbar(
    isPortrait: Boolean,
    eventCount: Int,
    recognitionEnabled: Boolean,
    onToggleRecognition: () -> Unit,
    onEditFence: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenInfo: () -> Unit
) {
    ToolbarContainer(isPortrait = isPortrait) {
        ToolbarButton(
            label = if (recognitionEnabled) "關閉辨識" else "開啟辨識",
            onClick = onToggleRecognition,
            icon = {
                Icon(
                    if (recognitionEnabled) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = null
                )
            }
        )
        ToolbarButton(
            label = "圍籬編輯",
            onClick = onEditFence,
            icon = { Icon(Icons.Outlined.Edit, contentDescription = null) }
        )
        ToolbarButton(
            label = "事件查看",
            onClick = onOpenHistory,
            icon = { Icon(Icons.Outlined.History, contentDescription = null) },
            badge = eventCount.takeIf { it > 0 }?.toString()
        )
        ToolbarButton(
            label = "設定",
            onClick = onOpenSettings,
            icon = { Icon(Icons.Outlined.Settings, contentDescription = null) }
        )
        ToolbarButton(
            label = "資訊",
            onClick = onOpenInfo,
            icon = { Icon(Icons.Outlined.Info, contentDescription = null) }
        )
    }
}

@Composable
private fun FenceEditToolbar(
    isPortrait: Boolean,
    canUndo: Boolean,
    canSave: Boolean,
    onBack: () -> Unit,
    onUndoPoint: () -> Unit,
    onClearFence: () -> Unit,
    onSaveFence: () -> Unit
) {
    ToolbarContainer(isPortrait = isPortrait) {
        ToolbarButton(
            label = "返回",
            onClick = onBack,
            icon = { Icon(Icons.Outlined.ArrowBack, contentDescription = null) }
        )
        ToolbarButton(
            label = "儲存",
            enabled = canSave,
            onClick = onSaveFence,
            icon = { Icon(Icons.Outlined.Save, contentDescription = null) }
        )
        ToolbarButton(
            label = "復原",
            enabled = canUndo,
            onClick = onUndoPoint,
            icon = { Icon(Icons.Outlined.Undo, contentDescription = null) }
        )
        ToolbarButton(
            label = "清除",
            onClick = onClearFence,
            icon = { Icon(Icons.Outlined.Clear, contentDescription = null) }
        )
    }
}

@Composable
private fun ToolbarContainer(
    isPortrait: Boolean,
    content: @Composable () -> Unit
) {
    if (isPortrait) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .navigationBarsPadding()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            content()
        }
    } else {
        Column(
            modifier = Modifier
                .width(112.dp)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surface)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun ToolbarButton(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    badge: String? = null
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box {
            IconButton(
                enabled = enabled,
                onClick = onClick,
                modifier = Modifier.size(52.dp)
            ) {
                icon()
            }
            if (badge != null) {
                Surface(
                    modifier = Modifier.align(Alignment.TopEnd),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = badge,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        )
    }
}

private fun createAlarmSnapshot(
    cameraFrame: Bitmap?,
    detections: List<DetectionResult>,
    fence: FencePolygon?
): Bitmap {
    val width = cameraFrame?.width?.takeIf { it > 0 } ?: 1280
    val height = cameraFrame?.height?.takeIf { it > 0 } ?: 720
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    if (cameraFrame != null) {
        canvas.drawBitmap(cameraFrame, null, Rect(0, 0, width, height), null)
    } else {
        canvas.drawColor(android.graphics.Color.rgb(24, 28, 35))
    }

    val fencePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(90, 229, 57, 53)
        style = Paint.Style.FILL
    }
    val fenceStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(229, 57, 53)
        style = Paint.Style.STROKE
        strokeWidth = 5f
    }
    val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(0, 166, 118)
        style = Paint.Style.STROKE
        strokeWidth = 5f
    }
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 34f
    }

    val points = fence?.points.orEmpty()
    if (points.size >= 3) {
        val path = android.graphics.Path()
        points.forEachIndexed { index, point ->
            val x = point.x * width
            val y = point.y * height
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        canvas.drawPath(path, fencePaint)
        canvas.drawPath(path, fenceStrokePaint)
    }

    detections.forEach { detection ->
        canvas.drawRect(
            detection.left * width,
            detection.top * height,
            detection.right * width,
            detection.bottom * height,
            boxPaint
        )
        canvas.drawText(
            "${detection.label} ${"%.2f".format(detection.score)}",
            detection.left * width,
            (detection.top * height - 12f).coerceAtLeast(36f),
            textPaint
        )
    }

    canvas.drawText("Alarm snapshot", 28f, height - 32f, textPaint)
    return bitmap
}
