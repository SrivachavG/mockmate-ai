package com.mockmate.ai.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mockmate.ai.core.components.LimePrimaryButton
import com.mockmate.ai.core.components.TopBackBar
import com.mockmate.ai.core.di.AppContainer
import com.mockmate.ai.core.theme.BackgroundCream
import com.mockmate.ai.core.theme.DarkCharcoal
import com.mockmate.ai.core.theme.LimePrimary
import com.mockmate.ai.core.theme.PastelBlue
import com.mockmate.ai.core.theme.PastelOrange
import com.mockmate.ai.core.theme.PastelPurple
import com.mockmate.ai.core.theme.SemanticError
import com.mockmate.ai.core.theme.SemanticSuccess
import com.mockmate.ai.core.theme.SurfaceWhite
import com.mockmate.ai.core.theme.TextPrimary
import com.mockmate.ai.core.theme.TextSecondary
import com.mockmate.ai.data.remote.SupabaseConfig
import com.mockmate.ai.domain.model.SubscriptionTier
import com.mockmate.ai.domain.model.UserProfile
import com.mockmate.ai.domain.model.UserSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
    val profile: UserProfile? = null,
    val settings: UserSettings = UserSettings()
)

class ProfileViewModel(private val container: AppContainer) : ViewModel() {
    val uiState: StateFlow<ProfileUiState> = combine(
        container.authRepository.currentProfile,
        container.preferences.settingsFlow
    ) { profile, settings ->
        ProfileUiState(profile, settings)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProfileUiState())

    fun saveProfile(
        fullName: String,
        targetRole: String,
        experienceLevel: String,
        skillsText: String,
        dailyGoal: Int
    ) {
        val skills = skillsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        viewModelScope.launch {
            container.authRepository.updateProfile(fullName, targetRole, experienceLevel, skills, dailyGoal)
        }
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch {
            container.preferences.updateSettings(transform)
        }
    }

    fun selectSubscription(tier: SubscriptionTier) {
        viewModelScope.launch {
            container.authRepository.upgradeSubscription(tier)
        }
    }

    fun signOut(onSignedOut: () -> Unit) {
        viewModelScope.launch {
            container.authRepository.signOut()
            onSignedOut()
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ProfileViewModel(container) as T
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UserProfileScreen(
    viewModel: ProfileViewModel,
    onOpenSettings: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenResumeAnalyzer: () -> Unit,
    onOpenCodingArena: () -> Unit,
    onOpenQuestionBank: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenHistory: () -> Unit,
    onSignedOut: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val profile = state.profile
    var showEditDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
            .statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(color = DarkCharcoal, shape = RoundedCornerShape(26.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(LimePrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = profile?.avatarInitials ?: "SV",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = DarkCharcoal
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile?.fullName ?: "SRI VACHAV", style = MaterialTheme.typography.titleLarge, color = SurfaceWhite)
                            Text(profile?.email?.ifBlank { "ranisumansvi@gmail.com" } ?: "ranisumansvi@gmail.com", style = MaterialTheme.typography.bodySmall, color = SurfaceWhite.copy(alpha = 0.72f))
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(color = LimePrimary, shape = RoundedCornerShape(10.dp)) {
                                Text(
                                    text = "${profile?.targetRole ?: "Software Engineer"} • ${profile?.subscriptionTier?.title ?: "Starter"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkCharcoal,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    LimePrimaryButton(
                        text = "Edit Target Role & Skills",
                        onClick = { showEditDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            Surface(color = SurfaceWhite, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "${profile?.fullName ?: "SRI VACHAV"}'s Focus Skills",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (profile?.preferredSkills ?: listOf("Kotlin", "DSA")).forEach { skill ->
                            AssistChip(onClick = {}, label = { Text(skill) })
                        }
                    }
                }
            }
        }

        item {
            ProfileNavItem("Subscription Plans", "Current: ${profile?.subscriptionTier?.title ?: "Starter Free"}", Icons.Rounded.WorkspacePremium, PastelOrange, onOpenSubscription)
        }
        item {
            ProfileNavItem("Resume Analyzer", "Upload PDF/DOCX & ATS insights", Icons.Rounded.Description, PastelBlue, onOpenResumeAnalyzer)
        }
        item {
            ProfileNavItem("Coding Arena", "Python, Java, JS, C & C++ drills", Icons.Rounded.Code, PastelPurple, onOpenCodingArena)
        }
        item {
            ProfileNavItem("Question Bank", "Bookmarked & topic-filtered prompts", Icons.AutoMirrored.Rounded.LibraryBooks, SurfaceWhite, onOpenQuestionBank)
        }
        item {
            ProfileNavItem("Practice Calendar", "Schedule interviews & reminders", Icons.Rounded.CalendarMonth, SurfaceWhite, onOpenSchedule)
        }
        item {
            ProfileNavItem("Interview History", "Past evaluations & transcripts", Icons.Rounded.History, SurfaceWhite, onOpenHistory)
        }
        item {
            ProfileNavItem("Settings", "Voice TTS, camera, reminders & backend", Icons.Rounded.Settings, SurfaceWhite, onOpenSettings)
        }

        item {
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.signOut(onSignedOut) }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = SemanticError)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Sign Out", style = MaterialTheme.typography.titleMedium, color = SemanticError, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showEditDialog && profile != null) {
        var name by remember { mutableStateOf(profile.fullName) }
        var role by remember { mutableStateOf(profile.targetRole) }
        var exp by remember { mutableStateOf(profile.experienceLevel) }
        var skills by remember { mutableStateOf(profile.preferredSkills.joinToString(", ")) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = SurfaceWhite,
            title = { Text("Edit Profile", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true)
                    OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Target Role") }, singleLine = true)
                    OutlinedTextField(value = exp, onValueChange = { exp = it }, label = { Text("Experience") }, singleLine = true)
                    OutlinedTextField(value = skills, onValueChange = { skills = it }, label = { Text("Skills (comma-separated)") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.saveProfile(name, role, exp, skills, profile.dailyGoalMinutes)
                    showEditDialog = false
                }) {
                    Text("Save", color = DarkCharcoal, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProfileNavItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    backgroundColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Surface(
        color = backgroundColor,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = DarkCharcoal)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = DarkCharcoal)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = DarkCharcoal.copy(alpha = 0.72f))
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, contentDescription = null, tint = DarkCharcoal, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
fun SettingsScreen(
    viewModel: ProfileViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = state.settings

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
            .statusBarsPadding()
    ) {
        TopBackBar(title = "Settings", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SettingToggleCard(
                    title = "Auto-Read AI Questions (TTS)",
                    subtitle = "Speak interview questions automatically in the room",
                    checked = settings.autoSpeakQuestions,
                    onCheckedChange = { checked -> viewModel.updateSettings { it.copy(autoSpeakQuestions = checked) } }
                )
            }
            item {
                Surface(color = SurfaceWhite, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("AI Voice Speed: ${"%.1f".format(settings.ttsSpeechRate)}x", fontWeight = FontWeight.Bold)
                        Slider(
                            value = settings.ttsSpeechRate,
                            onValueChange = { rate -> viewModel.updateSettings { it.copy(ttsSpeechRate = rate) } },
                            valueRange = 0.7f..1.4f,
                            colors = SliderDefaults.colors(thumbColor = DarkCharcoal, activeTrackColor = LimePrimary)
                        )
                    }
                }
            }
            item {
                SettingToggleCard(
                    title = "Default Camera Preview On",
                    subtitle = "Show self-view PiP when entering AI Interview Room",
                    checked = settings.defaultCameraEnabled,
                    onCheckedChange = { checked -> viewModel.updateSettings { it.copy(defaultCameraEnabled = checked) } }
                )
            }
            item {
                SettingToggleCard(
                    title = "Practice Session Reminders",
                    subtitle = "Schedule local & push notifications 15m before sessions",
                    checked = settings.practiceRemindersEnabled,
                    onCheckedChange = { checked -> viewModel.updateSettings { it.copy(practiceRemindersEnabled = checked) } }
                )
            }
            item {
                Surface(color = SurfaceWhite, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Backend & Security Status", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (SupabaseConfig.isConfigured) {
                                "Connected to Supabase HTTPS backend with server-side AI Edge Functions."
                            } else {
                                "Running in Local Practice Engine mode. Add SUPABASE_URL and SUPABASE_ANON_KEY in local.properties to enable cloud sync."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "LLM and Judge0 API keys remain exclusively on Supabase Edge Functions—never inside the APK.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(color = SurfaceWhite, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(checkedThumbColor = DarkCharcoal, checkedTrackColor = LimePrimary)
            )
        }
    }
}

@Composable
fun SubscriptionPlansScreen(
    viewModel: ProfileViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentTier = state.profile?.subscriptionTier ?: SubscriptionTier.FREE
    var annual by remember { mutableStateOf(false) }

    val featuresMap = mapOf(
        SubscriptionTier.FREE to listOf(
            "3 AI mock interviews per week",
            "6-dimension evaluation summary",
            "Basic Coding Arena & Question Bank"
        ),
        SubscriptionTier.PRO to listOf(
            "Unlimited AI interviews (all 6 formats)",
            "Unlimited PDF & DOCX Resume ATS scans",
            "Full AI Coach & Big-O Coding Arena reviews"
        ),
        SubscriptionTier.ELITE to listOf(
            "Everything in Pro Prep",
            "Company-specific bar-raiser interview packs",
            "Personalized 30-day roadmap & priority execution"
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
            .statusBarsPadding()
    ) {
        TopBackBar(title = "Subscription Plans", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(color = SurfaceWhite, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (annual) "Annual Billing (Save 30%)" else "Monthly Billing", fontWeight = FontWeight.Bold)
                        Switch(
                            checked = annual,
                            onCheckedChange = { annual = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = DarkCharcoal, checkedTrackColor = LimePrimary)
                        )
                    }
                }
            }

            SubscriptionTier.entries.forEach { tier ->
                item {
                    val isCurrent = currentTier == tier
                    val cardColor = when (tier) {
                        SubscriptionTier.FREE -> SurfaceWhite
                        SubscriptionTier.PRO -> LimePrimary
                        SubscriptionTier.ELITE -> DarkCharcoal
                    }
                    val textColor = if (tier == SubscriptionTier.ELITE) SurfaceWhite else DarkCharcoal
                    Surface(color = cardColor, shape = RoundedCornerShape(26.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(tier.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = textColor)
                                    Text(tier.tagline, style = MaterialTheme.typography.bodySmall, color = textColor.copy(alpha = 0.78f))
                                }
                                Text(
                                    text = if (annual) tier.annualPrice else tier.monthlyPrice,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (tier == SubscriptionTier.ELITE) LimePrimary else textColor
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            featuresMap[tier].orEmpty().forEach { feat ->
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = if (tier == SubscriptionTier.ELITE) LimePrimary else SemanticSuccess,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(feat, style = MaterialTheme.typography.bodyMedium, color = textColor)
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            LimePrimaryButton(
                                text = if (isCurrent) "Current Active Plan" else "Select ${tier.title}",
                                enabled = !isCurrent,
                                onClick = { viewModel.selectSubscription(tier) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}
