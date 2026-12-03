package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [LimitedAppEntity::class, ScheduleEntity::class, BlockEventEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class LimitItDatabase : RoomDatabase() {
    abstract fun limitItDao(): LimitItDao

    companion object {
        @Volatile private var INSTANCE: LimitItDatabase? = null

        fun getInstance(context: Context): LimitItDatabase {
            return INSTANCE
                ?: synchronized(this) {
                    INSTANCE
                        ?: Room.databaseBuilder(
                                context.applicationContext,
                                LimitItDatabase::class.java,
                                "limitit_db",
                            )
                            .build()
                            .also { INSTANCE = it }
                }
        }
    }
}
