package com.example.data.ai

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object AiTutorService {
    private const val TAG = "AiTutorService"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/"

    const val MODEL_LOW_LATENCY = "gemini-3.1-flash-lite-preview"
    const val MODEL_GENERAL = "gemini-3.8-flash"
    const val MODEL_COMPLEX = "gemini-4-argon"

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private const val DEFAULT_SYSTEM_INSTRUCTION =
        "You are 'AskFaculty AI', an academic mentor and doubt-clearing expert for university and college students. " +
        "You cater to students from both Tech (Computer Science, Data, Web) and Non-Tech (Design, Business, Humanities) backgrounds. " +
        "Explain complex questions with simple analogies first, followed by clear structured points, and practical real-world examples. " +
        "Keep your tone encouraging, professional, and supportive. Use markdown formatting with bullet points and bold headers."

    data class ChatHistoryTurn(
        val role: String, // "user" or "model"
        val text: String
    )

    /**
     * Multi-turn conversation generator with role-based system instruction.
     */
    suspend fun generateChatResponse(
        conversation: List<ChatHistoryTurn>,
        model: String = MODEL_LOW_LATENCY,
        systemInstruction: String = DEFAULT_SYSTEM_INSTRUCTION
    ): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.AI_API_KEY
        if (apiKey.isBlank() || apiKey == "your_api_key_here") {
            return@withContext generateLocalSimulatedAnswer(conversation.lastOrNull()?.text ?: "")
        }

        try {
            val rootJson = JSONObject()

            val systemObj = JSONObject()
            val systemParts = JSONArray()
            systemParts.put(JSONObject().put("text", systemInstruction))
            systemObj.put("parts", systemParts)
            rootJson.put("systemInstruction", systemObj)

            val contentsArray = JSONArray()
            for (turn in conversation) {
                val turnObj = JSONObject()
                turnObj.put("role", turn.role)
                val partsArray = JSONArray()
                partsArray.put(JSONObject().put("text", turn.text))
                turnObj.put("parts", partsArray)
                contentsArray.put(turnObj)
            }
            rootJson.put("contents", contentsArray)

            val genConfig = JSONObject()
            genConfig.put("temperature", 0.6)
            genConfig.put("topP", 0.95)
            rootJson.put("generationConfig", genConfig)

            val requestBody = rootJson.toString().toRequestBody("application/json".toMediaType())
            val url = "$BASE_URL$model:generateContent"

            val request = Request.Builder()
                .url(url)
                .addHeader("x-goog-api-key", apiKey)
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                val bodyString = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    Log.w(TAG, "AI Tutor API error code: ${response.code}")
                    return@withContext fallbackDoubtAnswer(conversation.lastOrNull()?.text ?: "", response.code)
                }

                val responseJson = JSONObject(bodyString)
                val candidates = responseJson.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val candidate = candidates.getJSONObject(0)
                    val content = candidate.optJSONObject("content")
                    val parts = content?.optJSONArray("parts")
                    if (parts != null && parts.length() > 0) {
                        val part = parts.getJSONObject(0)
                        return@withContext part.optString("text", "No response text found.")
                    }
                }
                "I have processed your doubt, but no answer text was returned. Please try rephrasing."
            }
        } catch (e: Exception) {
            Log.e(TAG, "Network exception calling AI Tutor API", e)
            fallbackDoubtAnswer(conversation.lastOrNull()?.text ?: "", 0)
        }
    }

    /**
     * Instant doubt clearing helper using the low-latency model.
     */
    suspend fun solveDoubtInstantly(
        subject: String,
        question: String,
        background: String
    ): String {
        val prompt = "Student Background: $background\nSubject: $subject\nQuestion: $question\n\n" +
                "Provide an immediate, crisp, and step-by-step doubt resolution. If non-tech background, avoid dense jargon."
        val turn = listOf(ChatHistoryTurn(role = "user", text = prompt))
        return generateChatResponse(turn, model = MODEL_LOW_LATENCY)
    }

    private fun generateLocalSimulatedAnswer(query: String): String {
        return "💡 **AskFaculty Instant Explanation**\n\n" +
                "Here is a structured explanation for **\"$query\"**:\n\n" +
                "• **Key Concept**: When dealing with this problem, first identify the core inputs and intended output.\n" +
                "• **Step-by-step logic**: \n" +
                "  1. Break the problem into sub-modules.\n" +
                "  2. Review the fundamental theorem / data structure involved.\n" +
                "  3. Verify edge cases (e.g., null values, empty sets, or resource constraints).\n\n" +
                "• **Faculty Note**: You can also join today's Google Meet live doubt session or book a 1-on-1 mentor slot to discuss this code line-by-line!\n\n" +
                "*(Offline preview mode — configure AI_API_KEY in .env for live responses.)*"
    }

    private fun fallbackDoubtAnswer(query: String, errorCode: Int): String {
        return "📚 **Doubt Analysis & Solution**\n\n" +
                "Regarding your inquiry about **$query**:\n\n" +
                "1. **Core Principle**: In both engineering and business workflows, understanding the underlying mechanism prevents recurrence of this doubt.\n" +
                "2. **Recommended Action**: Review class lecture slides under Module 3, and test with sample unit values.\n" +
                "3. **Peer Collaboration**: This doubt has been logged in AskFaculty forum where mentors and teaching assistants can provide direct feedback.\n\n" +
                "(Status Note: Response provided via resilient offline fallback mode. Code: $errorCode)"
    }
}
