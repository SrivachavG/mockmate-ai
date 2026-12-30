package com.mockmate.ai.ui.screens.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mockmate.ai.core.components.CircularReadinessRing
import com.mockmate.ai.core.components.MonthlyProgressLineChart
import com.mockmate.ai.core.components.PastelMetricCard
import com.mockmate.ai.core.components.SkillPerformanceBars
import com.mockmate.ai.core.components.WeeklyActivityBarChart
import com.mockmate.ai.core.di.AppContainer
import com.mockmate.ai.core.theme.BackgroundCream
import com.mockmate.ai.core.theme.DarkCharcoal
import com.mockmate.ai.core.theme.LimePrimary
import com.mockmate.ai.core.theme.PastelBlue
import com.mockmate.ai.core.theme.PastelOrange
import com.mockmate.ai.core.theme.PastelPurple
import com.mockmate.ai.core.theme.SurfaceWhite
import com.mockmate.ai.core.theme.TextPrimary
import com.mockmate.ai.core.theme.TextSecondary
import com.mockmate.ai.domain.model.AnalyticsSummary
import com.mockmate.ai.domain.model.InterviewSession
import com.mockmate.ai.domain.model.InterviewStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlin.math.roundToInt

data class AnalyticsUiState(
    val summary: AnalyticsSummary = AnalyticsSummary(0, 0, 0, 0, 0, 0, 0, emptyList(), emptyList(), emptyList()),
    val completedSessions: List<InterviewSession> = emptyList()
)

class AnalyticsViewModel(container: AppContainer) : ViewModel() {
    val uiState: StateFlow<AnalyticsUiState> = combine(
        container.practiceRepository.observeAnalytics(),
        container.interviewRepository.observeInterviews()
    ) { summary, sessions ->
        AnalyticsUiState(
            summary = summary,
            completedSessions = sessions.filter { it.status == InterviewStatus.COMPLETED }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsUiState())

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AnalyticsViewModel(container) as T
    }
}

@Composable
fun PerformanceAnalyticsScreen(viewModel: AnalyticsViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val summary = state.summary
    var compareIndexA by remember { mutableIntStateOf(0) }
    var compareIndexB by remember { mutableIntStateOf(1) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
            .statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Performance Analytics", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Track readiness trajectory, category strengths, and interview comparisons.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        // Readiness Hero
        item {
            Surface(color = DarkCharcoal, shape = RoundedCornerShape(26.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Overall Interview Readiness", style = MaterialTheme.typography.titleMedium, color = SurfaceWhite)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Based on ${summary.completedInterviews} completed interviews & ${summary.codingSolved} coding checks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SurfaceWhite.copy(alpha = 0.72f)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    CircularReadinessRing(
                        percentage = summary.readinessScore,
                        size = 84.dp,
                        ringColor = LimePrimary,
                        trackColor = SurfaceWhite.copy(alpha = 0.16f)
                    )
                }
            }
        }

        // KPI Grid
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PastelMetricCard(
                    title = "Total Interviews",
                    value = "${summary.totalInterviews}",
                    subtitle = "${summary.completedInterviews} finished",
                    backgroundColor = PastelBlue,
                    icon = Icons.Rounded.VideoCall,
                    modifier = Modifier.weight(1f)
                )
                PastelMetricCard(
                    title = "Average Score",
                    value = "${summary.averageScore}%",
                    subtitle = "All rubrics",
                    backgroundColor = PastelPurple,
                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PastelMetricCard(
                    title = "Practice Time",
                    value = "${summary.totalPracticeMinutes}m",
                    subtitle = "${summary.streakDays}d streak",
                    backgroundColor = PastelOrange,
                    icon = Icons.Rounded.Timer,
                    modifier = Modifier.weight(1f)
                )
                PastelMetricCard(
                    title = "Coding Solved",
                    value = "${summary.codingSolved}",
                    subtitle = "Verified passes",
                    backgroundColor = LimePrimary,
                    icon = Icons.Rounded.Code,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Skill Performance
        item {
            Surface(color = SurfaceWhite, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Skill Performance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))
                    SkillPerformanceBars(skills = summary.skillPerformances)
                }
            }
        }

        // Weekly Activity
        item {
            Surface(color = SurfaceWhite, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Weekly Activity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))
                    WeeklyActivityBarChart(points = summary.weeklyActivity)
                }
            }
        }

        // Monthly Progress
        item {
            Surface(color = SurfaceWhite, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Monthly Progress Trend", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))
                    MonthlyProgressLineChart(points = summary.monthlyProgress)
                }
            }
        }

        // Previous Interview Comparison
        if (state.completedSessions.size >= 2) {
            val sessionA = state.completedSessions.getOrNull(compareIndexA.coerceIn(0, state.completedSessions.lastIndex))
            val sessionB = state.completedSessions.getOrNull(compareIndexB.coerceIn(0, state.completedSessions.lastIndex))
            item {
                Surface(color = SurfaceWhite, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Previous Interview Comparison", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.completedSessions.forEachIndexed { idx, s ->
                                FilterChip(
                                    selected = idx == compareIndexA || idx == compareIndexB,
                                    onClick = {
                                        compareIndexB = compareIndexA
                                        compareIndexA = idx
                                    },
                                    label = { Text(s.title.take(18)) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LimePrimary, selectedLabelColor = DarkCharcoal)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        if (sessionA != null && sessionB != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CompareSessionBox(sessionA, PastelBlue, Modifier.weight(1f))
                                CompareSessionBox(sessionB, PastelPurple, Modifier.weight(1f))
                            }
                            val delta = sessionA.overallScore.roundToInt() - sessionB.overallScore.roundToInt()
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Score Delta: ${if (delta >= 0) "+$delta%" else "$delta%"} between selected sessions",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = DarkCharcoal
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompareSessionBox(
    session: InterviewSession,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(color = color, shape = RoundedCornerShape(18.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(session.category.displayName, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = DarkCharcoal)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${session.overallScore.roundToInt()}%",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = DarkCharcoal
            )
            Text(
                text = session.title,
                style = MaterialTheme.typography.bodySmall,
                color = DarkCharcoal.copy(alpha = 0.78f),
                maxLines = 2
            )
        }
    }
}
