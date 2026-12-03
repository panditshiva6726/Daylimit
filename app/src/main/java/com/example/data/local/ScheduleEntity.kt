package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.DayOfWeek
import java.time.LocalTime

/**
 * Stores scheduled blocking windows (e.g. "Study Hours 18:00 - 22:00 Mon-Fri").
 * daysMask encodes DayOfWeek.value (1=Monday .. 7=Sunday) as bit flags (1 shl (day - 1)).
 */
@Entity(tableName = "schedules")
data class ScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val daysMask: Int,
    val isEnabled: Boolean = true,
) {
    fun containsDay(dayOfWeek: DayOfWeek): Boolean {
        val bit = 1 shl (dayOfWeek.value - 1)
        return (daysMask and bit) != 0
    }

    fun isActiveAt(dayOfWeek: DayOfWeek, time: LocalTime): Boolean {
        if (!isEnabled) return false
        val startMinutes = startHour * 60 + startMinute
        val endMinutes = endHour * 60 + endMinute
        val currentMinutes = time.hour * 60 + time.minute

        return if (startMinutes <= endMinutes) {
            // Same-day schedule (e.g. 09:00 -> 17:00)
            containsDay(dayOfWeek) && currentMinutes in startMinutes until endMinutes
        } else {
            // Overnight schedule (e.g. 22:00 -> 06:00)
            val prevDay = dayOfWeek.minus(1)
            (containsDay(dayOfWeek) && currentMinutes >= startMinutes) ||
                (containsDay(prevDay) && currentMinutes < endMinutes)
        }
    }

    companion object {
        const val WEEKDAYS_MASK = 0b0011111 // Mon..Fri
        const val ALL_DAYS_MASK = 0b1111111 // Mon..Sun

        fun maskForDays(days: Set<DayOfWeek>): Int {
            var mask = 0
            for (day in days) {
                mask = mask or (1 shl (day.value - 1))
            }
            return mask
        }
    }
}
