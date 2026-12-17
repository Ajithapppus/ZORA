package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.SleepJournalVoicePhase
import com.example.ai.SleepJournalVoiceRecorder
import com.example.ui.theme.SomnaBackground
import com.example.ui.theme.SomnaBorder
import com.example.ui.theme.SomnaCard
import com.example.ui.theme.SomnaElevatedCard
import com.example.ui.theme.SomnaOnAccent
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaRecoveryTeal
import com.example.ui.theme.SomnaSoftRose
import com.example.ui.theme.SomnaTextPrimary
import com.example.ui.theme.SomnaTextSecondary
import com.example.ui.theme.SomnaWarningAmber
import kotlinx.coroutines.launch
import java.util.Locale

private val JOURNAL_FOCUS_TAGS = listOf(
    "Morning Feel",
    "Dream Journal",
    "Night Wake"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SleepJournalMicDialog(
    title: String = "Morning Sleep & Dream Journal",
    subtitle: String = "Tap the mic and speak naturally in English or മലയാളം to dictate your morning sleep feel or dream note.",
    initialNotes: String = "",
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val recorder = remember(appContext) { SleepJournalVoiceRecorder(appContext) }
    val voiceState by recorder.state.collectAsStateWithLifecycle()

    DisposableEffect(recorder) {
        onDispose {
            recorder.cancelRecording()
        }
    }

    var notesText by remember(initialNotes) { mutableStateOf(initialNotes.take(500)) }
    var selectedTag by remember { mutableStateOf(JOURNAL_FOCUS_TAGS.first()) }
    var permissionDenied by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDenied = false
            recorder.startRecording()
        } else {
            permissionDenied = true
        }
    }

    val isRecording = voiceState.phase == SleepJournalVoicePhase.RECORDING
    val isTranscribing = voiceState.phase == SleepJournalVoicePhase.TRANSCRIBING
    val formattedTimer = remember(voiceState.elapsedSeconds) {
        val mins = voiceState.elapsedSeconds / 60
        val secs = voiceState.elapsedSeconds % 60
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    AlertDialog(
        onDismissRequest = {
            if (!isTranscribing) {
                recorder.cancelRecording()
                onDismiss()
            }
        },
        containerColor = SomnaElevatedCard,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = null,
                        tint = SomnaPrimaryPurple,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = SomnaTextPrimary
                    )
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SomnaTextSecondary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    JOURNAL_FOCUS_TAGS.forEach { tag ->
                        val isSelected = selectedTag == tag
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedTag = tag
                                val prefix = "[$tag] "
                                if (!notesText.contains("[$tag]")) {
                                    notesText = (if (notesText.isBlank()) prefix else "$notesText\n$prefix")
                                        .take(500)
                                }
                            },
                            label = { Text(tag, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("journal_tag_${tag.lowercase().replace(" ", "_")}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SomnaPrimaryPurple.copy(alpha = 0.22f),
                                selectedLabelColor = SomnaPrimaryPurple,
                                containerColor = SomnaCard,
                                labelColor = SomnaTextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = SomnaBorder,
                                selectedBorderColor = SomnaPrimaryPurple
                            )
                        )
                    }
                }

                // Voice Capture & Live Amplitude Meter Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SomnaBackground,
                    border = BorderStroke(
                        1.dp,
                        when {
                            isRecording -> SomnaSoftRose.copy(alpha = 0.7f)
                            isTranscribing -> SomnaPrimaryPurple.copy(alpha = 0.7f)
                            voiceState.phase == SleepJournalVoicePhase.ERROR -> SomnaWarningAmber.copy(alpha = 0.7f)
                            else -> SomnaBorder
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when (voiceState.phase) {
                                    SleepJournalVoicePhase.RECORDING -> "Recording voice note..."
                                    SleepJournalVoicePhase.TRANSCRIBING -> "Transcribing with ZORA AI..."
                                    SleepJournalVoicePhase.READY -> "Dictation added below"
                                    SleepJournalVoicePhase.ERROR -> "Voice capture notice"
                                    SleepJournalVoicePhase.IDLE -> "Ready to record (up to 90s)"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = when (voiceState.phase) {
                                    SleepJournalVoicePhase.RECORDING -> SomnaSoftRose
                                    SleepJournalVoicePhase.TRANSCRIBING -> SomnaPrimaryPurple
                                    SleepJournalVoicePhase.READY -> SomnaRecoveryTeal
                                    SleepJournalVoicePhase.ERROR -> SomnaWarningAmber
                                    SleepJournalVoicePhase.IDLE -> SomnaTextPrimary
                                }
                            )
                            Text(
                                text = formattedTimer,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isRecording) SomnaSoftRose else SomnaTextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Animated waveform bars driven by microphone RMS amplitude
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val multipliers = listOf(0.45f, 0.75f, 0.95f, 0.65f, 1.0f, 0.8f, 0.6f, 0.9f, 0.55f, 0.7f, 0.85f, 0.5f)
                            multipliers.forEachIndexed { idx, weight ->
                                val rawFraction = if (isRecording) {
                                    (0.18f + voiceState.amplitude * weight * 0.82f).coerceIn(0.18f, 1f)
                                } else if (isTranscribing) {
                                    0.32f + ((idx % 3) * 0.14f)
                                } else {
                                    0.18f
                                }
                                val animatedHeight by animateFloatAsState(
                                    targetValue = rawFraction,
                                    animationSpec = tween(durationMillis = 120),
                                    label = "wave_bar_$idx"
                                )
                                Box(
                                    modifier = Modifier
                                        .width(6.dp)
                                        .height((32f * animatedHeight).dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isRecording -> SomnaSoftRose
                                                isTranscribing -> SomnaPrimaryPurple
                                                else -> SomnaBorder
                                            }
                                        )
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    if (isRecording) {
                                        scope.launch {
                                            recorder.stopAndTranscribe(noteFocusHint = selectedTag)
                                                .onSuccess { transcript ->
                                                    val trimmed = transcript.trim()
                                                    if (trimmed.isNotEmpty()) {
                                                        notesText = if (notesText.isBlank()) {
                                                            trimmed
                                                        } else {
                                                            "$notesText\n$trimmed"
                                                        }.take(500)
                                                    }
                                                }
                                        }
                                    } else {
                                        if (recorder.hasRecordAudioPermission()) {
                                            permissionDenied = false
                                            recorder.startRecording()
                                        } else {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                },
                                enabled = !isTranscribing,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("journal_mic_record_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isRecording) SomnaSoftRose else SomnaPrimaryPurple,
                                    contentColor = SomnaOnAccent
                                )
                            ) {
                                if (isTranscribing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = SomnaOnAccent,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Transcribing...", maxLines = 1)
                                } else if (isRecording) {
                                    Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Stop & Transcribe", maxLines = 1)
                                } else {
                                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (voiceState.hasRecordedAudio) "Re-Record" else "Tap to Record",
                                        maxLines = 1
                                    )
                                }
                            }

                            if (voiceState.hasRecordedAudio && !isRecording) {
                                OutlinedButton(
                                    onClick = {
                                        if (voiceState.isPlayingBack) {
                                            recorder.stopPlayback()
                                        } else {
                                            recorder.playLastRecording()
                                        }
                                    },
                                    enabled = !isTranscribing,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("journal_mic_playback_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, SomnaRecoveryTeal.copy(alpha = 0.6f)),
                                    contentPadding = PaddingValues(horizontal = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = if (voiceState.isPlayingBack) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = if (voiceState.isPlayingBack) "Stop playback" else "Play recorded clip",
                                        tint = SomnaRecoveryTeal,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (voiceState.isPlayingBack) "Stop" else "Play",
                                        color = SomnaRecoveryTeal,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        if (!voiceState.errorMessage.isNullOrBlank()) {
                            Text(
                                text = voiceState.errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = SomnaWarningAmber
                            )
                        }

                        if (permissionDenied) {
                            OutlinedButton(
                                onClick = {
                                    val settingsIntent = Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", context.packageName, null)
                                    )
                                    runCatching { context.startActivity(settingsIntent) }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("journal_open_mic_settings_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SomnaWarningAmber.copy(alpha = 0.65f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = null,
                                    tint = SomnaWarningAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Open App Settings for Microphone",
                                    color = SomnaWarningAmber,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                // Editable Note Text Box (populated by speech or manual edits)
                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it.take(500) },
                    label = { Text("Sleep & Dream Journal (${notesText.length}/500)") },
                    placeholder = { Text("Speak above or type how you slept and any dreams...") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("journal_notes_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SomnaPrimaryPurple,
                        unfocusedBorderColor = SomnaBorder,
                        focusedTextColor = SomnaTextPrimary,
                        unfocusedTextColor = SomnaTextPrimary
                    )
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = SomnaRecoveryTeal,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Saved directly into your latest Sleep Report & PDF exports.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SomnaTextSecondary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = notesText.trim()
                    if (clean.isNotEmpty()) {
                        recorder.cancelRecording()
                        onSave(clean)
                    }
                },
                enabled = notesText.isNotBlank() && !isRecording && !isTranscribing,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("journal_save_note_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SomnaPrimaryPurple,
                    contentColor = SomnaOnAccent
                )
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save Note")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    recorder.cancelRecording()
                    onDismiss()
                },
                enabled = !isTranscribing,
                modifier = Modifier.height(48.dp)
            ) {
                Text("Cancel", color = SomnaTextSecondary)
            }
        }
    )
}
