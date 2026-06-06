package com.example.myapplication.model

data class MonitoringSettings(
    val personConfidence: Float = 0.5f,
    val overlapThreshold: Float = 0.2f,
    val intrusionSeconds: Float = 3f,
    val cooldownSeconds: Float = 3f
) {
    val intrusionDurationMs: Long get() = (intrusionSeconds * 1000L).toLong()
    val cooldownMs: Long get() = (cooldownSeconds * 1000L).toLong()
}
