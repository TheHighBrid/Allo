package com.kenza.callsim.voice

private const val UNKNOWN_VALUE = "unknown"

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
