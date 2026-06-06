package com.example.myapplication.simulation

import com.example.myapplication.detection.DetectionResult

class ImageSimulationController {
    fun detections(width: Float = 1f, height: Float = 1f): List<DetectionResult> =
        listOf(
            DetectionResult(
                label = "person",
                score = 0.84f,
                left = width * 0.44f,
                top = height * 0.18f,
                right = width * 0.64f,
                bottom = height * 0.78f
            )
        )
}
