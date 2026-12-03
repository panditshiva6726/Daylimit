package com.example

import android.app.Application
import com.example.data.local.LimitItDatabase
import com.example.data.preferences.SettingsDataStore
import com.example.data.repository.LimitItRepository
import com.example.data.usage.UsageTracker

/**
 * Application-level container providing the Room database, DataStore,
 * UsageTracker, and LimitItRepository across Activities and Background Services.
 */
class LimitItApplication : Application() {

    val database: LimitItDatabase by lazy { LimitItDatabase.getInstance(this) }
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(this) }
    val usageTracker: UsageTracker by lazy { UsageTracker(this) }
    val repository: LimitItRepository by lazy {
        LimitItRepository(
            dao = database.limitItDao(),
            settings = settingsDataStore,
            usageTracker = usageTracker,
        )
    }
}
