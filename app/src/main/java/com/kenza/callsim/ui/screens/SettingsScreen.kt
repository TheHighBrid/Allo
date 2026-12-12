package com.kenza.callsim.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kenza.callsim.config.ProviderType
import com.kenza.callsim.config.SettingsData
import com.kenza.callsim.ui.components.IosFooterNote
import com.kenza.callsim.ui.components.IosGroupedCard
import com.kenza.callsim.ui.components.IosNavHeader
import com.kenza.callsim.ui.components.IosSectionCaption
import com.kenza.callsim.ui.theme.IOSColors

private val FEMALE_VOICES = listOf("Aoede", "Kore", "Leda", "Callirrhoe", "Sulafat", "Vindemiatrix", "Despina", "Autonoe")

/**
 * Editable copy of [SettingsData]. Keeping the draft in one holder keeps the screen's
 * sub-sections independent of each other and gives validation a single home.
 */
private class SettingsFormState(initial: SettingsData) {
    var provider by mutableStateOf(initial.provider)
    var geminiKey by mutableStateOf(initial.geminiApiKey)
    var geminiVoice by mutableStateOf(initial.geminiVoice)
    var geminiModel by mutableStateOf(initial.geminiModel)
    var agentId by mutableStateOf(initial.agentId)
    var elevenKey by mutableStateOf(initial.elevenApiKey)
    var backups by mutableStateOf(initial.elevenBackups)
    var injectMemory by mutableStateOf(initial.elevenInjectMemory)
    var dynamicVariables by mutableStateOf(initial.elevenDynamicVariables)
    var expressiveTags by mutableStateOf(initial.elevenExpressiveTags)
    var contactName by mutableStateOf(initial.contactName)
    var persona by mutableStateOf(initial.persona)
    var userCity by mutableStateOf(initial.userCity)
    var weatherKey by mutableStateOf(initial.weatherApiKey)
    var earpieceFullDuplex by mutableStateOf(initial.earpieceFullDuplex)
    var adaptiveTurns by mutableStateOf(initial.adaptiveTurns)
    var phoneColoration by mutableStateOf(initial.phoneColoration)
    var reactiveListening by mutableStateOf(initial.reactiveListening)
    var validationError by mutableStateOf<String?>(null)

    fun validate(): String? = when {
        contactName.isBlank() -> "Enter a contact name before saving."
        persona.isBlank() -> "Enter a personality prompt before saving."
        provider == ProviderType.GEMINI && geminiKey.isBlank() -> "Add a Gemini API key to use Gemini Live."
        provider == ProviderType.GEMINI && geminiModel.isBlank() -> "Enter a Gemini Live model name."
        provider == ProviderType.ELEVENLABS && agentId.isBlank() -> "Add an ElevenLabs agent ID to use ElevenLabs."
        else -> null
    }

    fun toSettingsData() = SettingsData(
        provider = provider,
        geminiApiKey = geminiKey,
        geminiVoice = geminiVoice,
        geminiModel = geminiModel,
        agentId = agentId,
        elevenApiKey = elevenKey,
        elevenBackups = backups,
        elevenInjectMemory = injectMemory,
        elevenDynamicVariables = dynamicVariables,
        elevenExpressiveTags = expressiveTags,
        contactName = contactName,
        persona = persona,
        weatherApiKey = weatherKey,
        userCity = userCity,
        earpieceFullDuplex = earpieceFullDuplex,
        adaptiveTurns = adaptiveTurns,
        phoneColoration = phoneColoration,
        reactiveListening = reactiveListening,
    )
}

@Composable
fun SettingsScreen(
    initial: SettingsData,
    voiceId: String,
    onSave: (SettingsData) -> Unit,
    onBack: () -> Unit,
    onOpenVoiceLab: () -> Unit = {},
) {
    val form = remember { SettingsFormState(initial) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(IOSColors.GroupedBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(48.dp))
        IosNavHeader(title = "Settings", onBack = onBack)

        VoiceEngineSection(form)
        Spacer(Modifier.height(16.dp))

        if (form.provider == ProviderType.GEMINI) {
            GeminiSection(form, onOpenVoiceLab)
        } else {
            ElevenLabsSection(form, voiceId)
        }

        RealismSection(form)
        IdentitySection(form)
        SaveFooter(form, onSave, onBack)
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun VoiceEngineSection(form: SettingsFormState) {
    IosSectionCaption("Voice engine")
    IosGroupedCard {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ProviderChip("Gemini · Daily", form.provider == ProviderType.GEMINI, Modifier.weight(1f)) {
                form.provider = ProviderType.GEMINI
            }
            ProviderChip("ElevenLabs · Optional", form.provider == ProviderType.ELEVENLABS, Modifier.weight(1f)) {
                form.provider = ProviderType.ELEVENLABS
            }
        }
    }
    IosFooterNote(
        if (form.provider == ProviderType.GEMINI)
            "Recommended for everyday calls: free-tier live voice, low latency, full personality, and automatic post-call memory summaries."
        else
            "Optional compatibility mode for a cloned voice. It is paid and quota-limited, so it is not the recommended daily engine.",
    )
}

@Composable
private fun GeminiSection(form: SettingsFormState, onOpenVoiceLab: () -> Unit) {
    Field(
        FieldSpec(
            label = "Gemini API key",
            value = form.geminiKey,
            onChange = { form.geminiKey = it },
            placeholder = "Get a free key at aistudio.google.com/apikey",
            help = "Required for daily live calls and automatic post-call memory summaries.",
            secret = true,
        ),
    )
    Text("Voice", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FEMALE_VOICES.take(4).forEach { voice ->
            ProviderChip(voice, form.geminiVoice == voice, Modifier.weight(1f)) { form.geminiVoice = voice }
        }
    }
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FEMALE_VOICES.drop(4).forEach { voice ->
            ProviderChip(voice, form.geminiVoice == voice, Modifier.weight(1f)) { form.geminiVoice = voice }
        }
    }
    Spacer(Modifier.height(8.dp))
    Button(
        onClick = onOpenVoiceLab,
        colors = ButtonDefaults.buttonColors(containerColor = IOSColors.Blue),
        modifier = Modifier.fillMaxWidth().height(44.dp),
    ) {
        Text("Open Voice Lab (blind A/B)", color = Color.White, fontSize = 15.sp)
    }
    Spacer(Modifier.height(8.dp))
    Field(
        FieldSpec(
            label = "Model (advanced)",
            value = form.geminiModel,
            onChange = { form.geminiModel = it },
            placeholder = "gemini-2.5-flash-native-audio-preview-09-2025",
            help = "The default model prioritizes fast turn-taking. Only change this when testing another supported Gemini Live model.",
        ),
    )
}

@Composable
private fun ElevenLabsSection(form: SettingsFormState, voiceId: String) {
    Field(
        FieldSpec(
            label = "Agent ID",
            value = form.agentId,
            onChange = { form.agentId = it },
            placeholder = "ElevenLabs Conversational AI agent id",
            help = "Only required when you deliberately choose the optional ElevenLabs engine.",
        ),
    )
    Field(
        FieldSpec(
            label = "ElevenLabs secret API key (private agents only)",
            value = form.elevenKey,
            onChange = { form.elevenKey = it },
            placeholder = "sk_...",
            help = "Leave blank for a public agent.",
            secret = true,
        ),
    )
    Field(
        FieldSpec(
            label = "Backup keys — optional failover",
            value = form.backups,
            onChange = { form.backups = it },
            placeholder = "agentId, sk_...",
            help = "Each private-agent backup needs its secret sk_ key.",
            singleLine = false,
        ),
    )
    Spacer(Modifier.height(4.dp))
    Text("Voice ID: ${voiceId.ifEmpty { "—" }}", color = IOSColors.SecondaryLabel, fontSize = 12.sp)
    Spacer(Modifier.height(8.dp))
    SettingSwitch(
        "Send persona + memory as agent variables",
        "Fills dynamic variables in the agent prompt.",
        form.dynamicVariables,
    ) { form.dynamicVariables = it }
    SettingSwitch(
        "Expressive audio tags",
        "Keep on for Eleven v4 / v3 voices. Turn off for Flash.",
        form.expressiveTags,
    ) { form.expressiveTags = it }
    SettingSwitch(
        "Replace the agent's whole prompt (advanced)",
        "Requires Security → Overrides → System prompt on that agent.",
        form.injectMemory,
    ) { form.injectMemory = it }
}

@Composable
private fun RealismSection(form: SettingsFormState) {
    IosSectionCaption("Call realism")
    SettingSwitch(
        "Earpiece full duplex (experimental)",
        "Lets you interrupt while Kenza speaks on the built-in mic. May cause echo or self-interrupts without a strong AEC path. Headset routes stay full duplex either way.",
        form.earpieceFullDuplex,
    ) { form.earpieceFullDuplex = it }

    if (form.provider == ProviderType.GEMINI) {
        SettingSwitch(
            "Adaptive turn-taking (experimental)",
            "Uses local speech activity to leave more room for thinking and serious pauses. Switch off to use Gemini server VAD.",
            form.adaptiveTurns,
        ) { form.adaptiveTurns = it }
    }
    SettingSwitch(
        "Subtle phone audio",
        "Adds gentle phone-like warmth and bandwidth shaping without background noise or extra API calls.",
        form.phoneColoration,
    ) { form.phoneColoration = it }

    SettingSwitch(
        "Same-voice listening reactions (experimental)",
        "Quiet acknowledgments from this call only, when available. Requires a headset with echo cancellation.",
        form.reactiveListening,
    ) { form.reactiveListening = it }
}

@Composable
private fun IdentitySection(form: SettingsFormState) {
    IosSectionCaption("Call identity")
    Field(
        FieldSpec(
            label = "Contact name",
            value = form.contactName,
            onChange = { form.contactName = it },
            placeholder = "Kenza",
            help = "Shown on the call screen.",
        ),
    )
    Field(
        FieldSpec(
            label = "Personality (system prompt)",
            value = form.persona,
            onChange = { form.persona = it },
            placeholder = "How she should talk",
            help = "Loaded with Kenza's encrypted memory before every call.",
        ),
    )

    IosSectionCaption("Context triggers")
    Field(
        FieldSpec(
            label = "Your city",
            value = form.userCity,
            onChange = { form.userCity = it },
            placeholder = "Ottawa",
            help = "Used for local context such as weather.",
        ),
    )
    Field(
        FieldSpec(
            label = "OpenWeatherMap API key (optional)",
            value = form.weatherKey,
            onChange = { form.weatherKey = it },
            placeholder = "Leave blank to disable weather",
            help = "No weather request is made without a key.",
            secret = true,
        ),
    )
}

@Composable
private fun SaveFooter(form: SettingsFormState, onSave: (SettingsData) -> Unit, onBack: () -> Unit) {
    Spacer(Modifier.height(24.dp))
    form.validationError?.let { error ->
        Text(error, color = IOSColors.Red, fontSize = 13.sp, modifier = Modifier.padding(bottom = 10.dp))
    }
    Button(
        onClick = {
            val error = form.validate()
            if (error != null) {
                form.validationError = error
            } else {
                form.validationError = null
                onSave(form.toSettingsData())
                onBack()
            }
        },
        colors = ButtonDefaults.buttonColors(containerColor = IOSColors.Green),
        modifier = Modifier.fillMaxWidth().height(50.dp)
    ) {
        Text("Save", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ProviderChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) IOSColors.Green else IOSColors.SecondaryBackground)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

private data class FieldSpec(
    val label: String,
    val value: String,
    val onChange: (String) -> Unit,
    val placeholder: String = "",
    val help: String = "",
    val singleLine: Boolean = true,
    val secret: Boolean = false,
)

@Composable
private fun Field(spec: FieldSpec) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(spec.label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = spec.value,
            onValueChange = spec.onChange,
            placeholder = { Text(spec.placeholder, color = IOSColors.SecondaryLabel.copy(alpha = 0.6f)) },
            singleLine = spec.singleLine,
            minLines = if (spec.singleLine) 1 else 3,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (spec.secret) KeyboardType.Password else KeyboardType.Ascii,
            ),
            visualTransformation = if (spec.secret) PasswordVisualTransformation() else VisualTransformation.None,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = IOSColors.Blue,
                unfocusedBorderColor = IOSColors.Separator,
                focusedContainerColor = IOSColors.SecondaryBackground,
                unfocusedContainerColor = IOSColors.SecondaryBackground,
                cursorColor = IOSColors.Blue,
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(4.dp))
        Text(spec.help, color = IOSColors.SecondaryLabel, fontSize = 12.sp)
    }
}

@Composable
private fun SettingSwitch(title: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 15.sp)
            Text(detail, color = IOSColors.SecondaryLabel, fontSize = 12.sp)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
