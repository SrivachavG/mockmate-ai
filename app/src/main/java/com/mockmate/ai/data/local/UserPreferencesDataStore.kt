package com.mockmate.ai.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mockmate.ai.domain.model.CodingLanguage
import com.mockmate.ai.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mockmate_prefs")

class UserPreferencesDataStore(private val context: Context) {

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val FCM_TOKEN = stringPreferencesKey("fcm_token")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val TTS_RATE = floatPreferencesKey("tts_rate")
        val DEFAULT_CAMERA = booleanPreferencesKey("default_camera")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val REMINDER_TIME = stringPreferencesKey("reminder_time")
        val PREFERRED_LANGUAGE = stringPreferencesKey("preferred_language")
        val DEMO_MODE = booleanPreferencesKey("demo_mode")
    }

    val isOnboardingDone: Flow<Boolean> = context.dataStore.data.map { it[Keys.ONBOARDING_DONE] ?: false }
    val activeUserId: Flow<String?> = context.dataStore.data.map { it[Keys.ACTIVE_USER_ID] }
    val accessToken: Flow<String?> = context.dataStore.data.map { it[Keys.ACCESS_TOKEN] }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            autoSpeakQuestions = prefs[Keys.AUTO_SPEAK] ?: true,
            ttsSpeechRate = prefs[Keys.TTS_RATE] ?: 1.0f,
            defaultCameraEnabled = prefs[Keys.DEFAULT_CAMERA] ?: true,
            practiceRemindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: true,
            reminderTimeLabel = prefs[Keys.REMINDER_TIME] ?: "19:00",
            preferredLanguage = CodingLanguage.fromId(prefs[Keys.PREFERRED_LANGUAGE] ?: "python"),
            isDemoMode = prefs[Keys.DEMO_MODE] ?: true
        )
    }

    suspend fun getAccessToken(): String? = context.dataStore.data.first()[Keys.ACCESS_TOKEN]
    suspend fun getActiveUserId(): String? = context.dataStore.data.first()[Keys.ACTIVE_USER_ID]

    suspend fun setOnboardingDone(done: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun saveAuthSession(userId: String, accessToken: String?, refreshToken: String?, isDemo: Boolean) {
        context.dataStore.edit {
            it[Keys.ACTIVE_USER_ID] = userId
            if (accessToken != null) it[Keys.ACCESS_TOKEN] = accessToken else it.remove(Keys.ACCESS_TOKEN)
            if (refreshToken != null) it[Keys.REFRESH_TOKEN] = refreshToken else it.remove(Keys.REFRESH_TOKEN)
            it[Keys.DEMO_MODE] = isDemo
        }
    }

    suspend fun clearAuthSession() {
        context.dataStore.edit {
            it.remove(Keys.ACTIVE_USER_ID)
            it.remove(Keys.ACCESS_TOKEN)
            it.remove(Keys.REFRESH_TOKEN)
        }
    }

    suspend fun saveFcmToken(token: String) {
        context.dataStore.edit { it[Keys.FCM_TOKEN] = token }
    }

    suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        val current = settingsFlow.first()
        val updated = transform(current)
        context.dataStore.edit {
            it[Keys.AUTO_SPEAK] = updated.autoSpeakQuestions
            it[Keys.TTS_RATE] = updated.ttsSpeechRate
            it[Keys.DEFAULT_CAMERA] = updated.defaultCameraEnabled
            it[Keys.REMINDERS_ENABLED] = updated.practiceRemindersEnabled
            it[Keys.REMINDER_TIME] = updated.reminderTimeLabel
            it[Keys.PREFERRED_LANGUAGE] = updated.preferredLanguage.id
            it[Keys.DEMO_MODE] = updated.isDemoMode
        }
    }
}
