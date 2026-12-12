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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kenza.callsim.call.AgentActivity
import com.kenza.callsim.call.CallPhase
import com.kenza.callsim.call.CallUiState
import com.kenza.callsim.ui.components.Keypad
import com.kenza.callsim.ui.components.RoundControl
import com.kenza.callsim.ui.theme.IOSColors
import com.kenza.callsim.ui.theme.IOSTypography

/** All user actions surfaced by the active-call screen. */
data class InCallActions(
    val onToggleMute: () -> Unit,
    val onToggleSpeaker: () -> Unit,
    val onToggleKeypad: () -> Unit,
    val onKeypadKey: (Char) -> Unit,
    val onEndCall: () -> Unit,
)

@Composable
fun InCallScreen(state: CallUiState, actions: InCallActions) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(IOSColors.CallScreenTop, IOSColors.CallScreenMid, IOSColors.CallScreenBottom)
                )
            )
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CallIdentityHeader(state)
        AgentTranscriptBubble(state)
        Spacer(Modifier.weight(1f))
        CallControlArea(state, actions)
        Spacer(Modifier.height(28.dp))
        RoundControl(onClick = actions.onEndCall, background = IOSColors.Red, size = 80) {
            Icon(Icons.Filled.CallEnd, contentDescription = "End call", tint = Color.White, modifier = Modifier.size(36.dp))
        }
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun CallIdentityHeader(state: CallUiState) {
    Spacer(Modifier.height(52.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            "Allo",
            color = IOSColors.TertiaryLabel,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            style = IOSTypography.bodyMedium
        )
    }
    Spacer(Modifier.height(28.dp))
    Avatar(name = state.contactName, size = 112)
    Spacer(Modifier.height(18.dp))
    Text(
        state.contactName,
        color = IOSColors.Label,
        fontSize = 36.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.6).sp,
        style = IOSTypography.headlineSmall
    )
    Spacer(Modifier.height(6.dp))
    Text(
        statusLine(state),
        color = IOSColors.SecondaryLabel,
        fontSize = 17.sp,
        style = IOSTypography.bodyLarge
    )
    if (state.phase == CallPhase.ACTIVE) {
        Spacer(Modifier.height(10.dp))
        ConnectionPill(
            connected = state.micStreaming && !state.reconnecting,
            muted = state.isMuted,
            reconnecting = state.reconnecting,
        )
    }
}

@Composable
private fun AgentTranscriptBubble(state: CallUiState) {
    if (state.lastAgentText.isEmpty() || state.phase != CallPhase.ACTIVE) return
    Spacer(Modifier.height(18.dp))
    Surface(
        color = Color.White.copy(alpha = 0.10f),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.widthIn(max = 340.dp),
    ) {
        Text(
            text = state.lastAgentText,
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 15.sp,
            lineHeight = 21.sp,
            textAlign = TextAlign.Center,
            maxLines = 3,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun CallControlArea(state: CallUiState, actions: InCallActions) {
    if (state.isKeypadVisible) {
        Keypad(
            onKey = actions.onKeypadKey,
            keyBackground = IOSColors.KeypadBackground.copy(alpha = 0.82f),
            modifier = Modifier.widthIn(max = 340.dp)
        )
        Spacer(Modifier.height(24.dp))
        Text(
            "Hide",
            color = Color.White,
            fontSize = 17.sp,
            modifier = Modifier.padding(8.dp).clickableText(actions.onToggleKeypad)
        )
    } else {
        ControlGrid(
            state = state,
            onToggleMute = actions.onToggleMute,
            onToggleSpeaker = actions.onToggleSpeaker,
            onToggleKeypad = actions.onToggleKeypad
        )
    }
}

@Composable
private fun ConnectionPill(connected: Boolean, muted: Boolean, reconnecting: Boolean = false) {
    val color = when {
        muted -> IOSColors.StatusYellow
        connected -> IOSColors.StatusGreen
        else -> IOSColors.StatusYellow
    }
    val label = when {
        muted -> "Microphone muted"
        connected -> "Live audio"
        reconnecting -> "Reconnecting audio"
        else -> "Connecting microphone"
    }
    Surface(color = Color.White.copy(alpha = 0.08f), shape = RoundedCornerShape(50)) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(Modifier.size(7.dp).background(color, CircleShape))
            Text(
                label, 
                color = IOSColors.TertiaryLabel, 
                fontSize = 12.sp,
                style = IOSTypography.bodySmall
            )
        }
    }
}

@Composable
private fun ControlGrid(
    state: CallUiState,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleKeypad: () -> Unit,
) {
    val rowArrangement = Arrangement.SpaceBetween
    Column(
        modifier = Modifier.fillMaxWidth().widthIn(max = 320.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = rowArrangement) {
            ControlItem(
                label = "mute",
                icon = if (state.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                active = state.isMuted,
                onClick = onToggleMute
            )
            ControlItem(label = "keypad", icon = Icons.Filled.Dialpad, onClick = onToggleKeypad)
            ControlItem(
                label = "speaker",
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                active = state.isSpeakerOn,
                onClick = onToggleSpeaker
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = rowArrangement) {
            ControlItem(label = "add call", icon = Icons.Filled.Add, enabled = false) {}
            ControlItem(label = "FaceTime", icon = Icons.Filled.Videocam, enabled = false) {}
            ControlItem(label = "contacts", icon = Icons.Filled.Contacts, enabled = false) {}
        }
    }
}

@Composable
private fun ControlItem(
    label: String,
    icon: ImageVector,
    active: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        val bg = if (active) IOSColors.ControlGreyActive else IOSColors.ControlGrey
        val tint = if (active) Color.Black else Color.White
        RoundControl(
            onClick = { if (enabled) onClick() },
            background = bg.copy(alpha = if (enabled) 1f else 0.4f),
            size = 72
        ) {
            Icon(
                icon, 
                contentDescription = label, 
                tint = tint.copy(alpha = if (enabled) 1f else 0.5f), 
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            label, 
            color = IOSColors.SecondaryLabel.copy(alpha = if (enabled) 1f else 0.5f), 
            fontSize = 13.sp,
            style = IOSTypography.labelSmall
        )
    }
}

private fun statusLine(state: CallUiState): String = when (state.phase) {
    CallPhase.DIALING -> "calling…"
    CallPhase.CONNECTING -> "connecting…"
    CallPhase.ENDED -> "Call Ended"
    CallPhase.ACTIVE -> when (state.activity) {
        AgentActivity.SPEAKING -> formatDuration(state.callDurationSec) + "  •  speaking"
        AgentActivity.THINKING -> formatDuration(state.callDurationSec) + "  •  …"
        else -> formatDuration(state.callDurationSec)
    }
    else -> ""
}

private fun formatDuration(sec: Long): String {
    val m = sec / 60
    val s = sec % 60
    return "%02d:%02d".format(m, s)
}

private fun Modifier.clickableText(onClick: () -> Unit): Modifier =
    this.clickable(onClick = onClick)
