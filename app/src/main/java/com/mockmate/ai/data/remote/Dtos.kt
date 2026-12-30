package com.mockmate.ai.data.remote

import com.google.gson.annotations.SerializedName

// Auth DTOs
data class AuthCredentialsDto(
    val email: String,
    val password: String,
    val data: Map<String, String>? = null
)

data class RecoverPasswordDto(val email: String)

data class SupabaseUserDto(
    val id: String,
    val email: String? = null,
    @SerializedName("user_metadata") val userMetadata: Map<String, Any>? = null
)

data class AuthResponseDto(
    @SerializedName("access_token") val accessToken: String? = null,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    val user: SupabaseUserDto? = null
)

// Edge Function DTOs
data class GenerateInterviewRequestDto(
    val category: String,
    @SerializedName("job_role") val jobRole: String,
    @SerializedName("experience_level") val experienceLevel: String,
    val difficulty: String,
    @SerializedName("duration_minutes") val durationMinutes: Int,
    @SerializedName("question_count") val questionCount: Int,
    val skills: List<String>,
    @SerializedName("company_name") val companyName: String? = null,
    @SerializedName("custom_prompt") val customPrompt: String? = null
)

data class GeneratedInterviewDto(
    val id: String,
    val title: String,
    val category: String,
    @SerializedName("job_role") val jobRole: String,
    @SerializedName("experience_level") val experienceLevel: String,
    val difficulty: String,
    @SerializedName("duration_minutes") val durationMinutes: Int,
    @SerializedName("question_count") val questionCount: Int,
    val skills: List<String>? = emptyList(),
    @SerializedName("company_name") val companyName: String? = null,
    val status: String = "configured"
)

data class GeneratedQuestionDto(
    val id: String,
    @SerializedName("interview_id") val interviewId: String,
    @SerializedName("order_index") val orderIndex: Int,
    @SerializedName("question_text") val questionText: String,
    val topic: String,
    val difficulty: String,
    @SerializedName("expected_points") val expectedPoints: List<String>? = emptyList(),
    @SerializedName("ideal_answer") val idealAnswer: String = "",
    val hints: List<String>? = emptyList(),
    @SerializedName("time_limit_seconds") val timeLimitSeconds: Int = 180
)

data class GenerateInterviewResponseDto(
    val interview: GeneratedInterviewDto,
    val questions: List<GeneratedQuestionDto>
)

data class EvaluateAnswerRequestDto(
    @SerializedName("interview_id") val interviewId: String,
    @SerializedName("question_id") val questionId: String,
    @SerializedName("question_text") val questionText: String,
    @SerializedName("expected_points") val expectedPoints: List<String>,
    @SerializedName("answer_text") val answerText: String,
    @SerializedName("job_role") val jobRole: String,
    val category: String,
    @SerializedName("input_mode") val inputMode: String,
    @SerializedName("audio_duration_seconds") val audioDurationSeconds: Int
)

data class FeedbackDto(
    val id: String,
    @SerializedName("interview_id") val interviewId: String,
    @SerializedName("question_id") val questionId: String?,
    @SerializedName("overall_score") val overallScore: Double,
    @SerializedName("technical_accuracy") val technicalAccuracy: Double,
    val communication: Double,
    val relevance: Double,
    val clarity: Double,
    @SerializedName("problem_solving") val problemSolving: Double,
    val completeness: Double,
    val strengths: List<String> = emptyList(),
    val weaknesses: List<String> = emptyList(),
    @SerializedName("ideal_answer") val idealAnswer: String = "",
    @SerializedName("improvement_suggestions") val improvementSuggestions: List<String> = emptyList(),
    val summary: String = ""
)

data class EvaluateAnswerResponseDto(val feedback: FeedbackDto)

data class CoachRequestDto(
    val mode: String,
    @SerializedName("target_role") val targetRole: String,
    val message: String,
    val history: List<Map<String, String>>
)

data class CoachResponseDto(val reply: String)

data class AnalyzeResumeRequestDto(
    @SerializedName("file_name") val fileName: String,
    @SerializedName("file_type") val fileType: String,
    @SerializedName("file_size_bytes") val fileSizeBytes: Long,
    @SerializedName("storage_path") val storagePath: String,
    @SerializedName("parsed_text") val parsedText: String,
    @SerializedName("target_role") val targetRole: String
)

data class ResumeQuestionDto(
    val question: String,
    val topic: String,
    val rationale: String
)

data class ResumeDto(
    val id: String,
    @SerializedName("file_name") val fileName: String,
    @SerializedName("file_type") val fileType: String,
    @SerializedName("file_size_bytes") val fileSizeBytes: Long,
    @SerializedName("ats_score") val atsScore: Double,
    @SerializedName("extracted_skills") val extractedSkills: List<String> = emptyList(),
    val education: List<String> = emptyList(),
    val experience: List<String> = emptyList(),
    val projects: List<String> = emptyList(),
    val certifications: List<String> = emptyList(),
    @SerializedName("structure_feedback") val structureFeedback: List<String> = emptyList(),
    @SerializedName("improvement_suggestions") val improvementSuggestions: List<String> = emptyList(),
    @SerializedName("generated_questions") val generatedQuestions: List<ResumeQuestionDto> = emptyList()
)

data class AnalyzeResumeResponseDto(val resume: ResumeDto)

data class ExecuteCodeRequestDto(
    @SerializedName("challenge_id") val challengeId: String,
    @SerializedName("challenge_title") val challengeTitle: String,
    @SerializedName("problem_statement") val problemStatement: String,
    val language: String,
    @SerializedName("source_code") val sourceCode: String,
    @SerializedName("test_cases") val testCases: List<Map<String, String>>
)

data class CaseResultDto(
    val input: String,
    @SerializedName("expected_output") val expectedOutput: String,
    @SerializedName("actual_output") val actualOutput: String,
    val passed: Boolean,
    @SerializedName("runtime_ms") val runtimeMs: Int,
    @SerializedName("memory_kb") val memoryKb: Int
)

data class ExecuteCodeResponseDto(
    @SerializedName("passed_cases") val passedCases: Int,
    @SerializedName("total_cases") val totalCases: Int,
    @SerializedName("case_results") val caseResults: List<CaseResultDto>,
    @SerializedName("time_complexity") val timeComplexity: String,
    @SerializedName("space_complexity") val spaceComplexity: String,
    @SerializedName("ai_review") val aiReview: String,
    val suggestions: List<String>
)
