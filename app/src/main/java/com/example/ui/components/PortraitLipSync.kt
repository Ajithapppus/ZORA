package com.example.ui.components

import androidx.annotation.DrawableRes
import com.example.R
import com.example.ai.LiveAiVoiceProfile
import com.example.ai.LiveVoiceGender
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tan

internal const val LIP_SYNC_MESH_COLS = 36
internal const val LIP_SYNC_MESH_ROWS = 36

internal data class PortraitFaceSpec(
    val cropLeft: Int,
    val cropTop: Int,
    val cropSize: Int,
    val mouthCenterX: Float,
    val mouthCenterY: Float,
    val mouthHalfWidth: Float,
    val mouthTiltRad: Float,
    val mouthSmileBow: Float,
    val chinBottomY: Float,
    val neckAnchorY: Float
)

internal val FEMALE_PORTRAIT_SPEC = PortraitFaceSpec(
    cropLeft = 182,
    cropTop = 8,
    cropSize = 440,
    mouthCenterX = 0.510f,
    mouthCenterY = 0.619f,
    mouthHalfWidth = 0.095f,
    mouthTiltRad = -0.197f,
    mouthSmileBow = 0.004f,
    chinBottomY = 0.800f,
    neckAnchorY = 0.950f
)

internal val MALE_PORTRAIT_SPEC = PortraitFaceSpec(
    cropLeft = 216,
    cropTop = 0,
    cropSize = 440,
    mouthCenterX = 0.511f,
    mouthCenterY = 0.609f,
    mouthHalfWidth = 0.086f,
    mouthTiltRad = 0.153f,
    mouthSmileBow = 0.005f,
    chinBottomY = 0.810f,
    neckAnchorY = 0.950f
)

internal fun sinF(rad: Float): Float = sin(rad.toDouble()).toFloat()
internal fun cosF(rad: Float): Float = cos(rad.toDouble()).toFloat()

@DrawableRes
internal fun portraitDrawableForVoice(profile: LiveAiVoiceProfile): Int =
    when (profile.gender) {
        LiveVoiceGender.FEMALE -> R.drawable.orvi_live_female_portrait
        LiveVoiceGender.MALE -> R.drawable.orvi_live_male_portrait
    }

internal fun portraitFaceSpecForVoice(profile: LiveAiVoiceProfile): PortraitFaceSpec =
    when (profile.gender) {
        LiveVoiceGender.FEMALE -> FEMALE_PORTRAIT_SPEC
        LiveVoiceGender.MALE -> MALE_PORTRAIT_SPEC
    }

internal fun seamYNormalized(spec: PortraitFaceSpec, u: Float): Float {
    val maxDx = spec.mouthHalfWidth * 1.45f
    val clampedDx = (u - spec.mouthCenterX).coerceIn(-maxDx, maxDx)
    val chordY = spec.mouthCenterY + clampedDx * tan(spec.mouthTiltRad.toDouble()).toFloat()
    val t = (u - spec.mouthCenterX) / spec.mouthHalfWidth
    val bow = if (abs(t) <= 1f) spec.mouthSmileBow * (1f - t * t) else 0f
    return chordY + bow
}

internal fun lipCornerProfile(s: Float): Float {
    val angle = (PI * 0.5 * abs(s).coerceIn(0f, 1f).toDouble()).toFloat()
    val c = cosF(angle).coerceAtLeast(0f)
    return c.pow(1.35f)
}

internal fun computeJawMeshVerts(
    outVerts: FloatArray,
    widthPx: Float,
    heightPx: Float,
    spec: PortraitFaceSpec,
    openAmount: Float,
    spreadAmount: Float,
    cols: Int = LIP_SYNC_MESH_COLS,
    rows: Int = LIP_SYNC_MESH_ROWS
) {
    val safeOpen = openAmount.coerceIn(0f, 1f)
    val safeSpread = spreadAmount.coerceIn(-0.4f, 0.4f)
    val maxDropPx = safeOpen * 0.052f * heightPx
    val maxSpreadPx = safeSpread * 0.012f * widthPx
    val piF = PI.toFloat()

    var idx = 0
    for (row in 0..rows) {
        val v = row.toFloat() / rows
        for (col in 0..cols) {
            val u = col.toFloat() / cols
            var destX = u * widthPx
            var destY = v * heightPx

            if (safeOpen > 0.005f) {
                val dx = u - spec.mouthCenterX
                val seamV = seamYNormalized(spec, u)
                val depthBelowSeam = v - seamV

                // Pin mouth corners near upper lip rim while widening smoothly on chin
                val chinBlend = ((depthBelowSeam - 0.01f) / 0.12f).coerceIn(0f, 1f)
                val effectiveHorizRadius = spec.mouthHalfWidth * (1.20f + 0.72f * chinBlend)
                val hx = abs(dx) / effectiveHorizRadius
                val horizWeight = if (hx >= 1f) 0f else 0.5f * (1f + cosF(piF * hx))

                if (horizWeight > 0f && v >= seamV - 0.010f && v < spec.neckAnchorY) {
                    val vertProgress = ((spec.neckAnchorY - v) / (spec.neckAnchorY - seamV)).coerceIn(0f, 1f)
                    val vertWeight = vertProgress.pow(0.82f)
                    destY += maxDropPx * horizWeight * vertWeight
                }

                // Subtle horizontal corner spread/pursing near the lip line
                if (abs(depthBelowSeam) < 0.065f) {
                    val cornerDist = abs(dx) / (spec.mouthHalfWidth * 1.35f)
                    if (cornerDist < 1f) {
                        val cornerBell = sinF(piF * cornerDist) *
                            (1f - abs(depthBelowSeam) / 0.065f)
                        val sign = if (dx >= 0f) 1f else -1f
                        destX += sign * maxSpreadPx * cornerBell
                    }
                }
            }

            outVerts[idx++] = destX
            outVerts[idx++] = destY
        }
    }
}
