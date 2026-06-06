package com.example.myapplication.camera

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.YuvImage
import androidx.camera.core.ImageProxy
import java.io.ByteArrayOutputStream

fun ImageProxy.toBitmapCompat(): Bitmap? {
    if (format != ImageFormat.YUV_420_888) return null

    val imageCropRect = cropRect
    val nv21 = yuv420ToNv21(this)
    val yuvImage = YuvImage(nv21, ImageFormat.NV21, imageCropRect.width(), imageCropRect.height(), null)
    val output = ByteArrayOutputStream()
    yuvImage.compressToJpeg(Rect(0, 0, imageCropRect.width(), imageCropRect.height()), 80, output)
    val jpegBytes = output.toByteArray()
    val bitmap = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size) ?: return null

    val rotation = imageInfo.rotationDegrees
    if (rotation == 0) return bitmap

    val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}

private fun yuv420ToNv21(image: ImageProxy): ByteArray {
    val crop = image.cropRect
    val width = crop.width()
    val height = crop.height()
    val yPlane = image.planes[0]
    val uPlane = image.planes[1]
    val vPlane = image.planes[2]

    val nv21 = ByteArray(width * height * 3 / 2)
    copyLumaPlane(
        plane = yPlane,
        cropLeft = crop.left,
        cropTop = crop.top,
        width = width,
        height = height,
        output = nv21
    )
    copyChromaPlanes(
        uPlane = uPlane,
        vPlane = vPlane,
        cropLeft = crop.left / 2,
        cropTop = crop.top / 2,
        width = width / 2,
        height = height / 2,
        output = nv21,
        outputOffset = width * height
    )

    return nv21
}

private fun copyLumaPlane(
    plane: ImageProxy.PlaneProxy,
    cropLeft: Int,
    cropTop: Int,
    width: Int,
    height: Int,
    output: ByteArray
) {
    val buffer = plane.buffer.duplicate()
    var outputIndex = 0
    for (rowIndex in 0 until height) {
        val rowOffset = (rowIndex + cropTop) * plane.rowStride
        for (columnIndex in 0 until width) {
            val inputIndex = rowOffset + (columnIndex + cropLeft) * plane.pixelStride
            output[outputIndex++] = buffer.get(inputIndex)
        }
    }
}

private fun copyChromaPlanes(
    uPlane: ImageProxy.PlaneProxy,
    vPlane: ImageProxy.PlaneProxy,
    cropLeft: Int,
    cropTop: Int,
    width: Int,
    height: Int,
    output: ByteArray,
    outputOffset: Int
) {
    val uBuffer = uPlane.buffer.duplicate()
    val vBuffer = vPlane.buffer.duplicate()
    var outputIndex = outputOffset

    for (rowIndex in 0 until height) {
        val uRowOffset = (rowIndex + cropTop) * uPlane.rowStride
        val vRowOffset = (rowIndex + cropTop) * vPlane.rowStride
        for (columnIndex in 0 until width) {
            val uInputIndex = uRowOffset + (columnIndex + cropLeft) * uPlane.pixelStride
            val vInputIndex = vRowOffset + (columnIndex + cropLeft) * vPlane.pixelStride
            output[outputIndex++] = vBuffer.get(vInputIndex)
            output[outputIndex++] = uBuffer.get(uInputIndex)
        }
    }
}
