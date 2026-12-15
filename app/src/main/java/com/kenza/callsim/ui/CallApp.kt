package com.kenza.callsim.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kenza.callsim.call.CallPhase
import com.kenza.callsim.call.CallViewModel
import com.kenza.callsim.ui.components.AlloGlassTabBar
import com.kenza.callsim.ui.effects.rememberGlassBackdrop
import com.kenza.callsim.ui.screens.HomeScreen
import com.kenza.callsim.ui.screens.InCallScreen
import com.kenza.callsim.ui.screens.IncomingCallBanner
import com.kenza.callsim.ui.screens.IncomingCallScreen
import com.kenza.callsim.ui.screens.MemoryScreen
import com.kenza.callsim.ui.screens.ScheduleScreen
import com.kenza.callsim.ui.screens.ScriptStudioHubScreen
import com.kenza.callsim.ui.screens.SettingsScreen
import com.kenza.callsim.ui.screens.VoiceLabScreen
import com.kenza.callsim.ui.theme.IOSColors

@Composable
fun CallApp(
    viewModel: CallViewModel,
    incomingCallPresentation: IncomingCallPresentation,
    onSimulateIncoming: () -> Unit,
    onCallFinished: () -> Unit,
    onNeedMicPermission: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var navigation by remember { mutableStateOf(AppNavigationState()) }
    var showConsent by remember { mutableStateOf(!viewModel.isConsentAccepted()) }

    LaunchedEffect(state.errorMessage) {
        if (state.errorMessage == CallViewModel.NEED_MIC) onNeedMicPermission()
    }

    if (navigation.voiceLabPresented) {
        VoiceLabScreen(
            currentVoiceId = viewModel.currentSettings().geminiVoice,
            onApplyVoice = { voice ->
                val current = viewModel.currentSettings()
                viewModel.saveSettings(current.copy(geminiVoice = voice))
            },
            onClose = { navigation = reduceNavigation(navigation, NavigationIntent.DismissVoiceLab) },
        )
        return
    }

    if (navigation.settingsPresented) {
        SettingsScreen(
            initial = viewModel.currentSettings(),
            voiceId = viewModel.voiceId(),
            onSave = viewModel::saveSettings,
            onBack = { navigation = reduceNavigation(navigation, NavigationIntent.DismissSettings) },
            onOpenVoiceLab = { navigation = reduceNavigation(navigation, NavigationIntent.PresentVoiceLab) },
        )
        return
    }

    if (navigation.scriptStudioPresented) {
        ScriptStudioHubScreen(
            onBack = { navigation = reduceNavigation(navigation, NavigationIntent.DismissScriptStudio) },
        )
        return
    }

    AnimatedContent(
        targetState = state.phase,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "callPhase",
    ) { phase ->
        when (phase) {
            CallPhase.IDLE -> TopLevelTabs(
                selectedTab = navigation.selectedTab,
                onSelectTab = { navigation = reduceNavigation(navigation, NavigationIntent.SelectTab(it)) },
                state = state,
                onDigit = viewModel::appendDigit,
                onDelete = viewModel::deleteDigit,
                onCall = viewModel::placeCall,
                onSimulateIncoming = onSimulateIncoming,
                onOpenSettings = { navigation = reduceNavigation(navigation, NavigationIntent.PresentSettings) },
                onOpenScriptStudio = { navigation = reduceNavigation(navigation, NavigationIntent.PresentScriptStudio) },
            )

            CallPhase.INCOMING -> when (incomingCallPresentation) {
                IncomingCallPresentation.LOCKED_FULL_SCREEN -> IncomingCallScreen(
                    state = state,
                    onAccept = viewModel::answerIncoming,
                    onDecline = {
                        viewModel.declineIncoming()
                        onCallFinished()
                    },
                )

                IncomingCallPresentation.UNLOCKED_BANNER -> Box(Modifier.fillMaxSize()) {
                    TopLevelTabs(
                        selectedTab = navigation.selectedTab,
                        onSelectTab = {},
                        state = state,
                        onDigit = {},
                        onDelete = {},
                        onCall = {},
                        onSimulateIncoming = {},
                        onOpenSettings = {},
                        onOpenScriptStudio = {},
                        interactive = false,
                    )
                    IncomingCallBanner(
                        state = state,
                        onAccept = viewModel::answerIncoming,
                        onDecline = viewModel::declineIncoming,
                    )
                }
            }

            else -> InCallScreen(
                state = state,
                onToggleMute = viewModel::toggleMute,
                onToggleSpeaker = viewModel::toggleSpeaker,
                onToggleKeypad = viewModel::toggleKeypad,
                onKeypadKey = viewModel::pressKeypadKey,
                onEndCall = {
                    viewModel.endCall()
                    onCallFinished()
                },
            )
        }
    }

    if (showConsent) {
        ConsentDialog(
            onAccept = {
                viewModel.acceptConsent()
                showConsent = false
            },
        )
    }

    val err = state.errorMessage
    val isRealError = err != null &&
        err != CallViewModel.NEED_MIC &&
        err != CallViewModel.DEMO_NOTICE
    if (isRealError && (state.phase == CallPhase.IDLE || state.phase == CallPhase.ENDED)) {
        AlertDialog(
            onDismissRequest = { viewModel.clearError() },
            confirmButton = { TextButton(onClick = { viewModel.clearError() }) { Text("OK") } },
            title = { Text("Call could not connect") },
            text = { Text(err ?: "", color = Color.White) },
        )
    }
}

@Composable
private fun TopLevelTabs(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    state: com.kenza.callsim.call.CallUiState,
    onDigit: (Char) -> Unit,
    onDelete: () -> Unit,
    onCall: () -> Unit,
    onSimulateIncoming: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenScriptStudio: () -> Unit,
    interactive: Boolean = true,
) {
    val backdrop = rememberGlassBackdrop()
    Column(
        modifier = Modifier.fillMaxSize().background(IOSColors.GroupedBackground),
        verticalArrangement = Arrangement.spacedBy((-18).dp),
    ) {
        val page = Modifier.weight(1f).fillMaxWidth()
        Box(
            (backdrop?.source(page) ?: page).background(
                Brush.verticalGradient(
                    listOf(IOSColors.GroupedBackground, IOSColors.CallScreenMid),
                    startY = 0f,
                ),
            ),
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier.fillMaxSize().padding(bottom = 18.dp),
                label = "topLevelTab",
            ) { tab ->
                when (tab) {
                    AppTab.CALL -> HomeScreen(
                        state = state,
                        onDigit = onDigit,
                        onDelete = onDelete,
                        onCall = onCall,
                        onSimulateIncoming = onSimulateIncoming,
                        onOpenSettings = onOpenSettings,
                        onOpenSchedule = { onSelectTab(AppTab.SCHEDULE) },
                        onOpenMemory = { onSelectTab(AppTab.MEMORY) },
                        onOpenScriptStudio = onOpenScriptStudio,
                        modifier = Modifier,
                    )
                    AppTab.SCHEDULE -> ScheduleScreen()
                    AppTab.MEMORY -> MemoryScreen()
                }
            }
        }
        AlloGlassTabBar(
            selectedTab = selectedTab,
            onSelectTab = onSelectTab,
            enabled = interactive,
            backdrop = backdrop,
        )
    }
}

@Composable
private fun ConsentDialog(onAccept: () -> Unit) {
    AlertDialog(
        onDismissRequest = { /* must accept to continue */ },
        confirmButton = {
            TextButton(onClick = onAccept) { Text("I understand & agree") }
        },
        title = { Text("Before you start") },
        text = {
            Text(
                "This app simulates a phone call with an AI voice. Only use a cloned " +
                    "voice with the clear consent of the person it belongs to, and never " +
                    "to deceive or impersonate them to others. By continuing you confirm " +
                    "you have permission to use this voice for personal use.",
                color = Color.White,
            )
        },
    )
}
