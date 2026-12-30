package com.mockmate.ai.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class MockMateConverters {
    private val gson = Gson()
    private val listType = object : TypeToken<List<String>>() {}.type

    @TypeConverter
    fun fromStringList(value: List<String>): String = gson.toJson(value)

    @TypeConverter
    fun toStringList(value: String): List<String> =
        if (value.isBlank()) emptyList() else gson.fromJson(value, listType)
}

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val email: String,
    val targetRole: String,
    val experienceLevel: String,
    val preferredSkills: List<String>,
    val subscriptionTier: String,
    val dailyGoalMinutes: Int,
    val streakDays: Int,
    val updatedAtMillis: Long
)

@Entity(tableName = "interviews")
data class InterviewEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val category: String,
    val jobRole: String,
    val experienceLevel: String,
    val difficulty: String,
    val durationMinutes: Int,
    val questionCount: Int,
    val skills: List<String>,
    val companyName: String?,
    val status: String,
    val overallScore: Double,
    val elapsedSeconds: Int,
    val createdAtMillis: Long,
    val completedAtMillis: Long?
)

@Entity(tableName = "interview_questions")
data class InterviewQuestionEntity(
    @PrimaryKey val id: String,
    val interviewId: String,
    val orderIndex: Int,
    val questionText: String,
    val topic: String,
    val difficulty: String,
    val expectedPoints: List<String>,
    val idealAnswer: String,
    val hints: List<String>,
    val timeLimitSeconds: Int
)

@Entity(tableName = "interview_answers")
data class InterviewAnswerEntity(
    @PrimaryKey val id: String,
    val interviewId: String,
    val questionId: String,
    val answerText: String,
    val inputMode: String,
    val audioDurationSeconds: Int,
    val answeredAtMillis: Long
)

@Entity(tableName = "interview_feedback")
data class InterviewFeedbackEntity(
    @PrimaryKey val id: String,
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

@Entity(tableName = "resumes")
data class ResumeEntity(
    @PrimaryKey val id: String,
    val userId: String,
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
    val generatedQuestionsJson: String,
    val analyzedAtMillis: Long
)

@Entity(tableName = "learning_tasks")
data class LearningTaskEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val description: String,
    val taskType: String,
    val category: String,
    val dateIso: String,
    val timeText: String,
    val durationMinutes: Int,
    val reminderEnabled: Boolean,
    val status: String
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val body: String,
    val type: String,
    val isRead: Boolean,
    val createdAtMillis: Long
)

@Entity(tableName = "coach_messages")
data class CoachMessageEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val role: String,
    val mode: String,
    val content: String,
    val timestampMillis: Long
)

@Entity(tableName = "question_bank")
data class QuestionBankEntity(
    @PrimaryKey val id: String,
    val category: String,
    val topic: String,
    val difficulty: String,
    val companyTag: String?,
    val questionText: String,
    val idealAnswer: String,
    val keyPoints: List<String>,
    val isBookmarked: Boolean,
    val isPracticed: Boolean
)

@Entity(tableName = "coding_submissions")
data class CodingSubmissionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val challengeId: String,
    val language: String,
    val passedCases: Int,
    val totalCases: Int,
    val timeComplexity: String,
    val spaceComplexity: String,
    val aiReview: String,
    val createdAtMillis: Long
)
