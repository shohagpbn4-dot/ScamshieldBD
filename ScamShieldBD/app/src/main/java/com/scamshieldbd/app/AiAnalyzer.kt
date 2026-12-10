package com.scamshieldbd.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object AiAnalyzer {

    private const val ENDPOINT =
        "https://openrouter.ai/api/v1/chat/completions"

    private const val MODEL =
        "meta/muse-ember-1.1:free"

    private val JSON_MEDIA_TYPE =
        "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    suspend fun analyze(
        message: String,
        apiKey: String = BuildConfig.OPENROUTER_API_KEY
    ): Result<String> = withContext(Dispatchers.IO) {
        val trimmedMessage = message.trim()

        if (trimmedMessage.isEmpty()) {
            return@withContext Result.failure(
                IllegalArgumentException("Message is empty")
            )
        }

        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "OpenRouter API key is not configured. " +
                        "Add OPENROUTER_API_KEY to gradle.properties and sync Gradle."
                )
            )
        }

        try {
            val systemPrompt =
                "You are an expert Bangladeshi SMS and phishing fraud analyst. " +
                    "Reply mostly in simple Bangla that an ordinary Bangladeshi user can understand. " +
                    "Keep the answer under 130 words. Use exactly these sections when possible: " +
                    "সিদ্ধান্ত: (Safe/Suspicious/Scam), কারণ: short explanation, " +
                    "নিরাপদ উত্তর: one short safe reply the user can send. " +
                    "Never ask the user to click links, share OTP/PIN, call unknown numbers, or pay any fee."

            val userPrompt = buildString {
                append("Analyze this potentially suspicious SMS or link.\n\n")
                append(trimmedMessage.take(1200))
                append(
                    "\n\nExplain whether it appears safe, suspicious, or a scam. " +
                        "Mention any phishing link, OTP theft, fake bank/MFS message, " +
                        "courier fraud, loan/job fraud, or urgency pressure you find. " +
                        "End with a short safe reply suggestion in Bangla/Banglish."
                )
            }

            val payload = JSONObject().apply {
                put("model", MODEL)
                put("temperature", 0.2)
                put(
                    "messages",
                    JSONArray()
                        .put(
                            JSONObject()
                                .put("role", "system")
                                .put("content", systemPrompt)
                        )
                        .put(
                            JSONObject()
                                .put("role", "user")
                                .put("content", userPrompt)
                        )
                )
            }

            val request = Request.Builder()
                .url(ENDPOINT)
                .header("Authorization", "Bearer $apiKey")
                .header("Content-Type", "application/json")
                .header("HTTP-Referer", "https://scamshieldbd.app")
                .header("X-Title", "ScamShield BD")
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            client.newCall(request).execute().use { response ->
                val responseBody = response.body?.string().orEmpty()

                if (!response.isSuccessful) {
                    Result.failure(
                        IllegalStateException(
                            "OpenRouter HTTP ${response.code}: " +
                                responseBody.take(300)
                        )
                    )
                } else {
                    val json = JSONObject(responseBody)

                    val content = json
                        .optJSONArray("choices")
                        ?.optJSONObject(0)
                        ?.optJSONObject("message")
                        ?.optString("content")
                        .orEmpty()
                        .trim()

                    if (content.isBlank()) {
                        Result.failure(
                            IllegalStateException(
                                "AI response was empty " +
                                    "(model may be unavailable or rate-limited)."
                            )
                        )
                    } else {
                        Result.success(content)
                    }
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
