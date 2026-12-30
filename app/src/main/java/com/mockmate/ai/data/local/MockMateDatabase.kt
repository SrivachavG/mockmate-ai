package com.mockmate.ai.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        ProfileEntity::class,
        InterviewEntity::class,
        InterviewQuestionEntity::class,
        InterviewAnswerEntity::class,
        InterviewFeedbackEntity::class,
        ResumeEntity::class,
        LearningTaskEntity::class,
        NotificationEntity::class,
        CoachMessageEntity::class,
        QuestionBankEntity::class,
        CodingSubmissionEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(MockMateConverters::class)
abstract class MockMateDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun interviewDao(): InterviewDao
    abstract fun resumeDao(): ResumeDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun notificationDao(): NotificationDao
    abstract fun coachDao(): CoachDao
    abstract fun questionBankDao(): QuestionBankDao
    abstract fun codingDao(): CodingDao

    companion object {
        fun build(context: Context): MockMateDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                MockMateDatabase::class.java,
                "mockmate_ai.db"
            )
                .fallbackToDestructiveMigration(true)
                .build()
    }
}
