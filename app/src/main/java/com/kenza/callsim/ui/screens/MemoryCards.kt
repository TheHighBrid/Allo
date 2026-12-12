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

@Composable
internal fun CallSummaryCard(
    call: CallSummary,
    onDelete: () -> Unit,
    onApproveCandidate: (MemoryItem) -> Unit,
    onRejectCandidate: (MemoryItem) -> Unit,
) {
    Surface(color = IOSColors.SecondaryBackground, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            CallSummaryHeader(call, onDelete)
            CallSummaryDetails(call)
            if (call.candidateMemories.isNotEmpty()) {
                CandidateMemoryReview(call.candidateMemories, onApproveCandidate, onRejectCandidate)
            }
            call.processingError?.let {
                Spacer(Modifier.height(6.dp))
                Text("Automatic analysis was limited: $it", color = IOSColors.SecondaryLabel, fontSize = 11.sp)
            }
        }
    }
}

@Composable
internal fun CallSummaryHeader(call: CallSummary, onDelete: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(formatCallDate(call.startedAt), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(formatMemoryDuration(call.durationSeconds), color = IOSColors.SecondaryLabel, fontSize = 12.sp)
        }
        TextButton(onClick = onDelete) { Text(DELETE_LABEL, color = IOSColors.Red, fontSize = 12.sp) }
    }
}

@Composable
internal fun CallSummaryDetails(call: CallSummary) {
    Text(call.summary, color = Color.White, fontSize = 14.sp, lineHeight = 20.sp)
    if (call.processing) {
        Spacer(Modifier.height(6.dp))
        Text("Processing summary…", color = IOSColors.Blue, fontSize = 12.sp)
    }
    if (call.mood.isNotBlank()) {
        Spacer(Modifier.height(6.dp))
        Text("Mood: ${call.mood}", color = IOSColors.SecondaryLabel, fontSize = 12.sp)
    }
    call.highlights.take(4).forEach { Text("• $it", color = IOSColors.SecondaryLabel, fontSize = 12.sp) }
    if (call.unresolvedTopics.isNotEmpty()) {
        Spacer(Modifier.height(6.dp))
        Text("Follow up", color = IOSColors.Blue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        call.unresolvedTopics.take(4).forEach { Text("• $it", color = Color.White, fontSize = 12.sp) }
    }
    call.followUp?.let {
        Spacer(Modifier.height(6.dp))
        Text("Next call: $it", color = IOSColors.Green, fontSize = 12.sp)
    }
}

@Composable
internal fun CandidateMemoryReview(
    candidates: List<MemoryItem>,
    onApprove: (MemoryItem) -> Unit,
    onReject: (MemoryItem) -> Unit,
) {
    Spacer(Modifier.height(12.dp))
    HorizontalDivider(color = IOSColors.Separator)
    Spacer(Modifier.height(10.dp))
    Text("Review memory suggestions", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    Text(
        "Nothing below becomes durable memory until you choose Remember.",
        color = IOSColors.SecondaryLabel,
        fontSize = 11.sp,
    )
    candidates.forEach { candidate ->
        Spacer(Modifier.height(10.dp))
        Text(
            "${ownerLabel(candidate.owner)} • ${candidate.kind.name.lowercase()} • ${(candidate.confidence * 100).toInt()}%",
            color = IOSColors.SecondaryLabel,
            fontSize = 10.sp,
        )
        Text(candidate.text, color = Color.White, fontSize = 13.sp, lineHeight = 18.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { onReject(candidate) }) {
                Text("Dismiss", color = IOSColors.Red, fontSize = 12.sp)
            }
            TextButton(onClick = { onApprove(candidate) }) {
                Text("Remember", color = IOSColors.Green, fontSize = 12.sp)
            }
        }
    }
}

@Composable
internal fun MemoryCard(
    item: MemoryItem,
    onCorrect: () -> Unit,
    onPin: () -> Unit,
    onDone: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(color = IOSColors.SecondaryBackground, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${ownerLabel(item.owner)} • ${item.kind.name.lowercase()}",
                    color = IOSColors.SecondaryLabel,
                    fontSize = 11.sp,
                    modifier = Modifier.weight(1f),
                )
                if (item.pinned) Text("PINNED", color = IOSColors.Green, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                item.text,
                color = if (item.done) IOSColors.SecondaryLabel else Color.White,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                maxLines = 8,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Importance ${item.importance}/5 • Confidence ${(item.confidence * 100).toInt()}%",
                color = IOSColors.SecondaryLabel,
                fontSize = 11.sp,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onCorrect) { Text("Correct", color = IOSColors.Blue) }
                TextButton(onClick = onPin) { Text(if (item.pinned) "Unpin" else "Pin", color = IOSColors.Blue) }
                if (item.kind == MemoryKind.PLAN || item.kind == MemoryKind.GOAL) {
                    TextButton(onClick = onDone) { Text(if (item.done) "Reopen" else "Done", color = IOSColors.Green) }
                }
                TextButton(onClick = onDelete) { Text(DELETE_LABEL, color = IOSColors.Red) }
            }
        }
    }
}
