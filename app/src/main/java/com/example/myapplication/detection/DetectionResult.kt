package com.example.myapplication.detection

data class DetectionResult(
    val label: String,
    val score: Float,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val centerBottomX: Float get() = (left + right) / 2f
    val centerBottomY: Float get() = bottom
}
