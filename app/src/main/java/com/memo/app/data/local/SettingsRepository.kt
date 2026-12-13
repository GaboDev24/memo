package com.memo.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.memoDataStore: DataStore<Preferences> by preferencesDataStore(name = "memo_settings")

/** Preferencias de usuario almacenadas localmente con DataStore. */
data class AppSettings(
    val notificationsMasterEnabled: Boolean = true,
    val noteNotificationsEnabled: Boolean = true,
    val monthlySummaryNotificationEnabled: Boolean = true,
    val flameLitNotificationEnabled: Boolean = true,
    val defaultWindowStartMinutes: Int = 8 * 60, // 08:00
    val defaultWindowEndMinutes: Int = 23 * 60,  // 23:00
    val darkThemeEnabled: Boolean = true,
    val debugShortIntervalsEnabled: Boolean = false,
    val autoCheckUpdatesEnabled: Boolean = true,
    val lastUpdateCheckEpoch: Long = 0L,
    val latestKnownVersion: String = "",
    val latestReleaseNotes: String = "",
    val latestApkUrl: String = "",
    val latestChecksumUrl: String = "",
    val lastClosedDate: String = "",
    val cloudEnabled: Boolean = false,
    val cloudDatabaseName: String = "memo_db",
    val cloudStorageProjectId: String = "",
    val lastCloudSyncEpoch: Long = 0L
)

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val NOTIFICATIONS_MASTER = booleanPreferencesKey("notifications_master")
        val NOTE_NOTIFICATIONS = booleanPreferencesKey("note_notifications")
        val MONTHLY_SUMMARY_NOTIF = booleanPreferencesKey("monthly_summary_notif")
        val FLAME_LIT_NOTIF = booleanPreferencesKey("flame_lit_notif")
        val DEFAULT_WINDOW_START = intPreferencesKey("default_window_start")
        val DEFAULT_WINDOW_END = intPreferencesKey("default_window_end")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val DEBUG_SHORT_INTERVALS = booleanPreferencesKey("debug_short_intervals")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val LAST_UPDATE_CHECK = longPreferencesKey("last_update_check")
        val LATEST_KNOWN_VERSION = stringPreferencesKey("latest_known_version")
        val LATEST_RELEASE_NOTES = stringPreferencesKey("latest_release_notes")
        val LATEST_APK_URL = stringPreferencesKey("latest_apk_url")
        val LATEST_CHECKSUM_URL = stringPreferencesKey("latest_checksum_url")
        val LAST_CLOSED_DATE = stringPreferencesKey("last_closed_date")
        val CLOUD_ENABLED = booleanPreferencesKey("cloud_enabled")
        val CLOUD_DB_NAME = stringPreferencesKey("cloud_db_name")
        val CLOUD_PROJECT_ID = stringPreferencesKey("cloud_project_id")
        val LAST_CLOUD_SYNC = longPreferencesKey("last_cloud_sync")
    }

    val settingsFlow: Flow<AppSettings> = context.memoDataStore.data.map { prefs ->
        AppSettings(
            notificationsMasterEnabled = prefs[Keys.NOTIFICATIONS_MASTER] ?: true,
            noteNotificationsEnabled = prefs[Keys.NOTE_NOTIFICATIONS] ?: true,
            monthlySummaryNotificationEnabled = prefs[Keys.MONTHLY_SUMMARY_NOTIF] ?: true,
            flameLitNotificationEnabled = prefs[Keys.FLAME_LIT_NOTIF] ?: true,
            defaultWindowStartMinutes = prefs[Keys.DEFAULT_WINDOW_START] ?: (8 * 60),
            defaultWindowEndMinutes = prefs[Keys.DEFAULT_WINDOW_END] ?: (23 * 60),
            darkThemeEnabled = prefs[Keys.DARK_THEME] ?: true,
            debugShortIntervalsEnabled = prefs[Keys.DEBUG_SHORT_INTERVALS] ?: false,
            autoCheckUpdatesEnabled = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            lastUpdateCheckEpoch = prefs[Keys.LAST_UPDATE_CHECK] ?: 0L,
            latestKnownVersion = prefs[Keys.LATEST_KNOWN_VERSION] ?: "",
            latestReleaseNotes = prefs[Keys.LATEST_RELEASE_NOTES] ?: "",
            latestApkUrl = prefs[Keys.LATEST_APK_URL] ?: "",
            latestChecksumUrl = prefs[Keys.LATEST_CHECKSUM_URL] ?: "",
            lastClosedDate = prefs[Keys.LAST_CLOSED_DATE] ?: "",
            cloudEnabled = prefs[Keys.CLOUD_ENABLED] ?: false,
            cloudDatabaseName = prefs[Keys.CLOUD_DB_NAME] ?: "memo_db",
            cloudStorageProjectId = prefs[Keys.CLOUD_PROJECT_ID] ?: "",
            lastCloudSyncEpoch = prefs[Keys.LAST_CLOUD_SYNC] ?: 0L
        )
    }

    suspend fun getSettings(): AppSettings = settingsFlow.first()

    suspend fun setNotificationsMaster(enabled: Boolean) {
        context.memoDataStore.edit { it[Keys.NOTIFICATIONS_MASTER] = enabled }
    }

    suspend fun setNoteNotifications(enabled: Boolean) {
        context.memoDataStore.edit { it[Keys.NOTE_NOTIFICATIONS] = enabled }
    }

    suspend fun setMonthlySummaryNotification(enabled: Boolean) {
        context.memoDataStore.edit { it[Keys.MONTHLY_SUMMARY_NOTIF] = enabled }
    }

    suspend fun setFlameLitNotification(enabled: Boolean) {
        context.memoDataStore.edit { it[Keys.FLAME_LIT_NOTIF] = enabled }
    }

    suspend fun setDefaultWindow(startMinutes: Int, endMinutes: Int) {
        context.memoDataStore.edit {
            it[Keys.DEFAULT_WINDOW_START] = startMinutes
            it[Keys.DEFAULT_WINDOW_END] = endMinutes
        }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.memoDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setDebugShortIntervals(enabled: Boolean) {
        context.memoDataStore.edit { it[Keys.DEBUG_SHORT_INTERVALS] = enabled }
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.memoDataStore.edit { it[Keys.AUTO_CHECK_UPDATES] = enabled }
    }

    suspend fun saveUpdateCheckResult(
        checkedAtEpoch: Long,
        version: String,
        notes: String,
        apkUrl: String,
        checksumUrl: String
    ) {
        context.memoDataStore.edit {
            it[Keys.LAST_UPDATE_CHECK] = checkedAtEpoch
            it[Keys.LATEST_KNOWN_VERSION] = version
            it[Keys.LATEST_RELEASE_NOTES] = notes
            it[Keys.LATEST_APK_URL] = apkUrl
            it[Keys.LATEST_CHECKSUM_URL] = checksumUrl
        }
    }

    suspend fun setLastClosedDate(date: String) {
        context.memoDataStore.edit { it[Keys.LAST_CLOSED_DATE] = date }
    }

    suspend fun setCloudConfig(enabled: Boolean, databaseName: String, projectId: String) {
        context.memoDataStore.edit {
            it[Keys.CLOUD_ENABLED] = enabled
            it[Keys.CLOUD_DB_NAME] = databaseName
            it[Keys.CLOUD_PROJECT_ID] = projectId
        }
    }

    suspend fun setLastCloudSyncEpoch(epoch: Long) {
        context.memoDataStore.edit { it[Keys.LAST_CLOUD_SYNC] = epoch }
    }
}
