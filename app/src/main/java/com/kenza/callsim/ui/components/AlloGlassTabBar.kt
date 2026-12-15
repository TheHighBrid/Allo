package com.kenza.callsim.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kenza.callsim.R
import com.kenza.callsim.ui.AppTab
import com.kenza.callsim.ui.effects.GlassBackdrop
import com.kenza.callsim.ui.effects.LiquidGlassSurface
import com.kenza.callsim.ui.theme.IOSColors
import com.kenza.callsim.ui.theme.IOSTypography

@Composable
internal fun AlloGlassTabBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    enabled: Boolean,
    backdrop: GlassBackdrop?,
) {
    val haptics = LocalHapticFeedback.current
    Box(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        LiquidGlassSurface(CircleShape, backdrop, Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
            BoxWithConstraints(Modifier.fillMaxWidth().padding(5.dp).selectableGroup()) {
                val itemWidth = maxWidth / AppTab.entries.size
                val selectionOffset by animateDpAsState(
                    targetValue = itemWidth * selectedTab.ordinal,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy),
                    label = "tab selection",
                )
                Box(Modifier.matchParentSize()) {
                    Box(
                        Modifier.offset(x = selectionOffset)
                            .width(itemWidth)
                            .fillMaxHeight()
                            .background(IOSColors.GlassFillStrong, CircleShape),
                    )
                }
                Row(Modifier.fillMaxWidth()) {
                    AppTab.entries.forEach { tab ->
                        val selected = tab == selectedTab
                        val (label, icon) = when (tab) {
                            AppTab.CALL -> "Call" to R.drawable.allo_symbol_call
                            AppTab.SCHEDULE -> "Schedule" to R.drawable.allo_symbol_schedule
                            AppTab.MEMORY -> "Memory" to R.drawable.allo_symbol_memory
                        }
                        val tint = if (selected) IOSColors.SystemTeal else IOSColors.SecondaryLabel
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .clip(CircleShape)
                                .selectable(selected = selected, enabled = enabled, role = Role.Tab) {
                                    if (tab != selectedTab) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectTab(tab)
                                    }
                                }
                                .padding(horizontal = 4.dp, vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                        ) {
                            Icon(painterResource(icon), null, Modifier.size(22.dp), tint)
                            Text(
                                label,
                                color = tint,
                                style = IOSTypography.labelSmall,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
