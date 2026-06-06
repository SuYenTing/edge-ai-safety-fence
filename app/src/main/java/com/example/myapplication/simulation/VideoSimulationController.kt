package com.example.myapplication.simulation

import com.example.myapplication.detection.DetectionResult

class VideoSimulationController {
    private var step = 0

    fun nextDetections(width: Float = 1f, height: Float = 1f): List<DetectionResult> {
        step = (step + 1) % 12
        val xOffset = (step - 6) * width * 0.012f
        return listOf(
            DetectionResult(
                label = "person",
                score = 0.78f + (step % 3) * 0.04f,
                left = width * 0.42f + xOffset,
                top = height * 0.2f,
                right = width * 0.62f + xOffset,
                bottom = height * 0.8f
            )
        )
    }
}
