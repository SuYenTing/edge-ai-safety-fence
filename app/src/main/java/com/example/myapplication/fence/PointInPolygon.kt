package com.example.myapplication.fence

object PointInPolygon {
    fun isPointInPolygon(x: Float, y: Float, polygon: List<FencePoint>): Boolean {
        if (polygon.size < 3) return false

        var inside = false
        var j = polygon.lastIndex

        for (i in polygon.indices) {
            val xi = polygon[i].x
            val yi = polygon[i].y
            val xj = polygon[j].x
            val yj = polygon[j].y

            val intersect = ((yi > y) != (yj > y)) &&
                (x < (xj - xi) * (y - yi) / ((yj - yi) + 0.000001f) + xi)

            if (intersect) inside = !inside
            j = i
        }

        return inside
    }
}
