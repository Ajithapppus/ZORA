package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ai.ChatRole
import com.example.ai.CoachChatMessage
import com.example.ai.CoachLanguageMode
import com.example.ai.CoachTaskMode
import com.example.ai.LiveAiVoiceProfile
import com.example.ai.LiveVoiceGender
import com.example.ai.LiveVoicePhase
import com.example.ai.LiveVoiceSpeedMode
import com.example.ai.LiveVoiceState
import com.example.ai.OrviAiCoachManager
import com.example.domain.SleepCalculator
import com.example.ui.components.OrviCharacterFace
import com.example.ui.components.SomnaGlowCard
import com.example.ui.components.SomnaLayoutMetrics
import com.example.ui.components.SomnaResponsiveContainer
import com.example.ui.components.SomnaStatusBadge
import com.example.ui.theme.SomnaBackground
import com.example.ui.theme.SomnaBorder
import com.example.ui.theme.SomnaCard
import com.example.ui.theme.SomnaElevatedCard
import com.example.ui.theme.SomnaOnAccent
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaRecoveryTeal
import com.example.ui.theme.SomnaSecondaryBg
import com.example.ui.theme.SomnaSoftRose
import com.example.ui.theme.SomnaTextPrimary
import com.example.ui.theme.SomnaTextSecondary
import com.example.ui.theme.SomnaWarningAmber
import com.example.ui.viewmodel.DevicePermissionSnapshot
import com.example.ui.viewmodel.SomnaDashboardBundle
import com.example.ui.viewmodel.VitalsSnapshot
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToLong

private enum class CoachMobileSection {
    CHAT,
    LIVE_VOICE
}

private val coachStarterPrompts = listOf(
    "കേരളത്തിലെ ഇപ്പോഴത്തെ മുഖ്യമന്ത്രിയും പുതിയ വാർത്തകളും ആരൊക്കെയാണ്?",
    "Who is the current Chief Minister & Governor of Kerala right now in 2026?",
    "എനിക്ക് അറിയാത്ത ഒരു സംശയം ലളിതമായി explain ചെയ്തു തരാമോ?",
    "Why does my body feel tired today? What should I do?"
)

@Composable
fun OrviCoachScreen(
    bundle: SomnaDashboardBundle,
    permissions: DevicePermissionSnapshot,
    vitals: VitalsSnapshot,
    coachMode: CoachTaskMode,
    coachLanguage: CoachLanguageMode,
    chatMessages: List<CoachChatMessage>,
    isChatGenerating: Boolean,
    chatError: String?,
    liveVoiceState: LiveVoiceState,
    liveVoiceSpeedMode: LiveVoiceSpeedMode,
    liveVoiceProfile: LiveAiVoiceProfile = LiveAiVoiceProfile.FEMALE_MAYA,
    openLiveVoiceRequested: Boolean = false,
    onConsumeOpenLiveVoiceRequest: () -> Unit = {},
    isWorldBriefingReady: Boolean,
    onSelectCoachMode: (CoachTaskMode) -> Unit,
    onSelectCoachLanguage: (CoachLanguageMode) -> Unit,
    onSelectLiveVoiceSpeedMode: (LiveVoiceSpeedMode) -> Unit,
    onSelectLiveVoiceGender: (LiveVoiceGender) -> Unit = {},
    onSelectLiveVoiceProfile: (LiveAiVoiceProfile) -> Unit = {},
    onWarmUpAi: () -> Unit,
    onSendChatMessage: (String) -> Unit,
    onStopChatGeneration: () -> Unit,
    onRetryLastChat: () -> Unit,
    onClearChat: () -> Unit,
    onDismissChatError: () -> Unit,
    onStartLiveVoice: () -> Unit,
    onSendLiveVoicePrompt: (String) -> Unit,
    onFlushLiveVoiceTurn: () -> Unit,
    onStopLiveVoice: () -> Unit,
    onRefreshPermissions: () -> Unit
) {
    LaunchedEffect(Unit) {
        onWarmUpAi()
    }
    var activeSection by rememberSaveable { mutableStateOf(CoachMobileSection.CHAT) }
    var draftMessage by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(openLiveVoiceRequested, liveVoiceState) {
        if (openLiveVoiceRequested) {
            activeSection = CoachMobileSection.LIVE_VOICE
            onConsumeOpenLiveVoiceRequest()
        } else if (liveVoiceState is LiveVoiceState.Active || liveVoiceState is LiveVoiceState.Connecting) {
            activeSection = CoachMobileSection.LIVE_VOICE
        }
    }

    SomnaResponsiveContainer(
        modifier = Modifier
            .fillMaxSize()
            .background(SomnaBackground)
    ) { metrics ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = metrics.maxContentWidth)
                    .fillMaxSize()
                    .padding(
                        horizontal = metrics.horizontalPadding,
                        vertical = if (metrics.isShortHeight) 8.dp else metrics.verticalPadding
                    ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CoachTopHeader(
                    metrics = metrics,
                    coachLanguage = coachLanguage,
                    liveVoiceState = liveVoiceState,
                    liveVoiceProfile = liveVoiceProfile,
                    isChatGenerating = isChatGenerating,
                    activeSection = activeSection,
                    onSelectCoachLanguage = onSelectCoachLanguage,
                    onSelectSection = { activeSection = it },
                    onClearChat = onClearChat
                )

                if (metrics.useTwoPane) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
                    ) {
                        LiveVoiceStudioPanel(
                            modifier = Modifier
                                .weight(0.42f)
                                .fillMaxHeight(),
                            bundle = bundle,
                            permissions = permissions,
                            vitals = vitals,
                            coachLanguage = coachLanguage,
                            liveVoiceState = liveVoiceState,
                            liveVoiceSpeedMode = liveVoiceSpeedMode,
                            liveVoiceProfile = liveVoiceProfile,
                            isWorldBriefingReady = isWorldBriefingReady,
                            metrics = metrics,
                            onSelectLiveVoiceSpeedMode = onSelectLiveVoiceSpeedMode,
                            onSelectLiveVoiceGender = onSelectLiveVoiceGender,
                            onSelectLiveVoiceProfile = onSelectLiveVoiceProfile,
                            onStartLiveVoice = onStartLiveVoice,
                            onSendLiveVoicePrompt = onSendLiveVoicePrompt,
                            onFlushLiveVoiceTurn = onFlushLiveVoiceTurn,
                            onStopLiveVoice = onStopLiveVoice,
                            onRefreshPermissions = onRefreshPermissions
                        )

                        MultiTurnChatPanel(
                            modifier = Modifier
                                .weight(0.58f)
                                .fillMaxHeight(),
                            bundle = bundle,
                            vitals = vitals,
                            coachMode = coachMode,
                            coachLanguage = coachLanguage,
                            chatMessages = chatMessages,
                            isChatGenerating = isChatGenerating,
                            chatError = chatError,
                            draftMessage = draftMessage,
                            metrics = metrics,
                            onDraftChange = { draftMessage = it },
                            onSelectCoachMode = onSelectCoachMode,
                            onSend = { prompt ->
                                onSendChatMessage(prompt)
                                draftMessage = ""
                            },
                            onStopGenerating = onStopChatGeneration,
                            onRetryLastChat = onRetryLastChat,
                            onDismissChatError = onDismissChatError
                        )
                    }
                } else {
                    when (activeSection) {
                        CoachMobileSection.CHAT -> {
                            MultiTurnChatPanel(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                bundle = bundle,
                                vitals = vitals,
                                coachMode = coachMode,
                                coachLanguage = coachLanguage,
                                chatMessages = chatMessages,
                                isChatGenerating = isChatGenerating,
                                chatError = chatError,
                                draftMessage = draftMessage,
                                metrics = metrics,
                                onDraftChange = { draftMessage = it },
                                onSelectCoachMode = onSelectCoachMode,
                                onSend = { prompt ->
                                    onSendChatMessage(prompt)
                                    draftMessage = ""
                                },
                                onStopGenerating = onStopChatGeneration,
                                onRetryLastChat = onRetryLastChat,
                                onDismissChatError = onDismissChatError
                            )
                        }

                        CoachMobileSection.LIVE_VOICE -> {
                            LiveVoiceStudioPanel(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                bundle = bundle,
                                permissions = permissions,
                                vitals = vitals,
                                coachLanguage = coachLanguage,
                                liveVoiceState = liveVoiceState,
                                liveVoiceSpeedMode = liveVoiceSpeedMode,
                                liveVoiceProfile = liveVoiceProfile,
                                isWorldBriefingReady = isWorldBriefingReady,
                                metrics = metrics,
                                onSelectLiveVoiceSpeedMode = onSelectLiveVoiceSpeedMode,
                                onSelectLiveVoiceGender = onSelectLiveVoiceGender,
                                onSelectLiveVoiceProfile = onSelectLiveVoiceProfile,
                                onStartLiveVoice = onStartLiveVoice,
                                onSendLiveVoicePrompt = onSendLiveVoicePrompt,
                                onFlushLiveVoiceTurn = onFlushLiveVoiceTurn,
                                onStopLiveVoice = onStopLiveVoice,
                                onRefreshPermissions = onRefreshPermissions
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoachTopHeader(
    metrics: SomnaLayoutMetrics,
    coachLanguage: CoachLanguageMode,
    liveVoiceState: LiveVoiceState,
    liveVoiceProfile: LiveAiVoiceProfile,
    isChatGenerating: Boolean,
    activeSection: CoachMobileSection,
    onSelectCoachLanguage: (CoachLanguageMode) -> Unit,
    onSelectSection: (CoachMobileSection) -> Unit,
    onClearChat: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                OrviCharacterFace(
                    liveVoiceState = liveVoiceState,
                    voiceProfile = liveVoiceProfile,
                    isChatGenerating = isChatGenerating,
                    size = 46.dp,
                    showStateLabel = false
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ZORA AI",
                        style = if (metrics.isNarrow) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                        color = SomnaTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Up-to-date 2026/2027 • Search Verified • EN & മലയാളം",
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onClearChat,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("clear_coach_chat_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteSweep,
                    contentDescription = "Clear conversation",
                    tint = SomnaTextSecondary
                )
            }
        }

        // Bilingual English & Malayalam selector
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(end = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        tint = SomnaRecoveryTeal,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Voice & Chat:",
                        style = MaterialTheme.typography.labelSmall,
                        color = SomnaTextSecondary
                    )
                }
            }
            items(CoachLanguageMode.entries, key = { it.name }) { lang ->
                val selected = lang == coachLanguage
                Surface(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onSelectCoachLanguage(lang) }
                        .testTag("coach_lang_${lang.name.lowercase(Locale.US)}"),
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) SomnaRecoveryTeal.copy(alpha = 0.2f) else SomnaCard,
                    border = BorderStroke(
                        1.dp,
                        if (selected) SomnaRecoveryTeal.copy(alpha = 0.65f) else SomnaBorder
                    )
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = lang.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) SomnaRecoveryTeal else SomnaTextPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (!metrics.useTwoPane) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SomnaSecondaryBg,
                border = BorderStroke(1.dp, SomnaBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CoachSectionTabButton(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("coach_tab_chat"),
                        selected = activeSection == CoachMobileSection.CHAT,
                        label = "AI Chatbot",
                        icon = Icons.Rounded.Psychology,
                        accent = SomnaPrimaryPurple,
                        onClick = { onSelectSection(CoachMobileSection.CHAT) }
                    )
                    val isLiveActive = liveVoiceState is LiveVoiceState.Active || liveVoiceState is LiveVoiceState.Connecting
                    CoachSectionTabButton(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("coach_tab_live_voice"),
                        selected = activeSection == CoachMobileSection.LIVE_VOICE,
                        label = if (isLiveActive) {
                            "Live AI • ${liveVoiceProfile.characterName}"
                        } else {
                            "Live AI (${liveVoiceProfile.characterName})"
                        },
                        icon = Icons.Rounded.RecordVoiceOver,
                        accent = SomnaRecoveryTeal,
                        onClick = { onSelectSection(CoachMobileSection.LIVE_VOICE) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CoachSectionTabButton(
    modifier: Modifier,
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent.copy(alpha = 0.18f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, accent.copy(alpha = 0.45f)) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else SomnaTextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accent else SomnaTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MultiTurnChatPanel(
    modifier: Modifier,
    bundle: SomnaDashboardBundle,
    vitals: VitalsSnapshot,
    coachMode: CoachTaskMode,
    coachLanguage: CoachLanguageMode,
    chatMessages: List<CoachChatMessage>,
    isChatGenerating: Boolean,
    chatError: String?,
    draftMessage: String,
    metrics: SomnaLayoutMetrics,
    onDraftChange: (String) -> Unit,
    onSelectCoachMode: (CoachTaskMode) -> Unit,
    onSend: (String) -> Unit,
    onStopGenerating: () -> Unit,
    onRetryLastChat: () -> Unit,
    onDismissChatError: () -> Unit
) {
    val listState = rememberLazyListState()
    val latestSession = bundle.sessions.firstOrNull()
    val latestRecovery = bundle.recoveryRecords.firstOrNull()
    val stepsToday = vitals.effectiveStepsToday ?: latestRecovery?.stepsCount
    val lastBubbleLength = chatMessages.lastOrNull()?.text?.length ?: 0

    LaunchedEffect(chatMessages.size, lastBubbleLength) {
        if (chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(chatMessages.lastIndex)
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(CoachTaskMode.entries, key = { it.name }) { mode ->
                val selected = mode == coachMode
                Surface(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectCoachMode(mode) }
                        .testTag("coach_mode_${mode.name.lowercase(Locale.US)}"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) SomnaPrimaryPurple.copy(alpha = 0.2f) else SomnaCard,
                    border = BorderStroke(
                        1.dp,
                        if (selected) SomnaPrimaryPurple.copy(alpha = 0.6f) else SomnaBorder
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) SomnaPrimaryPurple else SomnaTextPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = mode.modelName,
                            style = MaterialTheme.typography.labelSmall,
                            color = SomnaTextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SomnaSecondaryBg,
            border = BorderStroke(1.dp, SomnaBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(SomnaRecoveryTeal, CircleShape)
                )
                val sleepSummary = latestSession?.let {
                    "Sleep ${it.sleepScore}/100 (${SleepCalculator.formatDuration(it.actualSleepMinutes ?: it.totalRestMinutes)})"
                } ?: "No session yet"
                val recSummary = latestRecovery?.recoveryScore?.let { "Recovery $it/100" } ?: "Recovery --"
                val vitalsSummary = stepsToday?.let { "$it steps" } ?: "Vitals ready"
                Text(
                    text = "${coachLanguage.shortBadge} • $sleepSummary • $recSummary • $vitalsSummary",
                    style = MaterialTheme.typography.labelSmall,
                    color = SomnaTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(22.dp),
            color = SomnaSecondaryBg,
            border = BorderStroke(1.dp, SomnaBorder)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    horizontal = if (metrics.isNarrow) 12.dp else 14.dp,
                    vertical = 14.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(chatMessages, key = { it.id }) { msg ->
                    Box(modifier = Modifier.animateItem()) {
                        CoachMessageBubble(message = msg)
                    }
                }

                if (chatMessages.size <= 1) {
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Suggested Prompts (English & മലയാളം)",
                            style = MaterialTheme.typography.labelMedium,
                            color = SomnaTextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            coachStarterPrompts.forEachIndexed { idx, prompt ->
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(enabled = !isChatGenerating) { onSend(prompt) }
                                        .testTag("coach_starter_prompt_$idx"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = SomnaElevatedCard,
                                    border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = prompt,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SomnaTextPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!chatError.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SomnaSoftRose.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, SomnaSoftRose.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = SomnaSoftRose,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = chatError,
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onRetryLastChat,
                        modifier = Modifier.testTag("coach_retry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = SomnaRecoveryTeal,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Retry", color = SomnaRecoveryTeal)
                    }
                    IconButton(
                        onClick = onDismissChatError,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss error",
                            tint = SomnaTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draftMessage,
                onValueChange = onDraftChange,
                modifier = Modifier
                    .weight(1f)
                    .testTag("coach_chat_input"),
                placeholder = {
                    Text(
                        text = when (coachLanguage) {
                            CoachLanguageMode.MALAYALAM -> "ഏത് കാര്യവും, ആരോഗ്യവും, ഉറക്കവും മലയാളത്തിൽ ചോദിക്കൂ..."
                            CoachLanguageMode.ENGLISH -> "Ask anything — tech, life, general questions, body, or sleep..."
                            CoachLanguageMode.BILINGUAL_AUTO -> "Ask anything (health or any topic) in English / മലയാളം..."
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                maxLines = 4,
                shape = RoundedCornerShape(18.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (draftMessage.isNotBlank() && !isChatGenerating) {
                            onSend(draftMessage)
                        }
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SomnaCard,
                    unfocusedContainerColor = SomnaCard,
                    focusedBorderColor = SomnaPrimaryPurple,
                    unfocusedBorderColor = SomnaBorder,
                    focusedTextColor = SomnaTextPrimary,
                    unfocusedTextColor = SomnaTextPrimary,
                    focusedPlaceholderColor = SomnaTextSecondary,
                    unfocusedPlaceholderColor = SomnaTextSecondary
                )
            )

            val canSend = draftMessage.isNotBlank() && !isChatGenerating
            Surface(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .clickable(enabled = isChatGenerating || canSend) {
                        if (isChatGenerating) onStopGenerating() else onSend(draftMessage)
                    }
                    .testTag("coach_send_button"),
                shape = CircleShape,
                color = when {
                    isChatGenerating -> SomnaSoftRose.copy(alpha = 0.22f)
                    canSend -> SomnaPrimaryPurple
                    else -> SomnaCard
                },
                border = BorderStroke(
                    1.dp,
                    when {
                        isChatGenerating -> SomnaSoftRose.copy(alpha = 0.65f)
                        canSend -> SomnaPrimaryPurple
                        else -> SomnaBorder
                    }
                )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isChatGenerating) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = "Stop generating",
                            tint = SomnaSoftRose
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send message",
                            tint = if (canSend) SomnaOnAccent else SomnaTextSecondary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoachMessageBubble(message: CoachChatMessage) {
    val isUser = message.role == ChatRole.USER
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 520.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) SomnaPrimaryPurple.copy(alpha = 0.2f) else SomnaCard,
            border = BorderStroke(
                1.dp,
                if (isUser) SomnaPrimaryPurple.copy(alpha = 0.45f) else SomnaBorder
            )
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isUser) "You" else "ZORA Coach",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isUser) SomnaPrimaryPurple else SomnaRecoveryTeal
                    )
                    if (!isUser && !message.modelTag.isNullOrBlank()) {
                        Text(
                            text = "• ${message.modelTag}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SomnaTextSecondary
                        )
                    }
                    if (!isUser && message.sources.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = "Verified via Google Search",
                            tint = SomnaRecoveryTeal,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                if (message.text.isBlank() && message.isStreaming) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            color = SomnaRecoveryTeal,
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "Verifying live facts & responding...",
                            style = MaterialTheme.typography.bodySmall,
                            color = SomnaTextSecondary
                        )
                    }
                } else {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SomnaTextPrimary
                    )
                    if (!isUser && message.sources.isNotEmpty() && !message.isStreaming) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Verified Sources:",
                            style = MaterialTheme.typography.labelSmall,
                            color = SomnaRecoveryTeal
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            message.sources.take(4).forEach { src ->
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            if (OrviAiCoachManager.isSafeWebUrl(src.uri)) {
                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(src.uri)).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                                runCatching { context.startActivity(intent) }
                                            }
                                        },
                                    shape = RoundedCornerShape(999.dp),
                                    color = SomnaElevatedCard,
                                    border = BorderStroke(1.dp, SomnaRecoveryTeal.copy(alpha = 0.4f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Public,
                                            contentDescription = null,
                                            tint = SomnaRecoveryTeal,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = src.title,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SomnaTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (message.isStreaming) {
                        Text(
                            text = "Streaming verified response...",
                            style = MaterialTheme.typography.labelSmall,
                            color = SomnaRecoveryTeal
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveVoiceStudioPanel(
    modifier: Modifier,
    bundle: SomnaDashboardBundle,
    permissions: DevicePermissionSnapshot,
    vitals: VitalsSnapshot,
    coachLanguage: CoachLanguageMode,
    liveVoiceState: LiveVoiceState,
    liveVoiceSpeedMode: LiveVoiceSpeedMode,
    liveVoiceProfile: LiveAiVoiceProfile,
    isWorldBriefingReady: Boolean,
    metrics: SomnaLayoutMetrics,
    onSelectLiveVoiceSpeedMode: (LiveVoiceSpeedMode) -> Unit,
    onSelectLiveVoiceGender: (LiveVoiceGender) -> Unit,
    onSelectLiveVoiceProfile: (LiveAiVoiceProfile) -> Unit,
    onStartLiveVoice: () -> Unit,
    onSendLiveVoicePrompt: (String) -> Unit,
    onFlushLiveVoiceTurn: () -> Unit,
    onStopLiveVoice: () -> Unit,
    onRefreshPermissions: () -> Unit
) {
    val context = LocalContext.current
    var permissionDeniedNote by remember { mutableStateOf<String?>(null) }
    var voiceQuickPrompt by rememberSaveable { mutableStateOf("") }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onRefreshPermissions()
        if (granted) {
            permissionDeniedNote = null
            onStartLiveVoice()
        } else {
            permissionDeniedNote = "Microphone permission is required to speak with ZORA Live Voice."
        }
    }

    var elapsedSeconds by remember { mutableLongStateOf(0L) }
    LaunchedEffect(liveVoiceState) {
        if (liveVoiceState is LiveVoiceState.Active) {
            while (true) {
                elapsedSeconds = ((System.currentTimeMillis() - liveVoiceState.startedAtMs) / 1000L).coerceAtLeast(0L)
                delay(1000L)
            }
        } else {
            elapsedSeconds = 0L
        }
    }

    val latestSession = bundle.sessions.firstOrNull()
    val latestRecovery = bundle.recoveryRecords.firstOrNull()
    val stepsToday = vitals.effectiveStepsToday ?: latestRecovery?.stepsCount

    val badgeModelName = (liveVoiceState as? LiveVoiceState.Active)?.activeModelName
        ?: LiveVoiceState.PRIMARY_LIVE_MODEL_NAME

    SomnaGlowCard(
        modifier = modifier,
        glowColor = when (liveVoiceState) {
            is LiveVoiceState.Active -> SomnaRecoveryTeal
            is LiveVoiceState.Error -> SomnaSoftRose
            else -> SomnaPrimaryPurple
        },
        glowAlpha = if (liveVoiceState is LiveVoiceState.Active) 0.24f else 0.14f,
        contentPadding = metrics.cardPadding
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SomnaStatusBadge(
                    text = "${liveVoiceProfile.characterName} • ${liveVoiceSpeedMode.badge}",
                    icon = Icons.Rounded.GraphicEq,
                    tint = if (liveVoiceSpeedMode == LiveVoiceSpeedMode.TURBO) SomnaPrimaryPurple else SomnaRecoveryTeal
                )
                Text(
                    text = when (liveVoiceState) {
                        is LiveVoiceState.Idle -> "Ready"
                        is LiveVoiceState.Connecting -> "Connecting"
                        is LiveVoiceState.Active -> formatCallTimer(elapsedSeconds)
                        is LiveVoiceState.Error -> "Connection Issue"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = when (liveVoiceState) {
                        is LiveVoiceState.Active -> SomnaRecoveryTeal
                        is LiveVoiceState.Connecting -> SomnaWarningAmber
                        is LiveVoiceState.Error -> SomnaSoftRose
                        is LiveVoiceState.Idle -> SomnaTextSecondary
                    }
                )
            }

            // Human Speaking Character centerpiece
            OrviCharacterFace(
                liveVoiceState = liveVoiceState,
                voiceProfile = liveVoiceProfile,
                size = if (metrics.isShortHeight) 168.dp else 212.dp,
                showStateLabel = true
            )

            // Natural Human Voice Selector (Female vs Male + voice style)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SomnaSecondaryBg,
                border = BorderStroke(1.dp, SomnaBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("live_voice_selector_card")
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Face,
                                contentDescription = null,
                                tint = SomnaRecoveryTeal,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Choose Natural Human Voice",
                                style = MaterialTheme.typography.labelLarge,
                                color = SomnaTextPrimary
                            )
                        }
                        Text(
                            text = liveVoiceProfile.gender.malayalamLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = SomnaRecoveryTeal
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiveVoiceGender.entries.forEach { gender ->
                            val selected = liveVoiceProfile.gender == gender
                            val genderAccent = if (gender == LiveVoiceGender.FEMALE) {
                                SomnaPrimaryPurple
                            } else {
                                SomnaRecoveryTeal
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = liveVoiceState !is LiveVoiceState.Connecting) {
                                        onSelectLiveVoiceGender(gender)
                                    }
                                    .testTag("live_voice_gender_${gender.name.lowercase(Locale.US)}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) genderAccent.copy(alpha = 0.2f) else SomnaCard,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) genderAccent.copy(alpha = 0.72f) else SomnaBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = if (selected) genderAccent else SomnaTextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = gender.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) genderAccent else SomnaTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    val genderProfiles = LiveAiVoiceProfile.profilesForGender(liveVoiceProfile.gender)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        genderProfiles.forEach { profile ->
                            val selected = profile == liveVoiceProfile
                            val toneAccent = if (profile.gender == LiveVoiceGender.FEMALE) {
                                SomnaPrimaryPurple
                            } else {
                                SomnaRecoveryTeal
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = liveVoiceState !is LiveVoiceState.Connecting) {
                                        onSelectLiveVoiceProfile(profile)
                                    }
                                    .testTag("live_voice_profile_${profile.name.lowercase(Locale.US)}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) toneAccent.copy(alpha = 0.16f) else SomnaElevatedCard,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) toneAccent.copy(alpha = 0.65f) else SomnaBorder
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 8.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = profile.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) toneAccent else SomnaTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = profile.malayalamSubtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SomnaTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Speed vs Web-Search Live Voice selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiveVoiceSpeedMode.entries.forEach { mode ->
                    val selected = mode == liveVoiceSpeedMode
                    val modeAccent = if (mode == LiveVoiceSpeedMode.TURBO) SomnaPrimaryPurple else SomnaRecoveryTeal
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = liveVoiceState !is LiveVoiceState.Connecting) {
                                onSelectLiveVoiceSpeedMode(mode)
                            }
                            .testTag("live_speed_${mode.name.lowercase(Locale.US)}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) modeAccent.copy(alpha = 0.18f) else SomnaSecondaryBg,
                        border = BorderStroke(
                            1.dp,
                            if (selected) modeAccent.copy(alpha = 0.65f) else SomnaBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) modeAccent else SomnaTextPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = mode.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = SomnaTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (liveVoiceState is LiveVoiceState.Active) {
                val liveBadgeText = when {
                    liveVoiceState.isSearchGrounded ->
                        "AI LIVE • ${liveVoiceProfile.characterName} (${liveVoiceProfile.gender.badge}) • Web Search"
                    else ->
                        "AI LIVE • ${liveVoiceProfile.characterName} (${liveVoiceProfile.gender.badge}) • Fast Voice"
                }
                SomnaStatusBadge(
                    text = liveBadgeText,
                    icon = Icons.Rounded.RecordVoiceOver,
                    tint = SomnaRecoveryTeal
                )
            } else {
                SomnaStatusBadge(
                    text = if (isWorldBriefingReady) {
                        "${liveVoiceProfile.displayName} • $badgeModelName Ready"
                    } else {
                        "${liveVoiceProfile.displayName} • EN & മലയാളം"
                    },
                    icon = Icons.Rounded.Verified,
                    tint = SomnaRecoveryTeal
                )
            }

            Text(
                text = when (liveVoiceState) {
                    is LiveVoiceState.Idle -> "${liveVoiceProfile.characterName} • Human Voice AI (${coachLanguage.label})"
                    is LiveVoiceState.Connecting -> "Connecting ${liveVoiceProfile.characterName}..."
                    is LiveVoiceState.Active -> when (liveVoiceState.voicePhase) {
                        LiveVoicePhase.SPEAKING -> "${liveVoiceProfile.characterName} Is Speaking (${coachLanguage.label})"
                        LiveVoicePhase.LISTENING -> "${liveVoiceProfile.characterName} Is Listening (${coachLanguage.label})"
                    }
                    is LiveVoiceState.Error -> "Unable to Connect Voice"
                },
                style = MaterialTheme.typography.titleLarge,
                color = SomnaTextPrimary,
                textAlign = TextAlign.Center
            )

            if (liveVoiceState is LiveVoiceState.Active && !liveVoiceState.liveCaption.isNullOrBlank()) {
                val captionTint = if (liveVoiceState.voicePhase == LiveVoicePhase.SPEAKING) {
                    SomnaPrimaryPurple
                } else {
                    SomnaRecoveryTeal
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = captionTint.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, captionTint.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("live_voice_caption_pill")
                ) {
                    Text(
                        text = liveVoiceState.liveCaption.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Text(
                text = when (liveVoiceState) {
                    is LiveVoiceState.Idle -> if (liveVoiceSpeedMode == LiveVoiceSpeedMode.TURBO) {
                        "Fast low-latency voice mode — replies right away with zero filler, strictly about what you ask."
                    } else {
                        "Live Web Search mode — verifies live scores, news & 2026/2027 updates while answering only your exact question."
                    }
                    is LiveVoiceState.Connecting -> "Opening low-latency voice stream..."
                    is LiveVoiceState.Active -> when (liveVoiceState.voicePhase) {
                        LiveVoicePhase.SPEAKING -> "Answering directly now. Speak anytime to interrupt or ask a follow-up."
                        LiveVoicePhase.LISTENING -> if (liveVoiceSpeedMode == LiveVoiceSpeedMode.TURBO) {
                            "Mic is live — ask anything clearly for an instant, direct reply."
                        } else {
                            "Mic is live (Web Search) — ask any real-time question for a direct reply."
                        }
                    }
                    is LiveVoiceState.Error -> liveVoiceState.message
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (liveVoiceState is LiveVoiceState.Error) SomnaSoftRose else SomnaTextSecondary,
                textAlign = TextAlign.Center
            )

            if (!permissionDeniedNote.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SomnaWarningAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SomnaWarningAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = permissionDeniedNote.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = SomnaWarningAmber,
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(
                            onClick = {
                                val settingsIntent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                ).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching { context.startActivity(settingsIntent) }
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, SomnaWarningAmber.copy(alpha = 0.6f))
                        ) {
                            Text("Open App Settings", color = SomnaWarningAmber)
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SomnaSecondaryBg,
                border = BorderStroke(1.dp, SomnaBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Optional Health Snapshot (used ONLY if asked)",
                        style = MaterialTheme.typography.labelMedium,
                        color = SomnaPrimaryPurple
                    )
                    Text(
                        text = buildString {
                            append("Sleep: ")
                            append(latestSession?.sleepScore?.let { "$it/100" } ?: "--")
                            append("  •  Recovery: ")
                            append(latestRecovery?.recoveryScore?.let { "$it/100" } ?: "--")
                            append("  •  Steps: ")
                            append(stepsToday?.toString() ?: "--")
                            latestRecovery?.restingHeartRateBpm?.let {
                                append("  •  RHR ${it.roundToLong()} bpm")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextSecondary
                    )
                }
            }

            when (liveVoiceState) {
                is LiveVoiceState.Active -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = voiceQuickPrompt,
                                onValueChange = { voiceQuickPrompt = it },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("live_voice_quick_input"),
                                placeholder = {
                                    Text(
                                        text = when (coachLanguage) {
                                            CoachLanguageMode.MALAYALAM -> "എന്താണ് ചോദിക്കേണ്ടത്? ടൈപ്പ് ചെയ്യൂ..."
                                            else -> "Type an exact question for voice reply..."
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(
                                    onSend = {
                                        if (voiceQuickPrompt.isNotBlank()) {
                                            onSendLiveVoicePrompt(voiceQuickPrompt)
                                            voiceQuickPrompt = ""
                                        }
                                    }
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = SomnaSecondaryBg,
                                    unfocusedContainerColor = SomnaSecondaryBg,
                                    focusedBorderColor = SomnaRecoveryTeal,
                                    unfocusedBorderColor = SomnaBorder,
                                    focusedTextColor = SomnaTextPrimary,
                                    unfocusedTextColor = SomnaTextPrimary,
                                    focusedPlaceholderColor = SomnaTextSecondary,
                                    unfocusedPlaceholderColor = SomnaTextSecondary
                                )
                            )
                            val canSendVoiceText = voiceQuickPrompt.isNotBlank()
                            Surface(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = canSendVoiceText) {
                                        onSendLiveVoicePrompt(voiceQuickPrompt)
                                        voiceQuickPrompt = ""
                                    }
                                    .testTag("live_voice_quick_send_button"),
                                shape = CircleShape,
                                color = if (canSendVoiceText) SomnaRecoveryTeal else SomnaSecondaryBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (canSendVoiceText) SomnaRecoveryTeal else SomnaBorder
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Ask live voice question",
                                        tint = if (canSendVoiceText) SomnaOnAccent else SomnaTextSecondary
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Tap to hear ZORA answer aloud:",
                            style = MaterialTheme.typography.labelSmall,
                            color = SomnaTextSecondary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "കേരളത്തിലെ ഇപ്പോഴത്തെ മുഖ്യമന്ത്രി ആരാണ്? പുതിയ കേരള വാർത്തകളും പറയൂ" to "കേരളം & മുഖ്യമന്ത്രി",
                                "Who is the current Chief Minister & Governor of Kerala right now?" to "Kerala CM & Gov",
                                "ഒരു വിഷയം ലളിതമായി ഉദാഹരണത്തോടെ explain ചെയ്യാമോ?" to "Explain a doubt",
                                "Why does my body feel tired right now?" to "Body fatigue check"
                            ).forEach { (prompt, chipLabel) ->
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onSendLiveVoicePrompt(prompt) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = SomnaElevatedCard,
                                    border = BorderStroke(1.dp, SomnaRecoveryTeal.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = chipLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SomnaRecoveryTeal,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onFlushLiveVoiceTurn,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("coach_reply_now_voice_button"),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, SomnaRecoveryTeal.copy(alpha = 0.65f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = SomnaRecoveryTeal,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Reply Now",
                                color = SomnaRecoveryTeal,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = onStopLiveVoice,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("coach_stop_voice_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SomnaSoftRose,
                                contentColor = SomnaOnAccent
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CallEnd,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "End Call",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }
                    }
                }

                is LiveVoiceState.Connecting -> {
                    OutlinedButton(
                        onClick = onStopLiveVoice,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("coach_cancel_voice_button"),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, SomnaWarningAmber.copy(alpha = 0.6f))
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = SomnaWarningAmber,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Cancel Connecting", color = SomnaWarningAmber, style = MaterialTheme.typography.labelLarge)
                    }
                }

                is LiveVoiceState.Idle,
                is LiveVoiceState.Error -> {
                    if (liveVoiceState is LiveVoiceState.Error &&
                        liveVoiceState.message.contains("Microphone", ignoreCase = true)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val settingsIntent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                ).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching { context.startActivity(settingsIntent) }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("coach_voice_app_settings_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, SomnaWarningAmber.copy(alpha = 0.65f))
                        ) {
                            Text("Open App Settings for Mic Access", color = SomnaWarningAmber)
                        }
                    }
                    Button(
                        onClick = {
                            val hasMic = permissions.hasRecordAudioPermission ||
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                            if (hasMic) {
                                permissionDeniedNote = null
                                onStartLiveVoice()
                            } else {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("coach_start_voice_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SomnaRecoveryTeal,
                            contentColor = SomnaOnAccent
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (liveVoiceState is LiveVoiceState.Error) "Retry Live Voice Call" else "Start Live Voice Call",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Text(
                text = "Wellness coaching only — phone inactivity estimates rest and AI guidance does not replace professional medical advice.",
                style = MaterialTheme.typography.labelSmall,
                color = SomnaTextSecondary.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun formatCallTimer(seconds: Long): String {
    val mins = seconds / 60L
    val secs = seconds % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
