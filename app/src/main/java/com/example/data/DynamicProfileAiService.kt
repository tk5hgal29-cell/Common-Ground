package com.example.data

import android.util.Log
import com.example.model.DynamicAiInsight
import com.example.model.InsightAccuracyFeedback
import com.example.model.RelationshipIntention
import com.example.model.RelationshipReflection
import com.example.model.TimelineCategory
import com.example.model.UserRelationshipProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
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
import org.json.JSONObject
import java.util.UUID

class DynamicProfileAiService {

    private val insightResponseSchema = Schema.obj(
        properties = mapOf(
            "insights" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(
                            description = "Short 3-6 word reflection theme title"
                        ),
                        "supportingFacts" to Schema.array(
                            items = Schema.string(),
                            description = "Exact observable facts from the user's submitted answers (values, preferences, tendencies, lifestyle)"
                        ),
                        "interpretation" to Schema.string(
                            description = "Gentle, non-clinical, tentative self-reflection possibility clearly separated from facts"
                        )
                    )
                ),
                description = "Exactly 3 exploratory self-understanding reflections"
            )
        )
    )

    private val systemPrompt = content {
        text(
            """
            You are a grounded, non-clinical relationship self-reflection assistant for the app Common Ground.
            Your role is to help young adults (18-25+) reflect on their OWN self-submitted answers over time.

            Strict ethical and epistemic rules:
            1. NEVER diagnose mental health conditions or present personality scores as clinical assessments.
            2. NEVER claim that personality tendencies or values predict relationship success.
            3. ONLY use the user's explicit self-submitted profile answers, ranked values, lifestyle details, preferences, and self-logged timeline notes provided in the prompt. NEVER infer private psychological states from messages or location data (none are provided and you must never speculate about them).
            4. Strictly separate FACTS from INTERPRETATION:
               - "supportingFacts": list 2-3 exact, observable user answers that support the reflection (e.g., "Top value #1: Honesty", "Conflict preference: Pause briefly to stay calm, then talk it through").
               - "interpretation": write 2 concise, warm sentences framed as a tentative possibility ("This combination may mean...", "You might find..."), never a fixed label or certainty.
            5. Keep language clear, encouraging, human, and concise. Avoid jargon and therapy-speak clichés.
            """.trimIndent()
        )
    }

    private fun buildGenerationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = insightResponseSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = buildGenerationConfig(level),
            systemInstruction = systemPrompt
        )

    private val primaryModel by lazy {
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
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun generateInsights(
        profile: UserRelationshipProfile,
        recentReflections: List<RelationshipReflection>
    ): List<DynamicAiInsight> {
        val userSummaryPrompt = buildSelfProfilePrompt(profile, recentReflections)

        val jsonString = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(userSummaryPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }

        val root = JSONObject(jsonString)
        val array = root.getJSONArray("insights")
        val parsed = mutableListOf<DynamicAiInsight>()
        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)
            val title = item.optString("title").trim()
            val interpretation = item.optString("interpretation").trim()
            val factsJson = item.optJSONArray("supportingFacts")
            val facts = if (factsJson != null) {
                (0 until factsJson.length())
                    .map { factsJson.optString(it).trim() }
                    .filter { it.isNotEmpty() }
                    .take(4)
            } else {
                emptyList()
            }
            if (title.isNotEmpty() && interpretation.isNotEmpty()) {
                parsed.add(
                    DynamicAiInsight(
                        id = "ai_${UUID.randomUUID().toString().take(10)}",
                        title = title.take(120),
                        supportingFacts = facts,
                        interpretation = interpretation.take(500),
                        accuracyFeedback = InsightAccuracyFeedback.UNRATED.name,
                        editedInterpretation = "",
                        rejected = false
                    )
                )
            }
        }
        if (parsed.isEmpty()) {
            throw IllegalStateException("No structured self-reflection insights were returned.")
        }
        return parsed.take(3)
    }

    private fun buildSelfProfilePrompt(
        profile: UserRelationshipProfile,
        recentReflections: List<RelationshipReflection>
    ): String {
        val intentionLabel = RelationshipIntention.fromRaw(profile.intention).label
        val rankedValuesText = if (profile.values.isEmpty()) {
            "None ranked yet"
        } else {
            profile.values.take(5).mapIndexed { index, value -> "#${index + 1}: $value" }.joinToString(", ")
        }
        val timelineSummary = if (profile.evolutionTimeline.isEmpty()) {
            "No timeline updates logged yet."
        } else {
            profile.evolutionTimeline.take(6).joinToString("; ") { entry ->
                val cat = TimelineCategory.fromRaw(entry.category).label
                "[$cat] ${entry.title}: ${entry.summary}"
            }
        }
        val reflectionTopics = if (recentReflections.isEmpty()) {
            "None shared here."
        } else {
            recentReflections.take(4).joinToString("; ") { "${it.title} (${it.feelingTone})" }
        }

        return """
            Generate 3 exploratory self-understanding insights strictly from these self-reported answers:

            1. Exploratory Big Five Self-Reflection Tendencies (1-5 scale, non-clinical):
               - Openness: ${profile.bigFiveOpenness}/5
               - Conscientiousness: ${profile.bigFiveConscientiousness}/5
               - Extraversion: ${profile.bigFiveExtraversion}/5
               - Agreeableness: ${profile.bigFiveAgreeableness}/5
               - Emotional Steadiness: ${profile.bigFiveStability}/5

            2. Relationship Intentions & Preferences:
               - Intention: $intentionLabel
               - Communication rhythm: ${profile.communicationStyle} | Frequency: ${profile.communicationFrequency}
               - Personal space need: ${profile.personalSpaceNeed}
               - Affection & support: ${profile.affectionAndSupport.joinToString(", ").ifBlank { "Not specified" }}
               - Conflict preference: ${profile.conflictStyle}
               - Relationship pace: ${profile.relationshipPace}
               - Boundaries: ${profile.boundaries.joinToString(", ").ifBlank { "Not specified" }}
               - Ideal relationship note: ${profile.idealRelationship.ifBlank { "Not entered" }}

            3. Top Ranked Personal Values:
               - $rankedValuesText

            4. Life & Lifestyle:
               - Daily routine: ${profile.dailyRoutine}
               - Sleep & activity rhythm: ${profile.sleepActivity}
               - Hobbies: ${profile.hobbies.joinToString(", ").ifBlank { "Not specified" }}
               - Indoor/outdoor balance: ${profile.indoorOutdoorBalance}
               - Social habits: ${profile.socialHabits}
               - Study/career priority: ${profile.studyCareerPriority}

            5. Self-Logged Evolution & Reflection Titles (only explicitly provided titles/summaries):
               - Profile timeline: $timelineSummary
               - Recent reflection themes: $reflectionTopics

            Return JSON matching the schema with 3 distinct, grounded insights.
        """.trimIndent()
    }

    private companion object {
        const val TAG = "DynamicProfileAi"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L

        val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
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
    }
}
