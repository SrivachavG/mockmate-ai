package com.mockmate.ai.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mockmate.ai.core.di.AppContainer
import com.mockmate.ai.domain.model.AnalyticsSummary
import com.mockmate.ai.domain.model.AppNotification
import com.mockmate.ai.domain.model.InterviewSession
import com.mockmate.ai.domain.model.ScheduledSession
import com.mockmate.ai.domain.model.ScheduledStatus
import com.mockmate.ai.domain.model.UserProfile
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val profile: UserProfile? = null,
    val recentInterviews: List<InterviewSession> = emptyList(),
    val upcomingSessions: List<ScheduledSession> = emptyList(),
    val analytics: AnalyticsSummary = AnalyticsSummary(0, 0, 0, 0, 0, 0, 0, emptyList(), emptyList(), emptyList()),
    val unreadNotifications: Int = 0,
    val notifications: List<AppNotification> = emptyList(),
    val isOnline: Boolean = true
)

class HomeViewModel(container: AppContainer) : ViewModel() {

    private val practiceRepo = container.practiceRepository

    val uiState: StateFlow<HomeUiState> = combine(
        container.authRepository.currentProfile,
        container.interviewRepository.observeInterviews(),
        practiceRepo.observeScheduledSessions(),
        practiceRepo.observeAnalytics(),
        practiceRepo.observeNotifications(),
        container.connectivityObserver.isOnlineFlow
    ) { values ->
        val profile = values[0] as UserProfile?
        @Suppress("UNCHECKED_CAST")
        val interviews = values[1] as List<InterviewSession>
        @Suppress("UNCHECKED_CAST")
        val schedule = values[2] as List<ScheduledSession>
        val analytics = values[3] as AnalyticsSummary
        @Suppress("UNCHECKED_CAST")
        val notifications = values[4] as List<AppNotification>
        val isOnline = values[5] as Boolean

        HomeUiState(
            profile = profile,
            recentInterviews = interviews.take(3),
            upcomingSessions = schedule.filter { it.status == ScheduledStatus.SCHEDULED }.take(3),
            analytics = analytics,
            unreadNotifications = notifications.count { !it.isRead },
            notifications = notifications,
            isOnline = isOnline
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    fun markNotificationsRead() {
        viewModelScope.launch {
            practiceRepo.markNotificationsRead()
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = HomeViewModel(container) as T
    }
}
