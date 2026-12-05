package com.example.core

import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object GeoUtils {
    // Center of India (near Nagpur / Madhya Pradesh)
    const val INDIA_CENTER_LAT = 22.3511
    const val INDIA_CENTER_LNG = 78.6677
    const val INDIA_DEFAULT_ZOOM = 5.2

    // Default fallback origin (New Delhi) when location permission is not granted
    const val DEFAULT_ORIGIN_LAT = 28.6139
    const val DEFAULT_ORIGIN_LNG = 77.2090
    const val DEFAULT_ORIGIN_LABEL = "New Delhi"

    // Bounding box strictly for India
    const val INDIA_NORTH = 37.6
    const val INDIA_SOUTH = 6.4
    const val INDIA_WEST = 67.5
    const val INDIA_EAST = 97.6

    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusKm * c
    }

    fun formatDistance(km: Double): String {
        return when {
            km < 1.0 -> "${(km * 1000).toInt()} m"
            km < 100.0 -> String.format(Locale.US, "%.1f km", km)
            else -> "${km.toInt()} km"
        }
    }

    fun formatDuration(minutes: Int): String {
        val hrs = minutes / 60
        val mins = minutes % 60
        return when {
            hrs == 0 -> "$mins min"
            mins == 0 -> "$hrs hr"
            else -> "$hrs hr $mins min"
        }
    }
}
