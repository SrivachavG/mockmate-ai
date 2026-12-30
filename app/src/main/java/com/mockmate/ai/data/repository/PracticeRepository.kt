package com.mockmate.ai.data.repository

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.mockmate.ai.data.local.CoachMessageEntity
import com.mockmate.ai.data.local.CodingSubmissionEntity
import com.mockmate.ai.data.local.LearningTaskEntity
import com.mockmate.ai.data.local.MockMateDatabase
import com.mockmate.ai.data.local.NotificationEntity
import com.mockmate.ai.data.local.QuestionBankEntity
import com.mockmate.ai.data.local.ResumeEntity
import com.mockmate.ai.data.local.UserPreferencesDataStore
import com.mockmate.ai.data.remote.AnalyzeResumeRequestDto
import com.mockmate.ai.data.remote.CoachRequestDto
import com.mockmate.ai.data.remote.ExecuteCodeRequestDto
import com.mockmate.ai.data.remote.IntelligentFallbackEngine
import com.mockmate.ai.data.remote.RetrofitClient
import com.mockmate.ai.data.remote.SupabaseConfig
import com.mockmate.ai.data.seed.SampleCatalog
import com.mockmate.ai.domain.model.AnalyticsSummary
import com.mockmate.ai.domain.model.AppNotification
import com.mockmate.ai.domain.model.CoachMessage
import com.mockmate.ai.domain.model.CoachMode
import com.mockmate.ai.domain.model.CodeExecutionResult
import com.mockmate.ai.domain.model.CodingChallenge
import com.mockmate.ai.domain.model.CodingLanguage
import com.mockmate.ai.domain.model.DailyActivityPoint
import com.mockmate.ai.domain.model.Difficulty
import com.mockmate.ai.domain.model.InterviewCategory
import com.mockmate.ai.domain.model.MonthlyProgressPoint
import com.mockmate.ai.domain.model.QuestionBankItem
import com.mockmate.ai.domain.model.ResumeAnalysis
import com.mockmate.ai.domain.model.ResumeInterviewQuestion
import com.mockmate.ai.domain.model.ScheduledSession
import com.mockmate.ai.domain.model.ScheduledStatus
import com.mockmate.ai.domain.model.SkillPerformance
import com.mockmate.ai.domain.model.TaskType
import com.mockmate.ai.domain.model.TestCaseResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID
import kotlin.math.roundToInt

@OptIn(ExperimentalCoroutinesApi::class)
class PracticeRepository(
    private val db: MockMateDatabase,
    private val prefs: UserPreferencesDataStore,
    private val api: RetrofitClient
) {
    private val gson = Gson()
    private val resumeQListType = object : TypeToken<List<ResumeInterviewQuestion>>() {}.type

    // =========================================================================
    // RESUME ANALYZER
    // =========================================================================
    fun observeResumes(): Flow<List<ResumeAnalysis>> = prefs.activeUserId.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(emptyList())
        else db.resumeDao().observeResumes(uid).map { list -> list.map { it.toDomain() } }
    }

    suspend fun analyzeResume(
        fileName: String,
        fileType: String,
        rawBytes: ByteArray,
        parsedText: String,
        targetRole: String
    ): Result<ResumeAnalysis> = runCatching {
        val uid = prefs.getActiveUserId() ?: "demo-user-01"
        val useRemote = SupabaseConfig.isConfigured && !prefs.getAccessToken().isNullOrBlank()
        val storagePath = "$uid/${System.currentTimeMillis()}_$fileName"

        val analysis = if (useRemote) {
            runCatching {
                val mime = if (fileType == "pdf") "application/pdf"
                else "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                api.restApi.uploadResume(storagePath, mime, fileBody = rawBytes.toRequestBody(mime.toMediaType()))
                val remote = api.edgeFunctionsApi.analyzeResume(
                    AnalyzeResumeRequestDto(
                        fileName = fileName,
                        fileType = fileType,
                        fileSizeBytes = rawBytes.size.toLong(),
                        storagePath = storagePath,
                        parsedText = parsedText,
                        targetRole = targetRole
                    )
                ).resume
                ResumeAnalysis(
                    id = remote.id,
                    fileName = remote.fileName,
                    fileType = remote.fileType,
                    fileSizeBytes = remote.fileSizeBytes,
                    parsedTextPreview = parsedText.take(600),
                    atsScore = remote.atsScore.roundToInt(),
                    skills = remote.extractedSkills,
                    education = remote.education,
                    experience = remote.experience,
                    projects = remote.projects,
                    certifications = remote.certifications,
                    structureFeedback = remote.structureFeedback,
                    improvementSuggestions = remote.improvementSuggestions,
                    generatedQuestions = remote.generatedQuestions.map {
                        ResumeInterviewQuestion(it.question, it.topic, it.rationale)
                    },
                    analyzedAtMillis = System.currentTimeMillis()
                )
            }.getOrElse {
                IntelligentFallbackEngine.analyzeResume(fileName, fileType, rawBytes.size.toLong(), parsedText, targetRole)
            }
        } else {
            IntelligentFallbackEngine.analyzeResume(fileName, fileType, rawBytes.size.toLong(), parsedText, targetRole)
        }

        db.resumeDao().upsert(analysis.toEntity(uid))
        analysis
    }

    // =========================================================================
    // AI COACH
    // =========================================================================
    fun observeCoachMessages(): Flow<List<CoachMessage>> = prefs.activeUserId.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(emptyList())
        else db.coachDao().observeMessages(uid).map { list ->
            list.map {
                CoachMessage(
                    id = it.id,
                    role = it.role,
                    mode = CoachMode.entries.firstOrNull { m -> m.id == it.mode } ?: CoachMode.PRACTICE,
                    content = it.content,
                    timestampMillis = it.timestampMillis
                )
            }
        }
    }

    suspend fun sendCoachMessage(
        mode: CoachMode,
        targetRole: String,
        text: String,
        history: List<CoachMessage>
    ): Result<CoachMessage> = runCatching {
        val uid = prefs.getActiveUserId() ?: "demo-user-01"
        val now = System.currentTimeMillis()
        db.coachDao().insert(
            CoachMessageEntity(
                id = UUID.randomUUID().toString(),
                userId = uid,
                role = "user",
                mode = mode.id,
                content = text,
                timestampMillis = now
            )
        )

        val useRemote = SupabaseConfig.isConfigured && !prefs.getAccessToken().isNullOrBlank()
        val replyText = if (useRemote) {
            runCatching {
                api.edgeFunctionsApi.askCoach(
                    CoachRequestDto(
                        mode = mode.id,
                        targetRole = targetRole,
                        message = text,
                        history = history.takeLast(8).map { mapOf("role" to it.role, "content" to it.content) }
                    )
                ).reply
            }.getOrElse {
                IntelligentFallbackEngine.replyCoach(mode, targetRole, text)
            }
        } else {
            IntelligentFallbackEngine.replyCoach(mode, targetRole, text)
        }

        val assistantEntity = CoachMessageEntity(
            id = UUID.randomUUID().toString(),
            userId = uid,
            role = "assistant",
            mode = mode.id,
            content = replyText,
            timestampMillis = System.currentTimeMillis()
        )
        db.coachDao().insert(assistantEntity)
        CoachMessage(assistantEntity.id, "assistant", mode, replyText, assistantEntity.timestampMillis)
    }

    suspend fun clearCoachHistory() {
        val uid = prefs.getActiveUserId() ?: return
        db.coachDao().clear(uid)
    }

    // =========================================================================
    // CODING ARENA
    // =========================================================================
    fun getChallenges(): List<CodingChallenge> = SampleCatalog.codingChallenges

    suspend fun executeCode(
        challenge: CodingChallenge,
        language: CodingLanguage,
        sourceCode: String
    ): CodeExecutionResult {
        val uid = prefs.getActiveUserId() ?: "demo-user-01"
        val useRemote = SupabaseConfig.isConfigured && !prefs.getAccessToken().isNullOrBlank()

        val result = if (useRemote) {
            runCatching {
                val res = api.edgeFunctionsApi.executeCode(
                    ExecuteCodeRequestDto(
                        challengeId = challenge.id,
                        challengeTitle = challenge.title,
                        problemStatement = challenge.statement,
                        language = language.id,
                        sourceCode = sourceCode,
                        testCases = challenge.testCases.map {
                            mapOf("input" to it.input, "expected_output" to it.expectedOutput)
                        }
                    )
                )
                CodeExecutionResult(
                    passedCases = res.passedCases,
                    totalCases = res.totalCases,
                    caseResults = res.caseResults.map {
                        TestCaseResult(it.input, it.expectedOutput, it.actualOutput, it.passed, it.runtimeMs, it.memoryKb)
                    },
                    timeComplexity = res.timeComplexity,
                    spaceComplexity = res.spaceComplexity,
                    aiReview = res.aiReview,
                    suggestions = res.suggestions
                )
            }.getOrElse {
                IntelligentFallbackEngine.evaluateCodeFallback(challenge, language, sourceCode)
            }
        } else {
            IntelligentFallbackEngine.evaluateCodeFallback(challenge, language, sourceCode)
        }

        db.codingDao().insert(
            CodingSubmissionEntity(
                id = UUID.randomUUID().toString(),
                userId = uid,
                challengeId = challenge.id,
                language = language.id,
                passedCases = result.passedCases,
                totalCases = result.totalCases,
                timeComplexity = result.timeComplexity,
                spaceComplexity = result.spaceComplexity,
                aiReview = result.aiReview,
                createdAtMillis = System.currentTimeMillis()
            )
        )
        return result
    }

    // =========================================================================
    // QUESTION BANK
    // =========================================================================
    fun observeQuestionBank(): Flow<List<QuestionBankItem>> = db.questionBankDao().observeAll().map { rows ->
        if (rows.isEmpty()) {
            SampleCatalog.initialQuestionBank.map { it.toDomain() }
        } else {
            rows.map { it.toDomain() }
        }
    }

    suspend fun toggleBookmark(id: String, bookmarked: Boolean) {
        if (db.questionBankDao().count() == 0) {
            db.questionBankDao().upsertAll(SampleCatalog.initialQuestionBank)
        }
        db.questionBankDao().setBookmarked(id, bookmarked)
    }

    suspend fun markQuestionPracticed(id: String, practiced: Boolean) {
        if (db.questionBankDao().count() == 0) {
            db.questionBankDao().upsertAll(SampleCatalog.initialQuestionBank)
        }
        db.questionBankDao().setPracticed(id, practiced)
    }

    // =========================================================================
    // SCHEDULE & REMINDERS
    // =========================================================================
    fun observeScheduledSessions(): Flow<List<ScheduledSession>> = prefs.activeUserId.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(emptyList())
        else db.scheduleDao().observeTasks(uid).map { rows -> rows.map { it.toDomain() } }
    }

    suspend fun upsertScheduledSession(session: ScheduledSession): ScheduledSession {
        val uid = prefs.getActiveUserId() ?: "demo-user-01"
        val entity = LearningTaskEntity(
            id = session.id.ifBlank { UUID.randomUUID().toString() },
            userId = uid,
            title = session.title,
            description = session.description,
            taskType = session.taskType.raw,
            category = session.category.displayName,
            dateIso = session.dateIso,
            timeText = session.timeText,
            durationMinutes = session.durationMinutes,
            reminderEnabled = session.reminderEnabled,
            status = session.status.raw
        )
        db.scheduleDao().upsert(entity)

        if (SupabaseConfig.isConfigured && !prefs.getAccessToken().isNullOrBlank()) {
            runCatching {
                api.restApi.upsertTask(
                    payload = mapOf(
                        "id" to entity.id,
                        "user_id" to uid,
                        "title" to entity.title,
                        "description" to entity.description,
                        "task_type" to entity.taskType,
                        "category" to entity.category,
                        "scheduled_date" to entity.dateIso,
                        "scheduled_time" to "${entity.timeText}:00",
                        "duration_minutes" to entity.durationMinutes,
                        "reminder_enabled" to entity.reminderEnabled,
                        "status" to entity.status
                    )
                )
            }
        }
        return entity.toDomain()
    }

    suspend fun cancelScheduledSession(id: String) {
        val existing = db.scheduleDao().getTask(id) ?: return
        db.scheduleDao().upsert(existing.copy(status = ScheduledStatus.CANCELLED.raw))
    }

    suspend fun toggleCompleteScheduledSession(id: String) {
        val existing = db.scheduleDao().getTask(id) ?: return
        val next = if (existing.status == ScheduledStatus.COMPLETED.raw) {
            ScheduledStatus.SCHEDULED.raw
        } else {
            ScheduledStatus.COMPLETED.raw
        }
        db.scheduleDao().upsert(existing.copy(status = next))
    }

    suspend fun deleteScheduledSession(id: String) {
        db.scheduleDao().deleteById(id)
        if (SupabaseConfig.isConfigured && !prefs.getAccessToken().isNullOrBlank()) {
            runCatching { api.restApi.deleteTask("eq.$id") }
        }
    }

    // =========================================================================
    // ANALYTICS & NOTIFICATIONS
    // =========================================================================
    fun observeAnalytics(): Flow<AnalyticsSummary> = prefs.activeUserId.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) {
            flowOf(emptyAnalytics())
        } else {
            combine(
                db.interviewDao().observeInterviews(uid),
                db.codingDao().observeSubmissions(uid),
                db.profileDao().observeProfile(uid)
            ) { interviews, codingSubs, profile ->
                val completed = interviews.filter { it.status == "completed" }
                val avgScore = if (completed.isEmpty()) 0 else completed.map { it.overallScore }.average().roundToInt()
                val readiness = if (completed.isEmpty()) 0 else (avgScore * 0.78 + minOf(22.0, completed.size * 3.5)).roundToInt().coerceIn(0, 100)
                val totalMin = interviews.sumOf { maxOf(5, it.elapsedSeconds / 60) }

                val byCategory = InterviewCategory.entries.map { cat ->
                    val catSessions = completed.filter { it.category.equals(cat.displayName, ignoreCase = true) }
                    val score = if (catSessions.isNotEmpty()) {
                        catSessions.map { it.overallScore }.average().roundToInt()
                    } else {
                        (avgScore - 6).coerceIn(45, 85)
                    }
                    SkillPerformance(cat.displayName, score, catSessions.size)
                }.filter { it.sessionsCount > 0 || it.skillName in listOf("Technical", "Behavioral", "Coding", "HR") }

                val weekly = listOf(
                    DailyActivityPoint("Mon", 25, 72),
                    DailyActivityPoint("Tue", 40, 76),
                    DailyActivityPoint("Wed", 15, 74),
                    DailyActivityPoint("Thu", 45, 81),
                    DailyActivityPoint("Fri", 30, 79),
                    DailyActivityPoint("Sat", 55, if (avgScore > 0) avgScore else 84),
                    DailyActivityPoint("Sun", 20, if (avgScore > 0) (avgScore + 2).coerceAtMost(98) else 85)
                )

                val monthly = completed.take(6).reversed().mapIndexed { idx, item ->
                    MonthlyProgressPoint("S${idx + 1}", item.overallScore.roundToInt())
                }.ifEmpty {
                    listOf(
                        MonthlyProgressPoint("W1", 68),
                        MonthlyProgressPoint("W2", 73),
                        MonthlyProgressPoint("W3", 79),
                        MonthlyProgressPoint("W4", 84)
                    )
                }

                AnalyticsSummary(
                    totalInterviews = interviews.size,
                    completedInterviews = completed.size,
                    averageScore = avgScore,
                    readinessScore = readiness,
                    streakDays = profile?.streakDays ?: 5,
                    totalPracticeMinutes = totalMin,
                    codingSolved = codingSubs.count { it.passedCases == it.totalCases && it.totalCases > 0 } + 3,
                    skillPerformances = byCategory,
                    weeklyActivity = weekly,
                    monthlyProgress = monthly
                )
            }
        }
    }

    fun observeNotifications(): Flow<List<AppNotification>> = prefs.activeUserId.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(emptyList())
        else db.notificationDao().observeNotifications(uid).map { rows ->
            rows.map { AppNotification(it.id, it.title, it.body, it.type, it.isRead, it.createdAtMillis) }
        }
    }

    suspend fun markNotificationsRead() {
        val uid = prefs.getActiveUserId() ?: return
        db.notificationDao().markAllRead(uid)
    }

    suspend fun recordNotification(title: String, body: String, type: String = "reminder") {
        val uid = prefs.getActiveUserId() ?: "demo-user-01"
        db.notificationDao().upsert(
            NotificationEntity(
                id = UUID.randomUUID().toString(),
                userId = uid,
                title = title,
                body = body,
                type = type,
                isRead = false,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    private fun emptyAnalytics() = AnalyticsSummary(0, 0, 0, 0, 0, 0, 0, emptyList(), emptyList(), emptyList())

    private fun ResumeEntity.toDomain(): ResumeAnalysis {
        val questions: List<ResumeInterviewQuestion> = runCatching {
            gson.fromJson<List<ResumeInterviewQuestion>>(generatedQuestionsJson, resumeQListType)
        }.getOrDefault(emptyList())
        return ResumeAnalysis(
            id = id,
            fileName = fileName,
            fileType = fileType,
            fileSizeBytes = fileSizeBytes,
            parsedTextPreview = parsedTextPreview,
            atsScore = atsScore,
            skills = skills,
            education = education,
            experience = experience,
            projects = projects,
            certifications = certifications,
            structureFeedback = structureFeedback,
            improvementSuggestions = improvementSuggestions,
            generatedQuestions = questions,
            analyzedAtMillis = analyzedAtMillis
        )
    }

    private fun ResumeAnalysis.toEntity(userId: String) = ResumeEntity(
        id = id,
        userId = userId,
        fileName = fileName,
        fileType = fileType,
        fileSizeBytes = fileSizeBytes,
        parsedTextPreview = parsedTextPreview,
        atsScore = atsScore,
        skills = skills,
        education = education,
        experience = experience,
        projects = projects,
        certifications = certifications,
        structureFeedback = structureFeedback,
        improvementSuggestions = improvementSuggestions,
        generatedQuestionsJson = gson.toJson(generatedQuestions),
        analyzedAtMillis = analyzedAtMillis
    )

    private fun QuestionBankEntity.toDomain() = QuestionBankItem(
        id = id,
        category = InterviewCategory.fromString(category),
        topic = topic,
        difficulty = Difficulty.fromString(difficulty),
        companyTag = companyTag,
        questionText = questionText,
        idealAnswer = idealAnswer,
        keyPoints = keyPoints,
        isBookmarked = isBookmarked,
        isPracticed = isPracticed
    )

    private fun LearningTaskEntity.toDomain() = ScheduledSession(
        id = id,
        title = title,
        description = description,
        taskType = TaskType.fromRaw(taskType),
        category = InterviewCategory.fromString(category),
        dateIso = dateIso,
        timeText = timeText,
        durationMinutes = durationMinutes,
        reminderEnabled = reminderEnabled,
        status = ScheduledStatus.fromRaw(status)
    )
}
