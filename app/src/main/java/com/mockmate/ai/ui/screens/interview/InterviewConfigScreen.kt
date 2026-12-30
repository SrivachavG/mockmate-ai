package com.mockmate.ai.ui.screens.interview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mockmate.ai.core.components.LimePrimaryButton
import com.mockmate.ai.core.components.TopBackBar
import com.mockmate.ai.core.theme.BackgroundCream
import com.mockmate.ai.core.theme.BorderLight
import com.mockmate.ai.core.theme.DarkCharcoal
import com.mockmate.ai.core.theme.LimePrimary
import com.mockmate.ai.core.theme.SemanticError
import com.mockmate.ai.core.theme.SemanticErrorSoft
import com.mockmate.ai.core.theme.SurfaceWhite
import com.mockmate.ai.core.theme.TextPrimary
import com.mockmate.ai.core.theme.TextSecondary
import com.mockmate.ai.domain.model.Difficulty
import com.mockmate.ai.domain.model.ExperienceLevel
import com.mockmate.ai.domain.model.InterviewCategory
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InterviewConfigScreen(
    viewModel: InterviewConfigViewModel,
    onBack: () -> Unit,
    onLaunchRoom: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var customSkillInput by remember { mutableStateOf("") }

    val skillCatalog = remember(state.selectedSkills) {
        (listOf(
            "Kotlin", "Jetpack Compose", "Coroutines", "System Design",
            "DSA", "SQL", "Python", "Java", "REST APIs", "Leadership"
        ) + state.selectedSkills).distinct()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
            .statusBarsPadding()
    ) {
        TopBackBar(title = "Configure Interview", onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!state.error.isNullOrBlank()) {
                Surface(color = SemanticErrorSoft, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = state.error!!,
                        color = SemanticError,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Category picker
            ConfigSection(title = "Interview Category") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InterviewCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = cat == state.category,
                            onClick = { viewModel.updateCategory(cat) },
                            label = { Text(cat.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LimePrimary,
                                selectedLabelColor = DarkCharcoal
                            )
                        )
                    }
                }
            }

            // Role & Company
            ConfigSection(title = "Role & Target Context") {
                OutlinedTextField(
                    value = state.jobRole,
                    onValueChange = viewModel::updateJobRole,
                    label = { Text("Job Role") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DarkCharcoal,
                        unfocusedBorderColor = BorderLight
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                if (state.category == InterviewCategory.COMPANY_SPECIFIC || state.category == InterviewCategory.CUSTOM) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = state.companyName,
                        onValueChange = viewModel::updateCompanyName,
                        label = { Text("Target Company (optional, e.g., Google, Stripe)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DarkCharcoal,
                            unfocusedBorderColor = BorderLight
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (state.category == InterviewCategory.CUSTOM) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = state.customPrompt,
                        onValueChange = viewModel::updateCustomPrompt,
                        label = { Text("Custom focus instructions or JD snippet") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DarkCharcoal,
                            unfocusedBorderColor = BorderLight
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Experience & Difficulty
            ConfigSection(title = "Experience Level") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExperienceLevel.entries.forEach { exp ->
                        FilterChip(
                            selected = exp == state.experienceLevel,
                            onClick = { viewModel.updateExperience(exp) },
                            label = { Text(exp.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DarkCharcoal,
                                selectedLabelColor = LimePrimary
                            )
                        )
                    }
                }
            }

            ConfigSection(title = "Difficulty & Pacing") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Difficulty.entries.forEach { diff ->
                        FilterChip(
                            selected = diff == state.difficulty,
                            onClick = { viewModel.updateDifficulty(diff) },
                            label = { Text(diff.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LimePrimary,
                                selectedLabelColor = DarkCharcoal
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Duration: ${state.durationMinutes} minutes",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10, 20, 30, 45).forEach { mins ->
                        FilterChip(
                            selected = state.durationMinutes == mins,
                            onClick = { viewModel.updateDuration(mins) },
                            label = { Text("${mins}m") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LimePrimary,
                                selectedLabelColor = DarkCharcoal
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Number of Questions: ${state.questionCount}",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
                Slider(
                    value = state.questionCount.toFloat(),
                    onValueChange = { viewModel.updateQuestionCount(it.roundToInt()) },
                    valueRange = 3f..10f,
                    steps = 6,
                    colors = SliderDefaults.colors(
                        thumbColor = DarkCharcoal,
                        activeTrackColor = LimePrimary
                    )
                )
            }

            // Technical Skills
            ConfigSection(title = "Technical & Focus Skills") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    skillCatalog.forEach { skill ->
                        val active = state.selectedSkills.contains(skill)
                        FilterChip(
                            selected = active,
                            onClick = { viewModel.toggleSkill(skill) },
                            label = { Text(skill) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LimePrimary,
                                selectedLabelColor = DarkCharcoal
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = customSkillInput,
                        onValueChange = { customSkillInput = it },
                        label = { Text("Add custom skill") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(color = DarkCharcoal, shape = RoundedCornerShape(14.dp)) {
                        IconButton(onClick = {
                            viewModel.addCustomSkill(customSkillInput)
                            customSkillInput = ""
                        }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add skill", tint = LimePrimary)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }

        Surface(color = SurfaceWhite, shadowElevation = 8.dp) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Text(
                    text = "${state.questionCount} tailored questions • ${state.durationMinutes} min • ${state.difficulty.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                LimePrimaryButton(
                    text = if (state.isGenerating) "Generating AI Questions..." else "Enter AI Interview Room",
                    onClick = { viewModel.startInterview(onLaunchRoom) },
                    isLoading = state.isGenerating,
                    icon = Icons.Rounded.AutoAwesome,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ConfigSection(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}
