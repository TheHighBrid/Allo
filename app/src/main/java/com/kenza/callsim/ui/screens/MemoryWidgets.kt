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
internal fun ProfileField(label: String, value: String, onChange: (String) -> Unit, help: String) {
    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(5.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            minLines = 3,
            maxLines = 8,
            colors = memoryFieldColors(),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(4.dp))
        Text(help, color = IOSColors.SecondaryLabel, fontSize = 11.sp)
    }
}

@Composable
internal fun ChoiceChip(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        color = if (selected) IOSColors.Green else IOSColors.SecondaryBackground,
        shape = RoundedCornerShape(11.dp),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Text(
            label,
            color = Color.White,
            fontSize = 11.sp,
            maxLines = 1,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
        )
    }
}


@Composable
internal fun EmptyText(text: String) {
    Text(text, color = IOSColors.SecondaryLabel, fontSize = 13.sp, modifier = Modifier.padding(vertical = 10.dp))
}

@Composable
internal fun memoryFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = IOSColors.Blue,
    unfocusedBorderColor = Color(0xFF3A3A3C),
    cursorColor = IOSColors.Blue,
)

internal fun ownerLabel(owner: MemoryOwner): String = when (owner) {
    MemoryOwner.USER -> "Mohamed"
    MemoryOwner.KENZA -> "Kenza"
    MemoryOwner.SHARED -> "Shared"
}

internal fun formatCallDate(timestamp: Long): String = SimpleDateFormat(
    "EEE, MMM d • h:mm a",
    Locale.getDefault(),
).format(Date(timestamp))

internal fun formatMemoryDuration(seconds: Long): String {
    val minutes = seconds / 60
    val remaining = seconds % 60
    return if (minutes > 0) "$minutes min $remaining sec" else "$remaining sec"
}
