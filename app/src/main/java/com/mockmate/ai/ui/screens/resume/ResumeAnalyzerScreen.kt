package com.mockmate.ai.ui.screens.resume

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mockmate.ai.core.components.CircularReadinessRing
import com.mockmate.ai.core.components.LimePrimaryButton
import com.mockmate.ai.core.components.TopBackBar
import com.mockmate.ai.core.di.AppContainer
import com.mockmate.ai.core.hardware.ResumeFileParser
import com.mockmate.ai.core.theme.BackgroundCream
import com.mockmate.ai.core.theme.DarkCharcoal
import com.mockmate.ai.core.theme.LimePrimary
import com.mockmate.ai.core.theme.PastelBlue
import com.mockmate.ai.core.theme.PastelOrange
import com.mockmate.ai.core.theme.PastelPurple
import com.mockmate.ai.core.theme.SemanticError
import com.mockmate.ai.core.theme.SemanticErrorSoft
import com.mockmate.ai.core.theme.SurfaceWhite
import com.mockmate.ai.core.theme.TextPrimary
import com.mockmate.ai.core.theme.TextSecondary
import com.mockmate.ai.domain.model.InterviewCategory
import com.mockmate.ai.domain.model.ResumeAnalysis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ResumeUiState(
    val latestResume: ResumeAnalysis? = null,
    val history: List<ResumeAnalysis> = emptyList(),
    val isAnalyzing: Boolean = false,
    val error: String? = null
)

class ResumeAnalyzerViewModel(private val container: AppContainer) : ViewModel() {
    private val analyzingFlow = MutableStateFlow(false)
    private val errorFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ResumeUiState> = combine(
        container.practiceRepository.observeResumes(),
        analyzingFlow,
        errorFlow
    ) { list, loading, error ->
        ResumeUiState(
            latestResume = list.firstOrNull(),
            history = list,
            isAnalyzing = loading,
            error = error
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ResumeUiState())

    fun analyzeSelectedUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            analyzingFlow.value = true
            errorFlow.value = null
            val parsedResult = withContext(Dispatchers.IO) {
                ResumeFileParser.parseUri(context, uri)
            }
            parsedResult.onSuccess { file ->
                val targetRole = container.authRepository.currentProfile.first()?.targetRole ?: "Software Engineer"
                val analysisRes = container.practiceRepository.analyzeResume(
                    fileName = file.fileName,
                    fileType = file.fileType,
                    rawBytes = file.bytes,
                    parsedText = file.extractedText,
                    targetRole = targetRole
                )
                analysisRes.onFailure { err ->
                    errorFlow.value = err.message ?: "Failed to analyze resume"
                }
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to parse selected file"
            }
            analyzingFlow.value = false
        }
    }

    fun analyzeSampleResume() {
        viewModelScope.launch {
            analyzingFlow.value = true
            errorFlow.value = null
            val sampleText = """
                SRI VACHAV — Android Engineer
                Skills: Kotlin, Jetpack Compose, Coroutines, Flow, Room, Retrofit, Supabase, Material 3, Git, CI/CD, JUnit
                Experience:
                - Mobile Engineering Intern at PulseTech (2025): Built offline-first Compose modules reducing cold-start latency by 32% across 50,000+ users.
                - Capstone Project: MockMate AI Interview Studio using MVVM, Room caching, and CameraX live preview.
                Education:
                - B.Tech in Computer Science & Engineering, GPA 8.8/10 (2026)
                Certifications:
                - Google Associate Android Developer Preparation Certificate
            """.trimIndent()
            val targetRole = container.authRepository.currentProfile.first()?.targetRole ?: "Android Engineer"
            container.practiceRepository.analyzeResume(
                fileName = "Sample_Android_Resume.pdf",
                fileType = "pdf",
                rawBytes = sampleText.toByteArray(),
                parsedText = sampleText,
                targetRole = targetRole
            )
            analyzingFlow.value = false
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ResumeAnalyzerViewModel(container) as T
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResumeAnalyzerScreen(
    viewModel: ResumeAnalyzerViewModel,
    onBack: () -> Unit,
    onStartResumeInterview: (InterviewCategory) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.analyzeSelectedUri(context, uri)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
            .statusBarsPadding()
    ) {
        TopBackBar(title = "Resume Analyzer", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(color = DarkCharcoal, shape = RoundedCornerShape(26.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Description, contentDescription = null, tint = LimePrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Upload PDF or DOCX Resume",
                                style = MaterialTheme.typography.titleLarge,
                                color = SurfaceWhite
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Extracts skills, education, projects, certifications, ATS structure score, and personalized interview questions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SurfaceWhite.copy(alpha = 0.75f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        LimePrimaryButton(
                            text = if (state.isAnalyzing) "Analyzing Resume..." else "Choose PDF / DOCX File",
                            onClick = {
                                filePicker.launch(
                                    arrayOf(
                                        "application/pdf",
                                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                                    )
                                )
                            },
                            isLoading = state.isAnalyzing,
                            icon = Icons.Rounded.UploadFile,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (state.latestResume == null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                color = SurfaceWhite.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(14.dp),
                                onClick = viewModel::analyzeSampleResume,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Or run instant scan on Sample Resume",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = LimePrimary,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (!state.error.isNullOrBlank()) {
                item {
                    Surface(color = SemanticErrorSoft, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = state.error!!,
                            color = SemanticError,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            val resume = state.latestResume
            if (resume != null) {
                item {
                    Surface(color = PastelBlue, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(resume.fileName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = DarkCharcoal)
                                Text(
                                    text = "${resume.fileType.uppercase()} • ${(resume.fileSizeBytes / 1024).coerceAtLeast(1)} KB",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkCharcoal.copy(alpha = 0.72f)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "ATS Compatibility & Depth Score",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DarkCharcoal
                                )
                            }
                            CircularReadinessRing(
                                percentage = resume.atsScore,
                                size = 76.dp,
                                strokeWidth = 8.dp,
                                ringColor = DarkCharcoal
                            )
                        }
                    }
                }

                item {
                    Surface(color = SurfaceWhite, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Detected Skills", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                resume.skills.forEach { skill ->
                                    AssistChip(onClick = {}, label = { Text(skill) })
                                }
                            }
                        }
                    }
                }

                item {
                    ResumeSectionCard("Experience", resume.experience, SurfaceWhite)
                }
                item {
                    ResumeSectionCard("Projects", resume.projects, PastelPurple)
                }
                item {
                    ResumeSectionCard("Education & Certifications", resume.education + resume.certifications, SurfaceWhite)
                }
                item {
                    ResumeSectionCard(
                        "Structure & Improvement Suggestions",
                        resume.structureFeedback + resume.improvementSuggestions,
                        PastelOrange
                    )
                }

                item {
                    Surface(color = SurfaceWhite, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Personalized Interview Questions",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            resume.generatedQuestions.forEach { q ->
                                Surface(
                                    color = BackgroundCream,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(q.topic, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = DarkCharcoal)
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(q.question, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(q.rationale, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            LimePrimaryButton(
                                text = "Practice Resume Interview Now",
                                onClick = { onStartResumeInterview(InterviewCategory.CUSTOM) },
                                icon = Icons.Rounded.AutoAwesome,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResumeSectionCard(title: String, items: List<String>, color: Color) {
    Surface(color = color, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = DarkCharcoal)
            Spacer(modifier = Modifier.height(8.dp))
            items.forEach { line ->
                Text("• $line", style = MaterialTheme.typography.bodyMedium, color = DarkCharcoal)
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}
