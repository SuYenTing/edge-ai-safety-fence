package com.example.myapplication.data.repository

import com.example.myapplication.data.local.FenceDao
import com.example.myapplication.data.local.FenceEntity
import com.example.myapplication.fence.FencePoint
import com.example.myapplication.fence.FencePolygon
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray

class FenceRepository(private val fenceDao: FenceDao) {
    val activeFence: Flow<FencePolygon?> = fenceDao.getActiveFence().map { it?.toDomain() }

    suspend fun saveFence(fence: FencePolygon) {
        val now = System.currentTimeMillis()
        fenceDao.upsertFence(
            FenceEntity(
                id = fence.id,
                name = fence.name,
                pointsJson = fence.points.toJson(),
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun deleteFence(id: Long) {
        fenceDao.deleteFence(id)
    }
}

private fun FenceEntity.toDomain(): FencePolygon =
    FencePolygon(id = id, name = name, points = pointsJson.toFencePoints())

private fun List<FencePoint>.toJson(): String {
    val array = JSONArray()
    forEach { point ->
        array.put(JSONArray().put(point.x.toDouble()).put(point.y.toDouble()))
    }
    return array.toString()
}

private fun String.toFencePoints(): List<FencePoint> {
    val array = JSONArray(this)
    return buildList {
        for (index in 0 until array.length()) {
            val point = array.getJSONArray(index)
            add(FencePoint(point.getDouble(0).toFloat(), point.getDouble(1).toFloat()))
        }
    }
}
