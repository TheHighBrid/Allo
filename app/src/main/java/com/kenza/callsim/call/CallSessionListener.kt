package com.kenza.callsim.call

import androidx.lifecycle.viewModelScope
import com.kenza.callsim.config.ProviderType
import com.kenza.callsim.voice.FlowCompletion
import com.kenza.callsim.voice.LocalSpeechEnergyTracker
import com.kenza.callsim.voice.MicRecorder
import com.kenza.callsim.voice.PcmPlayer
import com.kenza.callsim.voice.ReactiveListening
import com.kenza.callsim.voice.TranscriptAssembler
import com.kenza.callsim.voice.VoiceProvider
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Forwards [VoiceProvider] callbacks to [CallViewModel].
 *
 * Extracted from the view model so provider wiring and call orchestration stay separately
 * reviewable. The view model keeps ownership of every piece of call state; this adapter only
 * translates provider events into the existing handlers.
 */
// Provider callbacks are one fixed contract implemented by every voice engine.
@Suppress("TooManyFunctions")
internal class CallSessionListener(
    private val vm: CallViewModel,
    private val sessionEpoch: Long,
) : VoiceProvider.Listener {
    override fun onConnected() {
        with(vm) {
            _state.update { if (it.phase == CallPhase.ACTIVE) it.copy(reconnecting = true) else it.copy(phase = CallPhase.CONNECTING) }
        }
    }
    override fun onReconnecting(atRisk: Boolean) {
        with(vm) {
            player?.cancelReaction()
            if (atRisk) {
                player?.discardPendingPlayback()
                transcript += transcriptAssembler.commit(includeAgent = false)
                conversationRepair.onInterrupted()
                reactions?.complete(interrupted = true)
                agentSpeakingTurn = false
                mic?.agentSpeaking = false
            }
            _state.update { it.copy(reconnecting = true, activity = AgentActivity.LISTENING) }
        }
    }
    override fun onReady(outputSampleRate: Int) {
        with(vm) {
            if (sessionEpoch != voiceSessionEpoch || userEnded) return
            // A successful fresh-session recovery starts a new consecutive-failure window.
            reconnectBudget.reset()
            if (player == null) {
                reactions = if (config.reactiveListening) ReactiveListening(outputSampleRate) else null
                player = PcmPlayer(outputSampleRate, telemetry.playback, config.phoneColoration).also { it.start() }
            }
            if (mic == null) {
                speechEnergy.reset()
                mic = MicRecorder(
                    onChunk = { chunk ->
                        val event = speechEnergy.onPcm(chunk)
                        when (event) {
                            LocalSpeechEnergyTracker.Event.START -> {
                                client?.onUserSpeechActivity(true)
                                telemetry.localSpeechStart()
                                conversationFlow.onUserSpeechStart()
                                lastUserSpeechStartMs = System.currentTimeMillis()
                                reactions?.speechStarted(lastUserSpeechStartMs)
                                userSpeechEndedMs = 0L
                            }
                            LocalSpeechEnergyTracker.Event.END -> {
                                userSpeechEndedMs = speechEnergy.lastVoicedMs() ?: System.currentTimeMillis()
                                client?.onUserSpeechActivity(false)
                                telemetry.localSpeechEnd(userSpeechEndedMs)
                                conversationFlow.onUserSpeechEnd()
                            }
                            null -> Unit
                        }
                        client?.sendAudio(chunk)
                        if (event == LocalSpeechEnergyTracker.Event.END) {
                            player?.cancelReaction()
                            maybeClientEndpoint()
                        }
                        maybeListeningReaction()
                    },
                    onError = { msg -> viewModelScope.launch {
                        if (sessionEpoch == voiceSessionEpoch) handleDisconnect("Microphone: $msg", fatal = true)
                    } },
                    onStreaming = { _state.update { it.copy(micStreaming = true) } }
                ).also {
                    it.speakerphoneOn = _state.value.isSpeakerOn
                    it.muted = _state.value.isMuted
                    it.start()
                }
            }
            if (_state.value.phase != CallPhase.ACTIVE) onSessionActive(demo = false)
            _state.update { it.copy(reconnecting = false) }
            if (config.provider == ProviderType.GEMINI && !initiativeOpeningSent && !openingHeardThisCall) {
                initiativeOpeningSent = true
                client?.sendText("[[DIRECTOR: The call just connected. ${KenzaDynamicVariables.describe(callDirection())} Give only a short natural greeting, then listen.]]")
            }
        }
    }
    override fun onAgentAudio(pcm: ByteArray) {
        with(vm) {
            sessionAgentAudioHeard = true
            openingHeardThisCall = true
            mic?.agentSpeaking = true
            telemetry.modelAudio()
            reactions?.agentAudio(pcm)
            player?.enqueue(pcm)
            markSpeaking()
            
            // Track agent speech start
            if (!agentSpeakingTurn) {
                agentSpeakingTurn = true
                conversationFlow.onAgentSpeechStart()
                lastAgentSpeechStartMs = System.currentTimeMillis()
            }
        }
    }
    override fun onUserText(text: String) {
        with(vm) {
            hadUserInteraction = true
            openingHeardThisCall = true
            silenceRepairJob?.cancel(); silenceRepairJob = null
            transcriptAssembler.appendUser(text)
            reactions?.userText(text)
            conversationRepair.onUserText(text)
            // Do not inject an extra generation while native audio is answering.
            director.onUserText(text)
            conversationRepair.consumeInterruptionKind()?.let(director::onInterruptionClassified)
            _state.update { it.copy(lastUserText = text, activity = AgentActivity.THINKING) }
            
            // Input transcription may be partial; only local voice activity ends speech.
        }
    }
    override fun onAgentText(text: String) {
        with(vm) {
            reactions?.agentText(text)
            conversationRepair.onAgentText(text)
            transcriptAssembler.appendAgent(text)
            _state.update { it.copy(lastAgentText = text) }
            
            // Audio, not transcription, marks the start of the audible agent turn.
        }
    }
    override fun onAgentTextCorrected(original: String, corrected: String) {
        with(vm) {
            if (!transcriptAssembler.correctAgent(original, corrected)) {
                TranscriptAssembler.correctCommitted(transcript, original, corrected)
            }
            _state.update {
                if (it.lastAgentText.trim() == original.trim()) it.copy(lastAgentText = corrected) else it
            }
        }
    }
    override fun onInterrupted() {
        with(vm) {
            telemetry.interrupted()
            reactions?.complete(interrupted = true)
            player?.flush()
            interruptedTurn = true
            agentSpeakingTurn = false
            mic?.agentSpeaking = false
            speakingResetJob?.cancel()
            director.onInterrupted()
            conversationFlow.onInterrupted()
            conversationFlow.onAgentSpeechEnd()
            silenceRepairJob?.cancel(); silenceRepairJob = null
            // Gemini output transcription is generated text, not proof every word was played.
            transcript += transcriptAssembler.commit(includeAgent = config.provider != ProviderType.GEMINI)
            conversationRepair.onInterrupted()
            _state.update { it.copy(activity = AgentActivity.LISTENING) }
        }
    }
    override fun onUsage(total: Int?, prompt: Int?, response: Int?) = with(vm) { telemetry.usage(total) }
    override fun onMicPacketQueued(socketQueueBytes: Long) = with(vm) { telemetry.micQueued(socketQueueBytes) }
    override fun onGenerationComplete() = with(vm) { telemetry.generationComplete() }
    override fun onTurnComplete() {
        with(vm) {
            player?.markTurnBoundary()
            reactions?.complete(interruptedTurn)
            transcript += transcriptAssembler.commit(includeAgent = !(interruptedTurn && config.provider == ProviderType.GEMINI))
            conversationRepair.onAgentTurnComplete(System.currentTimeMillis())
            val flowBeforeCompletion = conversationFlow.getFlowSnapshot()
            val bargeIn = interruptedTurn || flowBeforeCompletion.bargeInDetected
            conversationFlow.onAgentSpeechEnd()
            conversationFlow.onTurnComplete()
            
            val route = if (_state.value.isSpeakerOn) "speakerphone" else "earpiece_or_headset"
            val sessionAgeMs = (System.currentTimeMillis() - callStartedAt).coerceAtLeast(0)
            val userSpeechDuration = if (lastUserSpeechStartMs > 0L && userSpeechEndedMs >= lastUserSpeechStartMs) {
                userSpeechEndedMs - lastUserSpeechStartMs
            } else null
            val agentSpeechDuration = if (lastAgentSpeechStartMs > 0L) {
                System.currentTimeMillis() - lastAgentSpeechStartMs
            } else null
            
            telemetry.completeWithFlow(
                FlowCompletion(
                    route = route,
                    sessionAgeMs = sessionAgeMs,
                    conversationPhase = flowBeforeCompletion.phase.name,
                    isBargeInTurn = bargeIn,
                    userSpeechDurationMs = userSpeechDuration,
                    agentSpeechDurationMs = agentSpeechDuration,
                    turnGapMs = if (userSpeechEndedMs > 0L && lastAgentSpeechStartMs >= userSpeechEndedMs) {
                        lastAgentSpeechStartMs - userSpeechEndedMs
                    } else null,
                ),
            )
            
            director.onTurnComplete(sessionAgeMs, userSpeechDuration, agentSpeechDuration)
            agentSpeakingTurn = false
            interruptedTurn = false
            userSpeechEndedMs = 0L
            lastUserSpeechStartMs = 0L
            lastAgentSpeechStartMs = 0L
        }
    }
    override fun onClosed(reason: String, fatal: Boolean) {
        with(vm) {
            viewModelScope.launch {
                if (sessionEpoch == voiceSessionEpoch) handleDisconnect("Disconnected: $reason", fatal)
            }
        }
    }
}
