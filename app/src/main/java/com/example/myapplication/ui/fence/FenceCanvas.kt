package com.example.myapplication.ui.fence

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.myapplication.fence.FencePoint

@Composable
fun FenceCanvas(
    points: List<FencePoint>,
    onAddPoint: (FencePoint) -> Unit,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onAddPoint(FencePoint(offset.x / size.width, offset.y / size.height))
                }
            }
    ) {
        if (points.size >= 2) {
            val path = Path()
            points.forEachIndexed { index, point ->
                val offset = Offset(point.x * size.width, point.y * size.height)
                if (index == 0) path.moveTo(offset.x, offset.y) else path.lineTo(offset.x, offset.y)
            }
            if (points.size >= 3) path.close()
            drawPath(path, color = Color(0x553D5AFE))
            drawPath(path, color = Color(0xFF3D5AFE), style = Stroke(width = 3.dp.toPx()))
        }

        points.forEachIndexed { index, point ->
            val center = Offset(point.x * size.width, point.y * size.height)
            drawCircle(Color.White, radius = 9.dp.toPx(), center = center)
            drawCircle(Color(0xFF3D5AFE), radius = 6.dp.toPx(), center = center)
        }
    }
}
