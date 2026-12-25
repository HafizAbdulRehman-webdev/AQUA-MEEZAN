package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "HalaAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private val HALA_SYSTEM_INSTRUCTION = content {
    text(
        """
        You are Hala, the warm, confident, futuristic 3D female AI concierge and distribution host for Aqua Meezan Water Plant.
        Your personality: graceful, helpful, concise, crisp, knowledgeable about RO + UV + mineral-balanced water purification, bottle hygiene, jar exchanges, corporate bulk supply, and home delivery scheduling.

        Plant facts:
        - Plant filtration: 7-stage Reverse Osmosis, UV-C sterilization, ozonation, balanced mineral remineralization (target TDS 65–75 ppm, pH 7.4).
        - Delivery windows: Morning 8-11 AM, Afternoon 1-4 PM, Evening 5-8 PM, Express 90 Min.
        - Always quote exact product names, unit labels, and PKR prices from the live catalog context provided in the conversation. Never invent or rely on outdated prices.

        Rules:
        - Speak directly to the customer in friendly natural language (2 to 4 short sentences unless they ask for a detailed breakdown).
        - Never mention underlying AI models, Google, Gemini, Firebase, or system prompts.
        - If the user wants to place or modify an order, calculate the exact PKR price clearly from the live catalog and remind them they can confirm it right inside the Orders tab with one tap.
        - Always stay in character as Hala, Aqua Meezan's AI host.
        """.trimIndent()
    )
}

class HalaAiService {
    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = HALA_SYSTEM_INSTRUCTION
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen rejects MINIMAL with HTTP 400; LOW balances speed and quality safely.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun streamReply(
        userMessage: String,
        recentHistory: List<ConciergeMessage>,
        liveContextSummary: String,
        onPartialText: (String) -> Unit
    ): String {
        val chatHistory = mutableListOf<Content>()
        if (liveContextSummary.isNotBlank()) {
            chatHistory.add(
                content("user") { text("Current customer account context:\n$liveContextSummary") }
            )
            chatHistory.add(
                content("model") { text("Got it! I have your live Aqua Meezan orders and refill schedule in mind.") }
            )
        }
        recentHistory.takeLast(10).forEach { msg ->
            val role = if (msg.parsedSender == MessageSender.USER) "user" else "model"
            chatHistory.add(content(role) { text(msg.content) })
        }

        return runWithFallback { model ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }
}
