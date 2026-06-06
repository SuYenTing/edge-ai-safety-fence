package com.example.myapplication.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface FenceDao {
    @Query("SELECT * FROM fences ORDER BY updatedAt DESC LIMIT 1")
    fun getActiveFence(): Flow<FenceEntity?>

    @Upsert
    suspend fun upsertFence(fence: FenceEntity): Long

    @Query("DELETE FROM fences WHERE id = :id")
    suspend fun deleteFence(id: Long)
}
