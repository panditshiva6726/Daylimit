package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Stores each user-selected app and its daily time limit in minutes.
 * dailyLimitMinutes == 0 means the app is always blocked immediately when enabled.
 */
@Entity(tableName = "limited_apps")
data class LimitedAppEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val dailyLimitMinutes: Int = 30,
    val isEnabled: Boolean = true,
)
