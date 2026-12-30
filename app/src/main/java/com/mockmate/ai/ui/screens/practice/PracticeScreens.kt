package com.mockmate.ai.ui.screens.practice

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mockmate.ai.core.components.LimePrimaryButton
import com.mockmate.ai.core.components.ScoreBadge
import com.mockmate.ai.core.components.TopBackBar
import com.mockmate.ai.core.di.AppContainer
import com.mockmate.ai.core.theme.BackgroundCream
import com.mockmate.ai.core.theme.BorderLight
import com.mockmate.ai.core.theme.DarkCharcoal
import com.mockmate.ai.core.theme.LimePrimary
import com.mockmate.ai.core.theme.PastelBlue
import com.mockmate.ai.core.theme.SemanticSuccess
import com.mockmate.ai.core.theme.SurfaceWhite
import com.mockmate.ai.core.theme.TextPrimary
import com.mockmate.ai.core.theme.TextSecondary
import com.mockmate.ai.domain.model.InterviewCategory
import com.mockmate.ai.domain.model.InterviewSession
import com.mockmate.ai.domain.model.InterviewStatus
import com.mockmate.ai.domain.model.QuestionBankItem
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class QuestionBankViewModel(private val container: AppContainer) : ViewModel() {
    val questions: StateFlow<List<QuestionBankItem>> =
        container.practiceRepository.observeQuestionBank()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleBookmark(item: QuestionBankItem) {
        viewModelScope.launch {
            container.practiceRepository.toggleBookmark(item.id, !item.isBookmarked)
        }
    }

    fun togglePracticed(item: QuestionBankItem) {
        viewModelScope.launch {
            container.practiceRepository.markQuestionPracticed(item.id, !item.isPracticed)
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = QuestionBankViewModel(container) as T
    }
}

@Composable
fun QuestionBankScreen(
    viewModel: QuestionBankViewModel,
    onBack: () -> Unit,
    onPracticeCategory: (InterviewCategory) -> Unit
) {
    val allQuestions by viewModel.questions.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<InterviewCategory?>(null) }
    var onlyBookmarked by remember { mutableStateOf(false) }

    val filtered = remember(allQuestions, searchQuery, selectedCategory, onlyBookmarked) {
        allQuestions.filter { q ->
            val matchCat = selectedCategory == null || q.category == selectedCategory
            val matchBook = !onlyBookmarked || q.isBookmarked
            val matchSearch = searchQuery.isBlank() ||
                q.questionText.contains(searchQuery, ignoreCase = true) ||
                q.topic.contains(searchQuery, ignoreCase = true) ||
                (q.companyTag?.contains(searchQuery, ignoreCase = true) == true)
            matchCat && matchBook && matchSearch
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
            .statusBarsPadding()
    ) {
        TopBackBar(title = "Question Bank", onBack = onBack)

        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search topic, company, or question...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SurfaceWhite,
                    unfocusedContainerColor = SurfaceWhite,
                    focusedBorderColor = DarkCharcoal,
                    unfocusedBorderColor = BorderLight
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null && !onlyBookmarked,
                    onClick = { selectedCategory = null; onlyBookmarked = false },
                    label = { Text("All") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LimePrimary, selectedLabelColor = DarkCharcoal)
                )
                FilterChip(
                    selected = onlyBookmarked,
                    onClick = { onlyBookmarked = !onlyBookmarked },
                    label = { Text("Saved") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = DarkCharcoal, selectedLabelColor = LimePrimary)
                )
                InterviewCategory.entries.take(5).forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.displayName) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LimePrimary, selectedLabelColor = DarkCharcoal)
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(filtered, key = { it.id }) { item ->
                var expanded by remember { mutableStateOf(false) }
                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expanded = !expanded }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(color = PastelBlue, shape = RoundedCornerShape(10.dp)) {
                                    Text(
                                        text = item.category.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = DarkCharcoal,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                item.companyTag?.let { company ->
                                    Surface(color = LimePrimary, shape = RoundedCornerShape(10.dp)) {
                                        Text(
                                            text = company,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = DarkCharcoal,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            Row {
                                IconButton(onClick = { viewModel.togglePracticed(item) }) {
                                    Icon(
                                        imageVector = if (item.isPracticed) Icons.Rounded.CheckCircle else Icons.Rounded.CheckCircleOutline,
                                        contentDescription = "Mark practiced",
                                        tint = if (item.isPracticed) SemanticSuccess else TextSecondary
                                    )
                                }
                                IconButton(onClick = { viewModel.toggleBookmark(item) }) {
                                    Icon(
                                        imageVector = if (item.isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                        contentDescription = "Bookmark",
                                        tint = if (item.isBookmarked) DarkCharcoal else TextSecondary
                                    )
                                }
                            }
                        }

                        Text(item.topic, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(item.questionText, style = MaterialTheme.typography.titleMedium, color = TextPrimary)

                        AnimatedVisibility(visible = expanded) {
                            Column(modifier = Modifier.padding(top = 12.dp)) {
                                Surface(color = BackgroundCream, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("Ideal Answer", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(item.idealAnswer, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        item.keyPoints.forEach { pt ->
                                            Text("• $pt", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                LimePrimaryButton(
                                    text = "Practice ${item.category.displayName} Round",
                                    onClick = { onPracticeCategory(item.category) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

class InterviewHistoryViewModel(private val container: AppContainer) : ViewModel() {
    val sessions: StateFlow<List<InterviewSession>> =
        container.interviewRepository.observeInterviews()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = InterviewHistoryViewModel(container) as T
    }
}

@Composable
fun InterviewHistoryScreen(
    viewModel: InterviewHistoryViewModel,
    onBack: () -> Unit,
    onOpenResult: (String) -> Unit,
    onResumeInterview: (String) -> Unit
) {
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf("All") }
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    val filtered = remember(sessions, filter) {
        when (filter) {
            "Completed" -> sessions.filter { it.status == InterviewStatus.COMPLETED }
            "Active" -> sessions.filter { it.status != InterviewStatus.COMPLETED }
            else -> sessions
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
            .statusBarsPadding()
    ) {
        TopBackBar(title = "Interview History", onBack = onBack)

        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "Completed", "Active").forEach { tab ->
                FilterChip(
                    selected = filter == tab,
                    onClick = { filter = tab },
                    label = { Text(tab) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LimePrimary, selectedLabelColor = DarkCharcoal)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    Surface(color = SurfaceWhite, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No interviews recorded in this view yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { session ->
                    val isDone = session.status == InterviewStatus.COMPLETED
                    Surface(
                        color = SurfaceWhite,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isDone) onOpenResult(session.id) else onResumeInterview(session.id)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(session.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${session.category.displayName} • ${session.difficulty.displayName} • ${dateFormat.format(Date(session.createdAtMillis))}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            if (isDone) {
                                ScoreBadge(score = session.overallScore.roundToInt())
                            } else {
                                Surface(color = LimePrimary, shape = RoundedCornerShape(12.dp)) {
                                    Text(
                                        text = "Resume",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = DarkCharcoal,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
