package com.example.myapplication

import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.myapplication.data.local.AppDatabase
import com.example.myapplication.data.repository.EventRepository
import com.example.myapplication.data.repository.FenceRepository
import com.example.myapplication.detection.PersonDetector
import com.example.myapplication.fence.FencePoint
import com.example.myapplication.fence.FencePolygon
import com.example.myapplication.startup.StartupState
import com.example.myapplication.ui.main.AppSplashScreen
import com.example.myapplication.ui.main.MainScreen
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        @Suppress("DEPRECATION")
        setVolumeControlStream(AudioManager.STREAM_ALARM)
        hideNavigationBar()

        val database = AppDatabase.getInstance(this)
        val fenceRepository = FenceRepository(database.fenceDao())
        val eventRepository = EventRepository(database.intrusionEventDao())
        val detector = PersonDetector(this)

        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Color(0xFF005B52),
                    secondary = Color(0xFF6D5E00),
                    tertiary = Color(0xFF804E3A)
                )
            ) {
                var startupState by remember { mutableStateOf<StartupState>(StartupState.Initializing) }
                var startupAttempt by remember { mutableStateOf(0) }
                val activeFence by fenceRepository.activeFence.collectAsState(initial = null)
                val events by eventRepository.events.collectAsState(initial = emptyList())

                suspend fun initialize() {
                    startupState = StartupState.Initializing
                    delay(250)
                    startupState = StartupState.CheckingModel
                    val hasModel = detector.isModelBundled()
                    delay(250)
                    startupState = StartupState.LoadingDetector
                    delay(if (hasModel) 300 else 150)
                    startupState = StartupState.Ready
                }

                LaunchedEffect(startupAttempt) {
                    initialize()
                }

                if (startupState == StartupState.Ready) {
                    MainScreen(
                        activeFence = activeFence ?: defaultFence(),
                        events = events,
                        onSaveFence = { fenceRepository.saveFence(it) },
                        onRecordIntrusion = { mode, imagePath, confidence ->
                            eventRepository.recordIntrusion(
                                mode = mode,
                                fenceId = activeFence?.id,
                                imagePath = imagePath,
                                confidence = confidence
                            )
                        },
                        onDeleteEvent = { eventRepository.deleteEvent(it) },
                        onDeleteAllEvents = { eventRepository.deleteAllEvents() }
                    )
                } else {
                    AppSplashScreen(
                        startupState = startupState,
                        onRetry = {
                            startupAttempt += 1
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hideNavigationBar()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideNavigationBar()
        }
    }

    private fun hideNavigationBar() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.navigationBars())
        }
    }
}

private fun defaultFence(): FencePolygon =
    FencePolygon(
        name = "Default Fence",
        points = listOf(
            FencePoint(0.2f, 0.25f),
            FencePoint(0.78f, 0.25f),
            FencePoint(0.82f, 0.82f),
            FencePoint(0.18f, 0.82f)
        )
    )
