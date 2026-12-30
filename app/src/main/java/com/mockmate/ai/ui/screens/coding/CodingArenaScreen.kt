package com.mockmate.ai.ui.screens.coding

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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mockmate.ai.core.components.LimePrimaryButton
import com.mockmate.ai.core.components.TopBackBar
import com.mockmate.ai.core.di.AppContainer
import com.mockmate.ai.core.theme.BackgroundCream
import com.mockmate.ai.core.theme.DarkBorder
import com.mockmate.ai.core.theme.DarkCard
import com.mockmate.ai.core.theme.DarkCharcoal
import com.mockmate.ai.core.theme.LimePrimary
import com.mockmate.ai.core.theme.PastelBlue
import com.mockmate.ai.core.theme.PastelPurple
import com.mockmate.ai.core.theme.SemanticError
import com.mockmate.ai.core.theme.SemanticSuccess
import com.mockmate.ai.core.theme.SurfaceWhite
import com.mockmate.ai.core.theme.TextPrimary
import com.mockmate.ai.core.theme.TextSecondary
import com.mockmate.ai.domain.model.CodeExecutionResult
import com.mockmate.ai.domain.model.CodingChallenge
import com.mockmate.ai.domain.model.CodingLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CodingArenaUiState(
    val challenges: List<CodingChallenge> = emptyList(),
    val selectedChallenge: CodingChallenge? = null,
    val selectedLanguage: CodingLanguage = CodingLanguage.PYTHON,
    val sourceCode: String = "",
    val isRunning: Boolean = false,
    val executionResult: CodeExecutionResult? = null
)

class CodingArenaViewModel(private val container: AppContainer) : ViewModel() {
    private val challenges = container.practiceRepository.getChallenges()
    private val initialChallenge = challenges.first()

    private val _uiState = MutableStateFlow(
        CodingArenaUiState(
            challenges = challenges,
            selectedChallenge = initialChallenge,
            selectedLanguage = CodingLanguage.PYTHON,
            sourceCode = initialChallenge.starterCode[CodingLanguage.PYTHON].orEmpty()
        )
    )
    val uiState: StateFlow<CodingArenaUiState> = _uiState.asStateFlow()

    fun selectChallenge(challenge: CodingChallenge) {
        _uiState.update { st ->
            st.copy(
                selectedChallenge = challenge,
                sourceCode = challenge.starterCode[st.selectedLanguage].orEmpty(),
                executionResult = null
            )
        }
    }

    fun selectLanguage(lang: CodingLanguage) {
        _uiState.update { st ->
            val starter = st.selectedChallenge?.starterCode?.get(lang).orEmpty()
            st.copy(
                selectedLanguage = lang,
                sourceCode = starter,
                executionResult = null
            )
        }
    }

    fun updateCode(code: String) {
        _uiState.update { it.copy(sourceCode = code) }
    }

    fun insertSnippet(snippet: String) {
        _uiState.update { it.copy(sourceCode = it.sourceCode + snippet) }
    }

    fun resetStarter() {
        _uiState.update { st ->
            st.copy(
                sourceCode = st.selectedChallenge?.starterCode?.get(st.selectedLanguage).orEmpty(),
                executionResult = null
            )
        }
    }

    fun runTests() {
        val st = _uiState.value
        val challenge = st.selectedChallenge ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isRunning = true) }
            val result = container.practiceRepository.executeCode(
                challenge = challenge,
                language = st.selectedLanguage,
                sourceCode = st.sourceCode
            )
            _uiState.update { it.copy(isRunning = false, executionResult = result) }
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = CodingArenaViewModel(container) as T
    }
}

@Composable
fun CodingArenaScreen(
    viewModel: CodingArenaViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val challenge = state.selectedChallenge

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
            .statusBarsPadding()
    ) {
        TopBackBar(
            title = "Coding Arena",
            onBack = onBack,
            trailingAction = {
                IconButton(onClick = viewModel::resetStarter) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset template")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Challenge Selector
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.challenges.forEach { item ->
                        FilterChip(
                            selected = item.id == challenge?.id,
                            onClick = { viewModel.selectChallenge(item) },
                            label = { Text("${item.title} (${item.difficulty.displayName})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DarkCharcoal,
                                selectedLabelColor = LimePrimary
                            )
                        )
                    }
                }
            }

            // Problem Statement Card
            if (challenge != null) {
                item {
                    Surface(color = SurfaceWhite, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(challenge.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Surface(color = PastelBlue, shape = RoundedCornerShape(10.dp)) {
                                    Text(
                                        text = challenge.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = DarkCharcoal,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(challenge.statement, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Spacer(modifier = Modifier.height(8.dp))
                            challenge.constraints.forEach { c ->
                                Text("• $c", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }
            }

            // Language Picker
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CodingLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = state.selectedLanguage == lang,
                            onClick = { viewModel.selectLanguage(lang) },
                            label = { Text(lang.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LimePrimary,
                                selectedLabelColor = DarkCharcoal
                            )
                        )
                    }
                }
            }

            // Code Editor Card
            item {
                Surface(color = DarkCharcoal, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("    ", "()", "{}", "[]", "->", "return ").forEach { token ->
                                Surface(
                                    color = DarkCard,
                                    shape = RoundedCornerShape(8.dp),
                                    onClick = { viewModel.insertSnippet(token) }
                                ) {
                                    Text(
                                        text = if (token == "    ") "Tab" else token.trim(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LimePrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = state.sourceCode,
                            onValueChange = viewModel::updateCode,
                            textStyle = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                color = SurfaceWhite,
                                lineHeight = 19.sp
                            ),
                            minLines = 11,
                            maxLines = 18,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = DarkCard,
                                unfocusedContainerColor = DarkCard,
                                focusedBorderColor = LimePrimary,
                                unfocusedBorderColor = DarkBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Run Button
            item {
                LimePrimaryButton(
                    text = if (state.isRunning) "Running Test Cases..." else "Run Code & AI Review",
                    onClick = viewModel::runTests,
                    isLoading = state.isRunning,
                    icon = Icons.Rounded.PlayArrow,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Test Cases Preview
            if (challenge != null && state.executionResult == null) {
                item {
                    Surface(color = SurfaceWhite, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Sample Test Cases", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))
                            challenge.testCases.forEachIndexed { idx, tc ->
                                Text(
                                    text = "Case ${idx + 1}: ${tc.input} -> ${tc.expectedOutput}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                        }
                    }
                }
            }

            // Execution Results + Complexity + AI Code Review
            state.executionResult?.let { res ->
                item {
                    Surface(color = SurfaceWhite, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Passed ${res.passedCases}/${res.totalCases} Cases",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(color = PastelBlue, shape = RoundedCornerShape(10.dp)) {
                                        Text(
                                            text = "Time ${res.timeComplexity}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = DarkCharcoal,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Surface(color = PastelPurple, shape = RoundedCornerShape(10.dp)) {
                                        Text(
                                            text = "Space ${res.spaceComplexity}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = DarkCharcoal,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            res.caseResults.forEachIndexed { idx, c ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (c.passed) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (c.passed) SemanticSuccess else SemanticError
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Case ${idx + 1} • ${c.runtimeMs}ms", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        Text("Output: ${c.actualOutput}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(color = BackgroundCream, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("AI Code Review", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(res.aiReview, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                    res.suggestions.forEach { s ->
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text("• $s", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
