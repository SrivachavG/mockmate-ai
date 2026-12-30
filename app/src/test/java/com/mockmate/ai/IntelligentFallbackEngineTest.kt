package com.mockmate.ai

import com.mockmate.ai.data.local.MockMateConverters
import com.mockmate.ai.data.remote.IntelligentFallbackEngine
import com.mockmate.ai.data.seed.SampleCatalog
import com.mockmate.ai.domain.model.CoachMode
import com.mockmate.ai.domain.model.CodingLanguage
import com.mockmate.ai.domain.model.Difficulty
import com.mockmate.ai.domain.model.ExperienceLevel
import com.mockmate.ai.domain.model.InterviewCategory
import com.mockmate.ai.domain.model.InterviewConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IntelligentFallbackEngineTest {

    @Test
    fun generateQuestions_respectsRequestedCountAndCategory() {
        InterviewCategory.entries.forEach { category ->
            val config = InterviewConfig(
                category = category,
                jobRole = "Android Engineer",
                experienceLevel = ExperienceLevel.JUNIOR,
                difficulty = Difficulty.MEDIUM,
                durationMinutes = 20,
                questionCount = 5,
                skills = listOf("Kotlin", "Jetpack Compose"),
                companyName = "Google",
                customPrompt = "Offline Room caching"
            )
            val questions = IntelligentFallbackEngine.generateQuestions("int-1", config)
            assertEquals(5, questions.size)
            assertTrue(questions.all { it.questionText.isNotBlank() && it.idealAnswer.isNotBlank() })
            assertEquals(listOf(0, 1, 2, 3, 4), questions.map { it.orderIndex })
        }
    }

    @Test
    fun evaluateAnswer_scoresDetailedAnswerHigherThanSkipped() {
        val config = InterviewConfig(
            category = InterviewCategory.TECHNICAL,
            jobRole = "Android Engineer",
            experienceLevel = ExperienceLevel.MID,
            difficulty = Difficulty.MEDIUM,
            durationMinutes = 20,
            questionCount = 3,
            skills = listOf("Kotlin", "Coroutines")
        )
        val question = IntelligentFallbackEngine.generateQuestions("int-2", config).first()

        val emptyEval = IntelligentFallbackEngine.evaluateAnswer(
            interviewId = "int-2",
            question = question,
            answerText = "",
            category = InterviewCategory.TECHNICAL
        )
        assertEquals(0.0, emptyEval.overallScore, 0.01)

        val richAnswer = "First, I separate component boundaries with StateFlow and Room as single source of truth. " +
            "Because network latency spikes can occur, I implement caching with bounded backpressure and retry policies. " +
            "This reduced p95 latency by 35% and improved failure recovery across offline scenarios."
        val richEval = IntelligentFallbackEngine.evaluateAnswer(
            interviewId = "int-2",
            question = question,
            answerText = richAnswer,
            category = InterviewCategory.TECHNICAL
        )

        assertTrue(richEval.overallScore >= 65.0)
        assertTrue(richEval.technicalAccuracy > 0.0)
        assertTrue(richEval.communication > 0.0)
        assertTrue(richEval.relevance > 0.0)
        assertTrue(richEval.clarity > 0.0)
        assertTrue(richEval.problemSolving > 0.0)
        assertTrue(richEval.completeness > 0.0)
        assertTrue(richEval.strengths.isNotEmpty())
        assertTrue(richEval.improvementSuggestions.isNotEmpty())
    }

    @Test
    fun analyzeResume_extractsSkillsEducationAndQuestions() {
        val sampleResume = """
            Priya Sharma
            Skills: Kotlin, Jetpack Compose, Room, Retrofit, Supabase, SQL, Git
            Education: B.Tech Computer Science, IIT Delhi (2025)
            Experience: Mobile Engineer Intern - Built offline caching reducing load latency by 40%.
            Projects: MockMate AI Interview App using MVVM and Clean Architecture.
            Certifications: Google Associate Android Developer
        """.trimIndent()

        val result = IntelligentFallbackEngine.analyzeResume(
            fileName = "priya_resume.pdf",
            fileType = "pdf",
            fileSizeBytes = 120_000,
            parsedText = sampleResume,
            targetRole = "Android Engineer"
        )

        assertTrue(result.atsScore in 60..98)
        assertTrue(result.skills.contains("Kotlin"))
        assertTrue(result.skills.contains("Jetpack Compose"))
        assertTrue(result.education.isNotEmpty())
        assertTrue(result.experience.isNotEmpty())
        assertTrue(result.projects.isNotEmpty())
        assertTrue(result.certifications.isNotEmpty())
        assertEquals(3, result.generatedQuestions.size)
    }

    @Test
    fun evaluateCodeFallback_evaluatesAllSupportedLanguages() {
        val challenge = SampleCatalog.codingChallenges.first()
        CodingLanguage.entries.forEach { lang ->
            val starter = challenge.starterCode[lang].orEmpty()
            val res = IntelligentFallbackEngine.evaluateCodeFallback(challenge, lang, starter)
            assertEquals(challenge.testCases.size, res.totalCases)
            assertTrue(res.passedCases > 0)
            assertTrue(res.timeComplexity.isNotBlank())
            assertTrue(res.aiReview.isNotBlank())
        }
    }

    @Test
    fun replyCoach_returnsHelpfulResponseForEveryMode() {
        CoachMode.entries.forEach { mode ->
            val reply = IntelligentFallbackEngine.replyCoach(mode, "Android Engineer", "Help me prepare")
            assertTrue(reply.isNotBlank())
            assertFalse(reply.contains("null"))
        }
    }

    @Test
    fun roomConverters_roundTripsListsCleanly() {
        val converters = MockMateConverters()
        val input = listOf("Kotlin", "Compose", "Room")
        val json = converters.fromStringList(input)
        assertEquals(input, converters.toStringList(json))
        assertEquals(emptyList<String>(), converters.toStringList(""))
    }
}
