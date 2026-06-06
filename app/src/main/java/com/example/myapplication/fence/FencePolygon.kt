package com.example.myapplication.fence

data class FencePolygon(
    val id: Long = 0L,
    val name: String = "Default Fence",
    val points: List<FencePoint>
)
