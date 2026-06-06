package com.example.myapplication.data.repository

import com.example.myapplication.data.local.IntrusionEventDao
import com.example.myapplication.data.local.IntrusionEventEntity
import com.example.myapplication.model.MonitorMode
import kotlinx.coroutines.flow.Flow

class EventRepository(private val eventDao: IntrusionEventDao) {
    val events: Flow<List<IntrusionEventEntity>> = eventDao.getAllEvents()

    fun event(id: Long): Flow<IntrusionEventEntity?> = eventDao.getEventById(id)

    suspend fun recordIntrusion(
        mode: MonitorMode,
        fenceId: Long?,
        imagePath: String,
        confidence: Float
    ) {
        eventDao.insertEvent(
            IntrusionEventEntity(
                mode = mode.name,
                fenceId = fenceId,
                startedAt = System.currentTimeMillis(),
                imagePath = imagePath,
                confidence = confidence,
                status = "ACTIVE"
            )
        )
    }

    suspend fun deleteEvent(id: Long) {
        eventDao.deleteEvent(id)
    }

    suspend fun deleteAllEvents() {
        eventDao.deleteAllEvents()
    }
}
