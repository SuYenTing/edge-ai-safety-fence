package com.example.myapplication.ui.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.myapplication.startup.StartupState

@Composable
fun AppSplashScreen(
    startupState: StartupState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val message = when (startupState) {
        StartupState.Initializing -> "系統初始化中..."
        StartupState.CheckingModel -> "檢查 AI 模型..."
        StartupState.LoadingDetector -> "載入人員偵測模型..."
        StartupState.Ready -> "準備完成"
        is StartupState.Error -> startupState.message
    }

    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Outlined.Shield, contentDescription = null)
        Spacer(Modifier.height(12.dp))
        Text("AI 安全圍籬監控", style = MaterialTheme.typography.headlineSmall)
        Text("Edge AI Safety Fence", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(32.dp))

        if (startupState is StartupState.Error) {
            Text(message, color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(16.dp))
            Button(onClick = onRetry) { Text("重試") }
        } else {
            CircularProgressIndicator()
            Spacer(Modifier.height(16.dp))
            Text(message)
        }
    }
}
