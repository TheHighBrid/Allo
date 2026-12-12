package com.kenza.callsim.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Developer-facing blind A/B lab for Gemini Live voices.
 *
 * Voice names are hidden until the user rates a pair, so preference is driven by
 * how Kenza actually sounds rather than marketing labels.
 */
data class VoiceLabCandidate(
    val id: String,
    val displayWhenRevealed: String,
)

data class VoiceLabRating(
    val voiceId: String,
    val naturalness: Int,
    val latencyFeel: Int,
    val likeKenza: Int,
)

val DefaultGeminiVoiceCandidates = listOf(
    VoiceLabCandidate("Kore", "Kore"),
    VoiceLabCandidate("Aoede", "Aoede"),
    VoiceLabCandidate("Charon", "Charon"),
    VoiceLabCandidate("Fenrir", "Fenrir"),
    VoiceLabCandidate("Puck", "Puck"),
)

@Composable
fun VoiceLabScreen(
    currentVoiceId: String,
    candidates: List<VoiceLabCandidate> = DefaultGeminiVoiceCandidates,
    onApplyVoice: (String) -> Unit,
    onClose: () -> Unit,
    onSaveRating: (VoiceLabRating) -> Unit = {},
) {
    val form = remember { VoiceLabFormState() }
    val candidate = candidates.getOrNull(form.index % candidates.size.coerceAtLeast(1))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        VoiceLabIntro(currentVoiceId, candidate, form.index, candidates.size, form.revealed)
        RatingRow("Naturalness", form.naturalness) { form.naturalness = it }
        RatingRow("Latency / turn-taking", form.latencyFeel) { form.latencyFeel = it }
        RatingRow("Sounds like Kenza", form.likeKenza) { form.likeKenza = it }
        VoiceLabSampleControls(
            revealed = form.revealed,
            onToggleReveal = { form.revealed = !form.revealed },
            onNextSample = { form.nextSample(candidates.size) },
        )
        VoiceLabActions(
            candidate = candidate,
            form = form,
            onApplyVoice = onApplyVoice,
            onClose = onClose,
            onSaveRating = onSaveRating,
        )
    }
}

/** Mutable rating and sample-selection state for the blind voice comparison. */
private class VoiceLabFormState {
    var index by mutableIntStateOf(0)
    var revealed by mutableStateOf(false)
    var naturalness by mutableFloatStateOf(3f)
    var latencyFeel by mutableFloatStateOf(3f)
    var likeKenza by mutableFloatStateOf(3f)

    fun nextSample(candidateCount: Int) {
        index = (index + 1) % candidateCount.coerceAtLeast(1)
        revealed = false
        naturalness = 3f
        latencyFeel = 3f
        likeKenza = 3f
    }
}

@Composable
private fun VoiceLabIntro(
    currentVoiceId: String,
    candidate: VoiceLabCandidate?,
    index: Int,
    total: Int,
    revealed: Boolean,
) {
    Text("Kenza Voice Lab", style = MaterialTheme.typography.headlineSmall)
    Text(
        "Blind A/B: rate naturalness, turn-taking, and how much the sample sounds like Kenza. " +
            "Names stay hidden until you reveal them.",
        style = MaterialTheme.typography.bodyMedium,
    )
    Text("Active voice in Settings: $currentVoiceId", style = MaterialTheme.typography.bodySmall)

    Spacer(Modifier.height(8.dp))
    Text(
        if (revealed) "Voice: ${candidate?.displayWhenRevealed ?: "—"}"
        else "Sample ${index + 1} of $total (name hidden)",
        style = MaterialTheme.typography.titleMedium,
    )
}

@Composable
private fun VoiceLabSampleControls(
    revealed: Boolean,
    onToggleReveal: () -> Unit,
    onNextSample: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = onToggleReveal) {
            Text(if (revealed) "Hide name" else "Reveal name")
        }
        OutlinedButton(onClick = onNextSample) { Text("Next sample") }
    }
}

@Composable
private fun VoiceLabActions(
    candidate: VoiceLabCandidate?,
    form: VoiceLabFormState,
    onApplyVoice: (String) -> Unit,
    onClose: () -> Unit,
    onSaveRating: (VoiceLabRating) -> Unit,
) {
    Button(
        onClick = {
            candidate?.id?.let { id ->
                onSaveRating(
                    VoiceLabRating(
                        voiceId = id,
                        naturalness = form.naturalness.toInt(),
                        latencyFeel = form.latencyFeel.toInt(),
                        likeKenza = form.likeKenza.toInt(),
                    ),
                )
            }
        },
        modifier = Modifier.fillMaxWidth(),
    ) { Text("Save rating") }

    Button(
        onClick = { candidate?.id?.let(onApplyVoice) },
        modifier = Modifier.fillMaxWidth(),
        enabled = candidate != null,
    ) { Text("Apply this voice in Settings") }

    OutlinedButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
        Text("Close")
    }
}

@Composable
private fun RatingRow(label: String, value: Float, onChange: (Float) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("$label: ${value.toInt()}/5", style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 1f..5f,
            steps = 3,
        )
    }
}
