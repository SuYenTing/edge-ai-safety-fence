package com.example.myapplication.model

data class IntrusionOutput(
    val state: IntrusionState,
    val shouldTriggerAlarm: Boolean,
    val shouldCapturePhoto: Boolean,
    val currentConfidence: Float? = null
)
