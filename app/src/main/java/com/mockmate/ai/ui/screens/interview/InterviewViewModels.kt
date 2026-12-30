package com.mockmate.ai.ui.screens.interview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mockmate.ai.core.di.AppContainer
import com.mockmate.ai.core.hardware.VoiceSpeechManager
import com.mockmate.ai.domain.model.Difficulty
import com.mockmate.ai.domain.model.ExperienceLevel
import com.mockmate.ai.domain.model.InterviewCategory
import com.mockmate.ai.domain.model.InterviewConfig
import com.mockmate.ai.domain.model.InterviewQuestion
import com.mockmate.ai.domain.model.InterviewReport
import com.mockmate.ai.domain.model.InterviewSession
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InterviewConfigUiState(
    val category: InterviewCategory = InterviewCategory.TECHNICAL,
    val jobRole: String = "Android Engineer",
    val experienceLevel: ExperienceLevel = ExperienceLevel.JUNIOR,
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val durationMinutes: Int = 20,
    val questionCount: Int = 5,
    val selectedSkills: List<String> = listOf("Kotlin", "Jetpack Compose", "Coroutines", "System Design"),
    val companyName: String = "",
    val customPrompt: String = "",
    val isGenerating: Boolean = false,
    val error: String? = null
)

class InterviewConfigViewModel(
    private val container: AppContainer,
    initialCategory: InterviewCategory
) : ViewModel() {

    private val _uiState = MutableStateFlow(InterviewConfigUiState(category = initialCategory))
    val uiState: StateFlow<InterviewConfigUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val profile = container.authRepository.currentProfile.first()
            if (profile != null) {
                _uiState.update {
                    it.copy(
                        jobRole = profile.targetRole,
                        experienceLevel = ExperienceLevel.fromString(profile.experienceLevel),
                        selectedSkills = profile.preferredSkills.ifEmpty { it.selectedSkills }
                    )
                }
            }
        }
    }

    fun updateCategory(cat: InterviewCategory) = _uiState.update { it.copy(category = cat) }
    fun updateJobRole(role: String) = _uiState.update { it.copy(jobRole = role) }
    fun updateExperience(exp: ExperienceLevel) = _uiState.update { it.copy(experienceLevel = exp) }
    fun updateDifficulty(diff: Difficulty) = _uiState.update { it.copy(difficulty = diff) }
    fun updateDuration(min: Int) = _uiState.update { it.copy(durationMinutes = min) }
    fun updateQuestionCount(count: Int) = _uiState.update { it.copy(questionCount = count.coerceIn(3, 10)) }
    fun updateCompanyName(name: String) = _uiState.update { it.copy(companyName = name) }
    fun updateCustomPrompt(prompt: String) = _uiState.update { it.copy(customPrompt = prompt) }

    fun toggleSkill(skill: String) {
        _uiState.update { state ->
            val current = state.selectedSkills.toMutableList()
            if (current.contains(skill)) {
                if (current.size > 1) current.remove(skill)
            } else {
                current.add(skill)
            }
            state.copy(selectedSkills = current)
        }
    }

    fun addCustomSkill(skill: String) {
        val clean = skill.trim()
        if (clean.isEmpty()) return
        _uiState.update { state ->
            if (state.selectedSkills.any { it.equals(clean, ignoreCase = true) }) state
            else state.copy(selectedSkills = state.selectedSkills + clean)
        }
    }

    fun startInterview(onCreated: (String) -> Unit) {
        val st = _uiState.value
        if (st.jobRole.isBlank()) {
            _uiState.update { it.copy(error = "Please enter a target job role") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isGenerating = true, error = null) }
            val result = container.interviewRepository.createAndGenerateInterview(
                InterviewConfig(
                    category = st.category,
                    jobRole = st.jobRole.trim(),
                    experienceLevel = st.experienceLevel,
                    difficulty = st.difficulty,
                    durationMinutes = st.durationMinutes,
                    questionCount = st.questionCount,
                    skills = st.selectedSkills,
                    companyName = st.companyName.trim().takeIf { it.isNotBlank() },
                    customPrompt = st.customPrompt.trim().takeIf { it.isNotBlank() }
                )
            )
            result.onSuccess { session ->
                _uiState.update { it.copy(isGenerating = false) }
                onCreated(session.id)
            }.onFailure { err ->
                _uiState.update { it.copy(isGenerating = false, error = err.message ?: "Failed to generate questions") }
            }
        }
    }

    class Factory(
        private val container: AppContainer,
        private val category: InterviewCategory
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            InterviewConfigViewModel(container, category) as T
    }
}

data class InterviewRoomUiState(
    val session: InterviewSession? = null,
    val questions: List<InterviewQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val answerDraft: String = "",
    val elapsedSeconds: Int = 0,
    val questionElapsedSeconds: Int = 0,
    val isPaused: Boolean = false,
    val isCameraEnabled: Boolean = true,
    val useFrontCamera: Boolean = true,
    val isAiVoiceEnabled: Boolean = true,
    val hasCameraPermission: Boolean = false,
    val hasMicPermission: Boolean = false,
    val showHint: Boolean = false,
    val isSubmitting: Boolean = false,
    val isFinishing: Boolean = false,
    val usedVoiceForCurrent: Boolean = false,
    val lastScoreFeedback: String? = null
) {
    val currentQuestion: InterviewQuestion? get() = questions.getOrNull(currentIndex)
}

class InterviewRoomViewModel(
    private val container: AppContainer,
    private val interviewId: String
) : ViewModel() {

    val voiceManager: VoiceSpeechManager = container.createVoiceSpeechManager()

    private val _uiState = MutableStateFlow(InterviewRoomUiState())
    val uiState: StateFlow<InterviewRoomUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var speechRate: Float = 1.0f

    init {
        voiceManager.initTts()
        loadInterview()
    }

    private fun loadInterview() {
        viewModelScope.launch {
            val settings = container.preferences.settingsFlow.first()
            speechRate = settings.ttsSpeechRate
            val session = container.interviewRepository.getSession(interviewId)
            val questions = container.interviewRepository.getQuestions(interviewId)
            _uiState.update {
                it.copy(
                    session = session,
                    questions = questions,
                    isAiVoiceEnabled = settings.autoSpeakQuestions,
                    isCameraEnabled = settings.defaultCameraEnabled
                )
            }
            startTimer()
            if (settings.autoSpeakQuestions) {
                questions.firstOrNull()?.let { voiceManager.speak(it.questionText, speechRate) }
            }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val st = _uiState.value
                if (!st.isPaused && !st.isFinishing && st.session != null) {
                    _uiState.update {
                        it.copy(
                            elapsedSeconds = it.elapsedSeconds + 1,
                            questionElapsedSeconds = it.questionElapsedSeconds + 1
                        )
                    }
                }
            }
        }
    }

    fun updatePermissions(cameraGranted: Boolean, micGranted: Boolean) {
        _uiState.update {
            it.copy(
                hasCameraPermission = cameraGranted,
                hasMicPermission = micGranted,
                isCameraEnabled = if (!cameraGranted) false else it.isCameraEnabled
            )
        }
    }

    fun toggleCamera() {
        _uiState.update { it.copy(isCameraEnabled = !it.isCameraEnabled) }
    }

    fun flipCamera() {
        _uiState.update { it.copy(useFrontCamera = !it.useFrontCamera) }
    }

    fun toggleAiVoice() {
        val next = !_uiState.value.isAiVoiceEnabled
        _uiState.update { it.copy(isAiVoiceEnabled = next) }
        if (!next) voiceManager.stopSpeaking()
        else _uiState.value.currentQuestion?.let { voiceManager.speak(it.questionText, speechRate) }
    }

    fun replayQuestionVoice() {
        _uiState.value.currentQuestion?.let {
            voiceManager.speak(it.questionText, speechRate)
        }
    }

    fun toggleListening() {
        if (voiceManager.isListening.value) {
            voiceManager.stopListening()
        } else {
            voiceManager.stopSpeaking()
            voiceManager.startListening { spoken ->
                _uiState.update { st ->
                    val combined = if (st.answerDraft.isBlank()) spoken else "${st.answerDraft.trim()} $spoken"
                    st.copy(answerDraft = combined, usedVoiceForCurrent = true)
                }
            }
        }
    }

    fun updateDraft(text: String) {
        _uiState.update { it.copy(answerDraft = text) }
    }

    fun toggleHint() {
        _uiState.update { it.copy(showHint = !it.showHint) }
    }

    fun togglePause() {
        val nextPaused = !_uiState.value.isPaused
        _uiState.update { it.copy(isPaused = nextPaused) }
        if (nextPaused) {
            voiceManager.stopSpeaking()
            voiceManager.stopListening()
        }
    }

    fun submitCurrentAnswer(skip: Boolean = false, onFinished: (String) -> Unit) {
        val state = _uiState.value
        val session = state.session ?: return
        val question = state.currentQuestion ?: return
        val answerText = if (skip) "" else state.answerDraft.trim()

        voiceManager.stopListening()
        voiceManager.stopSpeaking()

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val eval = container.interviewRepository.submitAndEvaluateAnswer(
                session = session,
                question = question,
                answerText = answerText,
                inputMode = if (state.usedVoiceForCurrent) "voice" else "text",
                audioDurationSeconds = state.questionElapsedSeconds
            )

            val nextIndex = state.currentIndex + 1
            if (nextIndex < state.questions.size) {
                val nextQuestion = state.questions[nextIndex]
                _uiState.update {
                    it.copy(
                        currentIndex = nextIndex,
                        answerDraft = "",
                        questionElapsedSeconds = 0,
                        showHint = false,
                        isSubmitting = false,
                        usedVoiceForCurrent = false,
                        lastScoreFeedback = if (skip) "Skipped" else "Scored ${eval.overallScore.toInt()}% on Q${state.currentIndex + 1}"
                    )
                }
                if (_uiState.value.isAiVoiceEnabled) {
                    voiceManager.speak(nextQuestion.questionText, speechRate)
                }
            } else {
                finishInterview(onFinished)
            }
        }
    }

    fun finishInterview(onFinished: (String) -> Unit) {
        val state = _uiState.value
        if (state.isFinishing) return
        voiceManager.stopListening()
        voiceManager.stopSpeaking()
        viewModelScope.launch {
            _uiState.update { it.copy(isFinishing = true, isSubmitting = true) }
            container.interviewRepository.completeInterview(interviewId, state.elapsedSeconds)
            _uiState.update { it.copy(isFinishing = false, isSubmitting = false) }
            onFinished(interviewId)
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        voiceManager.release()
    }

    class Factory(
        private val container: AppContainer,
        private val interviewId: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            InterviewRoomViewModel(container, interviewId) as T
    }
}

class InterviewResultsViewModel(
    private val container: AppContainer,
    private val interviewId: String
) : ViewModel() {

    private val _report = MutableStateFlow<InterviewReport?>(null)
    val report: StateFlow<InterviewReport?> = _report.asStateFlow()

    init {
        viewModelScope.launch {
            _report.value = container.interviewRepository.getInterviewReport(interviewId)
        }
    }

    class Factory(
        private val container: AppContainer,
        private val interviewId: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            InterviewResultsViewModel(container, interviewId) as T
    }
}
