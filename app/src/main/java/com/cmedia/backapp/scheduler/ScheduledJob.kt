package com.cmedia.backapp.scheduler

import kotlinx.serialization.Serializable

@Serializable
data class ScheduledJob(
    val id: String,
    val enabled: Boolean,
    val startHour: Int,
    val startMinute: Int,
    val durationMinutes: Int,
    val daysOfWeek: Set<Int> = setOf(0, 1, 2, 3, 4, 5, 6), // 0 = Sunday, 6 = Saturday
) {
    fun getEndHour(): Int {
        val totalMinutes = startHour * 60 + startMinute + durationMinutes
        return (totalMinutes / 60) % 24
    }

    fun getEndMinute(): Int {
        val totalMinutes = startHour * 60 + startMinute + durationMinutes
        return totalMinutes % 60
    }
}

