package com.mockmate.ai.data.repository

import com.mockmate.ai.data.local.MockMateDatabase
import com.mockmate.ai.data.local.ProfileEntity
import com.mockmate.ai.data.local.UserPreferencesDataStore
import com.mockmate.ai.data.remote.AuthCredentialsDto
import com.mockmate.ai.data.remote.RecoverPasswordDto
import com.mockmate.ai.data.remote.RetrofitClient
import com.mockmate.ai.data.remote.SupabaseConfig
import com.mockmate.ai.data.seed.SampleCatalog
import com.mockmate.ai.domain.model.SubscriptionTier
import com.mockmate.ai.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.util.UUID

class AuthRepository(
    private val db: MockMateDatabase,
    private val prefs: UserPreferencesDataStore,
    private val api: RetrofitClient
) {
    val isOnboardingDone: Flow<Boolean> = prefs.isOnboardingDone
    val activeUserId: Flow<String?> = prefs.activeUserId

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val currentProfile: Flow<UserProfile?> = prefs.activeUserId.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(null)
        else db.profileDao().observeProfile(uid).map { it?.toDomain() }
    }

    suspend fun setOnboardingDone(done: Boolean) = prefs.setOnboardingDone(done)

    suspend fun signIn(email: String, password: String): Result<UserProfile> = runCatching {
        require(email.contains("@")) { "Enter a valid email address" }
        require(password.length >= 6) { "Password must be at least 6 characters" }

        if (SupabaseConfig.isConfigured) {
            val res = api.authApi.signIn(AuthCredentialsDto(email.trim(), password))
            if (!res.isSuccessful || res.body()?.user == null) {
                throw IllegalStateException("Login failed (${res.code()}). Check email and password.")
            }
            val authBody = res.body()!!
            val userId = authBody.user!!.id
            prefs.saveAuthSession(userId, authBody.accessToken, authBody.refreshToken, isDemo = false)
            val existing = db.profileDao().getProfile(userId)
            val profile = existing ?: ProfileEntity(
                id = userId,
                fullName = email.substringBefore("@").replaceFirstChar { it.uppercase() },
                email = email.trim(),
                targetRole = "Software Engineer",
                experienceLevel = "Student / Fresher",
                preferredSkills = listOf("Kotlin", "Jetpack Compose", "DSA"),
                subscriptionTier = "free",
                dailyGoalMinutes = 30,
                streakDays = 1,
                updatedAtMillis = System.currentTimeMillis()
            ).also {
                db.profileDao().upsert(it)
                seedInitialWorkspace(userId)
            }
            return@runCatching profile.toDomain()
        }

        // Local authenticated demo workspace
        val localUid = "local-" + email.trim().lowercase().hashCode().toUInt().toString()
        prefs.saveAuthSession(localUid, accessToken = null, refreshToken = null, isDemo = true)
        val existing = db.profileDao().getProfile(localUid)
        val entity = existing ?: ProfileEntity(
            id = localUid,
            fullName = email.substringBefore("@").replace(".", " ")
                .split(" ").filter { it.isNotBlank() }
                .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
                .ifBlank { "SRI VACHAV" },
            email = email.trim(),
            targetRole = "Android Engineer",
            experienceLevel = "Junior (1-2 yrs)",
            preferredSkills = listOf("Kotlin", "Jetpack Compose", "Coroutines", "System Design"),
            subscriptionTier = "free",
            dailyGoalMinutes = 30,
            streakDays = 5,
            updatedAtMillis = System.currentTimeMillis()
        ).also {
            db.profileDao().upsert(it)
            seedInitialWorkspace(localUid)
        }
        entity.toDomain()
    }

    suspend fun signUp(
        fullName: String,
        email: String,
        password: String,
        targetRole: String
    ): Result<UserProfile> = runCatching {
        require(fullName.trim().length >= 2) { "Enter your full name" }
        require(email.contains("@")) { "Enter a valid email address" }
        require(password.length >= 6) { "Password must be at least 6 characters" }

        if (SupabaseConfig.isConfigured) {
            val res = api.authApi.signUp(
                AuthCredentialsDto(
                    email = email.trim(),
                    password = password,
                    data = mapOf("full_name" to fullName.trim(), "target_role" to targetRole)
                )
            )
            if (!res.isSuccessful || res.body()?.user == null) {
                throw IllegalStateException("Signup failed (${res.code()}). Please verify details.")
            }
            val body = res.body()!!
            val userId = body.user!!.id
            prefs.saveAuthSession(userId, body.accessToken, body.refreshToken, isDemo = false)
            val entity = ProfileEntity(
                id = userId,
                fullName = fullName.trim(),
                email = email.trim(),
                targetRole = targetRole.ifBlank { "Software Engineer" },
                experienceLevel = "Student / Fresher",
                preferredSkills = listOf("Kotlin", "DSA", "System Design"),
                subscriptionTier = "free",
                dailyGoalMinutes = 30,
                streakDays = 1,
                updatedAtMillis = System.currentTimeMillis()
            )
            db.profileDao().upsert(entity)
            seedInitialWorkspace(userId)
            return@runCatching entity.toDomain()
        }

        val userId = "local-" + UUID.randomUUID().toString().take(8)
        prefs.saveAuthSession(userId, accessToken = null, refreshToken = null, isDemo = true)
        val entity = ProfileEntity(
            id = userId,
            fullName = fullName.trim(),
            email = email.trim(),
            targetRole = targetRole.ifBlank { "Software Engineer" },
            experienceLevel = "Student / Fresher",
            preferredSkills = listOf("Kotlin", "Jetpack Compose", "DSA", "REST APIs"),
            subscriptionTier = "free",
            dailyGoalMinutes = 30,
            streakDays = 1,
            updatedAtMillis = System.currentTimeMillis()
        )
        db.profileDao().upsert(entity)
        seedInitialWorkspace(userId)
        entity.toDomain()
    }

    suspend fun continueAsGuest(): UserProfile {
        val guestId = "demo-user-01"
        prefs.saveAuthSession(guestId, accessToken = null, refreshToken = null, isDemo = true)
        val existing = db.profileDao().getProfile(guestId)
        if (existing != null) return existing.toDomain()
        val entity = ProfileEntity(
            id = guestId,
            fullName = "SRI VACHAV",
            email = "ranisumansvi@gmail.com",
            targetRole = "Android Engineer",
            experienceLevel = "Junior (1-2 yrs)",
            preferredSkills = listOf("Kotlin", "Jetpack Compose", "Coroutines", "DSA"),
            subscriptionTier = "free",
            dailyGoalMinutes = 30,
            streakDays = 5,
            updatedAtMillis = System.currentTimeMillis()
        )
        db.profileDao().upsert(entity)
        seedInitialWorkspace(guestId)
        return entity.toDomain()
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> = runCatching {
        require(email.contains("@")) { "Enter a valid email address" }
        if (SupabaseConfig.isConfigured) {
            val res = api.authApi.recoverPassword(RecoverPasswordDto(email.trim()))
            if (!res.isSuccessful) {
                throw IllegalStateException("Could not dispatch reset email (${res.code()}).")
            }
        }
    }

    suspend fun updateProfile(
        fullName: String,
        targetRole: String,
        experienceLevel: String,
        skills: List<String>,
        dailyGoalMinutes: Int
    ) {
        val uid = prefs.getActiveUserId() ?: return
        val current = db.profileDao().getProfile(uid) ?: return
        val updated = current.copy(
            fullName = fullName.trim().ifBlank { current.fullName },
            targetRole = targetRole.trim().ifBlank { current.targetRole },
            experienceLevel = experienceLevel,
            preferredSkills = skills,
            dailyGoalMinutes = dailyGoalMinutes.coerceIn(10, 240),
            updatedAtMillis = System.currentTimeMillis()
        )
        db.profileDao().upsert(updated)

        if (SupabaseConfig.isConfigured && prefs.getAccessToken() != null) {
            runCatching {
                api.restApi.updateProfile(
                    "eq.$uid",
                    mapOf(
                        "full_name" to updated.fullName,
                        "target_role" to updated.targetRole,
                        "experience_level" to updated.experienceLevel,
                        "preferred_skills" to updated.preferredSkills,
                        "daily_goal_minutes" to updated.dailyGoalMinutes
                    )
                )
            }
        }
    }

    suspend fun upgradeSubscription(tier: SubscriptionTier) {
        val uid = prefs.getActiveUserId() ?: return
        val current = db.profileDao().getProfile(uid) ?: return
        val updated = current.copy(
            subscriptionTier = tier.id,
            updatedAtMillis = System.currentTimeMillis()
        )
        db.profileDao().upsert(updated)
        if (SupabaseConfig.isConfigured && prefs.getAccessToken() != null) {
            runCatching {
                api.restApi.updateProfile("eq.$uid", mapOf("subscription_tier" to tier.id))
            }
        }
    }

    suspend fun saveFcmToken(token: String) {
        prefs.saveFcmToken(token)
        val uid = prefs.getActiveUserId() ?: return
        if (SupabaseConfig.isConfigured && prefs.getAccessToken() != null) {
            runCatching {
                api.restApi.updateProfile("eq.$uid", mapOf("fcm_token" to token))
            }
        }
    }

    suspend fun signOut() {
        if (SupabaseConfig.isConfigured && prefs.getAccessToken() != null) {
            runCatching { api.authApi.signOut() }
        }
        prefs.clearAuthSession()
    }

    private suspend fun seedInitialWorkspace(userId: String) {
        if (db.questionBankDao().count() == 0) {
            db.questionBankDao().upsertAll(SampleCatalog.initialQuestionBank)
        }
        val (pastInterviews, pastFeedback) = SampleCatalog.seedPastInterviews(userId)
        pastInterviews.forEach { db.interviewDao().upsertInterview(it) }
        pastFeedback.forEach { db.interviewDao().upsertFeedback(it) }
        SampleCatalog.seedScheduleTasks(userId).forEach { db.scheduleDao().upsert(it) }
        SampleCatalog.seedNotifications(userId).forEach { db.notificationDao().upsert(it) }
    }
}

private fun ProfileEntity.toDomain() = UserProfile(
    id = id,
    fullName = fullName,
    email = email,
    targetRole = targetRole,
    experienceLevel = experienceLevel,
    preferredSkills = preferredSkills,
    subscriptionTier = SubscriptionTier.fromId(subscriptionTier),
    dailyGoalMinutes = dailyGoalMinutes,
    streakDays = streakDays
)
