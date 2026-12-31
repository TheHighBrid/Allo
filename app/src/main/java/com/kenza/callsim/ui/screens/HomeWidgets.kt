package com.kenza.callsim.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kenza.callsim.ui.theme.IOSColors
import com.kenza.callsim.ui.theme.IOSTypography

@Composable
internal fun ScriptStudioEntryCard(onOpen: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(IOSColors.SecondaryBackground)
            .clickable(role = Role.Button, onClick = onOpen)
            .semantics { contentDescription = "Open Script Studio" }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.Edit,
            contentDescription = null,
            tint = IOSColors.Blue,
            modifier = Modifier.size(22.dp),
        )
        Column(Modifier.weight(1f)) {
            Text("Script Studio", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "Create and edit a one-sided call script",
                color = IOSColors.SecondaryLabel,
                fontSize = 12.sp,
            )
        }
        Text("Open", color = IOSColors.Blue, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
internal fun DemoNotice() {
    Text(
        text = "Calls use a guided demo until a voice provider is connected in Settings.",
        color = IOSColors.SecondaryLabel,
        fontSize = 12.sp,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

@Composable
internal fun HomeQuickAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(IOSColors.SecondaryBackground)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
internal fun ConnectionStatus(isConfigured: Boolean) {
    val statusColor = if (isConfigured) IOSColors.StatusGreen else IOSColors.StatusYellow
    val statusText = if (isConfigured) "Live voice ready" else "Demo mode"
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(IOSColors.SecondaryBackground)
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .semantics { contentDescription = statusText },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(statusColor))
        Text(
            text = statusText,
            color = IOSColors.Label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            style = IOSTypography.bodySmall
        )
    }
}
