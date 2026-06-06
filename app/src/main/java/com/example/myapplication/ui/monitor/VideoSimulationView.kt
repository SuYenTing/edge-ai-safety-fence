package com.example.myapplication.ui.monitor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

@Composable
fun VideoSimulationView(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize().background(Color(0xFF101820))) {
        Icon(
            Icons.Outlined.SmartDisplay,
            contentDescription = null,
            modifier = Modifier.align(Alignment.Center),
            tint = Color(0xFF9CA3AF)
        )
    }
}
