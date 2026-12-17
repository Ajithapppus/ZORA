package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.LiveVoicePhase
import com.example.ai.LiveVoiceState
import com.example.ui.theme.SomnaOnAccent
import com.example.ui.theme.SomnaSecondaryBg
import com.example.ui.theme.SomnaSoftRose
import com.example.ui.theme.SomnaTextPrimary

/**
 * Full-screen non-blocking animated RGB mobile-edge light overlay shown whenever ORVI Live Voice AI
 * is connecting or active, plus a floating live status pill when viewing other tabs.
 */
@Composable
fun LiveVoiceEdgeGlowOverlay(
    liveVoiceState: LiveVoiceState,
    isOnCoachScreen: Boolean,
    onOpenCoach: () -> Unit,
    onStopLiveVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLiveVisible = liveVoiceState is LiveVoiceState.Active ||
        liveVoiceState is LiveVoiceState.Connecting

    AnimatedVisibility(
        visible = isLiveVisible,
        enter = fadeIn(animationSpec = tween(durationMillis = 220)),
        exit = fadeOut(animationSpec = tween(durationMillis = 240)),
        modifier = modifier.fillMaxSize()
    ) {
        val isSpeaking = (liveVoiceState as? LiveVoiceState.Active)?.voicePhase == LiveVoicePhase.SPEAKING
        val isConnecting = liveVoiceState is LiveVoiceState.Connecting

        val infiniteTransition = rememberInfiniteTransition(label = "rgb_edge_light")
        val hueOffsetState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when {
                        isConnecting -> 1800
                        isSpeaking -> 2200
                        else -> 3400
                    },
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "rgb_hue_sweep"
        )
        val pulseStrengthState = infiniteTransition.animateFloat(
            initialValue = if (isSpeaking) 0.78f else 0.68f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (isSpeaking) 550 else 1150,
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "rgb_pulse"
        )

        val baseRgbColors = remember {
            listOf(0f, 52f, 104f, 156f, 208f, 260f, 312f, 360f).map { step ->
                Color.hsv(hue = step % 360f, saturation = 0.96f, value = 1f)
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            // Non-blocking full-perimeter RGB mobile edge light cached in draw phase
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("live_voice_rgb_edge_light")
                    .semantics {
                        contentDescription = "ZORA AI Live RGB edge indicator"
                    }
                    .drawWithCache {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val edgeBrush = Brush.sweepGradient(
                            colors = baseRgbColors,
                            center = center
                        )
                        val outerCorner = CornerRadius(26.dp.toPx(), 26.dp.toPx())
                        val midCorner = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                        val innerCorner = CornerRadius(22.dp.toPx(), 22.dp.toPx())
                        val outerStroke = Stroke(width = 18.dp.toPx())
                        val midStroke = Stroke(width = 8.dp.toPx())
                        val innerStroke = Stroke(width = 3.dp.toPx())

                        onDrawBehind {
                            val pulseStrength = pulseStrengthState.value
                            val rotationDeg = hueOffsetState.value
                            rotate(degrees = rotationDeg, pivot = center) {
                                // Outer ambient edge aura
                                drawRoundRect(
                                    brush = edgeBrush,
                                    cornerRadius = outerCorner,
                                    alpha = (if (isSpeaking) 0.34f else 0.24f) * pulseStrength,
                                    style = outerStroke
                                )
                                // Mid neon edge halo
                                drawRoundRect(
                                    brush = edgeBrush,
                                    cornerRadius = midCorner,
                                    alpha = (if (isSpeaking) 0.68f else 0.52f) * pulseStrength,
                                    style = midStroke
                                )
                                // Crisp inner RGB edge border
                                drawRoundRect(
                                    brush = edgeBrush,
                                    cornerRadius = innerCorner,
                                    alpha = 0.94f * pulseStrength,
                                    style = innerStroke
                                )
                            }
                        }
                    }
            )

            // Always show a live indicator pill when navigating on any other tab
            if (!isOnCoachScreen) {
                val liveLabel = when (liveVoiceState) {
                    is LiveVoiceState.Connecting -> "AI LIVE • Connecting"
                    is LiveVoiceState.Active -> when (liveVoiceState.voicePhase) {
                        LiveVoicePhase.SPEAKING -> "AI LIVE • Speaking"
                        LiveVoicePhase.LISTENING -> "AI LIVE • Listening"
                    }
                    else -> "AI LIVE"
                }

                val activeDotColor = Color.hsv(hue = hueOffsetState.value % 360f, saturation = 0.9f, value = 1f)
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(top = 8.dp, start = 16.dp, end = 16.dp)
                        .height(48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onOpenCoach)
                        .testTag("live_voice_global_pill"),
                    shape = RoundedCornerShape(999.dp),
                    color = SomnaSecondaryBg.copy(alpha = 0.94f),
                    border = BorderStroke(1.5.dp, activeDotColor.copy(alpha = 0.85f)),
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .background(activeDotColor, CircleShape)
                        )
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = activeDotColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = liveLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = SomnaTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onStopLiveVoice)
                                .testTag("live_voice_global_stop_button"),
                            shape = CircleShape,
                            color = SomnaSoftRose.copy(alpha = 0.92f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CallEnd,
                                    contentDescription = "End live AI voice",
                                    tint = SomnaOnAccent,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
