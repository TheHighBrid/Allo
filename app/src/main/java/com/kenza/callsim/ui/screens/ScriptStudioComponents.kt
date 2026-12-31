package com.kenza.callsim.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kenza.callsim.memory.MemoryItem
import com.kenza.callsim.script.IntensityLevel
import com.kenza.callsim.script.ScriptMode
import com.kenza.callsim.script.ScriptTextExport
import com.kenza.callsim.ui.theme.IOSColors

@Composable
internal fun IntensityPicker(
    label: String,
    value: IntensityLevel,
    onChange: (IntensityLevel) -> Unit,
) {
    Text(label, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 13.sp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        IntensityLevel.entries.forEach { level ->
            FilterChip(
                selected = value == level,
                onClick = { onChange(level) },
                label = { Text(level.name.lowercase().replaceFirstChar(Char::uppercase)) },
            )
        }
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
internal fun MemorySelectionChip(
    memory: MemoryItem,
    selected: Boolean,
    onToggle: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onToggle,
        label = {
            Column {
                Text(
                    text = memory.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${memory.kind.name.lowercase()} · importance ${memory.importance}/5",
                    fontSize = 10.sp,
                    color = IOSColors.SecondaryLabel,
                )
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
    )
}

@Composable
internal fun StudioSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = IOSColors.SecondaryBackground),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}

internal fun ScriptMode.displayName(): String = name
    .lowercase()
    .split('_')
    .joinToString(" ") { word -> word.replaceFirstChar(Char::uppercase) }

internal fun Int.asClock(): String {
    val minutes = this / 60
    val seconds = this % 60
    return "%d:%02d".format(minutes, seconds)
}

@Composable
internal fun ScriptExportRow(form: ScriptStudioFormState) {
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
internal fun SyntheticVoiceReminder() {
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
