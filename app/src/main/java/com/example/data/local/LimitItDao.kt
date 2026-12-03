package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LimitItDao {

    @Query("SELECT * FROM limited_apps ORDER BY isEnabled DESC, appName ASC")
    fun observeLimitedApps(): Flow<List<LimitedAppEntity>>

    @Query("SELECT * FROM limited_apps WHERE isEnabled = 1")
    suspend fun getEnabledLimitedApps(): List<LimitedAppEntity>

    @Query("SELECT * FROM limited_apps WHERE packageName = :packageName LIMIT 1")
    suspend fun getLimitedApp(packageName: String): LimitedAppEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLimitedApp(app: LimitedAppEntity)

    @Query("DELETE FROM limited_apps WHERE packageName = :packageName")
    suspend fun deleteLimitedApp(packageName: String)

    @Query("SELECT * FROM schedules ORDER BY startHour ASC, startMinute ASC")
    fun observeSchedules(): Flow<List<ScheduleEntity>>

    @Query("SELECT * FROM schedules WHERE isEnabled = 1")
    suspend fun getEnabledSchedules(): List<ScheduleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedule(schedule: ScheduleEntity)

    @Update
    suspend fun updateSchedule(schedule: ScheduleEntity)

    @Query("DELETE FROM schedules WHERE id = :id")
    suspend fun deleteScheduleById(id: Int)

    @Insert
    suspend fun insertBlockEvent(event: BlockEventEntity)

    @Query("SELECT COUNT(*) FROM block_events WHERE dateKey = :dateKey")
    fun observeTotalBlockCount(dateKey: String): Flow<Int>

    @Query(
        "SELECT packageName, appName, COUNT(*) as count FROM block_events " +
            "WHERE dateKey = :dateKey GROUP BY packageName ORDER BY count DESC"
    )
    fun observeBlockCountsByApp(dateKey: String): Flow<List<AppBlockCount>>

    @Query("SELECT * FROM block_events WHERE dateKey = :dateKey ORDER BY timestamp DESC LIMIT 20")
    fun observeRecentBlockEvents(dateKey: String): Flow<List<BlockEventEntity>>
}
