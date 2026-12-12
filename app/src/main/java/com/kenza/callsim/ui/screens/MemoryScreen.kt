package com.kenza.callsim.ui.screens


import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kenza.callsim.memory.CallSummary
import com.kenza.callsim.memory.MemoryItem
import com.kenza.callsim.memory.MemoryKind
import com.kenza.callsim.memory.MemoryOwner
import com.kenza.callsim.memory.MemoryPolicy
import com.kenza.callsim.memory.MemoryStore
import com.kenza.callsim.memory.PersonalityProfiles
import com.kenza.callsim.ui.components.IosFooterNote
import com.kenza.callsim.ui.components.IosNavHeader
import com.kenza.callsim.ui.components.IosSectionCaption
import com.kenza.callsim.ui.theme.IOSColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val DELETE_LABEL = "Delete"

/** Reviewable and editable private memory, stored encrypted on this device. */
private class MemoryFormState(initial: PersonalityProfiles) {
    var kenzaProfile by mutableStateOf(initial.kenzaProfile)
    var listenerProfile by mutableStateOf(initial.listenerProfile)
    var relationshipProfile by mutableStateOf(initial.relationshipProfile)
    var ambitions by mutableStateOf(initial.ambitionsAndGoals)
    var boundaries by mutableStateOf(initial.boundariesAndContext)
    var newMemory by mutableStateOf("")
    var newOwner by mutableStateOf(MemoryOwner.USER)
    var newKind by mutableStateOf(MemoryKind.FACT)
    var showClearConfirm by mutableStateOf(false)
    var correctingMemory by mutableStateOf<MemoryItem?>(null)
    var correctionText by mutableStateOf("")

    fun toProfiles() = PersonalityProfiles(
        kenzaProfile = kenzaProfile,
        listenerProfile = listenerProfile,
        relationshipProfile = relationshipProfile,
        ambitionsAndGoals = ambitions,
        boundariesAndContext = boundaries,
    )

    fun clearProfiles() {
        kenzaProfile = ""
        listenerProfile = ""
        relationshipProfile = ""
        ambitions = ""
        boundaries = ""
    }
}

/** Reviewable and editable private memory, stored encrypted on this device. */
@Composable
fun MemoryScreen(onBack: (() -> Unit)? = null) {
    val context = LocalContext.current
    val store = remember { MemoryStore(context) }
    var refreshKey by remember { mutableIntStateOf(0) }
    val snapshot = remember(refreshKey) { store.snapshot() }
    val form = remember { MemoryFormState(snapshot.profiles) }
    fun refresh() { refreshKey++ }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(IOSColors.GroupedBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(48.dp))
        IosNavHeader(title = "Memory", onBack = onBack)
        IosFooterNote("Encrypted on this device. Raw call transcripts are not kept.")

        ProfileSection(form) {
            store.saveProfiles(form.toProfiles())
            refresh()
        }
        AddMemorySection(form) {
            if (store.addManualMemory(form.newMemory, form.newOwner, form.newKind) != null) {
                form.newMemory = ""
                refresh()
            }
        }
        RecentCallsSection(
            calls = snapshot.calls,
            onDelete = { call -> store.deleteCall(call.id); refresh() },
            onApprove = { call, candidate ->
                if (store.approveCandidateMemory(call.id, candidate.id)) refresh()
            },
            onReject = { call, candidate ->
                if (store.rejectCandidateMemory(call.id, candidate.id)) refresh()
            },
        )
        DurableMemoriesSection(
            items = snapshot.items,
            onCorrect = { item ->
                form.correctingMemory = item
                form.correctionText = item.text
            },
            onPin = { item -> store.togglePinned(item.id); refresh() },
            onDone = { item -> store.toggleDone(item.id); refresh() },
            onDelete = { item -> store.deleteMemory(item.id); refresh() },
        )
        DangerZone { form.showClearConfirm = true }
    }

    CorrectionDialog(form, onSave = { item ->
        if (store.correctMemory(item.id, form.correctionText)) refresh()
    })
    ClearMemoryDialog(form, onDeleteAll = {
        store.clearAll()
        form.clearProfiles()
        refresh()
    })
}

@Composable
private fun ProfileSection(form: MemoryFormState, onSave: () -> Unit) {
    IosSectionCaption("Personality and relationship")
    IosFooterNote(
        "These stable profiles are loaded automatically before every outgoing, incoming, or scheduled call.",
    )
    ProfileField("About Kenza", form.kenzaProfile, { form.kenzaProfile = it },
        "Personality, background, habits, communication style")
    ProfileField("About Mohamed", form.listenerProfile, { form.listenerProfile = it },
        "Work, interests, preferences, current priorities")
    ProfileField("Relationship and shared history", form.relationshipProfile, { form.relationshipProfile = it },
        "Important history, rituals, inside jokes, meaningful dates")
    ProfileField("Kenza's ambitions and future goals", form.ambitions, { form.ambitions = it },
        "Career, family, personal growth, travel, long-term plans")
    ProfileField("Boundaries and important context", form.boundaries, { form.boundaries = it },
        "Consent, sensitive topics, facts that must not be invented")
    Button(
        onClick = onSave,
        colors = ButtonDefaults.buttonColors(containerColor = IOSColors.Green),
        modifier = Modifier.fillMaxWidth().height(48.dp),
    ) {
        Text("Save profiles", color = Color.White, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AddMemorySection(form: MemoryFormState, onAdd: () -> Unit) {
    Spacer(Modifier.height(30.dp))
    IosSectionCaption("Add an important memory")
    OutlinedTextField(
        value = form.newMemory,
        onValueChange = { form.newMemory = it },
        placeholder = { Text("Something Kenza should remember", color = IOSColors.SecondaryLabel) },
        minLines = 2,
        colors = memoryFieldColors(),
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(8.dp))
    Text("Belongs to", color = IOSColors.SecondaryLabel, fontSize = 12.sp)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MemoryOwner.entries.forEach { owner ->
            ChoiceChip(
                label = ownerLabel(owner),
                selected = form.newOwner == owner,
                modifier = Modifier.weight(1f),
            ) { form.newOwner = owner }
        }
    }
    Spacer(Modifier.height(8.dp))
    Text("Type", color = IOSColors.SecondaryLabel, fontSize = 12.sp)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(MemoryKind.FACT, MemoryKind.PREFERENCE, MemoryKind.PLAN, MemoryKind.RELATIONSHIP).forEach { kind ->
            ChoiceChip(
                label = kind.name.lowercase().replaceFirstChar { it.uppercase() },
                selected = form.newKind == kind,
                modifier = Modifier.weight(1f),
            ) { form.newKind = kind }
        }
    }
    Spacer(Modifier.height(10.dp))
    Button(
        onClick = onAdd,
        enabled = form.newMemory.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = IOSColors.Blue),
        modifier = Modifier.fillMaxWidth().height(46.dp),
    ) {
        Text("Remember this", color = Color.White)
    }
}

@Composable
private fun RecentCallsSection(
    calls: List<CallSummary>,
    onDelete: (CallSummary) -> Unit,
    onApprove: (CallSummary, MemoryItem) -> Unit,
    onReject: (CallSummary, MemoryItem) -> Unit,
) {
    Spacer(Modifier.height(30.dp))
    IosSectionCaption("Recent calls")
    if (calls.isEmpty()) {
        EmptyText("Call summaries will appear here after a real two-way call ends.")
        return
    }
    calls.sortedByDescending { it.startedAt }.take(12).forEach { call ->
        CallSummaryCard(
            call = call,
            onDelete = { onDelete(call) },
            onApproveCandidate = { candidate -> onApprove(call, candidate) },
            onRejectCandidate = { candidate -> onReject(call, candidate) },
        )
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun DurableMemoriesSection(
    items: List<MemoryItem>,
    onCorrect: (MemoryItem) -> Unit,
    onPin: (MemoryItem) -> Unit,
    onDone: (MemoryItem) -> Unit,
    onDelete: (MemoryItem) -> Unit,
) {
    Spacer(Modifier.height(24.dp))
    IosSectionCaption("Durable memories")
    val sorted = items.sortedByDescending { MemoryPolicy.score(it, System.currentTimeMillis()) }
    if (sorted.isEmpty()) {
        EmptyText("Important facts, preferences, plans and shared moments will collect here.")
        return
    }
    sorted.forEach { item ->
        MemoryCard(
            item = item,
            onCorrect = { onCorrect(item) },
            onPin = { onPin(item) },
            onDone = { onDone(item) },
            onDelete = { onDelete(item) },
        )
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun DangerZone(onRequestClear: () -> Unit) {
    Spacer(Modifier.height(28.dp))
    HorizontalDivider(color = IOSColors.Separator)
    TextButton(onClick = onRequestClear, modifier = Modifier.fillMaxWidth()) {
        Text("Delete all Kenza memory", color = IOSColors.Red)
    }
    Spacer(Modifier.height(40.dp))
}

@Composable
private fun CorrectionDialog(form: MemoryFormState, onSave: (MemoryItem) -> Unit) {
    val item = form.correctingMemory ?: return
    AlertDialog(
        onDismissRequest = { form.correctingMemory = null },
        title = { Text("Correct memory") },
        text = {
            Column {
                Text(
                    "Replace the stored fact. The old wording is removed, not kept as a competing memory.",
                    fontSize = 13.sp,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = form.correctionText,
                    onValueChange = { form.correctionText = it },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = { form.correctingMemory = null }) { Text("Cancel") }
        },
        confirmButton = {
            TextButton(
                enabled = form.correctionText.isNotBlank(),
                onClick = {
                    onSave(item)
                    form.correctingMemory = null
                },
            ) { Text("Save correction", color = IOSColors.Blue) }
        },
    )
}

@Composable
private fun ClearMemoryDialog(form: MemoryFormState, onDeleteAll: () -> Unit) {
    if (!form.showClearConfirm) return
    AlertDialog(
        onDismissRequest = { form.showClearConfirm = false },
        title = { Text("Delete all memory?") },
        text = { Text("This permanently removes profiles, summaries, plans and memories from this device.") },
        dismissButton = {
            TextButton(onClick = { form.showClearConfirm = false }) { Text("Cancel") }
        },
        confirmButton = {
            TextButton(onClick = {
                onDeleteAll()
                form.showClearConfirm = false
            }) { Text(DELETE_LABEL, color = IOSColors.Red) }
        },
    )
}
