package com.mockmate.ai.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles WHERE id = :userId LIMIT 1")
    fun observeProfile(userId: String): Flow<ProfileEntity?>

    @Query("SELECT * FROM profiles WHERE id = :userId LIMIT 1")
    suspend fun getProfile(userId: String): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: ProfileEntity)
}

@Dao
interface InterviewDao {
    @Query("SELECT * FROM interviews WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeInterviews(userId: String): Flow<List<InterviewEntity>>

    @Query("SELECT * FROM interviews WHERE id = :interviewId LIMIT 1")
    suspend fun getInterview(interviewId: String): InterviewEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInterview(interview: InterviewEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestions(questions: List<InterviewQuestionEntity>)

    @Query("SELECT * FROM interview_questions WHERE interviewId = :interviewId ORDER BY orderIndex ASC")
    suspend fun getQuestionsForInterview(interviewId: String): List<InterviewQuestionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnswer(answer: InterviewAnswerEntity)

    @Query("SELECT * FROM interview_answers WHERE interviewId = :interviewId")
    suspend fun getAnswersForInterview(interviewId: String): List<InterviewAnswerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFeedback(feedback: InterviewFeedbackEntity)

    @Query("SELECT * FROM interview_feedback WHERE interviewId = :interviewId")
    suspend fun getFeedbackForInterview(interviewId: String): List<InterviewFeedbackEntity>

    @Query("SELECT * FROM interview_feedback")
    fun observeAllFeedback(): Flow<List<InterviewFeedbackEntity>>
}

@Dao
interface ResumeDao {
    @Query("SELECT * FROM resumes WHERE userId = :userId ORDER BY analyzedAtMillis DESC")
    fun observeResumes(userId: String): Flow<List<ResumeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(resume: ResumeEntity)
}

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM learning_tasks WHERE userId = :userId ORDER BY dateIso ASC, timeText ASC")
    fun observeTasks(userId: String): Flow<List<LearningTaskEntity>>

    @Query("SELECT * FROM learning_tasks WHERE id = :id LIMIT 1")
    suspend fun getTask(id: String): LearningTaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: LearningTaskEntity)

    @Query("DELETE FROM learning_tasks WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeNotifications(userId: String): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(notification: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId")
    suspend fun markAllRead(userId: String)
}

@Dao
interface CoachDao {
    @Query("SELECT * FROM coach_messages WHERE userId = :userId ORDER BY timestampMillis ASC")
    fun observeMessages(userId: String): Flow<List<CoachMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: CoachMessageEntity)

    @Query("DELETE FROM coach_messages WHERE userId = :userId")
    suspend fun clear(userId: String)
}

@Dao
interface QuestionBankDao {
    @Query("SELECT * FROM question_bank")
    fun observeAll(): Flow<List<QuestionBankEntity>>

    @Query("SELECT COUNT(*) FROM question_bank")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<QuestionBankEntity>)

    @Query("UPDATE question_bank SET isBookmarked = :bookmarked WHERE id = :id")
    suspend fun setBookmarked(id: String, bookmarked: Boolean)

    @Query("UPDATE question_bank SET isPracticed = :practiced WHERE id = :id")
    suspend fun setPracticed(id: String, practiced: Boolean)
}

@Dao
interface CodingDao {
    @Query("SELECT * FROM coding_submissions WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeSubmissions(userId: String): Flow<List<CodingSubmissionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(submission: CodingSubmissionEntity)
}
