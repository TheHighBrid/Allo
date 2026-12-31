package com.kenza.callsim.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kenza.callsim.call.CallUiState
import com.kenza.callsim.ui.screens.HomeActions
import com.kenza.callsim.ui.screens.HomeScreen
import com.kenza.callsim.ui.screens.MemoryScreen
import com.kenza.callsim.ui.screens.ScheduleScreen
import com.kenza.callsim.ui.theme.IOSColors

@Composable
internal fun TopLevelTabs(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    state: CallUiState,
    actions: TopLevelActions,
    interactive: Boolean = true,
) {
    Column(Modifier.fillMaxSize().background(IOSColors.GroupedBackground)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "topLevelTab",
            ) { tab ->
                TopLevelTabContent(
                    tab = tab,
                    state = state,
                    actions = actions,
                    onSelectTab = onSelectTab,
                )
            }
        }
        IOSBottomBar(selectedTab = selectedTab, onSelectTab = onSelectTab, enabled = interactive)
    }
}

@Composable
internal fun TopLevelTabContent(
    tab: AppTab,
    state: CallUiState,
    actions: TopLevelActions,
    onSelectTab: (AppTab) -> Unit,
) {
    when (tab) {
        AppTab.CALL -> HomeScreen(
            state = state,
            actions = HomeActions(
                onDigit = actions.onDigit,
                onDelete = actions.onDelete,
                onCall = actions.onCall,
                onSimulateIncoming = actions.onSimulateIncoming,
                onOpenSettings = actions.onOpenSettings,
                onOpenSchedule = { onSelectTab(AppTab.SCHEDULE) },
                onOpenMemory = { onSelectTab(AppTab.MEMORY) },
                onOpenScriptStudio = actions.onOpenScriptStudio,
            ),
            modifier = Modifier,
        )
        AppTab.SCHEDULE -> ScheduleScreen()
        AppTab.MEMORY -> MemoryScreen()
    }
}

@Composable
internal fun IOSBottomBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    enabled: Boolean,
) {
    val items = listOf(
        AppTab.CALL to ("Call" to Icons.Filled.Phone),
        AppTab.SCHEDULE to ("Schedule" to Icons.Filled.CalendarMonth),
        AppTab.MEMORY to ("Memory" to Icons.Filled.Memory),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(IOSColors.SecondaryBackground.copy(alpha = 0.97f))
            .navigationBarsPadding()
            .height(72.dp)
            .padding(horizontal = 30.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { (tab, descriptor) ->
            val selected = tab == selectedTab
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(enabled = enabled, role = Role.Button, onClick = { onSelectTab(tab) })
                    .semantics {
                        role = Role.Button
                        contentDescription = descriptor.first
                    }
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Icon(
                    imageVector = descriptor.second,
                    contentDescription = null,
                    tint = if (selected) IOSColors.Blue else IOSColors.TertiaryLabel,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = descriptor.first,
                    color = if (selected) IOSColors.Blue else IOSColors.TertiaryLabel,
                    fontSize = 11.sp,
                )
            }
        }
    }
}
