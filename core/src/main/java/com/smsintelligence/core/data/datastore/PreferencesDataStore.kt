package com.smsintelligence.core.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sms_collector_prefs")

@Singleton
class PreferencesDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {

    companion object {
        private val KEY_COLLECTION_ENABLED = booleanPreferencesKey("collection_enabled")
        private val KEY_CONSENT_GRANTED = booleanPreferencesKey("consent_granted")
        private val KEY_PERSONAL_FILTER_ENABLED = booleanPreferencesKey("personal_filter_enabled")
        private val KEY_RETENTION_DAYS = intPreferencesKey("retention_days")
        private val KEY_SYNC_ENABLED = booleanPreferencesKey("sync_enabled")
        private val KEY_SYNC_SERVER_URL = stringPreferencesKey("sync_server_url")
        private val KEY_SYNC_ONLY_WIFI = booleanPreferencesKey("sync_only_wifi")
        private val KEY_FIRST_LAUNCH = booleanPreferencesKey("first_launch")
        private val KEY_LAST_SYNC_TIMESTAMP = longPreferencesKey("last_sync_timestamp")
        private val KEY_SMS_PERMISSION_GRANTED = booleanPreferencesKey("sms_permission_granted")
        private val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    // Collection settings
    val isCollectionEnabled: Flow<Boolean> = context.dataStore.data.map {
        it[KEY_COLLECTION_ENABLED] ?: true
    }

    suspend fun isCollectionEnabled(): Boolean {
        return context.dataStore.data.first()[KEY_COLLECTION_ENABLED] ?: true
    }

    suspend fun setCollectionEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_COLLECTION_ENABLED] = enabled }
    }

    // Consent
    val isConsentGranted: Flow<Boolean> = context.dataStore.data.map {
        it[KEY_CONSENT_GRANTED] ?: false
    }

    suspend fun isConsentGranted(): Boolean {
        return context.dataStore.data.first()[KEY_CONSENT_GRANTED] ?: false
    }

    suspend fun setConsentGranted(granted: Boolean) {
        context.dataStore.edit { it[KEY_CONSENT_GRANTED] = granted }
    }

    // Personal filter
    val isPersonalFilterEnabled: Flow<Boolean> = context.dataStore.data.map {
        it[KEY_PERSONAL_FILTER_ENABLED] ?: true
    }

    suspend fun setPersonalFilterEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_PERSONAL_FILTER_ENABLED] = enabled }
    }

    // Retention period (days, 0 = forever)
    val retentionDays: Flow<Int> = context.dataStore.data.map {
        it[KEY_RETENTION_DAYS] ?: 365
    }

    suspend fun setRetentionDays(days: Int) {
        context.dataStore.edit { it[KEY_RETENTION_DAYS] = days }
    }

    // Sync settings
    val isSyncEnabled: Flow<Boolean> = context.dataStore.data.map {
        it[KEY_SYNC_ENABLED] ?: false
    }

    suspend fun setSyncEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SYNC_ENABLED] = enabled }
    }

    val syncServerUrl: Flow<String> = context.dataStore.data.map {
        it[KEY_SYNC_SERVER_URL] ?: ""
    }

    suspend fun setSyncServerUrl(url: String) {
        context.dataStore.edit { it[KEY_SYNC_SERVER_URL] = url }
    }

    val syncOnlyWifi: Flow<Boolean> = context.dataStore.data.map {
        it[KEY_SYNC_ONLY_WIFI] ?: true
    }

    val lastSyncTimestamp: Flow<Long> = context.dataStore.data.map {
        it[KEY_LAST_SYNC_TIMESTAMP] ?: 0L
    }

    suspend fun setLastSyncTimestamp(timestamp: Long) {
        context.dataStore.edit { it[KEY_LAST_SYNC_TIMESTAMP] = timestamp }
    }

    // Onboarding
    val isFirstLaunch: Flow<Boolean> = context.dataStore.data.map {
        it[KEY_FIRST_LAUNCH] ?: true
    }

    val isOnboardingCompleted: Flow<Boolean> = context.dataStore.data.map {
        it[KEY_ONBOARDING_COMPLETED] ?: false
    }

    suspend fun setOnboardingCompleted() {
        context.dataStore.edit {
            it[KEY_ONBOARDING_COMPLETED] = true
            it[KEY_FIRST_LAUNCH] = false
        }
    }

    val isSmsPermissionGranted: Flow<Boolean> = context.dataStore.data.map {
        it[KEY_SMS_PERMISSION_GRANTED] ?: false
    }

    suspend fun setSmsPermissionGranted(granted: Boolean) {
        context.dataStore.edit { it[KEY_SMS_PERMISSION_GRANTED] = granted }
    }
}