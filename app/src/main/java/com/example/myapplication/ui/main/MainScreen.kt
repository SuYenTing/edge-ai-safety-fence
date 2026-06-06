package com.example.myapplication.ui.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.myapplication.R
import com.example.myapplication.data.local.IntrusionEventEntity
import com.example.myapplication.fence.FencePolygon
import com.example.myapplication.model.MonitorMode
import com.example.myapplication.model.MonitoringSettings
import com.example.myapplication.ui.history.EventDetailScreen
import com.example.myapplication.ui.history.EventHistoryScreen
import com.example.myapplication.ui.monitor.MonitorScreen
import kotlinx.coroutines.launch

private sealed class Screen {
    data object Camera : Screen()
    data object History : Screen()
    data object Settings : Screen()
    data object Info : Screen()
    data class EventDetail(val eventId: Long) : Screen()
}

@Composable
fun MainScreen(
    activeFence: FencePolygon?,
    events: List<IntrusionEventEntity>,
    onSaveFence: suspend (FencePolygon) -> Unit,
    onRecordIntrusion: suspend (MonitorMode, String, Float) -> Unit,
    onDeleteEvent: suspend (Long) -> Unit,
    onDeleteAllEvents: suspend () -> Unit,
    modifier: Modifier = Modifier
) {
    var screen by remember { mutableStateOf<Screen>(Screen.Camera) }
    var settings by remember { mutableStateOf(MonitoringSettings()) }
    val scope = rememberCoroutineScope()

    when (val current = screen) {
        Screen.Camera -> MonitorScreen(
            fence = activeFence,
            eventCount = events.size,
            settings = settings,
            onSaveFence = onSaveFence,
            onOpenHistory = { screen = Screen.History },
            onOpenSettings = { screen = Screen.Settings },
            onOpenInfo = { screen = Screen.Info },
            onIntrusion = onRecordIntrusion,
            modifier = modifier
        )

        Screen.History -> EventHistoryScreen(
            events = events,
            onOpenEvent = { screen = Screen.EventDetail(it) },
            onDeleteEvent = { id -> scope.launch { onDeleteEvent(id) } },
            onDeleteAllEvents = { scope.launch { onDeleteAllEvents() } },
            onBack = { screen = Screen.Camera },
            modifier = modifier
        )

        is Screen.EventDetail -> EventDetailScreen(
            event = events.firstOrNull { it.id == current.eventId },
            onBack = { screen = Screen.History },
            modifier = modifier
        )

        Screen.Settings -> SettingsScreen(
            settings = settings,
            onSettingsChange = { settings = it },
            onBack = { screen = Screen.Camera },
            modifier = modifier
        )

        Screen.Info -> InfoScreen(
            onBack = { screen = Screen.Camera },
            modifier = modifier
        )
    }
}

@Composable
private fun SettingsScreen(
    settings: MonitoringSettings,
    onSettingsChange: (MonitoringSettings) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(modifier = modifier) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Button(onClick = onBack) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = null)
                Text("返回畫面")
            }

            Text("設定", style = MaterialTheme.typography.headlineSmall)

            SectionBlock {
                SettingSlider(
                    title = "人員辨識信心度",
                    valueText = "${(settings.personConfidence * 100).toInt()}%",
                    value = settings.personConfidence,
                    valueRange = 0.1f..0.95f,
                    steps = 16,
                    onValueChange = { onSettingsChange(settings.copy(personConfidence = it)) }
                )
            }

            SectionBlock {
                SettingSlider(
                    title = "重疊範圍告警門檻",
                    valueText = "${(settings.overlapThreshold * 100).toInt()}%",
                    value = settings.overlapThreshold,
                    valueRange = 0.05f..0.9f,
                    steps = 16,
                    onValueChange = { onSettingsChange(settings.copy(overlapThreshold = it)) }
                )
            }

            SectionBlock {
                SettingSlider(
                    title = "入侵持續多久發告警",
                    valueText = "%.1f 秒".format(settings.intrusionSeconds),
                    value = settings.intrusionSeconds,
                    valueRange = 0.5f..10f,
                    steps = 18,
                    onValueChange = { onSettingsChange(settings.copy(intrusionSeconds = it)) }
                )
            }

            SectionBlock {
                SettingSlider(
                    title = "告警後冷卻時間",
                    valueText = "%.1f 秒".format(settings.cooldownSeconds),
                    value = settings.cooldownSeconds,
                    valueRange = 1f..30f,
                    steps = 28,
                    onValueChange = { onSettingsChange(settings.copy(cooldownSeconds = it)) }
                )
            }
        }
    }
}

@Composable
private fun InfoScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appName = stringResource(R.string.app_name)

    Surface(modifier = modifier) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Button(onClick = onBack) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = null)
                Text("返回畫面")
            }

            Text("資訊", style = MaterialTheme.typography.headlineSmall)

            SectionBlock {
                InfoRow("APP名稱", appName)
                InfoRow("課程", "國立成功大學工資管碩專班-行動網路技術與應用")
                InfoRow("授課教授", "劉任修")
                InfoRow("APP作者", "蘇彥庭")
                InfoRow("信箱", "sn86056@gmail.com")
                InfoRow("AI物件偵測模型", "EfficientDet-Lite0 (int8)")
                InfoRow("AI協作", "Codex")
            }
        }
    }
}

@Composable
private fun SettingSlider(
    title: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(valueText, style = MaterialTheme.typography.titleMedium)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps
        )
    }
}

@Composable
private fun SectionBlock(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        tonalElevation = 1.dp,
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
