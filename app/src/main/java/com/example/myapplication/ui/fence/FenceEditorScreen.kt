package com.example.myapplication.ui.fence

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.myapplication.fence.FencePoint
import com.example.myapplication.fence.FencePolygon
import kotlinx.coroutines.launch

@Composable
fun FenceEditorScreen(
    initialFence: FencePolygon?,
    onSave: suspend (FencePolygon) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var points by remember(initialFence) {
        mutableStateOf(
            initialFence?.points ?: listOf(
                FencePoint(0.2f, 0.25f),
                FencePoint(0.78f, 0.25f),
                FencePoint(0.82f, 0.78f),
                FencePoint(0.18f, 0.78f)
            )
        )
    }

    Column(modifier = modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onBack) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = null)
                Text("返回")
            }
            Button(
                enabled = points.size >= 3,
                onClick = {
                    scope.launch {
                        onSave(
                            FencePolygon(
                                id = initialFence?.id ?: 0L,
                                name = initialFence?.name ?: "Default Fence",
                                points = points.take(8)
                            )
                        )
                        onBack()
                    }
                }
            ) {
                Icon(Icons.Outlined.Save, contentDescription = null)
                Text("儲存")
            }
            OutlinedButton(onClick = { points = emptyList() }) {
                Icon(Icons.Outlined.Clear, contentDescription = null)
                Text("清除")
            }
        }

        Text("點選畫面新增圍籬點。至少 3 點，最多 8 點。", style = MaterialTheme.typography.bodyMedium)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .background(Color(0xFFE7ECEF))
        ) {
            FenceCanvas(
                points = points,
                onAddPoint = {
                    if (points.size < 8) points = points + it
                }
            )
        }

        Text("${points.size} / 8 points")
    }
}
