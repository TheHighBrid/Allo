package com.kenza.callsim.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kenza.callsim.config.ConfigRepository
import com.kenza.callsim.memory.ContextRequest
import com.kenza.callsim.memory.KenzaContext
import com.kenza.callsim.memory.KenzaContextAssembler
import com.kenza.callsim.memory.MemoryItem
import com.kenza.callsim.memory.MemoryPolicy
import com.kenza.callsim.memory.MemoryStore
import com.kenza.callsim.script.DemoScriptGenerator
import com.kenza.callsim.script.GeminiScriptGenerator
import com.kenza.callsim.script.IntensityLevel
import com.kenza.callsim.script.ScriptGeneration
import com.kenza.callsim.script.ScriptGenerationSource
import com.kenza.callsim.script.ScriptGenerationUiState
import com.kenza.callsim.script.ScriptMode
import com.kenza.callsim.script.ScriptRequest
import com.kenza.callsim.script.ScriptRequestValidator
import com.kenza.callsim.script.ScriptStudioDraft
import com.kenza.callsim.script.ScriptStudioDraftStore
import com.kenza.callsim.script.ScriptStudioEditorState
import com.kenza.callsim.script.ScriptTextExport
import com.kenza.callsim.ui.theme.IOSColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Editable Script Studio workspace with structured request controls and local draft persistence. */
/** Editable Script Studio workspace with structured request controls and local draft persistence. */
@Composable
fun ScriptStudioScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val draftStore = remember { ScriptStudioDraftStore(context) }
    val configRepository = remember { ConfigRepository(context) }
    val memoryStore = remember { MemoryStore(context) }
    val restoredDraft = remember(draftStore) { draftStore.load() }
    val availableMemories = remember(memoryStore) {
        val now = System.currentTimeMillis()
        memoryStore.snapshot().items
            .sortedByDescending { MemoryPolicy.score(it, now) }
            .take(24)
    }
    val form = remember { ScriptStudioFormState(restoredDraft) }
    val scope = rememberCoroutineScope()
    val generator = remember(form) {
        ScriptGenerationRunner(form, memoryStore, configRepository, scope)
    }

    val draft = form.toDraft()
    LaunchedEffect(draft) { draft?.let(draftStore::save) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(IOSColors.GroupedBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        ScriptStudioHeader(onBack)
        CallSetupSection(form)
        Spacer(Modifier.height(16.dp))
        ToneAndContinuitySection(form, availableMemories)
        Spacer(Modifier.height(16.dp))
        GenerateSection(form) { generator.start(it) }
        Spacer(Modifier.height(16.dp))
        EditableScriptSection(form)
        Spacer(Modifier.height(16.dp))
        SyntheticVoiceReminder()
        Spacer(Modifier.height(28.dp))
    }
}

/** Request controls, editable output and generation status for one editing session. */
private class ScriptStudioFormState(restored: ScriptStudioDraft?) {
    var requestedMinutesText by mutableStateOf(restored?.requestedMinutes?.toString() ?: "10")
    var mode by mutableStateOf(restored?.mode ?: ScriptMode.CASUAL_DAILY)
    var language by mutableStateOf(restored?.language ?: "English")
    var callReason by mutableStateOf(restored?.callReason.orEmpty())
    var mood by mutableStateOf(restored?.mood.orEmpty())
    var topicsText by mutableStateOf(restored?.topicsText.orEmpty())
    var selectedMemoryIds by mutableStateOf(restored?.selectedMemoryIds?.toSet().orEmpty())
    var affection by mutableStateOf(restored?.affection ?: IntensityLevel.MODERATE)
    var humor by mutableStateOf(restored?.humor ?: IntensityLevel.MODERATE)
    var flirtation by mutableStateOf(restored?.flirtation ?: IntensityLevel.LOW)
    var boundariesText by mutableStateOf(restored?.boundariesText.orEmpty())
    var endingStyle by mutableStateOf(restored?.endingStyle.orEmpty())
    var scriptText by mutableStateOf(restored?.scriptText.orEmpty())
    var generatedTitle by mutableStateOf(restored?.generatedTitle)
    var memoryIdsUsed by mutableStateOf(restored?.memoryIdsUsed.orEmpty())
    var errorMessage by mutableStateOf<String?>(null)
    var generationState by mutableStateOf(ScriptGenerationUiState.idle())
    var generationJob by mutableStateOf<Job?>(null)

    val isGenerating: Boolean get() = generationState.isGenerating

    fun editor(): ScriptStudioEditorState = ScriptStudioEditorState(
        requestedMinutes = requestedMinutesText.toIntOrNull() ?: 0,
        mode = mode,
        language = language,
        callReason = callReason,
        mood = mood,
        topicsText = topicsText,
        selectedMemoryIds = selectedMemoryIds.toList(),
        affection = affection,
        humor = humor,
        flirtation = flirtation,
        boundariesText = boundariesText,
        endingStyle = endingStyle,
        scriptText = scriptText,
    )

    /** Null while the duration field is not yet a number, matching the saved-draft contract. */
    fun toDraft(): ScriptStudioDraft? = requestedMinutesText.toIntOrNull()?.let { minutes ->
        ScriptStudioDraft(
            requestedMinutes = minutes,
            mode = mode,
            language = language,
            callReason = callReason,
            mood = mood,
            topicsText = topicsText,
            selectedMemoryIds = selectedMemoryIds.toList(),
            affection = affection,
            humor = humor,
            flirtation = flirtation,
            boundariesText = boundariesText,
            endingStyle = endingStyle,
            scriptText = scriptText,
            generatedTitle = generatedTitle,
            memoryIdsUsed = memoryIdsUsed,
        )
    }

    fun toggleMemory(memoryId: String) {
        selectedMemoryIds = if (memoryId in selectedMemoryIds) {
            selectedMemoryIds - memoryId
        } else {
            selectedMemoryIds + memoryId
        }
    }

    fun applyGenerated(generated: ScriptGeneration) {
        generatedTitle = generated.title
        scriptText = generated.ttsText
        memoryIdsUsed = generated.memoryIdsUsed
    }
}

/** Validates one request, assembles shared context and reports the result back into the form. */
private class ScriptGenerationRunner(
    private val form: ScriptStudioFormState,
    private val memoryStore: MemoryStore,
    private val configRepository: ConfigRepository,
    private val scope: CoroutineScope,
) {
    fun start(source: ScriptGenerationSource) {
        val request = form.editor().toRequest()
        val validation = ScriptRequestValidator.validate(request)
        if (!validation.isValid) {
            form.errorMessage = validation.errors.first()
            return
        }
        form.generationJob = scope.launch {
            form.generationState = form.generationState.start(source)
            form.errorMessage = null
            try {
                val sharedContext = KenzaContextAssembler.assemble(
                    store = memoryStore,
                    request = ContextRequest(
                        personaName = configRepository.contactName,
                        now = System.currentTimeMillis(),
                        queryText = request.memoryQueryText(),
                        selectedMemoryIds = request.selectedMemoryIds.toSet(),
                    ),
                )
                generate(source, request, sharedContext)
                    .onSuccess(form::applyGenerated)
                    .onFailure { error ->
                        form.errorMessage = error.message ?: "Could not create the script."
                    }
            } catch (_: CancellationException) {
                form.errorMessage = "Generation cancelled. Your draft is safe."
            } finally {
                form.generationState = form.generationState.finish()
                form.generationJob = null
            }
        }
    }

    private suspend fun generate(
        source: ScriptGenerationSource,
        request: ScriptRequest,
        sharedContext: KenzaContext,
    ): Result<ScriptGeneration> = when (source) {
        ScriptGenerationSource.DEMO -> DemoScriptGenerator().generate(request, sharedContext)
        ScriptGenerationSource.GEMINI -> GeminiScriptGenerator(
            apiKey = configRepository.geminiApiKey,
        ).generate(request, sharedContext)
    }
}

@Composable
private fun ScriptStudioHeader(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        TextButton(onClick = onBack) { Text("Back") }
        Text(
            text = "Script Studio",
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 12.dp),
        )
        Spacer(Modifier.height(1.dp))
    }
    Text(
        text = "Create Kenza's audible side of a call, then refine every line before sharing or rendering.",
        color = IOSColors.SecondaryLabel,
        style = MaterialTheme.typography.bodyMedium,
    )
    Text(
        text = "Drafts and structured request controls save automatically on this device.",
        color = IOSColors.TertiaryLabel,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(top = 4.dp),
    )
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun CallSetupSection(form: ScriptStudioFormState) {
    StudioSection(title = "Call setup") {
        OutlinedTextField(
            value = form.requestedMinutesText,
            onValueChange = { form.requestedMinutesText = it.filter(Char::isDigit) },
            label = { Text("Duration in minutes") },
            supportingText = { Text("Choose between 10 and 45 minutes.") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        Text("Call mode", color = Color.White, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ScriptMode.entries.forEach { candidate ->
                FilterChip(
                    selected = candidate == form.mode,
                    onClick = { form.mode = candidate },
                    label = { Text(candidate.displayName()) },
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = form.language,
            onValueChange = { form.language = it },
            label = { Text("Language") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = form.callReason,
            onValueChange = { form.callReason = it },
            label = {
                Text(
                    if (form.mode == ScriptMode.CUSTOM) "Scenario or call reason (required)"
                    else "Scenario or call reason (optional)",
                )
            },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ToneAndContinuitySection(form: ScriptStudioFormState, memories: List<MemoryItem>) {
    StudioSection(title = "Tone and continuity") {
        OutlinedTextField(
            value = form.mood,
            onValueChange = { form.mood = it },
            label = { Text("Mood") },
            placeholder = { Text("Playful, tired, affectionate, serious...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = form.topicsText,
            onValueChange = { form.topicsText = it },
            label = { Text("Topics") },
            supportingText = { Text("Separate topics with commas or new lines.") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        IntensityPicker("Affection", form.affection) { form.affection = it }
        IntensityPicker("Humor", form.humor) { form.humor = it }
        IntensityPicker("Flirtation", form.flirtation) { form.flirtation = it }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = form.boundariesText,
            onValueChange = { form.boundariesText = it },
            label = { Text("Boundaries") },
            supportingText = { Text("One boundary per line or separated by commas.") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = form.endingStyle,
            onValueChange = { form.endingStyle = it },
            label = { Text("Ending style") },
            placeholder = { Text("Soft goodnight, rushed goodbye, playful callback...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        MemorySelectionList(form, memories)
    }
}

@Composable
private fun MemorySelectionList(form: ScriptStudioFormState, memories: List<MemoryItem>) {
    Spacer(Modifier.height(14.dp))
    Text("Selected memories", color = Color.White, fontWeight = FontWeight.SemiBold)
    Text(
        "Explicit selections are always included. Other memories are retrieved only when relevant to the request.",
        color = IOSColors.SecondaryLabel,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(top = 3.dp, bottom = 6.dp),
    )
    if (memories.isEmpty()) {
        Text("No durable memories are available yet.", color = IOSColors.TertiaryLabel, fontSize = 12.sp)
        return
    }
    memories.forEach { memory ->
        MemorySelectionChip(
            memory = memory,
            selected = memory.id in form.selectedMemoryIds,
            onToggle = { form.toggleMemory(memory.id) },
        )
    }
}

@Composable
private fun GenerateSection(form: ScriptStudioFormState, onGenerate: (ScriptGenerationSource) -> Unit) {
    StudioSection(title = "Generate") {
        Button(
            onClick = { onGenerate(ScriptGenerationSource.DEMO) },
            enabled = !form.isGenerating,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (form.generationState.activeSource == ScriptGenerationSource.DEMO) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.dp,
                    modifier = Modifier.height(18.dp),
                )
            }
            Text(form.generationState.demoButtonLabel, modifier = Modifier.padding(start = 6.dp))
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { onGenerate(ScriptGenerationSource.GEMINI) },
            enabled = !form.isGenerating,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (form.generationState.activeSource == ScriptGenerationSource.GEMINI) {
                CircularProgressIndicator(
                    color = IOSColors.Label,
                    strokeWidth = 2.dp,
                    modifier = Modifier.height(18.dp),
                )
            }
            Text(form.generationState.geminiButtonLabel, modifier = Modifier.padding(start = 6.dp))
        }
        if (form.isGenerating) {
            TextButton(
                onClick = { form.generationJob?.cancel() },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Cancel generation") }
        }
        Text(
            text = "Uses the Gemini key configured in Settings. The key is never saved in the draft.",
            color = IOSColors.TertiaryLabel,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 6.dp),
        )
        form.errorMessage?.let { message ->
            Text(
                text = message,
                color = Color(0xFFFF6961),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun EditableScriptSection(form: ScriptStudioFormState) {
    val editor = form.editor()
    StudioSection(title = form.generatedTitle ?: "Editable script") {
        Text(
            text = if (form.scriptText.isBlank()) {
                "Create a no-network demo to begin editing. You can replace all text once it appears."
            } else {
                "Generated output - edit freely. Duration and warnings update as you type."
            },
            color = IOSColors.SecondaryLabel,
            style = MaterialTheme.typography.bodySmall,
        )
        if (form.memoryIdsUsed.isNotEmpty()) {
            val suffix = if (form.memoryIdsUsed.size == 1) "" else "s"
            Text(
                text = "Continuity context used ${form.memoryIdsUsed.size} durable memory item$suffix.",
                color = IOSColors.Green,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = form.scriptText,
            onValueChange = { form.scriptText = it },
            label = { Text("Kenza's audible side") },
            placeholder = { Text("Your editable script will appear here.") },
            minLines = 12,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Estimated Kenza speaking time: ${editor.duration.speechSeconds.asClock()} · " +
                "total call time: ${editor.duration.totalSeconds.asClock()}",
            color = Color.White,
            style = MaterialTheme.typography.bodySmall,
        )
        editor.warnings.forEach { warning ->
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Review: ${warning.message}",
                color = Color(0xFFFFC107),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        if (form.scriptText.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            ScriptExportRow(form)
        }
    }
}

@Composable
private fun ScriptExportRow(form: ScriptStudioFormState) {
    val context = LocalContext.current
    val clipboard = remember(context) {
        context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = {
                val cleanText = ScriptTextExport.clean(form.scriptText)
                if (cleanText.isBlank()) {
                    form.errorMessage = "There is no spoken text to copy."
                } else {
                    clipboard.setPrimaryClip(ClipData.newPlainText("Kenza script", cleanText))
                }
            },
            modifier = Modifier.weight(1f),
        ) { Text("Copy clean text") }
        OutlinedButton(
            onClick = {
                val cleanText = ScriptTextExport.clean(form.scriptText)
                if (cleanText.isBlank()) {
                    form.errorMessage = "There is no spoken text to export."
                } else {
                    val shareIntent = Intent(Intent.ACTION_SEND)
                        .setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, cleanText)
                    context.startActivity(Intent.createChooser(shareIntent, "Export Script Studio text"))
                }
            },
            modifier = Modifier.weight(1f),
        ) { Text("Export text") }
    }
}

@Composable
private fun SyntheticVoiceReminder() {
    Card(
        colors = CardDefaults.cardColors(containerColor = IOSColors.SecondaryBackground),
        shape = RoundedCornerShape(16.dp),
    ) {
        Text(
            text = "Synthetic voice reminder: only use a real person's voice or identity with their " +
                "clear, informed consent. This editor does not render or share audio.",
            color = IOSColors.SecondaryLabel,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(14.dp),
        )
    }
}
