package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val notificationSoundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val callRingtoneEnabled: Boolean = true,
    val customRingtoneUri: String? = null,
    val customRingtoneTitle: String? = null,
    val showOnlineStatus: Boolean = true,
    val readReceiptsEnabled: Boolean = true,
    val typingIndicatorsEnabled: Boolean = true,
    val lastSeenVersionCode: Int = 0
)

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "pingchat_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val NOTIFICATION_SOUND = booleanPreferencesKey("notification_sound")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val CALL_RINGTONE = booleanPreferencesKey("call_ringtone")
        val CUSTOM_RINGTONE_URI = stringPreferencesKey("custom_ringtone_uri")
        val CUSTOM_RINGTONE_TITLE = stringPreferencesKey("custom_ringtone_title")
        val SHOW_ONLINE_STATUS = booleanPreferencesKey("show_online_status")
        val READ_RECEIPTS = booleanPreferencesKey("read_receipts")
        val TYPING_INDICATORS = booleanPreferencesKey("typing_indicators")
        val LAST_SEEN_VERSION_CODE = intPreferencesKey("last_seen_version_code")
    }

    val settingsFlow: Flow<AppSettings> = context.applicationContext.settingsDataStore.data
        .catch { err ->
            if (err is IOException) emit(emptyPreferences()) else throw err
        }
        .map { prefs ->
            val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
            val mode = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.SYSTEM
            AppSettings(
                themeMode = mode,
                notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
                notificationSoundEnabled = prefs[Keys.NOTIFICATION_SOUND] ?: true,
                vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
                callRingtoneEnabled = prefs[Keys.CALL_RINGTONE] ?: true,
                customRingtoneUri = prefs[Keys.CUSTOM_RINGTONE_URI]?.takeIf { it.isNotBlank() },
                customRingtoneTitle = prefs[Keys.CUSTOM_RINGTONE_TITLE]?.takeIf { it.isNotBlank() },
                showOnlineStatus = prefs[Keys.SHOW_ONLINE_STATUS] ?: true,
                readReceiptsEnabled = prefs[Keys.READ_RECEIPTS] ?: true,
                typingIndicatorsEnabled = prefs[Keys.TYPING_INDICATORS] ?: true,
                lastSeenVersionCode = prefs[Keys.LAST_SEEN_VERSION_CODE] ?: 0
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.applicationContext.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.applicationContext.settingsDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setNotificationSoundEnabled(enabled: Boolean) {
        context.applicationContext.settingsDataStore.edit { it[Keys.NOTIFICATION_SOUND] = enabled }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.applicationContext.settingsDataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun setCallRingtoneEnabled(enabled: Boolean) {
        context.applicationContext.settingsDataStore.edit { it[Keys.CALL_RINGTONE] = enabled }
    }

    suspend fun setCustomRingtone(uri: String?, title: String?) {
        context.applicationContext.settingsDataStore.edit { prefs ->
            if (uri.isNullOrBlank()) {
                prefs.remove(Keys.CUSTOM_RINGTONE_URI)
                prefs.remove(Keys.CUSTOM_RINGTONE_TITLE)
            } else {
                prefs[Keys.CUSTOM_RINGTONE_URI] = uri
                if (title.isNullOrBlank()) {
                    prefs.remove(Keys.CUSTOM_RINGTONE_TITLE)
                } else {
                    prefs[Keys.CUSTOM_RINGTONE_TITLE] = title
                }
            }
        }
    }

    suspend fun setShowOnlineStatus(enabled: Boolean) {
        context.applicationContext.settingsDataStore.edit { it[Keys.SHOW_ONLINE_STATUS] = enabled }
    }

    suspend fun setReadReceiptsEnabled(enabled: Boolean) {
        context.applicationContext.settingsDataStore.edit { it[Keys.READ_RECEIPTS] = enabled }
    }

    suspend fun setTypingIndicatorsEnabled(enabled: Boolean) {
        context.applicationContext.settingsDataStore.edit { it[Keys.TYPING_INDICATORS] = enabled }
    }

    suspend fun setLastSeenVersionCode(versionCode: Int) {
        context.applicationContext.settingsDataStore.edit { it[Keys.LAST_SEEN_VERSION_CODE] = versionCode }
    }
}
