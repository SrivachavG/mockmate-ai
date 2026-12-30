package com.mockmate.ai.core.di

import android.content.Context
import com.mockmate.ai.core.hardware.VoiceSpeechManager
import com.mockmate.ai.core.network.ConnectivityObserver
import com.mockmate.ai.core.notifications.ReminderScheduler
import com.mockmate.ai.data.local.MockMateDatabase
import com.mockmate.ai.data.local.UserPreferencesDataStore
import com.mockmate.ai.data.remote.RetrofitClient
import com.mockmate.ai.data.repository.AuthRepository
import com.mockmate.ai.data.repository.InterviewRepository
import com.mockmate.ai.data.repository.PracticeRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: MockMateDatabase by lazy { MockMateDatabase.build(appContext) }
    val preferences: UserPreferencesDataStore by lazy { UserPreferencesDataStore(appContext) }
    val retrofitClient: RetrofitClient by lazy { RetrofitClient(preferences) }
    val connectivityObserver: ConnectivityObserver by lazy { ConnectivityObserver(appContext) }
    val reminderScheduler: ReminderScheduler by lazy { ReminderScheduler(appContext) }

    val authRepository: AuthRepository by lazy {
        AuthRepository(database, preferences, retrofitClient)
    }

    val interviewRepository: InterviewRepository by lazy {
        InterviewRepository(database.interviewDao(), preferences, retrofitClient)
    }

    val practiceRepository: PracticeRepository by lazy {
        PracticeRepository(database, preferences, retrofitClient)
    }

    fun createVoiceSpeechManager(): VoiceSpeechManager = VoiceSpeechManager(appContext)
}
