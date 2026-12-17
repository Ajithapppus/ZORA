package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ai.LiveAiVoiceProfile
import com.example.ai.LiveVoicePhase
import com.example.ai.LiveVoiceState

/**
 * Distinct visual character states for ORVI AI voice & chat interactions.
 */
enum class AiCharacterState(val label: String) {
    IDLE("Idle • Ready"),
    CONNECTING("Connecting..."),
    LISTENING("Listening..."),
    SPEAKING("Speaking"),
    ERROR("Disconnected")
}

fun LiveVoiceState.toCharacterState(isChatGenerating: Boolean = false): AiCharacterState = when (this) {
    is LiveVoiceState.Active -> when (voicePhase) {
        LiveVoicePhase.SPEAKING -> AiCharacterState.SPEAKING
        LiveVoicePhase.LISTENING -> AiCharacterState.LISTENING
    }
    is LiveVoiceState.Connecting -> AiCharacterState.CONNECTING
    is LiveVoiceState.Error -> AiCharacterState.ERROR
    is LiveVoiceState.Idle -> if (isChatGenerating) AiCharacterState.SPEAKING else AiCharacterState.IDLE
}

/**
 * Convenience overload driven directly by [LiveVoiceState] and the active [LiveAiVoiceProfile].
 */
@Composable
fun OrviCharacterFace(
    liveVoiceState: LiveVoiceState,
    voiceProfile: LiveAiVoiceProfile = (liveVoiceState as? LiveVoiceState.Active)?.voiceProfile ?: LiveAiVoiceProfile.FEMALE_MAYA,
    size: Dp = 196.dp,
    showStateLabel: Boolean = true,
    isChatGenerating: Boolean = false,
    modifier: Modifier = Modifier
) {
    HumanVoiceCharacter(
        characterState = liveVoiceState.toCharacterState(isChatGenerating = isChatGenerating),
        voiceProfile = voiceProfile,
        size = size,
        showStateLabel = showStateLabel,
        liveCaption = (liveVoiceState as? LiveVoiceState.Active)?.liveCaption,
        modifier = modifier
    )
}

/**
 * Animated human AI companion UI component supporting Idle, Connecting, Listening,
 * Speaking, and Error states with lip-sync mouth movement, blinking eyelids, and breathing.
 */
@Composable
fun OrviCharacterFace(
    characterState: AiCharacterState,
    voiceProfile: LiveAiVoiceProfile = LiveAiVoiceProfile.FEMALE_MAYA,
    size: Dp = 196.dp,
    showStateLabel: Boolean = true,
    modifier: Modifier = Modifier
) {
    HumanVoiceCharacter(
        characterState = characterState,
        voiceProfile = voiceProfile,
        size = size,
        showStateLabel = showStateLabel,
        modifier = modifier
    )
}
