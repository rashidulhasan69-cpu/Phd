package com.example.data

import android.util.Log
import com.example.core.AiMatchResult
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "AiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class AiRepository {
    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
                maxOutputTokens = 4096
            }
        )

    private val primaryTextModel by lazy {
        createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val matchSchema = Schema.obj(
        properties = mapOf(
            "score" to Schema.integer(description = "Compatibility score from 0 to 100"),
            "sharedTopics" to Schema.array(items = Schema.string(), description = "3 to 5 shared research topics"),
            "sharedMethods" to Schema.array(items = Schema.string(), description = "2 to 4 shared empirical or theoretical methods"),
            "researchGaps" to Schema.array(items = Schema.string(), description = "2 to 3 open research gaps to pitch"),
            "suggestedPhdTitle" to Schema.string(description = "Proposed PhD dissertation working title"),
            "rationale" to Schema.string(description = "Concise explainable rationale linking vault document and real papers")
        )
    )

    private fun createMatchModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = matchSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryMatchModel by lazy {
        createMatchModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackMatchModel by lazy {
        createMatchModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase(Locale.ROOT)
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateTextStream(
        prompt: String,
        onChunk: (String) -> Unit
    ): Result<String> {
        return try {
            val fullText = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onChunk(buffer.toString())
                    }
                }
                buffer.toString()
            }
            if (fullText.isBlank()) {
                Result.failure(IllegalStateException("Model returned an empty response."))
            } else {
                Result.success(fullText)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI generation timed out", e)
            Result.failure(IllegalStateException("AI request timed out. Please retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun runPublicationMatch(
        professorId: String,
        professorName: String,
        papersContext: String,
        docTitle: String,
        docContent: String,
        weightsSummary: String
    ): Result<AiMatchResult> {
        val prompt = """
            You are an academic doctoral admissions matcher. Evaluate compatibility strictly using the supplied real OpenAlex publications and the applicant's vault document. Do not invent papers.
            Professor: $professorName
            Recent Publications:
            $papersContext
            
            Applicant Document ($docTitle):
            ${docContent.take(3500)}
            
            Compatibility Weights:
            $weightsSummary
            
            Return the structured JSON evaluation.
        """.trimIndent()
        return try {
            val raw = runWithFallback(primaryMatchModel, fallbackMatchModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            val json = JSONObject(raw)
            val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
            Result.success(
                AiMatchResult(
                    professorId = professorId,
                    professorName = professorName,
                    docTitle = docTitle,
                    score = json.optInt("score", 70).coerceIn(0, 100),
                    sharedTopics = jsonArrayToList(json.optJSONArray("sharedTopics")),
                    sharedMethods = jsonArrayToList(json.optJSONArray("sharedMethods")),
                    researchGaps = jsonArrayToList(json.optJSONArray("researchGaps")),
                    suggestedPhdTitle = json.optString("suggestedPhdTitle", "Doctoral Research Proposal"),
                    rationale = json.optString("rationale", ""),
                    createdAt = stamp
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Structured publication match failed", e)
            Result.failure(e)
        }
    }

    private fun jsonArrayToList(arr: org.json.JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
    }
}
