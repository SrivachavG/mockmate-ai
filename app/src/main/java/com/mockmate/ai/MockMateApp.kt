package com.mockmate.ai

import android.app.Application
import com.mockmate.ai.core.di.AppContainer
import com.mockmate.ai.core.notifications.NotificationHelper

class MockMateApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.ensureChannel(this)
    }
}
