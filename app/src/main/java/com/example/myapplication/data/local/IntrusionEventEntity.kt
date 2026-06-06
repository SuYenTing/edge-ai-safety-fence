package com.example.myapplication.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "intrusion_events")
data class IntrusionEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mode: String,
    val fenceId: Long?,
    val startedAt: Long,
    val endedAt: Long? = null,
    val imagePath: String,
    val confidence: Float,
    val status: String
)
