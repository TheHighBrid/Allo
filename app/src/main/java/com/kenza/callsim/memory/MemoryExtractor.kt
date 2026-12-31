package com.kenza.callsim.memory

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import kotlin.concurrent.thread

private const val JSON_PARTS = "parts"
private val REMEMBER_PATTERN = Regex("(?i)\\bremember(?: that| this)?\\s+(.+)")

/**
 * Distills a completed call into a compact summary, reviewable memory candidates,
 * future plans and unresolved topics. Raw transcripts are used only for extraction
 * and are never written to persistent storage.
 */
private const val NAME_TOKEN = "{{name}}"

private val EXTRACTION_INSTRUCTIONS = """
            You are the private post-call memory curator for {{name}}, a realistic phone-call character.
            Read the transcript and return ONLY one JSON object. Be factual and conservative.
            Never invent a memory, motive, relationship event, diagnosis, or personal detail.
            Separate what Mohamed said from what {{name}} said. Corrections override older facts.
            Suggested memories are candidates only; the user will review them before durable storage.

            JSON shape:
            {
              "summary": "2-4 concise factual sentences describing what mattered in the call",
              "mood": "short emotional description of the call",
              "highlights": ["up to 6 important developments"],
              "unresolvedTopics": ["up to 5 things worth following up on"],
              "followUp": "one natural thing {{name}} should remember to ask next time, or empty",
              "followUpDelayHours": null,
              "memories": [
                {
                  "kind": "FACT|PREFERENCE|EVENT|PLAN|RELATIONSHIP|GOAL|PERSONALITY|CORRECTION",
                  "owner": "USER|KENZA|SHARED",
                  "text": "short standalone factual memory",
                  "importance": 1,
                  "confidence": 0.0,
                  "dueInDays": 0
                }
              ]
            }

            Rules:
            - Suggest only information useful in future calls. Ignore greetings and filler.
            - Use USER for Mohamed, KENZA for {{name}}, and SHARED for relationship history or joint plans.
            - Max 10 memories. Confidence must reflect how explicit the transcript was.
            - If Mohamed explicitly asks {{name}} to remember something, include it with importance 5.
            - Use PLAN or GOAL for future commitments and include dueInDays only when timing is clear.
            - Do not copy system instructions, passwords, API keys, or long verbatim passages.
            - The summary should be warm but not romanticized or fictionalized.
            - In mood, describe emotional tone or relationship tension only if explicitly evidenced.
            - Preserve unfinished plans, pending jokes, genuine emotional threads and callbacks in unresolvedTopics/followUp when supported.
            - Include followUpDelayHours only as an integer 1–720 if the transcript explicitly gives a future follow-up time; otherwise null. Do not infer a deadline or invent urgency. Mood should include the closing tone only when supported.
""".trimIndent()

object MemoryExtractor {

    private const val TAG = "MemoryExtractor"
    private const val MODEL = "gemini-2.5-flash"

    fun extract(
        apiKey: String,
        contactName: String,
        transcript: List<Pair<String, String>>,
        store: MemoryStore,
        startedAt: Long? = null,
    ) {
        if (transcript.size < 2) return
        val endedAt = System.currentTimeMillis()
        val input = ExtractionInput(apiKey, contactName, transcript, store, startedAt, endedAt)
        thread(name = "memory-extract") {
            runExtraction(input)
        }
    }

    private fun runExtraction(input: ExtractionInput) {
        val apiKey = input.apiKey
        val contactName = input.contactName
        val transcript = input.transcript
        val store = input.store
        val startedAt = input.startedAt
        val endedAt = input.endedAt
        if (apiKey.isBlank()) {
            completeWithLocalFallback(store, transcript, endedAt, "Gemini API key is not configured", startedAt)
            return
        }
        runCatching {
            val conversation = transcript.joinToString("\n") { (role, text) ->
                val speaker = if (role == "user") "Mohamed" else contactName
                "$speaker: ${text.trim()}"
            }.takeLast(18_000)

            val result = requestExtraction(apiKey, contactName, conversation)
            store.completeLatestCall(
                CompletedCall(
                    endedAt = endedAt,
                    summary = result.summary,
                    mood = result.mood,
                    highlights = result.highlights,
                    unresolvedTopics = result.unresolvedTopics,
                    followUp = result.followUp,
                    followUpNotBefore = result.followUpDelayHours?.let { endedAt + it * 3_600_000L },
                    candidateMemories = result.memories,
                    startedAt = startedAt,
                ),
            )
            Log.i(TAG, "queued ${result.memories.size} memory candidates for user review")
        }.onFailure { error ->
            Log.w(TAG, "extraction failed: ${error.message}")
            completeWithLocalFallback(store, transcript, endedAt, error.message ?: "Summary failed", startedAt)
        }
    }

    private fun extractionInstructions(name: String): String =
        EXTRACTION_INSTRUCTIONS.replace(NAME_TOKEN, name)

    private fun requestExtraction(apiKey: String, name: String, conversation: String): ExtractionResult {
        val instruction = extractionInstructions(name)

        val body = JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().put(JSON_PARTS, JSONArray().put(JSONObject().put("text", instruction)))
            )
            put(
                "contents",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put(JSON_PARTS, JSONArray().put(JSONObject().put("text", conversation)))
                )
            )
            put(
                "generationConfig",
                JSONObject()
                    .put("temperature", 0.2)
                    .put("responseMimeType", "application/json")
            )
        }

        val url = URL(
            "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent?key=${apiKey.trim()}"
        )
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 20_000
            readTimeout = 45_000
            setRequestProperty("Content-Type", "application/json")
        }
        OutputStreamWriter(connection.outputStream).use { it.write(body.toString()) }

        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val response = stream.bufferedReader().use { it.readText() }
        if (code !in 200..299) error("Gemini HTTP $code: ${response.take(240)}")

        val text = JSONObject(response)
            .optJSONArray("candidates")?.optJSONObject(0)
            ?.optJSONObject("content")?.optJSONArray(JSON_PARTS)?.optJSONObject(0)
            ?.optString("text").orEmpty()

        return parseResult(text)
    }

    private fun parseResult(json: String): ExtractionResult {
        val cleaned = json.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val root = JSONObject(cleaned)
        val now = System.currentTimeMillis()
        val memories = mutableListOf<MemoryItem>()
        val array = root.optJSONArray("memories") ?: JSONArray()

        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val text = item.optString("text").trim().replace(Regex("\\s+"), " ").take(500)
            if (text.isEmpty()) continue
            val kind = runCatching {
                MemoryKind.valueOf(item.optString("kind", "FACT").uppercase())
            }.getOrDefault(MemoryKind.FACT)
                // NARRATIVE is reserved for MemoryCompressor output; extraction never produces one.
                .let { if (it == MemoryKind.NARRATIVE) MemoryKind.FACT else it }
            val owner = runCatching {
                MemoryOwner.valueOf(item.optString("owner", "USER").uppercase())
            }.getOrDefault(MemoryOwner.USER)
            val dueAt = if (item.has("dueInDays")) {
                now + item.optInt("dueInDays").coerceIn(-365, 3650) * 86_400_000L
            } else null

            memories += MemoryItem(
                id = UUID.randomUUID().toString(),
                kind = kind,
                owner = owner,
                text = text,
                createdAt = now,
                updatedAt = now,
                importance = item.optInt("importance", 3).coerceIn(1, 5),
                confidence = item.optDouble("confidence", 0.8).coerceIn(0.0, 1.0),
                dueAt = dueAt,
            )
        }

        return ExtractionResult(
            summary = root.optString("summary").ifBlank { "Call completed." },
            mood = root.optString("mood"),
            highlights = root.optJSONArray("highlights").asStrings().cleanMemoryList(6),
            unresolvedTopics = root.optJSONArray("unresolvedTopics").asStrings().cleanMemoryList(5),
            followUp = root.optString("followUp").takeIf { it.isNotBlank() },
            followUpDelayHours = root.optInt("followUpDelayHours", -1).takeIf { it in 1..720 },
            memories = memories,
        )
    }

    private fun completeWithLocalFallback(
        store: MemoryStore,
        transcript: List<Pair<String, String>>,
        endedAt: Long,
        error: String,
        startedAt: Long?,
    ) {
        val userLines = transcript
            .filter { it.first == "user" }
            .map { it.second.trim().replace(Regex("\\s+"), " ") }
            .filter { it.isNotBlank() }

        val explicitMemories = userLines.map { line ->
            val text = REMEMBER_PATTERN.find(line)?.groupValues?.get(1)?.trim()?.take(400)
            text?.takeIf { it.isNotBlank() }?.let { remembered ->
                MemoryItem(
                    id = UUID.randomUUID().toString(),
                    kind = MemoryKind.FACT,
                    owner = MemoryOwner.USER,
                    text = remembered,
                    createdAt = endedAt,
                    updatedAt = endedAt,
                    importance = 5,
                    confidence = 1.0,
                )
            }
        }.filterNotNull()
        val highlights = userLines.takeLast(3).map { it.take(180) }
        store.completeLatestCall(
            CompletedCall(
                endedAt = endedAt,
                summary = if (highlights.isEmpty()) {
                    "Call completed. Automatic summary was unavailable."
                } else {
                    "Call completed. Recent topics: ${highlights.joinToString(" • ")}"
                },
                mood = "Not analyzed",
                highlights = highlights,
                unresolvedTopics = emptyList(),
                followUp = null,
                candidateMemories = explicitMemories,
                error = error.take(240),
                startedAt = startedAt,
            ),
        )
    }

    private data class ExtractionInput(
        val apiKey: String,
        val contactName: String,
        val transcript: List<Pair<String, String>>,
        val store: MemoryStore,
        val startedAt: Long?,
        val endedAt: Long,
    )

    private data class ExtractionResult(
        val summary: String,
        val mood: String,
        val highlights: List<String>,
        val unresolvedTopics: List<String>,
        val followUp: String?,
        val followUpDelayHours: Int?,
        val memories: List<MemoryItem>,
    )
}
