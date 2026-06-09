package com.example.myapplication.ui.history

import android.content.res.Configuration
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.local.IntrusionEventEntity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EventDetailScreen(
    event: IntrusionEventEntity?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPortrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT

    if (isPortrait) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            EventInfoPanel(
                event = event,
                onBack = onBack,
                modifier = Modifier.fillMaxWidth()
            )

            CapturedImage(
                path = event?.imagePath.orEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    } else {
        Row(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            EventInfoPanel(
                event = event,
                onBack = onBack,
                modifier = Modifier
                    .width(320.dp)
                    .fillMaxHeight(),
                fillRemainingHeight = true
            )

            CapturedImage(
                path = event?.imagePath.orEmpty(),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun EventInfoPanel(
    event: IntrusionEventEntity?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    fillRemainingHeight: Boolean = false
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        tonalElevation = 1.dp,
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(onClick = onBack) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = null)
                Text("返回")
            }

            if (event == null) {
                Text("找不到這筆事件")
                return@Column
            }

            Text("事件資訊", style = MaterialTheme.typography.titleLarge)
            DetailRow("模式", event.mode)
            DetailRow("狀態", event.status)
            DetailRow("時間", event.startedAt.formatTime())
            DetailRow("信心分數", "%.2f".format(event.confidence))
            if (fillRemainingHeight) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CapturedImage(
    path: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bitmap = remember(context, path) {
        decodeCapturedImage(context, path)
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "事件照片",
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black),
            contentScale = ContentScale.Fit
        )
    } else {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFFE5E7EB)),
            contentAlignment = Alignment.Center
        ) {
            Text("照片無法讀取")
        }
    }
}

private fun decodeCapturedImage(context: Context, path: String): Bitmap? {
    if (path.isBlank()) return null

    return when {
        path.startsWith("content://") -> {
            context.contentResolver.openInputStream(Uri.parse(path)).use { input ->
                BitmapFactory.decodeStream(input)
            }
        }

        path.startsWith("file://") -> {
            val filePath = Uri.parse(path).path ?: return null
            BitmapFactory.decodeFile(filePath)
        }

        else -> {
            val file = File(path)
            if (file.exists() && file.isFile) {
                BitmapFactory.decodeFile(file.absolutePath)
            } else {
                null
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("$label:", style = MaterialTheme.typography.labelLarge)
        Text(value)
    }
}

private fun Long.formatTime(): String =
    SimpleDateFormat("yyyy/MM/dd HH:mm:ss", Locale.US).format(Date(this))
