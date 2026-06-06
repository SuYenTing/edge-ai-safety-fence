package com.example.myapplication.detection

import android.content.Context
import android.graphics.Bitmap
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.objectdetector.ObjectDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PersonDetector(
    private val context: Context,
    private val modelAssetPath: String = MODEL_ASSET_PATH,
    private var minScore: Float = 0.5f
) {
    suspend fun isModelBundled(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            context.assets.open(modelAssetPath).use { it.available() > 0 }
        }.getOrDefault(false)
    }

    suspend fun detect(bitmap: Bitmap): List<DetectionResult> = withContext(Dispatchers.Default) {
        if (!isModelBundled()) {
            return@withContext emptyList()
        }

        val detector = objectDetector ?: createDetector().also { objectDetector = it }
        val image = BitmapImageBuilder(bitmap).build()

        runCatching {
            detector.detect(image).detections().mapNotNull { detection ->
                val category = detection.categories()
                    .maxByOrNull { it.score() }
                    ?: return@mapNotNull null
                val label = category.categoryName()
                val score = category.score()
                if (!label.equals("person", ignoreCase = true) || score < minScore) {
                    return@mapNotNull null
                }

                val box = detection.boundingBox()
                DetectionResult(
                    label = label,
                    score = score,
                    left = (box.left / bitmap.width).coerceIn(0f, 1f),
                    top = (box.top / bitmap.height).coerceIn(0f, 1f),
                    right = (box.right / bitmap.width).coerceIn(0f, 1f),
                    bottom = (box.bottom / bitmap.height).coerceIn(0f, 1f)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun close() {
        objectDetector?.close()
        objectDetector = null
    }

    fun setMinScore(score: Float) {
        val normalized = score.coerceIn(0f, 1f)
        if (normalized != minScore) {
            minScore = normalized
            close()
        }
    }

    private fun createDetector(): ObjectDetector {
        val baseOptions = BaseOptions.builder()
            .setModelAssetPath(modelAssetPath)
            .build()
        val options = ObjectDetector.ObjectDetectorOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.IMAGE)
            .setScoreThreshold(minScore)
            .setMaxResults(5)
            .setCategoryAllowlist(listOf("person"))
            .build()
        return ObjectDetector.createFromOptions(context, options)
    }

    companion object {
        const val MODEL_ASSET_PATH = "models/efficientdet_lite0.tflite"
    }

    private var objectDetector: ObjectDetector? = null
}
