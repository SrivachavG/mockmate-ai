package com.mockmate.ai.data.repository

import com.mockmate.ai.data.local.InterviewAnswerEntity
import com.mockmate.ai.data.local.InterviewDao
import com.mockmate.ai.data.local.InterviewEntity
import com.mockmate.ai.data.local.InterviewFeedbackEntity
import com.mockmate.ai.data.local.InterviewQuestionEntity
import com.mockmate.ai.data.local.UserPreferencesDataStore
import com.mockmate.ai.data.remote.EvaluateAnswerRequestDto
import com.mockmate.ai.data.remote.GenerateInterviewRequestDto
import com.mockmate.ai.data.remote.IntelligentFallbackEngine
import com.mockmate.ai.data.remote.RetrofitClient
import com.mockmate.ai.data.remote.SupabaseConfig
import com.mockmate.ai.domain.model.AnswerEvaluation
import com.mockmate.ai.domain.model.Difficulty
import com.mockmate.ai.domain.model.InterviewAnswer
import com.mockmate.ai.domain.model.InterviewCategory
import com.mockmate.ai.domain.model.InterviewConfig
import com.mockmate.ai.domain.model.InterviewQuestion
import com.mockmate.ai.domain.model.InterviewReport
import com.mockmate.ai.domain.model.InterviewSession
import com.mockmate.ai.domain.model.InterviewStatus
import com.mockmate.ai.domain.model.QuestionEvaluationDetail
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.util.UUID
import kotlin.math.roundToInt

class InterviewRepository(
    private val dao: InterviewDao,
    private val prefs: UserPreferencesDataStore,
    private val api: RetrofitClient
) {
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun observeInterviews(): Flow<List<InterviewSession>> = prefs.activeUserId.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(emptyList())
        else dao.observeInterviews(uid).map { list -> list.map { it.toDomain() } }
    }

    suspend fun createAndGenerateInterview(config: InterviewConfig): Result<InterviewSession> = runCatching {
        val userId = prefs.getActiveUserId() ?: "demo-user-01"
        val useRemote = SupabaseConfig.isConfigured && !prefs.getAccessToken().isNullOrBlank()

        if (useRemote) {
            val remoteRes = runCatching {
                api.edgeFunctionsApi.generateInterview(
                    GenerateInterviewRequestDto(
                        category = config.category.displayName,
                        jobRole = config.jobRole,
                        experienceLevel = config.experienceLevel.displayName,
                        difficulty = config.difficulty.displayName,
                        durationMinutes = config.durationMinutes,
                        questionCount = config.questionCount,
                        skills = config.skills,
                        companyName = config.companyName,
                        customPrompt = config.customPrompt
                    )
                )
            }.getOrNull()

            if (remoteRes != null) {
                val interviewEntity = InterviewEntity(
                    id = remoteRes.interview.id,
                    userId = userId,
                    title = remoteRes.interview.title,
                    category = remoteRes.interview.category,
                    jobRole = remoteRes.interview.jobRole,
                    experienceLevel = remoteRes.interview.experienceLevel,
                    difficulty = remoteRes.interview.difficulty,
                    durationMinutes = remoteRes.interview.durationMinutes,
                    questionCount = remoteRes.questions.size,
                    skills = remoteRes.interview.skills ?: config.skills,
                    companyName = remoteRes.interview.companyName,
                    status = InterviewStatus.IN_PROGRESS.raw,
                    overallScore = 0.0,
                    elapsedSeconds = 0,
                    createdAtMillis = System.currentTimeMillis(),
                    completedAtMillis = null
                )
                val questionEntities = remoteRes.questions.map { q ->
                    InterviewQuestionEntity(
                        id = q.id,
                        interviewId = interviewEntity.id,
                        orderIndex = q.orderIndex,
                        questionText = q.questionText,
                        topic = q.topic,
                        difficulty = q.difficulty,
                        expectedPoints = q.expectedPoints ?: emptyList(),
                        idealAnswer = q.idealAnswer,
                        hints = q.hints ?: emptyList(),
                        timeLimitSeconds = q.timeLimitSeconds
                    )
                }
                dao.upsertInterview(interviewEntity)
                dao.upsertQuestions(questionEntities)
                return@runCatching interviewEntity.toDomain()
            }
        }

        // Fallback local AI generation
        val interviewId = UUID.randomUUID().toString()
        val generatedQuestions = IntelligentFallbackEngine.generateQuestions(interviewId, config)
        val title = buildString {
            config.companyName?.takeIf { it.isNotBlank() }?.let { append("$it ") }
            append("${config.jobRole} • ${config.category.displayName}")
        }
        val entity = InterviewEntity(
            id = interviewId,
            userId = userId,
            title = title,
            category = config.category.displayName,
            jobRole = config.jobRole,
            experienceLevel = config.experienceLevel.displayName,
            difficulty = config.difficulty.displayName,
            durationMinutes = config.durationMinutes,
            questionCount = generatedQuestions.size,
            skills = config.skills,
            companyName = config.companyName,
            status = InterviewStatus.IN_PROGRESS.raw,
            overallScore = 0.0,
            elapsedSeconds = 0,
            createdAtMillis = System.currentTimeMillis(),
            completedAtMillis = null
        )
        dao.upsertInterview(entity)
        dao.upsertQuestions(generatedQuestions.map { it.toEntity() })
        entity.toDomain()
    }

    suspend fun getSession(interviewId: String): InterviewSession? =
        dao.getInterview(interviewId)?.toDomain()

    suspend fun getQuestions(interviewId: String): List<InterviewQuestion> =
        dao.getQuestionsForInterview(interviewId).map { it.toDomain() }

    suspend fun submitAndEvaluateAnswer(
        session: InterviewSession,
        question: InterviewQuestion,
        answerText: String,
        inputMode: String,
        audioDurationSeconds: Int
    ): AnswerEvaluation {
        val answerEntity = InterviewAnswerEntity(
            id = UUID.randomUUID().toString(),
            interviewId = session.id,
            questionId = question.id,
            answerText = answerText,
            inputMode = inputMode,
            audioDurationSeconds = audioDurationSeconds,
            answeredAtMillis = System.currentTimeMillis()
        )
        dao.upsertAnswer(answerEntity)

        val useRemote = SupabaseConfig.isConfigured && !prefs.getAccessToken().isNullOrBlank()
        val evaluation = if (useRemote) {
            runCatching {
                val res = api.edgeFunctionsApi.evaluateAnswer(
                    EvaluateAnswerRequestDto(
                        interviewId = session.id,
                        questionId = question.id,
                        questionText = question.questionText,
                        expectedPoints = question.expectedPoints,
                        answerText = answerText,
                        jobRole = session.jobRole,
                        category = session.category.displayName,
                        inputMode = inputMode,
                        audioDurationSeconds = audioDurationSeconds
                    )
                )
                val fb = res.feedback
                AnswerEvaluation(
                    id = fb.id,
                    interviewId = fb.interviewId,
                    questionId = fb.questionId,
                    overallScore = fb.overallScore,
                    technicalAccuracy = fb.technicalAccuracy,
                    communication = fb.communication,
                    relevance = fb.relevance,
                    clarity = fb.clarity,
                    problemSolving = fb.problemSolving,
                    completeness = fb.completeness,
                    strengths = fb.strengths,
                    weaknesses = fb.weaknesses,
                    idealAnswer = fb.idealAnswer,
                    improvementSuggestions = fb.improvementSuggestions,
                    summary = fb.summary
                )
            }.getOrElse {
                IntelligentFallbackEngine.evaluateAnswer(session.id, question, answerText, session.category)
            }
        } else {
            IntelligentFallbackEngine.evaluateAnswer(session.id, question, answerText, session.category)
        }

        dao.upsertFeedback(evaluation.toEntity())
        return evaluation
    }

    suspend fun completeInterview(interviewId: String, elapsedSeconds: Int): InterviewReport? {
        val interview = dao.getInterview(interviewId) ?: return null
        val questions = dao.getQuestionsForInterview(interviewId).map { it.toDomain() }
        val answers = dao.getAnswersForInterview(interviewId).map { it.toDomain() }
        val existingFeedback = dao.getFeedbackForInterview(interviewId).map { it.toDomain() }

        // Ensure skipped questions have explicit feedback rows
        val perQuestionFeedback = questions.map { q ->
            val found = existingFeedback.firstOrNull { it.questionId == q.id }
            if (found != null) found
            else {
                val ans = answers.firstOrNull { it.questionId == q.id }?.answerText.orEmpty()
                val generated = IntelligentFallbackEngine.evaluateAnswer(
                    interviewId,
                    q,
                    ans,
                    InterviewCategory.fromString(interview.category)
                )
                dao.upsertFeedback(generated.toEntity())
                generated
            }
        }

        val overall = if (perQuestionFeedback.isEmpty()) 0.0
        else (perQuestionFeedback.map { it.overallScore }.average() * 10).roundToInt() / 10.0

        val aggregate = AnswerEvaluation(
            id = "agg-$interviewId",
            interviewId = interviewId,
            questionId = null,
            overallScore = overall,
            technicalAccuracy = perQuestionFeedback.map { it.technicalAccuracy }.averageOrZero(),
            communication = perQuestionFeedback.map { it.communication }.averageOrZero(),
            relevance = perQuestionFeedback.map { it.relevance }.averageOrZero(),
            clarity = perQuestionFeedback.map { it.clarity }.averageOrZero(),
            problemSolving = perQuestionFeedback.map { it.problemSolving }.averageOrZero(),
            completeness = perQuestionFeedback.map { it.completeness }.averageOrZero(),
            strengths = perQuestionFeedback.flatMap { it.strengths }.distinct().take(4),
            weaknesses = perQuestionFeedback.flatMap { it.weaknesses }.distinct().take(4),
            idealAnswer = perQuestionFeedback.firstOrNull()?.idealAnswer.orEmpty(),
            improvementSuggestions = perQuestionFeedback.flatMap { it.improvementSuggestions }.distinct().take(4),
            summary = "Completed ${questions.size} questions with an overall readiness score of ${overall.roundToInt()}%."
        )
        dao.upsertFeedback(aggregate.toEntity())

        val completedEntity = interview.copy(
            status = InterviewStatus.COMPLETED.raw,
            overallScore = overall,
            elapsedSeconds = elapsedSeconds,
            completedAtMillis = System.currentTimeMillis()
        )
        dao.upsertInterview(completedEntity)

        if (SupabaseConfig.isConfigured && !prefs.getAccessToken().isNullOrBlank()) {
            runCatching {
                api.restApi.updateInterview(
                    "eq.$interviewId",
                    mapOf(
                        "status" to InterviewStatus.COMPLETED.raw,
                        "overall_score" to overall,
                        "elapsed_seconds" to elapsedSeconds
                    )
                )
            }
        }

        val details = questions.map { q ->
            QuestionEvaluationDetail(
                question = q,
                answer = answers.firstOrNull { it.questionId == q.id },
                evaluation = perQuestionFeedback.firstOrNull { it.questionId == q.id }
            )
        }
        return InterviewReport(completedEntity.toDomain(), aggregate, details)
    }

    suspend fun getInterviewReport(interviewId: String): InterviewReport? {
        val interview = dao.getInterview(interviewId) ?: return null
        val questions = dao.getQuestionsForInterview(interviewId).map { it.toDomain() }
        val answers = dao.getAnswersForInterview(interviewId).map { it.toDomain() }
        val feedback = dao.getFeedbackForInterview(interviewId).map { it.toDomain() }

        val aggregate = feedback.firstOrNull { it.questionId == null }
            ?: AnswerEvaluation(
                id = "agg-$interviewId",
                interviewId = interviewId,
                questionId = null,
                overallScore = interview.overallScore,
                technicalAccuracy = interview.overallScore,
                communication = interview.overallScore,
                relevance = interview.overallScore,
                clarity = interview.overallScore,
                problemSolving = interview.overallScore,
                completeness = interview.overallScore,
                strengths = listOf("Completed interview session"),
                weaknesses = listOf("Review question breakdowns to deepen clarity"),
                idealAnswer = "",
                improvementSuggestions = listOf("Practice weak dimensions in AI Coach"),
                summary = "Session scored ${interview.overallScore.roundToInt()}%."
            )

        val details = questions.map { q ->
            QuestionEvaluationDetail(
                question = q,
                answer = answers.firstOrNull { it.questionId == q.id },
                evaluation = feedback.firstOrNull { it.questionId == q.id }
            )
        }

        return InterviewReport(interview.toDomain(), aggregate, details)
    }

    private fun List<Double>.averageOrZero(): Double =
        if (isEmpty()) 0.0 else (average() * 10).roundToInt() / 10.0
}

private fun InterviewEntity.toDomain() = InterviewSession(
    id = id,
    userId = userId,
    title = title,
    category = InterviewCategory.fromString(category),
    jobRole = jobRole,
    experienceLevel = experienceLevel,
    difficulty = Difficulty.fromString(difficulty),
    durationMinutes = durationMinutes,
    questionCount = questionCount,
    skills = skills,
    companyName = companyName,
    status = InterviewStatus.fromRaw(status),
    overallScore = overallScore,
    elapsedSeconds = elapsedSeconds,
    createdAtMillis = createdAtMillis,
    completedAtMillis = completedAtMillis
)

private fun InterviewQuestionEntity.toDomain() = InterviewQuestion(
    id = id,
    interviewId = interviewId,
    orderIndex = orderIndex,
    questionText = questionText,
    topic = topic,
    difficulty = Difficulty.fromString(difficulty),
    expectedPoints = expectedPoints,
    idealAnswer = idealAnswer,
    hints = hints,
    timeLimitSeconds = timeLimitSeconds
)

private fun InterviewQuestion.toEntity() = InterviewQuestionEntity(
    id = id,
    interviewId = interviewId,
    orderIndex = orderIndex,
    questionText = questionText,
    topic = topic,
    difficulty = difficulty.displayName,
    expectedPoints = expectedPoints,
    idealAnswer = idealAnswer,
    hints = hints,
    timeLimitSeconds = timeLimitSeconds
)

private fun InterviewAnswerEntity.toDomain() = InterviewAnswer(
    id = id,
    interviewId = interviewId,
    questionId = questionId,
    answerText = answerText,
    inputMode = inputMode,
    audioDurationSeconds = audioDurationSeconds,
    answeredAtMillis = answeredAtMillis
)

private fun InterviewFeedbackEntity.toDomain() = AnswerEvaluation(
    id = id,
    interviewId = interviewId,
    questionId = questionId,
    overallScore = overallScore,
    technicalAccuracy = technicalAccuracy,
    communication = communication,
    relevance = relevance,
    clarity = clarity,
    problemSolving = problemSolving,
    completeness = completeness,
    strengths = strengths,
    weaknesses = weaknesses,
    idealAnswer = idealAnswer,
    improvementSuggestions = improvementSuggestions,
    summary = summary
)

private fun AnswerEvaluation.toEntity() = InterviewFeedbackEntity(
    id = id,
    interviewId = interviewId,
    questionId = questionId,
    overallScore = overallScore,
    technicalAccuracy = technicalAccuracy,
    communication = communication,
    relevance = relevance,
    clarity = clarity,
    problemSolving = problemSolving,
    completeness = completeness,
    strengths = strengths,
    weaknesses = weaknesses,
    idealAnswer = idealAnswer,
    improvementSuggestions = improvementSuggestions,
    summary = summary
)
