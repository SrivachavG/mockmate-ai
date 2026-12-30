package com.mockmate.ai

import com.mockmate.ai.data.seed.SampleCatalog
import com.mockmate.ai.domain.model.CodingLanguage
import com.mockmate.ai.domain.model.Difficulty
import com.mockmate.ai.domain.model.ExperienceLevel
import com.mockmate.ai.domain.model.InterviewCategory
import com.mockmate.ai.domain.model.SubscriptionTier
import com.mockmate.ai.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainAndCatalogTest {

    @Test
    fun codingCatalog_providesStarterCodeInAllFiveLanguages() {
        assertTrue(SampleCatalog.codingChallenges.size >= 5)
        SampleCatalog.codingChallenges.forEach { challenge ->
            assertTrue(challenge.testCases.isNotEmpty())
            CodingLanguage.entries.forEach { lang ->
                assertTrue(
                    "Missing ${lang.displayName} starter code for ${challenge.title}",
                    challenge.starterCode[lang]?.isNotBlank() == true
                )
            }
        }
    }

    @Test
    fun questionBank_coversCoreCategoriesAndIdealAnswers() {
        val bank = SampleCatalog.initialQuestionBank
        assertTrue(bank.isNotEmpty())
        assertTrue(bank.all { it.questionText.isNotBlank() && it.idealAnswer.isNotBlank() })
        assertTrue(bank.any { it.category == "Technical" })
        assertTrue(bank.any { it.category == "Behavioral" })
        assertTrue(bank.any { it.category == "HR" })
    }

    @Test
    fun domainMappers_resolveSafelyWithFallbacks() {
        assertEquals(InterviewCategory.COMPANY_SPECIFIC, InterviewCategory.fromString("Company-Specific"))
        assertEquals(InterviewCategory.TECHNICAL, InterviewCategory.fromString("unknown"))
        assertEquals(ExperienceLevel.SENIOR, ExperienceLevel.fromString("Senior (5+ yrs)"))
        assertEquals(Difficulty.HARD, Difficulty.fromString("hard"))
        assertEquals(SubscriptionTier.PRO, SubscriptionTier.fromId("pro"))

        val profile = UserProfile(
            id = "u1",
            targetRole = "Android Engineer",
            experienceLevel = "Junior",
            preferredSkills = listOf("Kotlin"),
            subscriptionTier = SubscriptionTier.FREE
        )
        assertEquals("SRI VACHAV", profile.fullName)
        assertEquals("ranisumansvi@gmail.com", profile.email)
        assertEquals("SV", profile.avatarInitials)
    }
}
