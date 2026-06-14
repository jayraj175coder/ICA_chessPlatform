package com.example.data.repository

import com.example.BuildConfig
import com.example.data.model.Student
import com.example.data.model.StudentPerformanceAnalytics
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

// ==========================================
// GEMINI API MODELS FOR MOSHI
// ==========================================

@JsonClass(generateAdapter = true)
data class GeminiPart(
    @Json(name = "text") val text: String
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    @Json(name = "parts") val parts: List<GeminiPart>
)

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    @Json(name = "contents") val contents: List<GeminiContent>
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    @Json(name = "content") val content: GeminiContent?
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    @Json(name = "candidates") val candidates: List<GeminiCandidate>?
)

// ==========================================
// RETROFIT API INTERFACE
// ==========================================

interface GeminiApi {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun getProgressInsights(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

// ==========================================
// AI SERVICE IMPLEMENTATION
// ==========================================

object AIService {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val okHttpClient: OkHttpClient by lazy {
        val interceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
    }

    private val api: GeminiApi by lazy {
        retrofit.create(GeminiApi::class.java)
    }

    suspend fun generateInsights(
        student: Student,
        analytics: StudentPerformanceAnalytics
    ): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY

        // Prompt compilation
        val prompt = """
            You are Grandmaster Ramesh, Chief Performance Analyst and Coach at the Indian Chess Academy.
            Provide Chess Progress Insights and study recommendations for the following student:
            
            Student Name: ${student.name}
            Current Chess Rating: ${student.chessRating} (Level: ${student.chessLevel}, Username: ${student.platformId})
            Total Tactical Puzzles Solved: ${analytics.puzzlesSolved}
            Recent Stats: ${analytics.gamesPlayed} Games Played, Win Rate: ${(analytics.winRate * 100).toInt()}%, Tactical Accuracy: ${analytics.accuracy}%
            Tactical Strengths: ${analytics.tacticalStrength}
            Areas of Critical Deficit / Improvement: ${analytics.areasOfImprovement}
            Class Attendance Ratio: ${(analytics.attendanceRate * 100).toInt()}%
            
            Synthesize an encouraging and actionable 3-part Grandmaster analysis:
            1. DIAGNOSIS: Analyze their rating and tactical accuracies compared to their chess rating bracket.
            2. OPENING & TACTICS CRITIQUE: Evaluate their opening preferences and explain how endgames affect them based on their areas of improvement.
            3. SPECIAL TRAINING PLAN: Provide 3 custom grandmaster recommendations, specific to Indian Chess Academy students, to accelerate progress by 100+ ELO rating.
            
            Keep the tone warm, intellectual, and exciting. Strictly address them as an Indian Chess Academy champion. Keep the response to 3 short paragraphs total. Use bold keywords heavily for scannability.
        """.trimIndent()

        // Verify if key is present and not a dummy or placeholder
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY" || apiKey == "GEMINI_API_KEY" || apiKey.contains("placeholder", ignoreCase = true)) {
            return@withContext getLocalFallbackInsights(student, analytics)
        }

        try {
            val request = GeminiRequest(
                contents = listOf(
                    GeminiContent(
                        parts = listOf(GeminiPart(text = prompt))
                    )
                )
            )
            val response = api.getProgressInsights(apiKey, request)
            val outputText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (!outputText.isNullOrBlank()) {
                outputText
            } else {
                getLocalFallbackInsights(student, analytics)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            getLocalFallbackInsights(student, analytics)
        }
    }

    private fun getLocalFallbackInsights(
        student: Student,
        analytics: StudentPerformanceAnalytics
    ): String {
        return """
            🎯 <b>Grandmaster Performance Diagnosis (Offline Match)</b><br/>
            Hi Parent, here is the automated progress report for <b>${student.name}</b> (${student.chessLevel}). Currently rated <b>${student.chessRating}</b> with a tactical accuracy of <b>${analytics.accuracy}%</b>. Their performance demonstrates solid positional understanding, but endgame transitions need structure.
            <br/><br/>
            ⚔️ <b>Opening & Endgame Critique</b><br/>
            The student thrives in active lines like <b>${analytics.tacticalStrength}</b>. However, their critical deficits in <i>${analytics.areasOfImprovement}</i> indicate a premature transition into king-hunts without calculating exact endgame piece activities. High attendance (${(analytics.attendanceRate * 100).toInt()}%) shows massive dedication!
            <br/><br/>
            📖 <b>Indian Chess Academy Core Action Plan</b><br/>
            1. <b>Isolate Endgames:</b> Spend 20 minutes daily on basic King and Pawn endings in our Study Material section.<br/>
            2. <b>Pacing Habits:</b> Play five 15+10 rapid games this week rather than blitz, writing annotations on critical mistakes.<br/>
            3. <b>Tactical Drills:</b> Complete sheets 4 & 5 of Polgar Endgames under the Assignments tab and use the Group Chat to debate key lines with Coach Ramesh.
        """.trimIndent()
    }
}
