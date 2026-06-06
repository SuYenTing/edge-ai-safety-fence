package com.example.myapplication.ui.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.local.IntrusionEventEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EventHistoryScreen(
    events: List<IntrusionEventEntity>,
    onOpenEvent: (Long) -> Unit,
    onDeleteEvent: (Long) -> Unit,
    onDeleteAllEvents: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (onBack != null) {
                Button(onClick = onBack) {
                    Icon(Icons.Outlined.ArrowBack, contentDescription = null)
                    Text("返回畫面")
                }
            }
            OutlinedButton(
                enabled = events.isNotEmpty(),
                onClick = onDeleteAllEvents
            ) {
                Icon(Icons.Outlined.Delete, contentDescription = null)
                Text("刪除所有紀錄")
            }
        }

        SectionBlock {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.History, contentDescription = null)
                Text("事件查看", style = MaterialTheme.typography.titleLarge)
            }
        }

        if (events.isEmpty()) {
            SectionBlock {
                Text("目前尚無告警事件。")
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(events, key = { it.id }) { event ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        tonalElevation = 1.dp,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        ListItem(
                            modifier = Modifier.clickable { onOpenEvent(event.id) },
                            headlineContent = { Text("告警 ${event.status}") },
                            supportingContent = {
                                Text("${event.startedAt.formatTime()}  信心分數 ${"%.2f".format(event.confidence)}")
                            },
                            trailingContent = {
                                IconButton(onClick = { onDeleteEvent(event.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "刪除")
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionBlock(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        tonalElevation = 1.dp,
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            content()
        }
    }
}

private fun Long.formatTime(): String =
    SimpleDateFormat("yyyy/MM/dd HH:mm:ss", Locale.US).format(Date(this))
