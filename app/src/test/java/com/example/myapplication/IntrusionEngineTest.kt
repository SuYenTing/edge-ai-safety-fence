package com.example.myapplication

import com.example.myapplication.detection.DetectionResult
import com.example.myapplication.detection.IntrusionEngine
import com.example.myapplication.fence.FencePoint
import com.example.myapplication.fence.FencePolygon
import com.example.myapplication.fence.PointInPolygon
import com.example.myapplication.model.IntrusionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IntrusionEngineTest {
    private val fence = FencePolygon(
        points = listOf(
            FencePoint(0.1f, 0.1f),
            FencePoint(0.9f, 0.1f),
            FencePoint(0.9f, 0.9f),
            FencePoint(0.1f, 0.9f)
        )
    )

    @Test
    fun pointInPolygonDetectsInsideAndOutsidePoints() {
        assertTrue(PointInPolygon.isPointInPolygon(0.5f, 0.5f, fence.points))
        assertFalse(PointInPolygon.isPointInPolygon(0.95f, 0.5f, fence.points))
    }

    @Test
    fun intrusionRequiresConfiguredFrameCount() {
        val engine = IntrusionEngine(requiredFrames = 3, cooldownMs = 3000L, minScore = 0.5f)
        val detection = listOf(DetectionResult("person", 0.8f, 0.4f, 0.2f, 0.6f, 0.7f))

        assertEquals(IntrusionState.PENDING, engine.update(detection, fence, 1000L).state)
        assertEquals(IntrusionState.PENDING, engine.update(detection, fence, 1100L).state)

        val output = engine.update(detection, fence, 1200L)
        assertEquals(IntrusionState.ACTIVE, output.state)
        assertTrue(output.shouldTriggerAlarm)
        assertTrue(output.shouldCapturePhoto)
    }

    @Test
    fun nonPersonOrLowConfidenceDoesNotTrigger() {
        val engine = IntrusionEngine(requiredFrames = 1, cooldownMs = 3000L, minScore = 0.5f)

        val lowScore = listOf(DetectionResult("person", 0.4f, 0.4f, 0.2f, 0.6f, 0.7f))
        val nonPerson = listOf(DetectionResult("cat", 0.9f, 0.4f, 0.2f, 0.6f, 0.7f))

        assertEquals(IntrusionState.IDLE, engine.update(lowScore, fence, 1000L).state)
        assertEquals(IntrusionState.IDLE, engine.update(nonPerson, fence, 1100L).state)
    }

    @Test
    fun overlapThresholdUsesLargerFenceOrDetectionCoverageRatio() {
        val smallFence = FencePolygon(
            points = listOf(
                FencePoint(0.45f, 0.45f),
                FencePoint(0.55f, 0.45f),
                FencePoint(0.55f, 0.55f),
                FencePoint(0.45f, 0.55f)
            )
        )
        val engine = IntrusionEngine(
            requiredFrames = 1,
            cooldownMs = 3000L,
            minScore = 0.5f,
            minOverlapRatio = 0.9f
        )
        val largeDetection = listOf(DetectionResult("person", 0.8f, 0f, 0f, 1f, 1f))

        val output = engine.update(largeDetection, smallFence, 1000L)

        assertEquals(IntrusionState.ACTIVE, output.state)
        assertTrue(output.shouldTriggerAlarm)
    }
}
