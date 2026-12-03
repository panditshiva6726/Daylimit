package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class BlockReason(val label: String) {
    LIMIT_REACHED("Daily Limit Reached"),
    SCHEDULE("Blocked by Schedule"),
    FOCUS_MODE("Focus Mode Active"),
}

/**
 * Logs every time LimitIt blocks a distracting app so the Stats screen
 * can display how many times blocking triggered today.
 */
@Entity(tableName = "block_events")
data class BlockEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val packageName: String,
    val appName: String,
    val reason: String,
    val dateKey: String,
    val timestamp: Long = System.currentTimeMillis(),
)

data class AppBlockCount(
    val packageName: String,
    val appName: String,
    val count: Int,
)
