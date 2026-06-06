package com.example.myapplication.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface IntrusionEventDao {
    @Insert
    suspend fun insertEvent(event: IntrusionEventEntity): Long

    @Query("SELECT * FROM intrusion_events ORDER BY startedAt DESC")
    fun getAllEvents(): Flow<List<IntrusionEventEntity>>

    @Query("SELECT * FROM intrusion_events WHERE id = :id")
    fun getEventById(id: Long): Flow<IntrusionEventEntity?>

    @Query("DELETE FROM intrusion_events WHERE id = :id")
    suspend fun deleteEvent(id: Long)

    @Query("DELETE FROM intrusion_events")
    suspend fun deleteAllEvents()
}
