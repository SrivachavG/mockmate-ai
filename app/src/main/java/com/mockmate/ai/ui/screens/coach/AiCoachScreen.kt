package com.mockmate.ai.ui.screens.coach

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mockmate.ai.core.di.AppContainer
import com.mockmate.ai.core.hardware.VoiceSpeechManager
import com.mockmate.ai.core.theme.BackgroundCream
import com.mockmate.ai.core.theme.BorderLight
import com.mockmate.ai.core.theme.DarkCharcoal
import com.mockmate.ai.core.theme.LimePrimary
import com.mockmate.ai.core.theme.PastelBlue
import com.mockmate.ai.core.theme.SurfaceWhite
import com.mockmate.ai.core.theme.TextPrimary
import com.mockmate.ai.core.theme.TextSecondary
import com.mockmate.ai.domain.model.CoachMessage
import com.mockmate.ai.domain.model.CoachMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AiCoachUiState(
    val messages: List<CoachMessage> = emptyList(),
    val selectedMode: CoachMode = CoachMode.PRACTICE,
    val isSending: Boolean = false,
    val targetRole: String = "Software Engineer"
)

class AiCoachViewModel(private val container: AppContainer) : ViewModel() {
    val voiceManager: VoiceSpeechManager = container.createVoiceSpeechManager()

    private val modeFlow = MutableStateFlow(CoachMode.PRACTICE)
    private val sendingFlow = MutableStateFlow(false)

    val uiState: StateFlow<AiCoachUiState> = combine(
        container.practiceRepository.observeCoachMessages(),
        modeFlow,
        sendingFlow,
        container.authRepository.currentProfile
    ) { msgs, mode, sending, profile ->
        AiCoachUiState(
            messages = msgs,
            selectedMode = mode,
            isSending = sending,
            targetRole = profile?.targetRole ?: "Software Engineer"
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AiCoachUiState())

    init {
        voiceManager.initTts()
    }

    fun selectMode(mode: CoachMode) {
        modeFlow.value = mode
    }

    fun send(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || sendingFlow.value) return
        viewModelScope.launch {
            sendingFlow.value = true
            val currentState = uiState.value
            val role = container.authRepository.currentProfile.first()?.targetRole ?: currentState.targetRole
            container.practiceRepository.sendCoachMessage(
                mode = currentState.selectedMode,
                targetRole = role,
                text = clean,
                history = currentState.messages
            )
            sendingFlow.value = false
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            container.practiceRepository.clearCoachHistory()
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.release()
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AiCoachViewModel(container) as T
    }
}

@Composable
fun AiCoachScreen(viewModel: AiCoachViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var draft by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    DisposableEffect(Unit) {
        onDispose { viewModel.voiceManager.stopSpeaking() }
    }

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    val quickPrompts = remember(state.selectedMode) {
        when (state.selectedMode) {
            CoachMode.PRACTICE -> listOf("Give me a tricky technical question", "Ask a behavioral STAR question")
            CoachMode.IMPROVE -> listOf("Critique my Tell Me About Yourself", "Tighten my conflict story")
            CoachMode.CONCEPTS -> listOf("Explain Coroutines structured concurrency", "Explain CAP theorem simply")
            CoachMode.COMMUNICATION -> listOf("How do I stop rambling?", "How to structure system design?")
            CoachMode.ROLE_PREP -> listOf("What rounds should I expect?", "Top 5 skills recruiters screen for?")
            CoachMode.STUDY_PLAN -> listOf("Create a 7-day prep roadmap", "Build a 30-min daily routine")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
            .statusBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(DarkCharcoal),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = LimePrimary)
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("AI Career Coach", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Tailored for ${state.targetRole}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
            IconButton(onClick = viewModel::clearHistory) {
                Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear chat", tint = TextSecondary)
            }
        }

        // Mode Pills
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CoachMode.entries.forEach { mode ->
                FilterChip(
                    selected = state.selectedMode == mode,
                    onClick = { viewModel.selectMode(mode) },
                    label = { Text(mode.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = LimePrimary,
                        selectedLabelColor = DarkCharcoal
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Messages
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.messages.isEmpty()) {
                item {
                    Surface(
                        color = PastelBlue,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "Hi! I'm your MockMate AI Coach.",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = DarkCharcoal
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Pick a focus pill above or tap a quick prompt below to rehearse answers, learn technical concepts, or create a prep plan.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = DarkCharcoal.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            items(state.messages, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = if (isUser) DarkCharcoal else SurfaceWhite,
                        shape = RoundedCornerShape(
                            topStart = 20.dp,
                            topEnd = 20.dp,
                            bottomStart = if (isUser) 20.dp else 6.dp,
                            bottomEnd = if (isUser) 6.dp else 20.dp
                        ),
                        modifier = Modifier.widthIn(max = 310.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = msg.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isUser) SurfaceWhite else TextPrimary
                            )
                            if (!isUser) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(
                                        onClick = { viewModel.voiceManager.speak(msg.content) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = "Read aloud",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (state.isSending) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = DarkCharcoal)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Coach is thinking...", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }

        // Quick suggestions
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickPrompts.forEach { prompt ->
                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(16.dp),
                    onClick = { viewModel.send(prompt) }
                ) {
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Input Composer
        Surface(color = SurfaceWhite, shadowElevation = 6.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Ask coach or paste your answer...") },
                    maxLines = 3,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DarkCharcoal,
                        unfocusedBorderColor = BorderLight
                    ),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(LimePrimary),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(onClick = {
                        val toSend = draft
                        draft = ""
                        viewModel.send(toSend)
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = DarkCharcoal)
                    }
                }
            }
        }
    }
}
