package com.mockmate.ai.domain.model

enum class InterviewCategory(
    val displayName: String,
    val subtitle: String,
    val badgeTag: String
) {
    TECHNICAL("Technical", "Architecture, core CS & stack depth", "Core Tech"),
    HR("HR", "Culture fit, motivation & career goals", "People"),
    BEHAVIORAL("Behavioral", "STAR stories, leadership & conflict", "STAR"),
    CODING("Coding", "Algorithms, edge cases & live problem solving", "DSA"),
    COMPANY_SPECIFIC("Company-Specific", "Role loops tailored to target companies", "Top Co."),
    CUSTOM("Custom", "Your custom role, stack & prompt focus", "Tailored");

    companion object {
        fun fromString(value: String): InterviewCategory =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) || it.displayName.equals(value, ignoreCase = true) }
                ?: TECHNICAL
    }
}

enum class ExperienceLevel(val displayName: String) {
    FRESHER("Student / Fresher"),
    JUNIOR("Junior (1-2 yrs)"),
    MID("Mid-Level (3-5 yrs)"),
    SENIOR("Senior (5+ yrs)");

    companion object {
        fun fromString(value: String): ExperienceLevel =
            entries.firstOrNull { it.displayName.equals(value, ignoreCase = true) || it.name.equals(value, ignoreCase = true) }
                ?: FRESHER
    }
}

enum class Difficulty(val displayName: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard");

    companion object {
        fun fromString(value: String): Difficulty =
            entries.firstOrNull { it.displayName.equals(value, ignoreCase = true) } ?: MEDIUM
    }
}

enum class CodingLanguage(
    val id: String,
    val displayName: String,
    val fileExt: String
) {
    PYTHON("python", "Python", "py"),
    JAVA("java", "Java", "java"),
    JAVASCRIPT("javascript", "JavaScript", "js"),
    C("c", "C", "c"),
    CPP("cpp", "C++", "cpp");

    companion object {
        fun fromId(id: String): CodingLanguage =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: PYTHON
    }
}

enum class InterviewStatus(val raw: String) {
    CONFIGURED("configured"),
    IN_PROGRESS("in_progress"),
    PAUSED("paused"),
    COMPLETED("completed"),
    ABANDONED("abandoned");

    companion object {
        fun fromRaw(raw: String): InterviewStatus =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: CONFIGURED
    }
}

enum class SubscriptionTier(
    val id: String,
    val title: String,
    val monthlyPrice: String,
    val annualPrice: String,
    val tagline: String
) {
    FREE("free", "Starter Free", "$0", "$0", "Essential interview practice"),
    PRO("pro", "Pro Prep", "$14/mo", "$119/yr", "Unlimited AI interviews & resume scans"),
    ELITE("elite", "Career Elite", "$29/mo", "$249/yr", "Company loops, deep coaching & priority runs");

    companion object {
        fun fromId(id: String): SubscriptionTier =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: FREE
    }
}

data class UserProfile(
    val id: String,
    val fullName: String = "SRI VACHAV",
    val email: String = "ranisumansvi@gmail.com",
    val targetRole: String,
    val experienceLevel: String,
    val preferredSkills: List<String>,
    val subscriptionTier: SubscriptionTier,
    val dailyGoalMinutes: Int = 30,
    val streakDays: Int = 5,
    val avatarInitials: String = fullName.split(" ").filter { it.isNotBlank() }.take(2)
        .joinToString("") { it.first().uppercase() }.ifBlank { "SV" }
)

data class InterviewConfig(
    val category: InterviewCategory,
    val jobRole: String,
    val experienceLevel: ExperienceLevel,
    val difficulty: Difficulty,
    val durationMinutes: Int,
    val questionCount: Int,
    val skills: List<String>,
    val companyName: String? = null,
    val customPrompt: String? = null
)

data class InterviewSession(
    val id: String,
    val userId: String,
    val title: String,
    val category: InterviewCategory,
    val jobRole: String,
    val experienceLevel: String,
    val difficulty: Difficulty,
    val durationMinutes: Int,
    val questionCount: Int,
    val skills: List<String>,
    val companyName: String?,
    val status: InterviewStatus,
    val overallScore: Double,
    val elapsedSeconds: Int,
    val createdAtMillis: Long,
    val completedAtMillis: Long?
)

data class InterviewQuestion(
    val id: String,
    val interviewId: String,
    val orderIndex: Int,
    val questionText: String,
    val topic: String,
    val difficulty: Difficulty,
    val expectedPoints: List<String>,
    val idealAnswer: String,
    val hints: List<String>,
    val timeLimitSeconds: Int
)

data class InterviewAnswer(
    val id: String,
    val interviewId: String,
    val questionId: String,
    val answerText: String,
    val inputMode: String,
    val audioDurationSeconds: Int = 0,
    val answeredAtMillis: Long
)

data class AnswerEvaluation(
    val id: String,
    val interviewId: String,
    val questionId: String?,
    val overallScore: Double,
    val technicalAccuracy: Double,
    val communication: Double,
    val relevance: Double,
    val clarity: Double,
    val problemSolving: Double,
    val completeness: Double,
    val strengths: List<String>,
    val weaknesses: List<String>,
    val idealAnswer: String,
    val improvementSuggestions: List<String>,
    val summary: String
)

data class QuestionEvaluationDetail(
    val question: InterviewQuestion,
    val answer: InterviewAnswer?,
    val evaluation: AnswerEvaluation?
)

data class InterviewReport(
    val session: InterviewSession,
    val aggregateEvaluation: AnswerEvaluation,
    val details: List<QuestionEvaluationDetail>
)

data class ResumeInterviewQuestion(
    val question: String,
    val topic: String,
    val rationale: String
)

data class ResumeAnalysis(
    val id: String,
    val fileName: String,
    val fileType: String,
    val fileSizeBytes: Long,
    val parsedTextPreview: String,
    val atsScore: Int,
    val skills: List<String>,
    val education: List<String>,
    val experience: List<String>,
    val projects: List<String>,
    val certifications: List<String>,
    val structureFeedback: List<String>,
    val improvementSuggestions: List<String>,
    val generatedQuestions: List<ResumeInterviewQuestion>,
    val analyzedAtMillis: Long
)

data class CodingTestCase(
    val input: String,
    val expectedOutput: String,
    val explanation: String
)

data class CodingChallenge(
    val id: String,
    val title: String,
    val difficulty: Difficulty,
    val category: String,
    val statement: String,
    val constraints: List<String>,
    val testCases: List<CodingTestCase>,
    val starterCode: Map<CodingLanguage, String>,
    val optimalTimeComplexity: String,
    val optimalSpaceComplexity: String
)

data class TestCaseResult(
    val input: String,
    val expectedOutput: String,
    val actualOutput: String,
    val passed: Boolean,
    val runtimeMs: Int,
    val memoryKb: Int
)

data class CodeExecutionResult(
    val passedCases: Int,
    val totalCases: Int,
    val caseResults: List<TestCaseResult>,
    val timeComplexity: String,
    val spaceComplexity: String,
    val aiReview: String,
    val suggestions: List<String>
)

enum class CoachMode(val id: String, val label: String) {
    PRACTICE("practice", "Practice Q&A"),
    IMPROVE("improve", "Improve Answer"),
    CONCEPTS("concepts", "Tech Concepts"),
    COMMUNICATION("communication", "Communication"),
    ROLE_PREP("role_prep", "Role Prep"),
    STUDY_PLAN("study_plan", "Prep Plan")
}

data class CoachMessage(
    val id: String,
    val role: String, // "user" or "assistant"
    val mode: CoachMode,
    val content: String,
    val timestampMillis: Long
)

data class QuestionBankItem(
    val id: String,
    val category: InterviewCategory,
    val topic: String,
    val difficulty: Difficulty,
    val companyTag: String?,
    val questionText: String,
    val idealAnswer: String,
    val keyPoints: List<String>,
    val isBookmarked: Boolean = false,
    val isPracticed: Boolean = false
)

enum class TaskType(val raw: String, val displayName: String) {
    INTERVIEW("interview", "Mock Interview"),
    CODING("coding", "Coding Sprint"),
    RESUME("resume", "Resume Polish"),
    COACH("coach", "AI Coach Session"),
    DAILY_PRACTICE("daily_practice", "Daily Practice");

    companion object {
        fun fromRaw(raw: String): TaskType =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: INTERVIEW
    }
}

enum class ScheduledStatus(val raw: String) {
    SCHEDULED("scheduled"),
    COMPLETED("completed"),
    CANCELLED("cancelled");

    companion object {
        fun fromRaw(raw: String): ScheduledStatus =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: SCHEDULED
    }
}

data class ScheduledSession(
    val id: String,
    val title: String,
    val description: String,
    val taskType: TaskType,
    val category: InterviewCategory,
    val dateIso: String, // yyyy-MM-dd
    val timeText: String, // HH:mm
    val durationMinutes: Int,
    val reminderEnabled: Boolean,
    val status: ScheduledStatus
)

data class SkillPerformance(
    val skillName: String,
    val score: Int,
    val sessionsCount: Int
)

data class DailyActivityPoint(
    val dayLabel: String,
    val minutesPracticed: Int,
    val averageScore: Int
)

data class MonthlyProgressPoint(
    val label: String,
    val score: Int
)

data class AnalyticsSummary(
    val totalInterviews: Int,
    val completedInterviews: Int,
    val averageScore: Int,
    val readinessScore: Int,
    val streakDays: Int,
    val totalPracticeMinutes: Int,
    val codingSolved: Int,
    val skillPerformances: List<SkillPerformance>,
    val weeklyActivity: List<DailyActivityPoint>,
    val monthlyProgress: List<MonthlyProgressPoint>
)

data class AppNotification(
    val id: String,
    val title: String,
    val body: String,
    val type: String,
    val isRead: Boolean,
    val createdAtMillis: Long
)

data class UserSettings(
    val autoSpeakQuestions: Boolean = true,
    val ttsSpeechRate: Float = 1.0f,
    val defaultCameraEnabled: Boolean = true,
    val practiceRemindersEnabled: Boolean = true,
    val reminderTimeLabel: String = "19:00",
    val preferredLanguage: CodingLanguage = CodingLanguage.PYTHON,
    val isDemoMode: Boolean = true
)
