package com.example.myapplication.detection

import com.example.myapplication.fence.FencePolygon
import com.example.myapplication.fence.FencePoint
import com.example.myapplication.model.IntrusionOutput
import com.example.myapplication.model.IntrusionState
import kotlin.math.abs

class IntrusionEngine(
    private val requiredFrames: Int = 0,
    private val requiredDurationMs: Long = 3000L,
    private val cooldownMs: Long = 3000L,
    private val minScore: Float = 0.5f,
    private val minOverlapRatio: Float = 0.2f
) {
    private var state: IntrusionState = IntrusionState.IDLE
    private var matchingFrames = 0
    private var intrusionStartedAt: Long? = null
    private var cooldownUntil = 0L

    fun update(
        detections: List<DetectionResult>,
        fence: FencePolygon?,
        now: Long
    ): IntrusionOutput {
        if (state == IntrusionState.COOLDOWN && now < cooldownUntil) {
            return IntrusionOutput(state = state, shouldTriggerAlarm = false, shouldCapturePhoto = false)
        }

        if (state == IntrusionState.COOLDOWN && now >= cooldownUntil) {
            state = IntrusionState.IDLE
            matchingFrames = 0
            intrusionStartedAt = null
        }

        val strongestIntruder = detections
            .asSequence()
            .filter { it.label.equals("person", ignoreCase = true) && it.score >= minScore }
            .filter { detection ->
                fence?.let { overlapRatio(detection, it) >= minOverlapRatio } ?: false
            }
            .maxByOrNull { it.score }

        if (strongestIntruder == null) {
            state = IntrusionState.IDLE
            matchingFrames = 0
            intrusionStartedAt = null
            return IntrusionOutput(state = state, shouldTriggerAlarm = false, shouldCapturePhoto = false)
        }

        val isReadyToAlarm = if (requiredFrames > 0) {
            matchingFrames += 1
            matchingFrames >= requiredFrames
        } else {
            val startedAt = intrusionStartedAt ?: now.also { intrusionStartedAt = it }
            now - startedAt >= requiredDurationMs
        }

        if (!isReadyToAlarm) {
            state = IntrusionState.PENDING
            return IntrusionOutput(
                state = state,
                shouldTriggerAlarm = false,
                shouldCapturePhoto = false,
                currentConfidence = strongestIntruder.score
            )
        }

        state = IntrusionState.ACTIVE
        cooldownUntil = now + cooldownMs
        matchingFrames = 0
        intrusionStartedAt = null
        state = IntrusionState.COOLDOWN

        return IntrusionOutput(
            state = IntrusionState.ACTIVE,
            shouldTriggerAlarm = true,
            shouldCapturePhoto = true,
            currentConfidence = strongestIntruder.score
        )
    }

    fun reset() {
        state = IntrusionState.IDLE
        matchingFrames = 0
        intrusionStartedAt = null
        cooldownUntil = 0L
    }

    private fun overlapRatio(detection: DetectionResult, fence: FencePolygon): Float {
        if (fence.points.size < 3) return 0f

        val left = minOf(detection.left, detection.right)
        val right = maxOf(detection.left, detection.right)
        val top = minOf(detection.top, detection.bottom)
        val bottom = maxOf(detection.top, detection.bottom)
        val detectionArea = ((right - left) * (bottom - top)).coerceAtLeast(0f)
        val fenceArea = polygonArea(fence.points)
        if (detectionArea <= 0f || fenceArea <= 0f) return 0f

        val intersectionArea = polygonArea(
            clipPolygonToRect(
                polygon = fence.points,
                left = left,
                top = top,
                right = right,
                bottom = bottom
            )
        )
        if (intersectionArea <= 0f) return 0f

        return maxOf(intersectionArea / detectionArea, intersectionArea / fenceArea).coerceIn(0f, 1f)
    }

    private fun clipPolygonToRect(
        polygon: List<FencePoint>,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float
    ): List<FencePoint> {
        var output = polygon
        output = clipPolygon(output, { it.x >= left }, { start, end -> intersectVertical(start, end, left) })
        output = clipPolygon(output, { it.x <= right }, { start, end -> intersectVertical(start, end, right) })
        output = clipPolygon(output, { it.y >= top }, { start, end -> intersectHorizontal(start, end, top) })
        output = clipPolygon(output, { it.y <= bottom }, { start, end -> intersectHorizontal(start, end, bottom) })
        return output
    }

    private fun clipPolygon(
        polygon: List<FencePoint>,
        isInside: (FencePoint) -> Boolean,
        intersection: (FencePoint, FencePoint) -> FencePoint
    ): List<FencePoint> {
        if (polygon.isEmpty()) return emptyList()

        val clipped = mutableListOf<FencePoint>()
        var previous = polygon.last()
        var wasPreviousInside = isInside(previous)

        polygon.forEach { current ->
            val isCurrentInside = isInside(current)
            if (isCurrentInside) {
                if (!wasPreviousInside) clipped += intersection(previous, current)
                clipped += current
            } else if (wasPreviousInside) {
                clipped += intersection(previous, current)
            }
            previous = current
            wasPreviousInside = isCurrentInside
        }

        return clipped
    }

    private fun intersectVertical(start: FencePoint, end: FencePoint, x: Float): FencePoint {
        val deltaX = end.x - start.x
        if (abs(deltaX) < EPSILON) return FencePoint(x, start.y)
        val t = ((x - start.x) / deltaX).coerceIn(0f, 1f)
        return FencePoint(x, start.y + (end.y - start.y) * t)
    }

    private fun intersectHorizontal(start: FencePoint, end: FencePoint, y: Float): FencePoint {
        val deltaY = end.y - start.y
        if (abs(deltaY) < EPSILON) return FencePoint(start.x, y)
        val t = ((y - start.y) / deltaY).coerceIn(0f, 1f)
        return FencePoint(start.x + (end.x - start.x) * t, y)
    }

    private fun polygonArea(points: List<FencePoint>): Float {
        if (points.size < 3) return 0f

        var area = 0f
        points.forEachIndexed { index, point ->
            val next = points[(index + 1) % points.size]
            area += point.x * next.y - next.x * point.y
        }
        return abs(area) / 2f
    }

    companion object {
        private const val EPSILON = 0.000001f
    }
}
