package com.mockmate.ai.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mockmate.ai.core.components.CircularReadinessRing
import com.mockmate.ai.core.components.LimePrimaryButton
import com.mockmate.ai.core.components.OfflineStatusBanner
import com.mockmate.ai.core.components.PastelMetricCard
import com.mockmate.ai.core.components.ScoreBadge
import com.mockmate.ai.core.components.SectionHeader
import com.mockmate.ai.core.components.WeeklyActivityBarChart
import com.mockmate.ai.core.theme.BackgroundCream
import com.mockmate.ai.core.theme.DarkCharcoal
import com.mockmate.ai.core.theme.LimePrimary
import com.mockmate.ai.core.theme.PastelBlue
import com.mockmate.ai.core.theme.PastelOrange
import com.mockmate.ai.core.theme.PastelPurple
import com.mockmate.ai.core.theme.SurfaceWhite
import com.mockmate.ai.core.theme.TextPrimary
import com.mockmate.ai.core.theme.TextSecondary
import com.mockmate.ai.domain.model.InterviewCategory
import kotlin.math.roundToInt

@Composable
fun HomeDashboardScreen(
    viewModel: HomeViewModel,
    onStartInterview: (InterviewCategory) -> Unit,
    onOpenInterviewResult: (String) -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenResumeAnalyzer: () -> Unit,
    onOpenCodingArena: () -> Unit,
    onOpenQuestionBank: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showNotifications by remember { mutableStateOf(false) }

    val firstName = state.profile?.fullName?.takeIf { it.isNotBlank() } ?: "SRI VACHAV"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            OfflineStatusBanner(isOnline = state.isOnline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(onClick = onOpenProfile)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(DarkCharcoal),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.profile?.avatarInitials ?: "SV",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = LimePrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Hello, $firstName",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = state.profile?.targetRole ?: "Software Engineer",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = SurfaceWhite, shape = RoundedCornerShape(14.dp)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Streak",
                                tint = PastelOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${state.analytics.streakDays}d",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(onClick = {
                        showNotifications = true
                        viewModel.markNotificationsRead()
                    }) {
                        BadgedBox(badge = {
                            if (state.unreadNotifications > 0) {
                                Badge(containerColor = LimePrimary, contentColor = DarkCharcoal) {
                                    Text("${state.unreadNotifications}")
                                }
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = "Notifications",
                                tint = TextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Hero Start Interview Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                color = DarkCharcoal,
                shape = RoundedCornerShape(28.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(color = LimePrimary.copy(alpha = 0.2f), shape = RoundedCornerShape(10.dp)) {
                                Text(
                                    text = "AI INTERVIEW STUDIO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LimePrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Ready for today's mock round?",
                                style = MaterialTheme.typography.headlineMedium,
                                color = SurfaceWhite
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Voice + video room with real-time transcript and 6-metric AI scoring.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SurfaceWhite.copy(alpha = 0.72f)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        CircularReadinessRing(
                            percentage = state.analytics.readinessScore,
                            ringColor = LimePrimary,
                            trackColor = SurfaceWhite.copy(alpha = 0.16f),
                            size = 82.dp
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    LimePrimaryButton(
                        text = "Start AI Interview",
                        onClick = { onStartInterview(InterviewCategory.TECHNICAL) },
                        icon = Icons.Rounded.PlayArrow,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Colorful Pastel KPI Trio
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PastelMetricCard(
                    title = "Total Interviews",
                    value = "${state.analytics.totalInterviews}",
                    subtitle = "${state.analytics.completedInterviews} completed",
                    backgroundColor = PastelBlue,
                    icon = Icons.Rounded.VideoCall,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenHistory
                )
                PastelMetricCard(
                    title = "Average Score",
                    value = "${state.analytics.averageScore}%",
                    subtitle = "Across all rounds",
                    backgroundColor = PastelPurple,
                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenHistory
                )
            }
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                color = PastelOrange,
                shape = RoundedCornerShape(24.dp)
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Interview Readiness",
                            style = MaterialTheme.typography.labelLarge,
                            color = DarkCharcoal
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (state.analytics.readinessScore >= 80)
                                "Interview-ready momentum! Polish edge cases."
                            else
                                "Keep practicing daily to cross 80% readiness.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkCharcoal.copy(alpha = 0.8f)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    CircularReadinessRing(
                        percentage = state.analytics.readinessScore,
                        size = 70.dp,
                        strokeWidth = 8.dp,
                        ringColor = DarkCharcoal
                    )
                }
            }
        }

        // Weekly Performance Chart Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                color = SurfaceWhite,
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    SectionHeader(title = "Weekly Performance")
                    Spacer(modifier = Modifier.height(12.dp))
                    WeeklyActivityBarChart(points = state.analytics.weeklyActivity)
                }
            }
        }

        // Recommended Practice Horizontal Carousel
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    SectionHeader(title = "Recommended Practice")
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RecommendedPracticeCard(
                        title = "Resume Analyzer",
                        subtitle = "Upload PDF/DOCX & generate tailored Qs",
                        color = PastelBlue,
                        icon = Icons.Rounded.Description,
                        onClick = onOpenResumeAnalyzer
                    )
                    RecommendedPracticeCard(
                        title = "Coding Arena",
                        subtitle = "Python, Java, JS, C & C++ tests",
                        color = PastelPurple,
                        icon = Icons.Rounded.Code,
                        onClick = onOpenCodingArena
                    )
                    RecommendedPracticeCard(
                        title = "Question Bank",
                        subtitle = "Curated FAANG & core prompts",
                        color = PastelOrange,
                        icon = Icons.AutoMirrored.Rounded.LibraryBooks,
                        onClick = onOpenQuestionBank
                    )
                    RecommendedPracticeCard(
                        title = "Behavioral STAR",
                        subtitle = "15-min leadership drill",
                        color = LimePrimary,
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = { onStartInterview(InterviewCategory.BEHAVIORAL) }
                    )
                }
            }
        }

        // Upcoming Sessions
        item {
            Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                SectionHeader(
                    title = "Upcoming Sessions",
                    actionLabel = "Calendar",
                    onActionClick = onOpenSchedule
                )
            }
        }

        if (state.upcomingSessions.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clickable(onClick = onOpenSchedule),
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = DarkCharcoal)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "No sessions scheduled — tap to add a practice slot.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            items(state.upcomingSessions, key = { it.id }) { session ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clickable(onClick = onOpenSchedule),
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = session.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "${session.dateIso} • ${session.timeText} • ${session.durationMinutes} min",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Surface(color = LimePrimary, shape = RoundedCornerShape(12.dp)) {
                            Text(
                                text = session.category.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = DarkCharcoal,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // Recent Interviews
        item {
            Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                SectionHeader(
                    title = "Recent Interviews",
                    actionLabel = "See all",
                    onActionClick = onOpenHistory
                )
            }
        }

        items(state.recentInterviews, key = { it.id }) { interview ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clickable { onOpenInterviewResult(interview.id) },
                color = SurfaceWhite,
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = interview.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "${interview.category.displayName} • ${interview.difficulty.displayName} • ${interview.questionCount} Qs",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    ScoreBadge(score = interview.overallScore.roundToInt())
                }
            }
        }
    }

    if (showNotifications) {
        AlertDialog(
            onDismissRequest = { showNotifications = false },
            containerColor = SurfaceWhite,
            title = { Text("Notifications", fontWeight = FontWeight.Bold) },
            text = {
                if (state.notifications.isEmpty()) {
                    Text("You're all caught up! Practice reminders and score alerts will appear here.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.notifications.take(5).forEach { notif ->
                            Surface(color = BackgroundCream, shape = RoundedCornerShape(14.dp)) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(notif.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(notif.body, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotifications = false }) {
                    Text("Close", color = DarkCharcoal, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun RecommendedPracticeCard(
    title: String,
    subtitle: String,
    color: Color,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(188.dp)
            .clickable(onClick = onClick),
        color = color,
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(SurfaceWhite.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = DarkCharcoal, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = DarkCharcoal
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = DarkCharcoal.copy(alpha = 0.75f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
