package com.kenza.callsim.voice

import org.json.JSONObject

/**
 * Server events of the ElevenLabs Agents WebSocket that the app acts on, parsed without touching
 * Android APIs so the protocol logic is JVM-testable. Field names follow the official AsyncAPI
 * spec (`/v1/convai/conversation`).
 */
internal sealed class ElevenLabsServerEvent {
    data class Metadata(val outputFormat: String, val inputFormat: String) : ElevenLabsServerEvent()
    data class Audio(val base64: String, val eventId: Int?, val isFinal: Boolean) : ElevenLabsServerEvent()
    data class UserTranscript(val text: String) : ElevenLabsServerEvent()
    data class AgentResponse(val text: String) : ElevenLabsServerEvent()
    data class AgentResponseCorrection(val original: String, val corrected: String) : ElevenLabsServerEvent()
    data class AgentResponseComplete(val eventId: Int?) : ElevenLabsServerEvent()
    data class Interruption(val eventId: Int?) : ElevenLabsServerEvent()
    data class Ping(val eventId: Int) : ElevenLabsServerEvent()
    data class Other(val type: String) : ElevenLabsServerEvent()

    companion object {
        fun parse(json: JSONObject): ElevenLabsServerEvent {
            val type = json.optString("type")
            return when (type) {
                "conversation_initiation_metadata" -> parseMetadata(json)
                "audio" -> parseAudio(json)
                "user_transcript" -> parseUserTranscript(json)
                "agent_response" -> parseAgentResponse(json)
                "agent_response_correction" -> parseAgentResponseCorrection(json)
                "agent_response_complete" -> parseAgentResponseComplete(json)
                "interruption" -> parseInterruption(json)
                "ping" -> parsePing(json)
                else -> Other(type)
            }
        }

        private fun parseMetadata(json: JSONObject): ElevenLabsServerEvent =
            json.optJSONObject("conversation_initiation_metadata_event").let {
                Metadata(
                    it.optString("agent_output_audio_format").orEmpty(),
                    it.optString("user_input_audio_format").orEmpty(),
                )
            }

        private fun parseAudio(json: JSONObject): ElevenLabsServerEvent =
            json.optJSONObject("audio_event").let { it ->
                val isFinal = it?.optBoolean("is_final", false) ?: false
                val eventId = if (it.has(EVENT_ID) && !it.isNull(EVENT_ID)) it.optInt(EVENT_ID) else null
                Audio(it.optString("audio_base_64"), eventId, isFinal)
            }

        private fun parseUserTranscript(json: JSONObject): ElevenLabsServerEvent =
            UserTranscript(
                json.optJSONObject("user_transcription_event")
                    ?.optString("user_transcript")
                    ?.takeIf { it.isNotBlank() }
                    ?: ""
            )

        private fun parseAgentResponse(json: JSONObject): ElevenLabsServerEvent =
            AgentResponse(
                json.optJSONObject("agent_response_event")
                    ?.optString("agent_response")
                    ?.takeIf { it.isNotBlank() }
                    ?: ""
            )

        private fun parseAgentResponseCorrection(json: JSONObject): ElevenLabsServerEvent =
            json.optJSONObject("agent_response_correction_event").let {
                AgentResponseCorrection(
                    it.optString("original_agent_response").orEmpty(),
                    it.optString("corrected_agent_response").orEmpty(),
                )
            }

        private fun parseAgentResponseComplete(json: JSONObject): ElevenLabsServerEvent =
            AgentResponseComplete(
                json.optJSONObject("agent_response_complete_event")
                    ?.let { if (it.has(EVENT_ID) && !it.isNull(EVENT_ID)) it.optInt(EVENT_ID) else null }
            )

        private fun parseInterruption(json: JSONObject): ElevenLabsServerEvent =
            Interruption(
                json.optJSONObject("interruption_event")
                    ?.let { if (it.has(EVENT_ID) && !it.isNull(EVENT_ID)) it.optInt(EVENT_ID) else null }
            )

        private fun parsePing(json: JSONObject): ElevenLabsServerEvent =
            json.optJSONObject("ping_event")
                ?.let { if (it.has(EVENT_ID) && !it.isNull(EVENT_ID)) it.optInt(EVENT_ID) else null }
                ?.let(::Ping)
                ?: Other(json.optString("type"))

        private const val EVENT_ID = "event_id"
    }
}

/**
 * Drops agent audio that belongs to a response the user already interrupted. Mirrors the official
 * ElevenLabs JS client: a chunk plays only when its `event_id` is not older than the latest
 * `interruption_event.event_id`. Without this, late chunks of a cut-off reply can still play.
 */
internal class InterruptedAudioFilter {
    @Volatile private var lastInterruptionEventId = Int.MIN_VALUE

    fun onInterruption(eventId: Int?) {
        if (eventId != null && eventId > lastInterruptionEventId) lastInterruptionEventId = eventId
    }

    /** Chunks without an id cannot be classified, so they are kept rather than silently lost. */
    fun shouldPlay(audioEventId: Int?): Boolean = audioEventId == null || audioEventId >= lastInterruptionEventId

    fun reset() {
        lastInterruptionEventId = Int.MIN_VALUE
    }
}

/** Client-to-server messages. */
internal object ElevenLabsClientMessages {
    /** The microphone stream format this app always sends. */
    const val EXPECTED_INPUT_FORMAT = "pcm_16000"

    /**
     * `conversation_initiation_client_data`. Dynamic variables need no Security override; the full
     * system-prompt override is only included when the user explicitly enabled it.
     */
    fun initiation(dynamicVariables: Map<String, String>, promptOverride: String?): JSONObject {
        val init = JSONObject().put("type", "conversation_initiation_client_data")
        if (dynamicVariables.isNotEmpty()) {
            val vars = JSONObject()
            dynamicVariables.forEach { (key, value) -> vars.put(key, value) }
            init.put("dynamic_variables", vars)
        }
        if (!promptOverride.isNullOrBlank()) {
            val agent = JSONObject().put("prompt", JSONObject().put("prompt", promptOverride))
            init.put("conversation_config_override", JSONObject().put("agent", agent))
        }
        return init
    }

    /** Non-interrupting background context; never appears to the LLM as something the user said. */
    fun contextualUpdate(text: String, contextId: String? = null): JSONObject =
        JSONObject().put("type", "contextual_update").put("text", text).apply {
            contextId?.takeIf { it.isNotBlank() }?.let { put("context_id", it) }
        }

    /** A real user turn. Only used when a reply must be triggered (the speak-first fallback). */
    fun userMessage(text: String): JSONObject = JSONObject().put("type", "user_message").put("text", text)

    fun pong(eventId: Int): JSONObject = JSONObject().put("type", "pong").put("event_id", eventId)

    fun sampleRateOf(format: String): Int = format.substringAfterLast('_').toIntOrNull() ?: 16_000
}
