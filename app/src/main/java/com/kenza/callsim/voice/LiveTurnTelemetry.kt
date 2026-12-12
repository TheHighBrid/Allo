package com.kenza.callsim.voice


import android.util.Log

private const val UNKNOWN_VALUE = "unknown"

/** Process-local diagnostics gate. CallViewModel refreshes it from the user's setting each session. */
object LiveDiagnosticsGate {
    @Volatile var enabled: Boolean = false
}

/**
 * Enhanced conversation turn state for improved realism tracking.
 * This extends LiveTurnMetrics with conversation flow context.
 */
data class EnhancedTurnMetrics(
    val turnId: Long,
    val localSpeechStartMs: Long? = null,
    val localSpeechEndMs: Long? = null,
    val lastMicPacketQueuedMs: Long? = null,
    val firstModelPacketReceivedMs: Long? = null,
    val firstPlaybackQueuedMs: Long? = null,
    val firstPlaybackHeadAdvanceMs: Long? = null,
    val generationCompleteMs: Long? = null,
    val turnCompleteMs: Long? = null,
    val interrupted: Boolean = false,
    val socketQueuePeakBytes: Long = 0,
    val playbackQueuePeakMs: Int = 0,
    val underrunsDelta: Int = 0,
    val totalTokenCount: Int? = null,
    val route: String = UNKNOWN_VALUE,
    val networkClass: String = UNKNOWN_VALUE,
    val sessionAgeMs: Long = 0,
    val bargeInStartMs: Long? = null,
    val interruptionReceivedMs: Long? = null,
    val playbackStoppedMs: Long? = null,
    // Conversation flow metrics
    val conversationPhase: String = UNKNOWN_VALUE,
    val turnPositionInDialog: Int = 0,
    val isBargeInTurn: Boolean = false,
    val userSpeechDurationMs: Long? = null,
    val agentSpeechDurationMs: Long? = null,
    val turnGapMs: Long? = null,
) {
    fun speechEndToPlaybackMs(): Long? = span(localSpeechEndMs, firstPlaybackHeadAdvanceMs)
    fun speechEndToFirstPacketMs(): Long? = span(localSpeechEndMs, firstModelPacketReceivedMs)
    fun bargeInToInterruptMs(): Long? = span(bargeInStartMs, interruptionReceivedMs)
    fun interruptToPlaybackStopMs(): Long? = span(interruptionReceivedMs, playbackStoppedMs)
    fun turnLatencyMs(): Long? = span(localSpeechEndMs, firstPlaybackHeadAdvanceMs)
    fun userToAgentGapMs(): Long? = turnGapMs

    private fun span(start: Long?, end: Long?): Long? =
        if (start == null || end == null || end < start) null else end - start
}

data class LiveProviderTimingSnapshot(
    val connectionStartedMs: Long? = null,
    val socketConnectedMs: Long? = null,
    val sessionReadyMs: Long? = null,
    val speechFinalizedMs: Long? = null,
    val firstAudioMs: Long? = null,
    val interruptedMs: Long? = null,
    val teardownStartedMs: Long? = null,
    val teardownCompleteMs: Long? = null,
    val goAwayCount: Int = 0,
    val reconnectAttempts: Int = 0,
    val reconnectSuccesses: Int = 0,
    val reconnectFailures: Int = 0,
    val possiblyDroppedTurns: Int = 0,
    val droppedSpeechChunks: Int = 0,
    val lastReconnectReadyMs: Long? = null,
    val reconnectToFirstAudioMs: Long? = null,
) {
    fun connectionToReadyMs(): Long? = duration(connectionStartedMs, sessionReadyMs)
    fun finalizedToFirstAudioMs(): Long? = duration(speechFinalizedMs, firstAudioMs)
    fun teardownDurationMs(): Long? = duration(teardownStartedMs, teardownCompleteMs)

    private fun duration(start: Long?, end: Long?): Long? =
        if (start == null || end == null || end < start) null else end - start
}

/**
 * Content-free lifecycle instrumentation shared by live providers.
 * Event timestamps stay in memory regardless of logging, but Logcat emission follows the existing
 * user-controlled diagnostics opt-in through [LiveDiagnosticsGate].
 */
// Telemetry recorder intentionally exposes one mark function per measured event.
@Suppress("TooManyFunctions")
class LiveProviderTiming(
    private val tag: String,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) {
    @Volatile private var state = LiveProviderTimingSnapshot()
    @Volatile private var firstAudioRecorded = false
    private var reconnectStartedAt: Long? = null
    private var reconnectAwaitingAudio = false
    private var lastReadyReconnectStart: Long? = null

    @Synchronized fun connectionStarted() {
        firstAudioRecorded = false
        state = LiveProviderTimingSnapshot(connectionStartedMs = clockMs())
        emit("connection_started")
    }

    @Synchronized fun socketConnected() {
        state = state.copy(socketConnectedMs = state.socketConnectedMs ?: clockMs())
        emit("socket_connected")
    }

    @Synchronized fun sessionReady() {
        state = state.copy(sessionReadyMs = state.sessionReadyMs ?: clockMs())
        emit("session_ready")
    }

    @Synchronized fun speechFinalized() {
        state = state.copy(speechFinalizedMs = clockMs(), firstAudioMs = null, interruptedMs = null)
        firstAudioRecorded = false
        emit("speech_finalized")
    }

    @Synchronized fun firstAudio() {
        if (reconnectAwaitingAudio) {
            state = state.copy(reconnectToFirstAudioMs = lastReadyReconnectStart?.let { clockMs() - it })
            reconnectAwaitingAudio = false
        }
        if (firstAudioRecorded) return
        firstAudioRecorded = true
        state = state.copy(firstAudioMs = clockMs())
        emit("first_audio")
    }

    @Synchronized fun interrupted() {
        state = state.copy(interruptedMs = clockMs())
        emit("interrupted")
    }

    @Synchronized fun goAway() { state = state.copy(goAwayCount = state.goAwayCount + 1) }

    @Synchronized fun reconnectStarted(atRisk: Boolean) {
        if (reconnectStartedAt == null) reconnectStartedAt = clockMs()
        state = state.copy(reconnectAttempts = state.reconnectAttempts + 1,
            possiblyDroppedTurns = state.possiblyDroppedTurns + if (atRisk) 1 else 0)
        reconnectAwaitingAudio = false
    }

    @Synchronized fun reconnectReady() {
        val started = reconnectStartedAt ?: return
        state = state.copy(reconnectSuccesses = state.reconnectSuccesses + 1,
            lastReconnectReadyMs = clockMs() - started)
        lastReadyReconnectStart = started
        reconnectStartedAt = null
        reconnectAwaitingAudio = true
    }

    @Synchronized fun reconnectFailed() {
        state = state.copy(reconnectFailures = state.reconnectFailures + 1)
        reconnectStartedAt = null
        reconnectAwaitingAudio = false
    }

    @Synchronized fun droppedSpeechChunk() {
        state = state.copy(droppedSpeechChunks = state.droppedSpeechChunks + 1)
    }

    @Synchronized fun teardownStarted() {
        state = state.copy(teardownStartedMs = clockMs(), teardownCompleteMs = null)
        emit("teardown_started")
    }

    @Synchronized fun teardownComplete() {
        state = state.copy(teardownCompleteMs = clockMs())
        emit("teardown_complete")
    }

    @Synchronized fun snapshot(): LiveProviderTimingSnapshot = state

    private fun emit(event: String) {
        if (!LiveDiagnosticsGate.enabled) return
        val current = state
        Log.i(
            "LiveProviderTiming",
            "provider=$tag event=$event connectionToReadyMs=${current.connectionToReadyMs()} " +
                "finalizedToFirstAudioMs=${current.finalizedToFirstAudioMs()} " +
                "teardownMs=${current.teardownDurationMs()}",
        )
    }
}

data class LiveTurnMetrics(
    val turnId: Long,
    val localSpeechStartMs: Long? = null,
    val localSpeechEndMs: Long? = null,
    val lastMicPacketQueuedMs: Long? = null,
    val firstModelPacketReceivedMs: Long? = null,
    val firstPlaybackQueuedMs: Long? = null,
    val firstPlaybackHeadAdvanceMs: Long? = null,
    val generationCompleteMs: Long? = null,
    val turnCompleteMs: Long? = null,
    val interrupted: Boolean = false,
    val socketQueuePeakBytes: Long = 0,
    val playbackQueuePeakMs: Int = 0,
    val underrunsDelta: Int = 0,
    val totalTokenCount: Int? = null,
    val route: String = UNKNOWN_VALUE,
    val networkClass: String = UNKNOWN_VALUE,
    val sessionAgeMs: Long = 0,
    val bargeInStartMs: Long? = null,
    val interruptionReceivedMs: Long? = null,
    val playbackStoppedMs: Long? = null,
    val heardBeforeInterruptMs: Long? = null,
) {
    /** Local end of speech to Kenza's first audible sample: the latency the caller feels. */
    fun speechEndToPlaybackMs(): Long? = span(localSpeechEndMs, firstPlaybackHeadAdvanceMs)

    /** Local end of speech to the first reply packet from the provider (network + server time). */
    fun speechEndToFirstPacketMs(): Long? = span(localSpeechEndMs, firstModelPacketReceivedMs)

    /** Caller starts talking over Kenza until the provider confirms the interruption. */
    fun bargeInToInterruptMs(): Long? = span(bargeInStartMs, interruptionReceivedMs)

    /** Provider interruption until the AudioTrack has actually been silenced. */
    fun interruptToPlaybackStopMs(): Long? = span(interruptionReceivedMs, playbackStoppedMs)

    private fun span(start: Long?, end: Long?): Long? =
        if (start == null || end == null || end < start) null else end - start
}

/** Nearest-rank percentiles over completed turns; content-free by construction. */
internal object LatencyStats {
    fun percentile(values: List<Long>, p: Int): Long? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        val rank = kotlin.math.ceil(p / 100.0 * sorted.size).toInt().coerceIn(1, sorted.size)
        return sorted[rank - 1]
    }

    fun summarize(name: String, values: List<Long>): String =
        "\"$name\":{\"n\":${values.size},\"p50\":${percentile(values, 50)},\"p95\":${percentile(values, 95)}}"
}

/** Content-free per-session aggregation of completed turns. */
class LiveSessionStats(private val sessionStartedMs: Long) {
    private var firstPlaybackMs: Long? = null
    private val turns = mutableListOf<LiveTurnMetrics>()

    @Synchronized fun onPlayback(atMs: Long) {
        if (firstPlaybackMs == null) firstPlaybackMs = atMs
    }

    @Synchronized fun record(turn: LiveTurnMetrics) {
        turns += turn
        if (turns.size > MAX_SUMMARY_TURNS) turns.removeAt(0)
    }

    /** A hardware flush may finish after turnComplete. Attach it to the original turn. */
    @Synchronized fun recordLatePlaybackStop(atMs: Long, heardMs: Long?): Boolean {
        val index = turns.indexOfLast { it.interruptionReceivedMs != null && it.playbackStoppedMs == null }
        if (index < 0) return false
        turns[index] = turns[index].copy(playbackStoppedMs = atMs, heardBeforeInterruptMs = heardMs)
        return true
    }

    /**
     * Content-free per-session latency summary (P50/P95 over completed turns) plus the provider's
     * connection/teardown timings.
     */
    @Synchronized fun summary(provider: String, timing: LiveProviderTimingSnapshot?): String {
        val done = turns.toList()
        val startToFirstPlayback = firstPlaybackMs?.let { it - sessionStartedMs }
        val spans = listOf<Pair<String, (LiveTurnMetrics) -> Long?>>(
            "speechEndToPlaybackMs" to LiveTurnMetrics::speechEndToPlaybackMs,
            "speechEndToFirstPacketMs" to LiveTurnMetrics::speechEndToFirstPacketMs,
            "bargeInToInterruptMs" to LiveTurnMetrics::bargeInToInterruptMs,
            "interruptToPlaybackStopMs" to LiveTurnMetrics::interruptToPlaybackStopMs,
        )
        return buildString {
            append("{\"provider\":\"").append(provider.filter { it.isLetterOrDigit() || it == '_' }).append("\"")
            append(",\"turns\":").append(done.size)
            append(",\"interruptedTurns\":").append(done.count { it.interrupted })
            append(",\"underruns\":").append(done.sumOf { it.underrunsDelta })
            append(",\"startToFirstPlaybackMs\":").append(startToFirstPlayback)
            append(",\"connectionToReadyMs\":").append(timing?.connectionToReadyMs())
            append(",\"teardownMs\":").append(timing?.teardownDurationMs())
            append(",\"goAwayCount\":").append(timing?.goAwayCount)
            append(",\"reconnectAttempts\":").append(timing?.reconnectAttempts)
            append(",\"reconnectSuccesses\":").append(timing?.reconnectSuccesses)
            append(",\"reconnectFailures\":").append(timing?.reconnectFailures)
            append(",\"possiblyDroppedTurns\":").append(timing?.possiblyDroppedTurns)
            append(",\"droppedSpeechChunks\":").append(timing?.droppedSpeechChunks)
            append(",\"lastReconnectReadyMs\":").append(timing?.lastReconnectReadyMs)
            append(",\"reconnectToFirstPacketMs\":").append(timing?.reconnectToFirstAudioMs)
            spans.forEach { (name, span) ->
                append(',').append(LatencyStats.summarize(name, done.mapNotNull(span)))
            }
            append('}')
        }
    }

    private companion object {
        const val MAX_SUMMARY_TURNS = 500
    }
}

/** Conversation-flow data captured when a turn completes. */
data class FlowCompletion(
    val route: String,
    val sessionAgeMs: Long,
    val conversationPhase: String = UNKNOWN_VALUE,
    val isBargeInTurn: Boolean = false,
    val userSpeechDurationMs: Long? = null,
    val agentSpeechDurationMs: Long? = null,
    val turnGapMs: Long? = null,
)

/**
 * Content-free per-turn state. No method accepts transcript or media payloads.
 */
// Per-turn recorder keeps one synchronized state machine; splitting would duplicate ownership.
@Suppress("TooManyFunctions")
class LiveTurnTelemetry(
    private val enabled: Boolean,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) {
    init {
        LiveDiagnosticsGate.enabled = enabled
    }

    private var nextId = 1L
    private var current = LiveTurnMetrics(nextId)
    private var turnCount = 0
    private var lastUserSpeechEndMs: Long? = null
    private var lastTurnStartMs: Long? = null

    /** Per-session aggregation; logged by [logSessionSummary] when diagnostics are enabled. */
    val session = LiveSessionStats(clockMs())

    /** Playback-side callbacks for [PcmPlayer]. */
    val playback: PlaybackMetrics = object : PlaybackMetrics {
        override fun onQueued(queueMs: Int) = update {
            it.copy(
                firstPlaybackQueuedMs = it.firstPlaybackQueuedMs ?: clockMs(),
                playbackQueuePeakMs = maxOf(it.playbackQueuePeakMs, queueMs),
            )
        }

        override fun onPlaybackHeadAdvanced() {
            val now = clockMs()
            session.onPlayback(now)
            update { if (it.firstPlaybackHeadAdvanceMs == null) it.copy(firstPlaybackHeadAdvanceMs = now) else it }
        }

        override fun onUnderruns(delta: Int) {
            if (delta > 0) update { it.copy(underrunsDelta = it.underrunsDelta + delta) }
        }

        override fun onPlaybackStopped() = onPlaybackStopped(null)

        override fun onPlaybackStopped(heardMs: Long?) {
            synchronized(this@LiveTurnTelemetry) {
                val now = clockMs()
                if (session.recordLatePlaybackStop(now, heardMs)) return
                if (current.interruptionReceivedMs != null && current.playbackStoppedMs == null) {
                    current = current.copy(playbackStoppedMs = now, heardBeforeInterruptMs = heardMs)
                }
            }
        }

        private fun update(change: (LiveTurnMetrics) -> LiveTurnMetrics) {
            synchronized(this@LiveTurnTelemetry) { current = change(current) }
        }
    }

    @Synchronized fun localSpeechStart(atMs: Long = clockMs()) {
        if (current.localSpeechStartMs == null) {
            current = current.copy(localSpeechStartMs = atMs)
        }
        // Speech that starts while Kenza is already audible is a barge-in attempt.
        if (current.firstPlaybackHeadAdvanceMs != null && current.bargeInStartMs == null && !current.interrupted) {
            current = current.copy(bargeInStartMs = atMs)
        }
        lastTurnStartMs = atMs
    }

    /**
     * Only speech that ends before Kenza becomes audible counts as the turn's end of speech;
     * later local speech (talking over her) must not distort the reply latency.
     */
    @Synchronized fun localSpeechEnd(atMs: Long = clockMs()) {
        if (current.firstPlaybackHeadAdvanceMs == null) {
            current = current.copy(localSpeechEndMs = atMs)
        }
        lastUserSpeechEndMs = atMs
    }

    @Synchronized fun currentMetrics(): LiveTurnMetrics = current

    @Synchronized fun micQueued(socketBytes: Long) {
        current = current.copy(
            lastMicPacketQueuedMs = clockMs(),
            socketQueuePeakBytes = maxOf(current.socketQueuePeakBytes, socketBytes),
        )
    }

    @Synchronized fun modelAudio() {
        if (current.firstModelPacketReceivedMs == null) {
            current = current.copy(firstModelPacketReceivedMs = clockMs())
        }
    }

    @Synchronized fun usage(total: Int?) {
        current = current.copy(totalTokenCount = total)
    }

    @Synchronized fun generationComplete() {
        current = current.copy(generationCompleteMs = clockMs())
    }

    @Synchronized fun interrupted() {
        current = current.copy(
            interrupted = true,
            interruptionReceivedMs = current.interruptionReceivedMs ?: clockMs(),
        )
    }

    @Synchronized fun complete(route: String, sessionAgeMs: Long) {
        val done = current.copy(
            turnCompleteMs = clockMs(),
            route = route,
            sessionAgeMs = sessionAgeMs,
        )
        if (enabled) Log.i("LiveTurnMetrics", LiveTurnJson.encode(done))
        session.record(done)
        current = LiveTurnMetrics(++nextId)
        turnCount++
        lastUserSpeechEndMs = null
        lastTurnStartMs = null
    }

    /**
     * Enhanced complete with conversation flow context for improved realism tracking.
     */
    @Synchronized fun completeWithFlow(completion: FlowCompletion) {
        val done = current.copy(
            turnCompleteMs = clockMs(),
            route = completion.route,
            sessionAgeMs = completion.sessionAgeMs,
        )
        
        // Create enhanced metrics for diagnostics
        val enhanced = EnhancedTurnMetrics(
            turnId = done.turnId,
            localSpeechStartMs = done.localSpeechStartMs,
            localSpeechEndMs = done.localSpeechEndMs,
            lastMicPacketQueuedMs = done.lastMicPacketQueuedMs,
            firstModelPacketReceivedMs = done.firstModelPacketReceivedMs,
            firstPlaybackQueuedMs = done.firstPlaybackQueuedMs,
            firstPlaybackHeadAdvanceMs = done.firstPlaybackHeadAdvanceMs,
            generationCompleteMs = done.generationCompleteMs,
            turnCompleteMs = done.turnCompleteMs,
            interrupted = done.interrupted,
            socketQueuePeakBytes = done.socketQueuePeakBytes,
            playbackQueuePeakMs = done.playbackQueuePeakMs,
            underrunsDelta = done.underrunsDelta,
            totalTokenCount = done.totalTokenCount,
            route = completion.route,
            networkClass = done.networkClass,
            sessionAgeMs = completion.sessionAgeMs,
            bargeInStartMs = done.bargeInStartMs,
            interruptionReceivedMs = done.interruptionReceivedMs,
            playbackStoppedMs = done.playbackStoppedMs,
            conversationPhase = completion.conversationPhase,
            turnPositionInDialog = turnCount + 1,
            isBargeInTurn = completion.isBargeInTurn,
            userSpeechDurationMs = completion.userSpeechDurationMs,
            agentSpeechDurationMs = completion.agentSpeechDurationMs,
            turnGapMs = completion.turnGapMs
        )
        
        if (enabled) {
            Log.i("LiveTurnMetrics", LiveTurnJson.encode(done))
            Log.i("EnhancedTurnMetrics", enhanced.toString())
        }
        session.record(done)
        current = LiveTurnMetrics(++nextId)
        turnCount++
        lastUserSpeechEndMs = null
        lastTurnStartMs = null
    }

    fun logSessionSummary(provider: String, timing: LiveProviderTimingSnapshot?) {
        if (enabled) Log.i("LiveSessionMetrics", session.summary(provider, timing))
    }

    /** Get the current turn count */
    fun getTurnCount(): Int = turnCount

    /** Get time since last user speech ended */
    fun getTimeSinceUserSpeechEndMs(): Long? = lastUserSpeechEndMs?.let { clockMs() - it }

    /** Get time since last turn started */
    fun getTimeSinceTurnStartMs(): Long? = lastTurnStartMs?.let { clockMs() - it }
}

/** Serializes one turn's timings; field names are fixed and carry no content. */
internal object LiveTurnJson {
    fun encode(m: LiveTurnMetrics): String = buildString {
        val fields = listOf<Pair<String, Any?>>(
            "turnId" to m.turnId,
            "localSpeechStartMs" to m.localSpeechStartMs,
            "localSpeechEndMs" to m.localSpeechEndMs,
            "lastMicPacketQueuedMs" to m.lastMicPacketQueuedMs,
            "firstModelPacketReceivedMs" to m.firstModelPacketReceivedMs,
            "firstPlaybackQueuedMs" to m.firstPlaybackQueuedMs,
            "firstPlaybackHeadAdvanceMs" to m.firstPlaybackHeadAdvanceMs,
            "generationCompleteMs" to m.generationCompleteMs,
            "turnCompleteMs" to m.turnCompleteMs,
            "interrupted" to m.interrupted,
            "socketQueuePeakBytes" to m.socketQueuePeakBytes,
            "playbackQueuePeakMs" to m.playbackQueuePeakMs,
            "underrunsDelta" to m.underrunsDelta,
            "totalTokenCount" to m.totalTokenCount,
            "route" to m.route,
            "networkClass" to m.networkClass,
            "sessionAgeMs" to m.sessionAgeMs,
            "bargeInStartMs" to m.bargeInStartMs,
            "interruptionReceivedMs" to m.interruptionReceivedMs,
            "playbackStoppedMs" to m.playbackStoppedMs,
            "heardBeforeInterruptMs" to m.heardBeforeInterruptMs,
            "speechEndToPlaybackMs" to m.speechEndToPlaybackMs(),
            "speechEndToFirstPacketMs" to m.speechEndToFirstPacketMs(),
            "bargeInToInterruptMs" to m.bargeInToInterruptMs(),
            "interruptToPlaybackStopMs" to m.interruptToPlaybackStopMs(),
        )

        append('{')
        fields.forEachIndexed { index, (name, value) ->
            if (index > 0) append(',')
            append('"').append(name).append("\":")
            appendJsonValue(value)
        }
        append('}')
    }

    private fun StringBuilder.appendJsonValue(value: Any?) {
        when {
            value == null -> append("null")
            value is Number || value is Boolean -> append(value.toString())
            else -> appendEscaped(value.toString())
        }
    }

    private fun StringBuilder.appendEscaped(value: String) {
        append('"')
        value.forEach { appendJsonChar(it) }
        append('"')
    }

    private fun StringBuilder.appendJsonChar(character: Char) {
        when (character) {
            '\\' -> append("\\\\")
            '"' -> append("\\\"")
            '\b' -> append("\\b")
            '\u000C' -> append("\\f")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> if (character.code < 0x20) {
                append("\\u")
                append(character.code.toString(16).padStart(4, '0'))
            } else {
                append(character)
            }
        }
    }
}

class TranscriptAssembler {
    private val user = StringBuilder()
    private val agent = StringBuilder()

    fun appendUser(fragment: String) = append(user, fragment)
    fun appendAgent(fragment: String) = append(agent, fragment)

    fun commit(includeAgent: Boolean = true): List<Pair<String, String>> = buildList {
        user.toString().trim().takeIf(String::isNotEmpty)?.let { add("user" to it) }
        if (includeAgent) agent.toString().trim().takeIf(String::isNotEmpty)?.let { add("agent" to it) }
        this@TranscriptAssembler.clear()
    }

    fun clear() {
        user.clear()
        agent.clear()
    }

    /** Applies a provider correction to not-yet-committed agent text. Returns true when applied. */
    fun correctAgent(original: String, corrected: String): Boolean {
        val fixed = replaceLast(agent.toString(), original, corrected) ?: return false
        agent.clear()
        agent.append(fixed)
        return true
    }

    companion object {
        /**
         * Applies a provider correction to the most recent committed agent line that contains the
         * original reply (interruptions commit the turn before the correction arrives).
         */
        fun correctCommitted(
            entries: MutableList<Pair<String, String>>,
            original: String,
            corrected: String,
        ): Boolean {
            for (index in entries.indices.reversed()) {
                val (role, text) = entries[index]
                if (role != "agent") continue
                val fixed = replaceLast(text, original, corrected) ?: continue
                if (fixed.isBlank()) entries.removeAt(index) else entries[index] = role to fixed
                return true
            }
            return false
        }

        internal fun replaceLast(text: String, original: String, corrected: String): String? {
            val needle = original.trim()
            if (needle.isEmpty()) return null
            val at = text.lastIndexOf(needle)
            if (at < 0) return null
            return (text.substring(0, at) + corrected.trim() + text.substring(at + needle.length))
                .replace(Regex("\\s+"), " ")
                .trim()
        }
    }

    private fun append(target: StringBuilder, raw: String) {
        val text = raw.trim()
        if (text.isEmpty()) return
        val existing = target.toString()
        if (existing.endsWith(text)) return
        var overlap = minOf(existing.length, text.length)
        while (overlap > 0 && !existing.endsWith(text.take(overlap))) overlap--
        target.append(text.drop(overlap))
    }
}
