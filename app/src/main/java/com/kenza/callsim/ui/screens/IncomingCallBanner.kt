package com.kenza.callsim.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kenza.callsim.call.CallUiState
import com.kenza.callsim.ui.theme.IOSColors

@Composable
fun IncomingCallBanner(
    state: CallUiState,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    val shape = RoundedCornerShape(30.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .shadow(elevation = 22.dp, shape = shape, clip = false)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xE83B3B40),
                        Color(0xE2212125)
                    )
                )
            )
            .border(0.7.dp, IOSColors.GlassStroke, shape)
            .padding(start = 12.dp, end = 10.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(name = state.contactName, size = 46)
        Spacer(Modifier.size(11.dp))

        BannerIdentity(state)
        BannerActions(onAccept = onAccept, onDecline = onDecline)
    }
}

@Composable
internal fun RowScope.BannerIdentity(state: CallUiState) {
    Column(Modifier.weight(1f)) {
        Text(
            text = state.contactName,
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.2).sp,
            maxLines = 1
        )
        Spacer(Modifier.height(1.dp))
        Text(
            text = "Incoming call",
            color = Color.White.copy(alpha = 0.62f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal
        )
    }
}

@Composable
internal fun BannerActions(onAccept: () -> Unit, onDecline: () -> Unit) {
    BannerCallButton(
        background = IOSColors.Red,
        icon = Icons.Filled.CallEnd,
        contentDescription = "Decline",
        onClick = onDecline
    )
    Spacer(Modifier.size(8.dp))
    BannerCallButton(
        background = IOSColors.Green,
        icon = Icons.Filled.Call,
        contentDescription = "Answer",
        onClick = onAccept
    )
}

@Composable
internal fun BannerCallButton(
    background: Color,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(24.dp)
        )
    }
}
