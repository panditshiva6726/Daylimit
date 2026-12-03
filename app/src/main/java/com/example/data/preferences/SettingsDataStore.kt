package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.security.MessageDigest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.limitItDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "limitit_settings")

data class LimitItPreferences(
    val blockingEnabled: Boolean = true,
    val focusEndTimestampMs: Long = 0L,
    val focusDurationMinutes: Int = 25,
    val strictModeEnabled: Boolean = false,
    val hasPinConfigured: Boolean = false,
    val onboardingDismissed: Boolean = false,
)

/**
 * Stores global LimitIt preferences in Jetpack DataStore:
 * - Master blocking toggle
 * - Active Focus Mode end timestamp (cannot be cancelled early)
 * - Strict Mode enablement and SHA-256 PIN hash
 * - Onboarding completion state
 */
class SettingsDataStore(private val context: Context) {

    private object Keys {
        val BLOCKING_ENABLED = booleanPreferencesKey("blocking_enabled")
        val FOCUS_END_TIMESTAMP_MS = longPreferencesKey("focus_end_timestamp_ms")
        val FOCUS_DURATION_MINUTES = intPreferencesKey("focus_duration_minutes")
        val STRICT_MODE_ENABLED = booleanPreferencesKey("strict_mode_enabled")
        val STRICT_PIN_HASH = stringPreferencesKey("strict_pin_hash")
        val ONBOARDING_DISMISSED = booleanPreferencesKey("onboarding_dismissed")
    }

    val preferencesFlow: Flow<LimitItPreferences> =
        context.limitItDataStore.data.map { prefs ->
            LimitItPreferences(
                blockingEnabled = prefs[Keys.BLOCKING_ENABLED] ?: true,
                focusEndTimestampMs = prefs[Keys.FOCUS_END_TIMESTAMP_MS] ?: 0L,
                focusDurationMinutes = prefs[Keys.FOCUS_DURATION_MINUTES] ?: 25,
                strictModeEnabled = prefs[Keys.STRICT_MODE_ENABLED] ?: false,
                hasPinConfigured = !prefs[Keys.STRICT_PIN_HASH].isNullOrEmpty(),
                onboardingDismissed = prefs[Keys.ONBOARDING_DISMISSED] ?: false,
            )
        }

    suspend fun getSnapshot(): LimitItPreferences = preferencesFlow.first()

    suspend fun setBlockingEnabled(enabled: Boolean) {
        context.limitItDataStore.edit { it[Keys.BLOCKING_ENABLED] = enabled }
    }

    suspend fun startFocusSession(durationMinutes: Int) {
        val endMs = System.currentTimeMillis() + durationMinutes * 60_000L
        context.limitItDataStore.edit {
            it[Keys.FOCUS_DURATION_MINUTES] = durationMinutes
            it[Keys.FOCUS_END_TIMESTAMP_MS] = endMs
        }
    }

    suspend fun clearExpiredFocusSession() {
        context.limitItDataStore.edit { prefs ->
            val endMs = prefs[Keys.FOCUS_END_TIMESTAMP_MS] ?: 0L
            if (endMs > 0L && System.currentTimeMillis() >= endMs) {
                prefs[Keys.FOCUS_END_TIMESTAMP_MS] = 0L
            }
        }
    }

    suspend fun setStrictMode(enabled: Boolean, pin: String? = null) {
        context.limitItDataStore.edit { prefs ->
            prefs[Keys.STRICT_MODE_ENABLED] = enabled
            if (!pin.isNullOrBlank()) {
                prefs[Keys.STRICT_PIN_HASH] = hashPin(pin)
            }
        }
    }

    suspend fun updatePin(newPin: String) {
        context.limitItDataStore.edit { it[Keys.STRICT_PIN_HASH] = hashPin(newPin) }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val storedHash = context.limitItDataStore.data.first()[Keys.STRICT_PIN_HASH] ?: ""
        return storedHash.isNotEmpty() && storedHash == hashPin(pin)
    }

    suspend fun setOnboardingDismissed(dismissed: Boolean) {
        context.limitItDataStore.edit { it[Keys.ONBOARDING_DISMISSED] = dismissed }
    }

    private fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(pin.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
