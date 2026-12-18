package com.example.ai

import android.util.Log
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

private const val TAG = "AiRecognitionRepo"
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

data class AiMediaIdentification(
    val canonicalTitle: String,
    val imdbId: String? = null,
    val mediaType: String, // "movie" | "show" | "anime"
    val releaseYear: Int?,
    val season: Int?,
    val episodeNumber: Int?,
    val episodeTitle: String?,
    val genres: List<String>,
    val synopsis: String,
    val posterSearchQuery: String,
    val confidence: Double,
    val isRecognizedEntertainment: Boolean
)

class AiRecognitionRepository {

    private val recognitionSchema = Schema.obj(
        properties = mapOf(
            "canonicalTitle" to Schema.string(description = "Official title of the movie, web series, or anime"),
            "imdbId" to Schema.string(description = "Official IMDb title ID starting with tt (e.g. tt0903747) if known", nullable = true),
            "mediaType" to Schema.enumeration(
                values = listOf("movie", "show", "anime"),
                description = "Whether the title is a movie, live-action web/TV show, or anime"
            ),
            "releaseYear" to Schema.integer(description = "Original release year if known", nullable = true),
            "season" to Schema.integer(description = "Season number if episodic", nullable = true),
            "episodeNumber" to Schema.integer(description = "Episode number if episodic", nullable = true),
            "episodeTitle" to Schema.string(description = "Specific episode title if known", nullable = true),
            "genres" to Schema.array(
                items = Schema.string(),
                description = "Up to 3 genres such as Sci-Fi, Crime, Drama, Action"
            ),
            "synopsis" to Schema.string(description = "Concise 2-sentence spoiler-free synopsis"),
            "posterSearchQuery" to Schema.string(description = "Cleanest canonical search query for poster lookup"),
            "confidence" to Schema.double(description = "Confidence score between 0.0 and 1.0"),
            "isRecognizedEntertainment" to Schema.boolean(
                description = "True if this represents a real movie, film, web series, or anime; false if personal camera clip"
            )
        ),
        optionalProperties = listOf("imdbId", "releaseYear", "season", "episodeNumber", "episodeTitle")
    )

    private val systemPrompt = content {
        text(
            "You are FoxPlayer's media identification engine. Given a raw video filename, " +
                "parent folder path, and parsed hints (which may contain typos like 'braking bd', " +
                "abbreviations like 'BB' or 'GOT', release tags, IMDb tt-IDs, or anime season folders), identify " +
                "the exact movie, film, web series, or anime and provide its official IMDb tt-ID when known. " +
                "For anime like Solo Leveling Season 2, correctly distinguish cour/season titles. " +
                "If the file looks like a personal phone/camera recording rather than a film or series, " +
                "set isRecognizedEntertainment=false."
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = recognitionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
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
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model transient failure; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun recognizeMedia(
        fileName: String,
        displayPath: String,
        parsedTitleHint: String,
        mediaTypeHint: String,
        seasonHint: Int?,
        episodeHint: Int?,
        yearHint: Int?,
        userManualHint: String? = null
    ): Result<AiMediaIdentification> {
        return try {
            val promptText = buildString {
                appendLine("Identify this video file accurately:")
                appendLine("- File name: $fileName")
                appendLine("- Folder path: $displayPath")
                appendLine("- Extracted title hint: $parsedTitleHint")
                appendLine("- Type hint: $mediaTypeHint")
                if (seasonHint != null) appendLine("- Season hint: $seasonHint")
                if (episodeHint != null) appendLine("- Episode hint: $episodeHint")
                if (yearHint != null) appendLine("- Year hint: $yearHint")
                if (!userManualHint.isNullOrBlank()) {
                    appendLine("- User hint: $userManualHint")
                }
            }

            val jsonString = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptText).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned an empty identification response."))
            }

            val json = JSONObject(jsonString)
            val genresArray = json.optJSONArray("genres")
            val genres = if (genresArray != null) {
                (0 until genresArray.length()).mapNotNull { idx ->
                    genresArray.optString(idx).takeIf { it.isNotBlank() }
                }
            } else {
                emptyList()
            }

            val rawImdb = if (json.isNull("imdbId")) null else {
                json.optString("imdbId").trim().lowercase()
                    .takeIf { it.matches(Regex("^tt\\d{7,9}$")) }
            }
            val identification = AiMediaIdentification(
                canonicalTitle = json.getString("canonicalTitle"),
                imdbId = rawImdb,
                mediaType = json.optString("mediaType", mediaTypeHint),
                releaseYear = if (json.isNull("releaseYear")) null else json.optInt("releaseYear").takeIf { it > 1800 },
                season = if (json.isNull("season")) seasonHint else json.optInt("season").takeIf { it >= 0 },
                episodeNumber = if (json.isNull("episodeNumber")) episodeHint else json.optInt("episodeNumber").takeIf { it > 0 },
                episodeTitle = if (json.isNull("episodeTitle")) null else json.optString("episodeTitle").takeIf { it.isNotBlank() },
                genres = genres,
                synopsis = json.optString("synopsis", ""),
                posterSearchQuery = json.optString("posterSearchQuery", json.getString("canonicalTitle")),
                confidence = json.optDouble("confidence", 0.85).coerceIn(0.0, 1.0),
                isRecognizedEntertainment = json.optBoolean("isRecognizedEntertainment", true)
            )
            Result.success(identification)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI recognition timed out after fallback attempt", e)
            Result.failure(Exception("AI recognition timed out. Check your connection and try again.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI recognition failed", e)
            Result.failure(e)
        }
    }
}
