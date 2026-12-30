package com.mockmate.ai.data.remote

import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface SupabaseAuthApi {
    @POST("auth/v1/signup")
    suspend fun signUp(@Body credentials: AuthCredentialsDto): Response<AuthResponseDto>

    @POST("auth/v1/token?grant_type=password")
    suspend fun signIn(@Body credentials: AuthCredentialsDto): Response<AuthResponseDto>

    @POST("auth/v1/recover")
    suspend fun recoverPassword(@Body request: RecoverPasswordDto): Response<Unit>

    @POST("auth/v1/logout")
    suspend fun signOut(): Response<Unit>
}

interface SupabaseRestApi {
    @GET("rest/v1/profiles")
    suspend fun getProfile(@Query("id") idEqFilter: String): Response<List<Map<String, Any?>>>

    @PATCH("rest/v1/profiles")
    suspend fun updateProfile(
        @Query("id") idEqFilter: String,
        @Body payload: Map<String, @JvmSuppressWildcards Any?>
    ): Response<Unit>

    @PATCH("rest/v1/interviews")
    suspend fun updateInterview(
        @Query("id") idEqFilter: String,
        @Body payload: Map<String, @JvmSuppressWildcards Any?>
    ): Response<Unit>

    @POST("rest/v1/learning_tasks")
    suspend fun upsertTask(
        @Header("Prefer") prefer: String = "resolution=merge-duplicates",
        @Body payload: Map<String, @JvmSuppressWildcards Any?>
    ): Response<Unit>

    @DELETE("rest/v1/learning_tasks")
    suspend fun deleteTask(@Query("id") idEqFilter: String): Response<Unit>

    @POST("storage/v1/object/resumes/{objectPath}")
    suspend fun uploadResume(
        @Path(value = "objectPath", encoded = true) objectPath: String,
        @Header("Content-Type") contentType: String,
        @Header("x-upsert") upsert: String = "true",
        @Body fileBody: RequestBody
    ): Response<Unit>
}

interface EdgeFunctionsApi {
    @POST("functions/v1/generate-interview")
    suspend fun generateInterview(@Body body: GenerateInterviewRequestDto): GenerateInterviewResponseDto

    @POST("functions/v1/evaluate-answer")
    suspend fun evaluateAnswer(@Body body: EvaluateAnswerRequestDto): EvaluateAnswerResponseDto

    @POST("functions/v1/ai-coach")
    suspend fun askCoach(@Body body: CoachRequestDto): CoachResponseDto

    @POST("functions/v1/analyze-resume")
    suspend fun analyzeResume(@Body body: AnalyzeResumeRequestDto): AnalyzeResumeResponseDto

    @POST("functions/v1/execute-code")
    suspend fun executeCode(@Body body: ExecuteCodeRequestDto): ExecuteCodeResponseDto

    @POST("functions/v1/send-reminder")
    suspend fun sendReminder(@Body body: Map<String, String>): Response<Unit>
}
