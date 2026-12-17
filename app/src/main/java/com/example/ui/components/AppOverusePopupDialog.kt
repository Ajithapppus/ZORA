package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SentimentVerySatisfied
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.domain.OveruseDetectionAlert
import com.example.domain.OveruseVoicePersona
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

@Composable
fun AppOverusePopupDialog(
    alert: OveruseDetectionAlert,
    onDismiss: () -> Unit,
    onOpenCustomize: () -> Unit,
    onOpenFunGames: () -> Unit = {},
    onPlayVoice: () -> Unit = {},
    isGeneratingVoice: Boolean = false
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SomnaCard,
            border = BorderStroke(1.5.dp, SomnaWarningAmber.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .optionClickSoundObserver(enabled = UiClickSoundPlayer.isEnabled())
                .testTag("app_overuse_funny_popup_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                SomnaWarningAmber.copy(alpha = 0.14f),
                                SomnaCard,
                                SomnaPrimaryPurple.copy(alpha = 0.08f)
                            )
                        )
                    )
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = SomnaWarningAmber.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, SomnaWarningAmber.copy(alpha = 0.6f)),
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SentimentVerySatisfied,
                            contentDescription = "Funny Malayalam overuse alert",
                            tint = SomnaWarningAmber,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                SomnaStatusBadge(
                    text = when {
                        alert.isPreview -> "Preview • ${alert.appName} (${alert.durationLabel})"
                        alert.isActiveForegroundApp -> {
                            val sessionPart = alert.activeSessionDurationLabel?.let { "$it now • " }.orEmpty()
                            "Using Right Now • ${alert.appName} ($sessionPart${alert.durationLabel} today)"
                        }
                        else -> "${alert.appName} • ${alert.durationLabel} Used"
                    },
                    icon = Icons.Rounded.PhoneAndroid,
                    tint = if (alert.isActiveForegroundApp) SomnaRecoveryTeal else SomnaSoftRose
                )

                if (alert.isMostUsedAppToday || alert.mostUsedAppName != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    val mostUsedText = if (alert.isMostUsedAppToday) {
                        "#1 Most Used Today • ${alert.appName} (${alert.durationLabel})"
                    } else {
                        val durPart = alert.mostUsedAppDurationLabel?.let { " ($it)" }.orEmpty()
                        "#1 Most Used Today: ${alert.mostUsedAppName}$durPart"
                    }
                    SomnaStatusBadge(
                        text = mostUsedText,
                        icon = Icons.Rounded.EmojiEvents,
                        tint = SomnaPrimaryPurple
                    )
                }

                if (alert.voicePersona != OveruseVoicePersona.SILENT) {
                    Spacer(modifier = Modifier.height(6.dp))
                    SomnaStatusBadge(
                        text = "${alert.voicePersona.displayName} • ${alert.voicePersona.malayalamTag}",
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        tint = SomnaWarningAmber
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = alert.headlineMalayalam,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = SomnaTextPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SomnaElevatedCard,
                    border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = alert.funnyMessageMalayalam,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = SomnaTextPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = alert.subtextEnglish,
                    style = MaterialTheme.typography.labelMedium,
                    color = SomnaTextSecondary,
                    textAlign = TextAlign.Center
                )

                if (alert.voicePersona != OveruseVoicePersona.SILENT) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onPlayVoice,
                        enabled = !isGeneratingVoice,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("overuse_popup_play_voice_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SomnaWarningAmber.copy(alpha = 0.6f))
                    ) {
                        if (isGeneratingVoice) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = SomnaWarningAmber
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "വോയ്‌സ് തയ്യാറാക്കുന്നു...",
                                style = MaterialTheme.typography.labelLarge,
                                color = SomnaWarningAmber,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Play Malayalam funny voice",
                                tint = SomnaWarningAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "വോയ്‌സ് കേൾക്കാം (${alert.voicePersona.displayName})",
                                style = MaterialTheme.typography.labelLarge,
                                color = SomnaWarningAmber,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onOpenFunGames,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("overuse_popup_play_games_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SomnaPrimaryPurple,
                        contentColor = SomnaOnAccent
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SportsEsports,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "കളിച്ച് സമയം മാറ്റാം (Fun Games)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("overuse_popup_dismiss_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SomnaRecoveryTeal.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = "ശരി, ബ്രേക്ക് എടുക്കാം!",
                        style = MaterialTheme.typography.labelLarge,
                        color = SomnaRecoveryTeal,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = onOpenCustomize,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("overuse_popup_customize_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SomnaBorder)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = SomnaPrimaryPurple,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Customize Voice, Limit & Message",
                        style = MaterialTheme.typography.labelLarge,
                        color = SomnaTextPrimary
                    )
                }
            }
        }
    }
}
