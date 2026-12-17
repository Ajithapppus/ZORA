package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ai.LiveAiVoiceProfile
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaRecoveryTeal
import com.example.ui.theme.SomnaSoftRose
import com.example.ui.theme.SomnaWarningAmber
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs

/**
 * Lifelike animated real-person companion portrait for ORVI Live AI Voice & Chat.
 * Displays the user's selected Female/Male portrait with smooth 3D head movement, breathing,
 * voice-synced studio lighting, and real-time jaw-split lip-sync mouth animation on replies.
 */
@Composable
fun HumanVoiceCharacter(
    characterState: AiCharacterState,
    voiceProfile: LiveAiVoiceProfile = LiveAiVoiceProfile.FEMALE_MAYA,
    size: Dp = 196.dp,
    showStateLabel: Boolean = true,
    liveCaption: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val transition = rememberInfiniteTransition(label = "human_ai_character")
    val piF = PI.toFloat()

    val breathPulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (characterState) {
                    AiCharacterState.SPEAKING -> 720
                    AiCharacterState.LISTENING -> 1250
                    AiCharacterState.CONNECTING -> 680
                    else -> 2400
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "human_breath"
    )

    val speechPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 8f * piF,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "human_speech_phase"
    )

    val listenWave by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1550, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "human_listen_wave"
    )

    val glanceOffset by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "human_glance"
    )

    var captionAccentTarget by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(liveCaption, characterState) {
        if (characterState == AiCharacterState.SPEAKING && !liveCaption.isNullOrBlank()) {
            captionAccentTarget = 1f
            delay(220L)
            captionAccentTarget = 0f
        } else {
            captionAccentTarget = 0f
        }
    }
    val captionAccent by animateFloatAsState(
        targetValue = captionAccentTarget,
        animationSpec = tween(durationMillis = 140),
        label = "caption_syllable_boost"
    )

    val speakingGate by animateFloatAsState(
        targetValue = if (characterState == AiCharacterState.SPEAKING) 1f else 0f,
        animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing),
        label = "speaking_mouth_gate"
    )

    val targetScale = when (characterState) {
        AiCharacterState.SPEAKING -> 1.045f
        AiCharacterState.LISTENING -> 1.025f
        AiCharacterState.CONNECTING -> 1.015f
        else -> 1.0f
    }
    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "human_scale"
    )

    val targetAccent = when (characterState) {
        AiCharacterState.SPEAKING -> SomnaPrimaryPurple
        AiCharacterState.LISTENING -> SomnaRecoveryTeal
        AiCharacterState.CONNECTING -> SomnaWarningAmber
        AiCharacterState.ERROR -> SomnaSoftRose
        AiCharacterState.IDLE -> SomnaPrimaryPurple
    }
    val accent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 320),
        label = "human_accent"
    )

    val portraitRes = portraitDrawableForVoice(voiceProfile)
    val faceSpec = portraitFaceSpecForVoice(voiceProfile)
    val stateDesc = when (characterState) {
        AiCharacterState.SPEAKING -> "${voiceProfile.characterName} human AI character is speaking with mouth animation"
        AiCharacterState.LISTENING -> "${voiceProfile.characterName} human AI character is listening to you"
        AiCharacterState.CONNECTING -> "${voiceProfile.characterName} human AI character is connecting"
        AiCharacterState.ERROR -> "${voiceProfile.characterName} voice connection error"
        AiCharacterState.IDLE -> "${voiceProfile.characterName} human AI character is ready"
    }

    // Multi-syllable conversational lip envelope (vowels + consonant closures + phrase cadence)
    val phrasingEnvelope = 0.56f + 0.44f * cosF(speechPhase * 0.42f).coerceAtLeast(-0.4f)
    val w1 = abs(sinF(speechPhase * 1.45f)) * 0.52f
    val w2 = abs(sinF(speechPhase * 2.75f + 0.85f)) * 0.30f
    val w3 = abs(sinF(speechPhase * 4.20f + 1.65f)) * 0.18f
    val rawArticulation = ((w1 + w2 + w3) * phrasingEnvelope + captionAccent * 0.22f)
        .coerceIn(0.05f, 1.0f)
    val mouthOpen = (rawArticulation * speakingGate).coerceIn(0f, 1f)
    val mouthSpread = sinF(speechPhase * 1.9f + 0.5f) * 0.32f * speakingGate

    val tiltZ = when (characterState) {
        AiCharacterState.SPEAKING -> glanceOffset * 1.7f + sinF(speechPhase * 0.55f) * 1.0f
        AiCharacterState.LISTENING -> glanceOffset * 2.4f
        AiCharacterState.CONNECTING -> glanceOffset * 1.3f
        AiCharacterState.IDLE -> glanceOffset * 0.65f
        AiCharacterState.ERROR -> -1.5f
    }
    val headTurnY = when (characterState) {
        AiCharacterState.SPEAKING -> sinF(speechPhase * 0.45f) * 4.0f
        AiCharacterState.LISTENING -> glanceOffset * 2.8f
        AiCharacterState.CONNECTING -> sinF(listenWave * 2f * piF) * 2.4f
        else -> glanceOffset * 1.0f
    }
    val headPitchX = when (characterState) {
        AiCharacterState.SPEAKING -> (mouthOpen - 0.35f) * 3.4f
        AiCharacterState.LISTENING -> sinF(listenWave * 2f * piF) * 1.4f
        else -> (breathPulse - 1f) * 7f
    }
    val floatYPx = when (characterState) {
        AiCharacterState.SPEAKING -> -mouthOpen * 4.5f
        AiCharacterState.LISTENING -> (breathPulse - 1f) * 20f
        AiCharacterState.IDLE -> (breathPulse - 1f) * 14f
        else -> 0f
    }
    val innerPortraitScale = when (characterState) {
        AiCharacterState.SPEAKING -> 1.04f + mouthOpen * 0.025f
        AiCharacterState.LISTENING -> 1.03f + (breathPulse - 1f) * 0.14f
        else -> 1.02f + (breathPulse - 1f) * 0.10f
    }

    val portraitSize = size * 0.80f

    Column(
        modifier = modifier
            .testTag("orvi_character_face")
            .semantics { contentDescription = stateDesc },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = animatedScale
                    scaleY = animatedScale
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                val r = this.size.minDimension / 2f
                val portraitRadius = r * 0.80f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(
                                alpha = when (characterState) {
                                    AiCharacterState.SPEAKING -> 0.48f + mouthOpen * 0.18f
                                    AiCharacterState.LISTENING -> 0.36f
                                    AiCharacterState.CONNECTING -> 0.30f
                                    else -> 0.22f
                                }
                            ),
                            accent.copy(alpha = 0.09f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = r * breathPulse
                    ),
                    center = Offset(cx, cy),
                    radius = r * breathPulse
                )

                if (characterState == AiCharacterState.LISTENING) {
                    listOf(listenWave, (listenWave + 0.5f) % 1f).forEach { progress ->
                        drawCircle(
                            color = accent.copy(alpha = (1f - progress) * 0.56f),
                            radius = portraitRadius + r * 0.19f * progress,
                            center = Offset(cx, cy),
                            style = Stroke(width = r * 0.022f)
                        )
                    }
                }

                if (characterState == AiCharacterState.CONNECTING) {
                    val sweepStart = (listenWave * 360f) % 360f
                    drawArc(
                        color = accent.copy(alpha = 0.85f),
                        startAngle = sweepStart,
                        sweepAngle = 105f,
                        useCenter = false,
                        topLeft = Offset(cx - portraitRadius - r * 0.06f, cy - portraitRadius - r * 0.06f),
                        size = Size((portraitRadius + r * 0.06f) * 2f, (portraitRadius + r * 0.06f) * 2f),
                        style = Stroke(width = r * 0.03f, cap = StrokeCap.Round)
                    )
                }

                if (characterState == AiCharacterState.SPEAKING) {
                    val rippleProgress = (speechPhase / (8f * piF)) % 1f
                    drawCircle(
                        color = accent.copy(alpha = (1f - rippleProgress) * 0.45f),
                        radius = portraitRadius + r * 0.17f * rippleProgress,
                        center = Offset(cx, cy),
                        style = Stroke(width = r * 0.020f)
                    )
                    drawCircle(
                        color = accent.copy(alpha = 0.44f + mouthOpen * 0.30f),
                        radius = portraitRadius + r * (0.04f + mouthOpen * 0.07f),
                        center = Offset(cx, cy),
                        style = Stroke(width = r * 0.028f)
                    )
                    val barW = r * 0.045f
                    val maxBarH = r * 0.36f
                    for (i in 0..2) {
                        val factor = 0.28f + 0.72f * abs(sinF(speechPhase * 1.45f + i * 0.95f))
                        val barH = maxBarH * factor
                        val xL = cx - portraitRadius - r * (0.09f + i * 0.055f)
                        val xR = cx + portraitRadius + r * (0.09f + i * 0.055f) - barW
                        drawRoundRect(
                            color = accent.copy(alpha = 0.92f - i * 0.22f),
                            topLeft = Offset(xL, cy - barH / 2f),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                        drawRoundRect(
                            color = accent.copy(alpha = 0.92f - i * 0.22f),
                            topLeft = Offset(xR, cy - barH / 2f),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(portraitSize)
                    .clip(CircleShape)
                    .background(Color(0xFF141A2C)),
                contentAlignment = Alignment.Center
            ) {
                Crossfade(
                    targetState = portraitRes,
                    animationSpec = tween(durationMillis = 320),
                    label = "portrait_gender_crossfade"
                ) { resId ->
                    val croppedBitmap = remember(resId, faceSpec) {
                        runCatching {
                            val opts = BitmapFactory.Options().apply {
                                inPreferredConfig = Bitmap.Config.ARGB_8888
                            }
                            val full = BitmapFactory.decodeResource(context.resources, resId, opts)
                            if (full != null &&
                                faceSpec.cropLeft + faceSpec.cropSize <= full.width &&
                                faceSpec.cropTop + faceSpec.cropSize <= full.height
                            ) {
                                Bitmap.createBitmap(
                                    full,
                                    faceSpec.cropLeft,
                                    faceSpec.cropTop,
                                    faceSpec.cropSize,
                                    faceSpec.cropSize
                                ).also {
                                    if (it !== full) full.recycle()
                                }
                            } else {
                                full
                            }
                        }.getOrNull()
                    }

                    if (croppedBitmap != null) {
                        val meshVerts = remember(resId) {
                            FloatArray((LIP_SYNC_MESH_COLS + 1) * (LIP_SYNC_MESH_ROWS + 1) * 2)
                        }
                        val bitmapPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
                        val mouthPath = remember { Path() }
                        val teethPath = remember { Path() }
                        val upperFaceClip = remember { Path() }

                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    cameraDistance = 14f * density
                                    scaleX = innerPortraitScale
                                    scaleY = innerPortraitScale
                                    rotationZ = tiltZ
                                    rotationY = headTurnY
                                    rotationX = headPitchX
                                    translationY = floatYPx
                                }
                        ) {
                            val w = this.size.width
                            val h = this.size.height

                            if (mouthOpen <= 0.015f) {
                                drawIntoCanvas { canvas ->
                                    canvas.nativeCanvas.drawBitmap(
                                        croppedBitmap,
                                        Rect(0, 0, croppedBitmap.width, croppedBitmap.height),
                                        RectF(0f, 0f, w, h),
                                        bitmapPaint
                                    )
                                }
                            } else {
                                // Pass 1: Warped lower jaw + chin mesh moving down smoothly
                                computeJawMeshVerts(
                                    outVerts = meshVerts,
                                    widthPx = w,
                                    heightPx = h,
                                    spec = faceSpec,
                                    openAmount = mouthOpen,
                                    spreadAmount = mouthSpread
                                )
                                drawIntoCanvas { canvas ->
                                    canvas.nativeCanvas.drawBitmapMesh(
                                        croppedBitmap,
                                        LIP_SYNC_MESH_COLS,
                                        LIP_SYNC_MESH_ROWS,
                                        meshVerts,
                                        0,
                                        null,
                                        0,
                                        bitmapPaint
                                    )
                                }

                                // Pass 2: Shaded inner mouth cavity + subtle teeth & tongue hint
                                val effectiveHalfW = faceSpec.mouthHalfWidth * (1f + mouthSpread * 0.14f)
                                val steps = 20
                                mouthPath.reset()
                                for (i in 0..steps) {
                                    val s = -1f + 2f * (i.toFloat() / steps)
                                    val u = faceSpec.mouthCenterX + s * effectiveHalfW
                                    val liftY = mouthOpen * 0.003f * (1f - s * s) * h
                                    val px = u * w
                                    val py = seamYNormalized(faceSpec, u) * h - liftY
                                    if (i == 0) mouthPath.moveTo(px, py) else mouthPath.lineTo(px, py)
                                }
                                for (i in steps downTo 0) {
                                    val s = -1f + 2f * (i.toFloat() / steps)
                                    val u = faceSpec.mouthCenterX + s * effectiveHalfW
                                    val profile = lipCornerProfile(s)
                                    val dropPx = mouthOpen * 0.050f * profile * h
                                    val px = u * w
                                    val py = seamYNormalized(faceSpec, u) * h + dropPx
                                    mouthPath.lineTo(px, py)
                                }
                                mouthPath.close()

                                val cavityTopY = (faceSpec.mouthCenterY - 0.015f) * h
                                val cavityBottomY = (faceSpec.mouthCenterY + 0.055f) * h
                                drawPath(
                                    path = mouthPath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFF170608),
                                            Color(0xFF2D0D10),
                                            Color(0xFF47161B)
                                        ),
                                        startY = cavityTopY,
                                        endY = cavityBottomY
                                    )
                                )

                                clipPath(mouthPath) {
                                    if (mouthOpen > 0.22f) {
                                        val teethAlpha = ((mouthOpen - 0.22f) / 0.78f).coerceIn(0f, 1f) * 0.76f
                                        teethPath.reset()
                                        val teethHalfW = effectiveHalfW * 0.68f
                                        for (i in 0..12) {
                                            val s = -1f + 2f * (i.toFloat() / 12)
                                            val u = faceSpec.mouthCenterX + s * teethHalfW
                                            val px = u * w
                                            val py = seamYNormalized(faceSpec, u) * h - 0.003f * h
                                            if (i == 0) teethPath.moveTo(px, py) else teethPath.lineTo(px, py)
                                        }
                                        for (i in 12 downTo 0) {
                                            val s = -1f + 2f * (i.toFloat() / 12)
                                            val u = faceSpec.mouthCenterX + s * teethHalfW
                                            val arch = cosF(piF * 0.44f * abs(s))
                                            val teethDrop = (0.011f + 0.009f * mouthOpen) * arch * h
                                            val px = u * w
                                            val py = seamYNormalized(faceSpec, u) * h + teethDrop
                                            teethPath.lineTo(px, py)
                                        }
                                        teethPath.close()
                                        drawPath(
                                            path = teethPath,
                                            brush = Brush.verticalGradient(
                                                colors = listOf(
                                                    Color(0xFF9F847E).copy(alpha = teethAlpha * 0.65f),
                                                    Color(0xFFE5D8D1).copy(alpha = teethAlpha),
                                                    Color(0xFFD6C4BC).copy(alpha = teethAlpha * 0.9f)
                                                ),
                                                startY = cavityTopY,
                                                endY = cavityTopY + 0.025f * h
                                            )
                                        )
                                    }

                                    if (mouthOpen > 0.32f) {
                                        val tongueAlpha = ((mouthOpen - 0.32f) / 0.68f).coerceIn(0f, 1f) * 0.55f
                                        val tongueCx = faceSpec.mouthCenterX * w
                                        val tongueCy = (faceSpec.mouthCenterY + 0.036f * mouthOpen) * h
                                        drawOval(
                                            color = Color(0xFF7D3438).copy(alpha = tongueAlpha),
                                            topLeft = Offset(tongueCx - effectiveHalfW * 0.45f * w, tongueCy - 0.014f * h),
                                            size = Size(effectiveHalfW * 0.90f * w, 0.028f * h)
                                        )
                                    }
                                }

                                drawPath(
                                    path = mouthPath,
                                    color = Color(0xFF280B0E).copy(alpha = 0.52f),
                                    style = Stroke(width = 1.4.dp.toPx())
                                )

                                // Pass 3: Crisp stationary upper face (eyes, nose, mustache, upper lip)
                                upperFaceClip.reset()
                                upperFaceClip.moveTo(0f, 0f)
                                upperFaceClip.lineTo(w, 0f)
                                upperFaceClip.lineTo(w, seamYNormalized(faceSpec, 1f) * h)
                                for (i in 16 downTo 0) {
                                    val s = -1f + 2f * (i.toFloat() / 16)
                                    val u = faceSpec.mouthCenterX + s * effectiveHalfW
                                    val liftY = mouthOpen * 0.003f * (1f - s * s) * h
                                    upperFaceClip.lineTo(u * w, seamYNormalized(faceSpec, u) * h - liftY)
                                }
                                upperFaceClip.lineTo(0f, seamYNormalized(faceSpec, 0f) * h)
                                upperFaceClip.close()

                                clipPath(upperFaceClip) {
                                    drawIntoCanvas { canvas ->
                                        canvas.nativeCanvas.drawBitmap(
                                            croppedBitmap,
                                            Rect(0, 0, croppedBitmap.width, croppedBitmap.height),
                                            RectF(0f, 0f, w, h),
                                            bitmapPaint
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Image(
                            painter = painterResource(id = resId),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alignment = BiasAlignment(horizontalBias = 0.08f, verticalBias = -0.34f),
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    cameraDistance = 14f * density
                                    scaleX = 1.12f
                                    scaleY = 1.12f
                                    rotationZ = tiltZ
                                    rotationY = headTurnY
                                    rotationX = headPitchX
                                    translationY = floatYPx
                                }
                        )
                    }
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = this.size.minDimension / 2f
                    val glowAlpha = when (characterState) {
                        AiCharacterState.SPEAKING -> 0.14f + mouthOpen * 0.24f
                        AiCharacterState.LISTENING -> 0.12f + (breathPulse - 0.94f) * 0.8f
                        AiCharacterState.CONNECTING -> 0.14f
                        AiCharacterState.ERROR -> 0.22f
                        AiCharacterState.IDLE -> 0.06f
                    }
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent,
                                accent.copy(alpha = glowAlpha)
                            )
                        )
                    )
                    drawCircle(
                        color = accent.copy(alpha = if (characterState == AiCharacterState.SPEAKING) 0.96f else 0.88f),
                        radius = r - r * 0.018f,
                        center = Offset(r, r),
                        style = Stroke(width = r * 0.036f)
                    )
                }
            }
        }

        if (showStateLabel) {
            AnimatedContent(
                targetState = characterState to voiceProfile.characterName,
                transitionSpec = {
                    fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(220))
                },
                label = "human_character_state_pill"
            ) { (state, name) ->
                val pillText = when (state) {
                    AiCharacterState.IDLE -> "$name • Ready (${voiceProfile.gender.badge})"
                    AiCharacterState.CONNECTING -> "$name • Connecting..."
                    AiCharacterState.LISTENING -> "$name • Listening..."
                    AiCharacterState.SPEAKING -> "$name • Speaking"
                    AiCharacterState.ERROR -> "$name • Disconnected"
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.58f)),
                    modifier = Modifier.testTag("orvi_character_state_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = accent,
                            modifier = Modifier.size(7.dp)
                        ) {}
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = pillText,
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                    }
                }
            }
        }
    }
}
