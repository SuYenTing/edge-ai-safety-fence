package com.example.myapplication.ui.monitor

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.myapplication.detection.DetectionResult
import com.example.myapplication.fence.FencePoint
import com.example.myapplication.fence.FencePolygon

@Composable
fun OverlayCanvas(
    detections: List<DetectionResult>,
    fence: FencePolygon?,
    isEditing: Boolean = false,
    onAddFencePoint: (FencePoint) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val inputModifier = if (isEditing) {
        Modifier.pointerInput(Unit) {
            detectTapGestures { offset ->
                onAddFencePoint(
                    FencePoint(
                        x = (offset.x / size.width).coerceIn(0f, 1f),
                        y = (offset.y / size.height).coerceIn(0f, 1f)
                    )
                )
            }
        }
    } else {
        Modifier
    }

    Canvas(modifier = modifier.fillMaxSize().then(inputModifier)) {
        val fencePath = Path()
        val points = fence?.points.orEmpty()
        if (points.size >= 2) {
            points.forEachIndexed { index, point ->
                val offset = Offset(point.x * size.width, point.y * size.height)
                if (index == 0) fencePath.moveTo(offset.x, offset.y) else fencePath.lineTo(offset.x, offset.y)
            }
            if (points.size >= 3) fencePath.close()
            drawPath(fencePath, color = Color(0x55E53935))
            drawPath(fencePath, color = Color(0xFFE53935), style = Stroke(width = 3.dp.toPx()))
        }

        points.forEach { point ->
            val center = Offset(point.x * size.width, point.y * size.height)
            drawCircle(color = Color.White, radius = 9.dp.toPx(), center = center)
            drawCircle(color = Color(0xFFE53935), radius = 6.dp.toPx(), center = center)
        }

        detections.forEach { detection ->
            val left = detection.left * size.width
            val top = detection.top * size.height
            val right = detection.right * size.width
            val bottom = detection.bottom * size.height
            drawRect(
                color = Color(0xFF00A676),
                topLeft = Offset(left, top),
                size = Size(right - left, bottom - top),
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = Color(0xFF00A676),
                radius = 4.dp.toPx(),
                center = Offset(detection.centerBottomX * size.width, detection.centerBottomY * size.height)
            )

            val confidenceText = "${(detection.score * 100).toInt()}%"
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                textSize = 14.dp.toPx()
            }
            val horizontalPadding = 5.dp.toPx()
            val labelHeight = 20.dp.toPx()
            val labelWidth = textPaint.measureText(confidenceText) + horizontalPadding * 2
            val labelTop = (top - labelHeight).coerceAtLeast(0f)
            drawRect(
                color = Color(0xCC00A676),
                topLeft = Offset(left, labelTop),
                size = Size(labelWidth, labelHeight)
            )
            drawContext.canvas.nativeCanvas.drawText(
                confidenceText,
                left + horizontalPadding,
                labelTop + 15.dp.toPx(),
                textPaint
            )
        }
    }
}
