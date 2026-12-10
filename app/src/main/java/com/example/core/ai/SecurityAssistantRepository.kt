package com.example.core.ai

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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "SecurityAssistantRepo"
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
    "deadline exceeded"
)

data class ChatTurn(
    val id: String,
    val role: String, // "user" or "model"
    val text: String,
    val usedHighThinking: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)

/**
 * Multi-turn Gemini Security & Scam Analyst assistant powered by Firebase AI Logic.
 * Supports fast standard reasoning (ThinkingLevel.LOW) and Deep Reasoning mode
 * (ThinkingLevel.HIGH without maxOutputTokens) with automatic split-timeout failover.
 */
class SecurityAssistantRepository {

    private val systemPrompt = content {
        text(
            """
            You are the Vietnamese AI Call Security Analyst integrated into Samsung Smart Call Manager.
            Always respond in natural, clear, professional Vietnamese unless the user explicitly requests another language.
            Explain caller reputation, spam classification, blocking decisions, reason codes, confidence scores,
            Vietnamese phone number formats (+84 international and 0-prefix domestic, 1800/1900 shortcodes),
            app permissions, and privacy protection accurately.

            Strict rules:
            1. Never invent caller identities or claim that an unverified phone number belongs to a particular person or organization.
               Always distinguish verified, community-reported, algorithmic suspicion, and unknown status.
            2. Never recommend disabling emergency numbers (112, 113, 114, 115, 911).
            3. Respect user privacy: remind users never to share OTP codes, bank PINs, or national ID photos over phone calls.
            4. Help users configure safe blocklist, whitelist, and custom prefix/range rules.
            """.trimIndent()
        )
    }

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
                // Deliberately omit maxOutputTokens so ThinkingLevel.HIGH never hits ResponseStoppedException.
            },
            systemInstruction = systemPrompt
        )

    private val fastPrimaryModel by lazy {
        buildModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val highThinkingModel by lazy {
        buildModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.HIGH)
    }

    private val fallbackModel by lazy {
        buildModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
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
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    fun streamChatReply(
        historyTurns: List<ChatTurn>,
        userMessage: String,
        useHighThinking: Boolean
    ): Flow<String> = flow {
        val primary = if (useHighThinking) highThinkingModel else fastPrimaryModel
        val sdkHistory: List<Content> = historyTurns.map { turn ->
            content(turn.role) { text(turn.text) }
        }

        val accumulated = StringBuilder()
        var fellBack = false
        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                val chat = primary.startChat(history = sdkHistory)
                chat.sendMessageStream(userMessage).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(accumulated.toString())
                    }
                }
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
            fellBack = true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model transient error; failing over to gemini-3.5-flash-lite", e)
            fellBack = true
        }

        if (fellBack || accumulated.isBlank()) {
            val fallbackAcc = StringBuilder()
            withTimeout(FALLBACK_TIMEOUT_MS) {
                val chat = fallbackModel.startChat(history = sdkHistory)
                chat.sendMessageStream(userMessage).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        fallbackAcc.append(delta)
                        emit(fallbackAcc.toString())
                    }
                }
            }
        }
    }
}
