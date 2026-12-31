package com.kenza.callsim.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhoneCallback
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kenza.callsim.call.CallUiState
import com.kenza.callsim.ui.components.Keypad
import com.kenza.callsim.ui.components.RoundControl
import com.kenza.callsim.ui.theme.IOSColors
import com.kenza.callsim.ui.theme.IOSTypography

/** All user actions offered by the dialer home screen. */
data class HomeActions(
    val onDigit: (Char) -> Unit,
    val onDelete: () -> Unit,
    val onCall: () -> Unit,
    val onSimulateIncoming: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onOpenSchedule: () -> Unit,
    val onOpenMemory: () -> Unit,
    val onOpenScriptStudio: () -> Unit,
)

@Composable
fun HomeScreen(
    state: CallUiState,
    actions: HomeActions,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(IOSColors.CallScreenTop, IOSColors.GroupedBackground)
                )
            )
    ) {
        HomeBody(state = state, actions = actions, isCompactHeight = maxHeight < 760.dp)
    }
}

@Composable
private fun HomeBody(
    state: CallUiState,
    actions: HomeActions,
    isCompactHeight: Boolean,
) {
    val contentModifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 24.dp)
        .let { baseModifier ->
            if (isCompactHeight) {
                baseModifier.verticalScroll(rememberScrollState())
            } else {
                baseModifier
            }
        }

    Column(
        modifier = contentModifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HomeHeader(actions)
        Spacer(Modifier.height(18.dp))
        ConnectionStatus(isConfigured = state.isConfigured)
        Spacer(Modifier.height(14.dp))
        ScriptStudioEntryCard(actions.onOpenScriptStudio)
        Spacer(Modifier.height(8.dp))
        DialedNumberDisplay(state)
        if (!state.isConfigured) DemoNotice()
        Spacer(Modifier.height(8.dp))
        DialPad(state, actions)
        HomeCallRow(state, actions)
        Spacer(
            if (isCompactHeight) {
                Modifier.height(1.dp)
            } else {
                Modifier.height(1.dp).weight(1f)
            }
        )
        SimulateIncomingButton(actions.onSimulateIncoming)
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun DialPad(state: CallUiState, actions: HomeActions) {
    Spacer(Modifier.height(8.dp))
    Keypad(
        onKey = actions.onDigit,
        keyBackground = IOSColors.KeypadBackground,
        modifier = Modifier.widthIn(max = 360.dp)
    )
    Spacer(Modifier.height(24.dp))
}

@Composable
private fun HomeHeader(actions: HomeActions) {
    Spacer(Modifier.height(54.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Allo",
            color = IOSColors.Label,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp,
            style = IOSTypography.titleLarge
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HomeQuickAction(Icons.Filled.Memory, "Memory", actions.onOpenMemory)
            HomeQuickAction(Icons.Filled.CalendarMonth, "Schedule", actions.onOpenSchedule)
            HomeQuickAction(Icons.Filled.Settings, "Settings", actions.onOpenSettings)
        }
    }
}

@Composable
private fun DialedNumberDisplay(state: CallUiState) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = state.dialedNumber.ifEmpty { state.contactName },
            color = Color.White,
            fontSize = if (state.dialedNumber.isEmpty()) 32.sp else 40.sp,
            fontWeight = FontWeight.Light,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HomeCallRow(state: CallUiState, actions: HomeActions) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(Modifier.size(64.dp))
        RoundControl(onClick = actions.onCall, background = IOSColors.Green, size = 72) {
            Icon(
                Icons.Filled.Call,
                contentDescription = "Call",
                tint = Color.White,
                modifier = Modifier.size(34.dp)
            )
        }
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .clickable(enabled = state.dialedNumber.isNotEmpty(), onClick = actions.onDelete),
            contentAlignment = Alignment.Center
        ) {
            if (state.dialedNumber.isNotEmpty()) {
                Icon(
                    Icons.Filled.Backspace,
                    contentDescription = "Delete",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
private fun SimulateIncomingButton(onSimulateIncoming: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(IOSColors.SecondaryBackground)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSimulateIncoming
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Filled.PhoneCallback,
            contentDescription = null,
            tint = IOSColors.Green,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.size(8.dp))
        Text("Simulate incoming call", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

