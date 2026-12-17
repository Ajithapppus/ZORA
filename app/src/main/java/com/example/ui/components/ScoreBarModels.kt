package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.SomnaAwakeAmber
import com.example.ui.theme.SomnaBorder
import com.example.ui.theme.SomnaCard
import com.example.ui.theme.SomnaDeepSleepBlue
import com.example.ui.theme.SomnaElevatedCard
import com.example.ui.theme.SomnaLightSleepCyan
import com.example.ui.theme.SomnaOnAccent
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaRecoveryTeal
import com.example.ui.theme.SomnaRemViolet
import com.example.ui.theme.SomnaSoftRose
import com.example.ui.theme.SomnaTextPrimary
import com.example.ui.theme.SomnaTextSecondary
import com.example.ui.theme.SomnaWarningAmber
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class ScoreBarModel(
    val id: String,
    val displayName: String,
    val tagline: String
) {
    CLASSIC_ARC(
        id = "classic_arc",
        displayName = "Classic Glow Ring",
        tagline = "Smooth 270° luminous arc"
    ),
    CHRONO_SEGMENTED(
        id = "chrono_segmented",
        displayName = "Chrono 24-Tick Dial",
        tagline = "Crisp 24-segment watch bezel"
    ),
    NEON_ORBIT(
        id = "neon_orbit",
        displayName = "Neon Double Orbit",
        tagline = "Dual concentric halo rings"
    ),
    SPEEDOMETER_TACH(
        id = "speedometer_tach",
        displayName = "Precision Tachometer",
        tagline = "Sweep dial with live needle"
    ),
    LIQUID_WAVE(
        id = "liquid_wave",
        displayName = "Liquid Aqua Orb",
        tagline = "Animated rising wave sphere"
    ),
    AURORA_PILL(
        id = "aurora_pill",
        displayName = "Aurora Gradient Bar",
        tagline = "Sleek full-width capsule meter"
    ),
    EQUALIZER_BLOCKS(
        id = "equalizer_blocks",
        displayName = "Kinetic 10-Block Meter",
        tagline = "Stepped 10-cell power bars"
    ),
    HEXA_SHIELD(
        id = "hexa_shield",
        displayName = "Hexagon Pulse Frame",
        tagline = "Geometric six-sided core ring"
    ),
    SOLAR_ECLIPSE(
        id = "solar_eclipse",
        displayName = "Solar Eclipse Corona",
        tagline = "Sunburst rays & glowing halo"
    ),
    COMPASS_DIAMOND(
        id = "compass_diamond",
        displayName = "Compass Star Gauge",
        tagline = "Rotated diamond frame & star"
    ),
    BIKE_SPEEDOMETER(
        id = "bike_speedometer",
        displayName = "Bike Speedometer",
        tagline = "Moto RPM cluster & redline sweep"
    );

    companion object {
        fun fromRaw(raw: String?): ScoreBarModel {
            if (raw.isNullOrBlank()) return CLASSIC_ARC
            return entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) || it.id.equals(raw, ignoreCase = true)
            } ?: CLASSIC_ARC
        }
    }
}

enum class ScoreBarSizeScale(
    val label: String,
    val multiplier: Float
) {
    COMPACT("Compact", 0.88f),
    BALANCED("Balanced", 1.00f),
    LARGE("Bold XL", 1.14f);

    companion object {
        fun fromRaw(raw: String?): ScoreBarSizeScale =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BALANCED
    }
}

enum class ScoreBarThickness(
    val label: String,
    val multiplier: Float
) {
    SLIM("Slim", 0.72f),
    STANDARD("Standard", 1.00f),
    THICK("Thick", 1.38f);

    companion object {
        fun fromRaw(raw: String?): ScoreBarThickness =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STANDARD
    }
}

enum class ScoreBarColorStyle(
    val label: String,
    val description: String
) {
    THEME_DEFAULT("Theme", "Matches card accent"),
    SCORE_DYNAMIC("Dynamic", "Shifts by score tier"),
    AURORA_GOLD("Solar Gold", "Warm amber glow"),
    OCEAN_CYAN("Bio Cyan", "Cool cyan-teal"),
    CRIMSON_GLOW("Velvet Rose", "Coral & rem violet");

    companion object {
        fun fromRaw(raw: String?): ScoreBarColorStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: THEME_DEFAULT
    }
}

@Immutable
data class ScoreBarConfig(
    val model: ScoreBarModel = ScoreBarModel.CLASSIC_ARC,
    val sizeScale: ScoreBarSizeScale = ScoreBarSizeScale.BALANCED,
    val thickness: ScoreBarThickness = ScoreBarThickness.STANDARD,
    val colorStyle: ScoreBarColorStyle = ScoreBarColorStyle.THEME_DEFAULT,
    val showGlow: Boolean = true,
    val showPercentUnit: Boolean = false,
    val animateMotion: Boolean = true
)

val LocalScoreBarConfig = staticCompositionLocalOf { ScoreBarConfig() }

@Composable
fun resolveScoreBarAccentColor(
    baseAccentColor: Color,
    score: Long?,
    colorStyle: ScoreBarColorStyle
): Color = when (colorStyle) {
    ScoreBarColorStyle.THEME_DEFAULT -> baseAccentColor
    ScoreBarColorStyle.SCORE_DYNAMIC -> when {
        score == null -> baseAccentColor
        score >= 85L -> SomnaRecoveryTeal
        score >= 70L -> SomnaPrimaryPurple
        score >= 50L -> SomnaWarningAmber
        else -> SomnaSoftRose
    }
    ScoreBarColorStyle.AURORA_GOLD -> SomnaAwakeAmber
    ScoreBarColorStyle.OCEAN_CYAN -> SomnaLightSleepCyan
    ScoreBarColorStyle.CRIMSON_GLOW -> SomnaRemViolet
}

internal fun computeAnimatedDisplayScore(
    targetScore: Long?,
    animatedFraction: Float
): Int? {
    if (targetScore == null) return null
    val clampedTarget = targetScore.coerceIn(0L, 100L).toInt()
    val clampedFraction = animatedFraction.coerceIn(0f, 1f)
    val targetFraction = clampedTarget / 100f
    if (abs(clampedFraction - targetFraction) <= 0.004f) {
        return clampedTarget
    }
    return (clampedFraction * 100f).roundToInt().coerceIn(0, 100)
}

@Composable
fun CustomizableScoreBar(
    score: Long?,
    label: String,
    accentColor: Color,
    model: ScoreBarModel,
    modifier: Modifier = Modifier,
    size: Dp = 112.dp,
    strokeWidth: Dp = 10.dp,
    config: ScoreBarConfig = LocalScoreBarConfig.current.copy(model = model),
    applySizeScale: Boolean = true,
    animateFromZeroOnAppear: Boolean = true
) {
    val effectiveSize = if (applySizeScale) {
        (size * config.sizeScale.multiplier).coerceIn(64.dp, 196.dp)
    } else {
        size
    }
    val effectiveStroke = (strokeWidth * config.thickness.multiplier).coerceIn(3.dp, 18.dp)
    val resolvedAccent = resolveScoreBarAccentColor(
        baseAccentColor = accentColor,
        score = score,
        colorStyle = config.colorStyle
    )
    val targetFraction = score?.coerceIn(0L, 100L)?.toFloat()?.div(100f) ?: 0f
    val animFraction = remember(model, animateFromZeroOnAppear) {
        Animatable(if (animateFromZeroOnAppear) 0f else targetFraction)
    }
    LaunchedEffect(targetFraction, model, config.animateMotion) {
        if (targetFraction <= 0f) {
            animFraction.snapTo(0f)
        } else {
            animFraction.animateTo(
                targetValue = targetFraction,
                animationSpec = tween(
                    durationMillis = if (config.animateMotion) 1250 else 360,
                    easing = FastOutSlowInEasing
                )
            )
        }
    }
    val animatedFraction = animFraction.value
    val animatedScoreInt = computeAnimatedDisplayScore(score, animatedFraction)

    val needsContinuousMotion = config.animateMotion && (
        model == ScoreBarModel.LIQUID_WAVE ||
            model == ScoreBarModel.NEON_ORBIT ||
            model == ScoreBarModel.SOLAR_ECLIPSE
        )

    val phaseState = if (needsContinuousMotion) {
        rememberInfiniteTransition(label = "score_bar_motion").animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "score_bar_phase"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val redlineColor = SomnaSoftRose
    val shiftAmberColor = SomnaWarningAmber
    val shiftTealColor = SomnaRecoveryTeal
    val trackColor = SomnaBorder
    val cardColor = SomnaCard
    val scoreTextColor = SomnaTextPrimary
    val labelTextColor = SomnaTextSecondary
    val scoreDisplayText = animatedScoreInt?.let { value ->
        if (config.showPercentUnit) "$value%" else value.toString()
    } ?: "--"

    val isLinearStyle = model == ScoreBarModel.AURORA_PILL || model == ScoreBarModel.EQUALIZER_BLOCKS

    if (isLinearStyle) {
        val barHeight = when {
            effectiveSize >= 140.dp -> (22.dp * config.thickness.multiplier).coerceIn(14.dp, 28.dp)
            effectiveSize <= 80.dp -> (12.dp * config.thickness.multiplier).coerceIn(8.dp, 16.dp)
            else -> (16.dp * config.thickness.multiplier).coerceIn(10.dp, 22.dp)
        }
        val glowModifier = if (config.showGlow && score != null) {
            Modifier.drawWithCache {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val radius = (this.size.maxDimension * 0.6f).coerceAtLeast(1f)
                val brush = Brush.radialGradient(
                    colors = listOf(
                        resolvedAccent.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                )
                onDrawBehind {
                    drawCircle(brush = brush, center = center, radius = radius)
                }
            }
        } else {
            Modifier
        }

        Column(
            modifier = modifier
                .then(glowModifier)
                .fillMaxWidth()
                .widthIn(max = if (applySizeScale) (effectiveSize * 1.65f).coerceAtLeast(148.dp) else 156.dp)
                .heightIn(min = if (effectiveSize <= 80.dp) 62.dp else (effectiveSize * 0.72f))
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = scoreDisplayText,
                    style = when {
                        effectiveSize >= 140.dp -> MaterialTheme.typography.displaySmall
                        effectiveSize <= 82.dp -> MaterialTheme.typography.titleLarge
                        else -> MaterialTheme.typography.headlineLarge
                    },
                    color = scoreTextColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = labelTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 3.dp, start = 6.dp)
                )
            }
            Spacer(modifier = Modifier.height(if (effectiveSize <= 80.dp) 5.dp else 8.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight)
            ) {
                when (model) {
                    ScoreBarModel.AURORA_PILL -> drawAuroraPillBar(
                        fraction = animatedFraction,
                        hasScore = score != null,
                        accentColor = resolvedAccent,
                        trackColor = trackColor,
                        highlightColor = scoreTextColor
                    )
                    ScoreBarModel.EQUALIZER_BLOCKS -> drawEqualizerBlocksBar(
                        fraction = animatedFraction,
                        hasScore = score != null,
                        accentColor = resolvedAccent,
                        trackColor = trackColor
                    )
                    else -> Unit
                }
            }
            Spacer(modifier = Modifier.height(if (effectiveSize <= 80.dp) 4.dp else 6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("0", style = MaterialTheme.typography.labelSmall, color = labelTextColor.copy(alpha = 0.7f))
                Text(
                    text = if (animatedScoreInt != null) "$animatedScoreInt/100" else "--/100",
                    style = MaterialTheme.typography.labelSmall,
                    color = resolvedAccent,
                    fontWeight = FontWeight.SemiBold
                )
                Text("100", style = MaterialTheme.typography.labelSmall, color = labelTextColor.copy(alpha = 0.7f))
            }
        }
        return
    }

    val haloModifier = if (config.showGlow && score != null) {
        Modifier.drawWithCache {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val radius = (this.size.minDimension * 0.62f).coerceAtLeast(1f)
            val brush = Brush.radialGradient(
                colors = listOf(
                    resolvedAccent.copy(alpha = 0.24f),
                    Color.Transparent
                ),
                center = center,
                radius = radius
            )
            onDrawBehind {
                drawCircle(brush = brush, center = center, radius = radius)
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(haloModifier)
            .size(effectiveSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(effectiveSize)) {
            val strokePx = effectiveStroke.toPx()
            val hasScore = score != null
            when (model) {
                ScoreBarModel.CLASSIC_ARC -> drawClassicArc(
                    fraction = animatedFraction,
                    hasScore = hasScore,
                    strokePx = strokePx,
                    accentColor = resolvedAccent,
                    trackColor = trackColor
                )
                ScoreBarModel.CHRONO_SEGMENTED -> drawChronoSegmentedDial(
                    fraction = animatedFraction,
                    hasScore = hasScore,
                    strokePx = strokePx,
                    accentColor = resolvedAccent,
                    trackColor = trackColor
                )
                ScoreBarModel.NEON_ORBIT -> drawNeonDoubleOrbit(
                    fraction = animatedFraction,
                    hasScore = hasScore,
                    phase = phaseState.value,
                    strokePx = strokePx,
                    accentColor = resolvedAccent,
                    trackColor = trackColor
                )
                ScoreBarModel.SPEEDOMETER_TACH -> drawPrecisionTachometer(
                    fraction = animatedFraction,
                    hasScore = hasScore,
                    strokePx = strokePx,
                    accentColor = resolvedAccent,
                    trackColor = trackColor,
                    needleHighlight = scoreTextColor
                )
                ScoreBarModel.LIQUID_WAVE -> drawLiquidAquaOrb(
                    fraction = animatedFraction,
                    hasScore = hasScore,
                    phase = phaseState.value,
                    strokePx = strokePx,
                    accentColor = resolvedAccent,
                    trackColor = trackColor,
                    cardColor = cardColor
                )
                ScoreBarModel.HEXA_SHIELD -> drawHexagonPulseFrame(
                    fraction = animatedFraction,
                    hasScore = hasScore,
                    strokePx = strokePx,
                    accentColor = resolvedAccent,
                    trackColor = trackColor
                )
                ScoreBarModel.SOLAR_ECLIPSE -> drawSolarEclipseCorona(
                    fraction = animatedFraction,
                    hasScore = hasScore,
                    phase = phaseState.value,
                    strokePx = strokePx,
                    accentColor = resolvedAccent,
                    trackColor = trackColor
                )
                ScoreBarModel.COMPASS_DIAMOND -> drawCompassDiamondGauge(
                    fraction = animatedFraction,
                    hasScore = hasScore,
                    strokePx = strokePx,
                    accentColor = resolvedAccent,
                    trackColor = trackColor
                )
                ScoreBarModel.BIKE_SPEEDOMETER -> drawBikeSpeedometer(
                    fraction = animatedFraction,
                    hasScore = hasScore,
                    strokePx = strokePx,
                    accentColor = resolvedAccent,
                    redlineColor = redlineColor,
                    shiftTealColor = shiftTealColor,
                    shiftAmberColor = shiftAmberColor,
                    trackColor = trackColor,
                    needleHighlight = scoreTextColor
                )
                ScoreBarModel.AURORA_PILL,
                ScoreBarModel.EQUALIZER_BLOCKS -> Unit
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = (effectiveStroke * 0.85f) + 6.dp)
        ) {
            Text(
                text = scoreDisplayText,
                style = when {
                    effectiveSize >= 140.dp -> MaterialTheme.typography.displaySmall
                    effectiveSize <= 82.dp -> MaterialTheme.typography.titleLarge
                    effectiveSize <= 96.dp -> MaterialTheme.typography.headlineMedium
                    else -> MaterialTheme.typography.headlineLarge
                },
                color = scoreTextColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            if (effectiveSize >= 68.dp) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = labelTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

private fun DrawScope.drawClassicArc(
    fraction: Float,
    hasScore: Boolean,
    strokePx: Float,
    accentColor: Color,
    trackColor: Color
) {
    val inset = strokePx / 2f
    val arcSize = Size(size.width - strokePx, size.height - strokePx)
    val topLeft = Offset(inset, inset)
    drawArc(
        color = trackColor,
        startAngle = 135f,
        sweepAngle = 270f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round)
    )
    if (hasScore && fraction > 0f) {
        drawArc(
            brush = Brush.sweepGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.65f),
                    accentColor,
                    accentColor.copy(alpha = 0.9f)
                )
            ),
            startAngle = 135f,
            sweepAngle = fraction * 270f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawChronoSegmentedDial(
    fraction: Float,
    hasScore: Boolean,
    strokePx: Float,
    accentColor: Color,
    trackColor: Color
) {
    val segments = 24
    val radius = (size.minDimension - strokePx) / 2f
    val center = Offset(size.width / 2f, size.height / 2f)
    val activeSegments = if (hasScore) (fraction * segments).roundToInt().coerceIn(0, segments) else 0
    val startDeg = 135.0
    val totalDeg = 270.0
    for (i in 0 until segments) {
        val frac = i.toDouble() / (segments - 1).coerceAtLeast(1)
        val angleRad = Math.toRadians(startDeg + frac * totalDeg)
        val isLit = i < activeSegments
        val isMajor = i % 6 == 0
        val innerR = radius - (if (isMajor) strokePx * 0.95f else strokePx * 0.68f)
        val outerR = radius + strokePx * 0.18f
        val start = Offset(
            center.x + (innerR * cos(angleRad)).toFloat(),
            center.y + (innerR * sin(angleRad)).toFloat()
        )
        val end = Offset(
            center.x + (outerR * cos(angleRad)).toFloat(),
            center.y + (outerR * sin(angleRad)).toFloat()
        )
        drawLine(
            color = if (isLit) accentColor.copy(alpha = 0.72f + 0.28f * (i.toFloat() / segments)) else trackColor.copy(alpha = 0.6f),
            start = start,
            end = end,
            strokeWidth = (strokePx * (if (isMajor) 0.48f else 0.34f)).coerceAtLeast(2.5f),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawNeonDoubleOrbit(
    fraction: Float,
    hasScore: Boolean,
    phase: Float,
    strokePx: Float,
    accentColor: Color,
    trackColor: Color
) {
    val outerStroke = (strokePx * 0.72f).coerceAtLeast(4f)
    val innerStroke = (strokePx * 0.42f).coerceAtLeast(2.5f)
    val outerInset = outerStroke / 2f + 2f
    val outerSize = Size(size.width - outerInset * 2f, size.height - outerInset * 2f)
    val innerInset = outerInset + outerStroke + 6f
    val innerSize = Size(
        (size.width - innerInset * 2f).coerceAtLeast(16f),
        (size.height - innerInset * 2f).coerceAtLeast(16f)
    )

    drawArc(
        color = trackColor.copy(alpha = 0.6f),
        startAngle = -90f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = Offset(outerInset, outerInset),
        size = outerSize,
        style = Stroke(width = outerStroke, cap = StrokeCap.Round)
    )
    drawArc(
        color = trackColor.copy(alpha = 0.35f),
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = Offset(innerInset, innerInset),
        size = innerSize,
        style = Stroke(width = innerStroke, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), phase * 10f))
    )

    if (hasScore && fraction > 0f) {
        val sweep = fraction * 360f
        drawArc(
            brush = Brush.sweepGradient(
                listOf(accentColor.copy(alpha = 0.35f), accentColor, accentColor.copy(alpha = 0.95f))
            ),
            startAngle = -90f,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = Offset(outerInset, outerInset),
            size = outerSize,
            style = Stroke(width = outerStroke, cap = StrokeCap.Round)
        )
        drawArc(
            color = accentColor.copy(alpha = 0.65f),
            startAngle = 90f,
            sweepAngle = -sweep * 0.85f,
            useCenter = false,
            topLeft = Offset(innerInset, innerInset),
            size = innerSize,
            style = Stroke(width = innerStroke, cap = StrokeCap.Round)
        )

        val tipAngle = Math.toRadians((-90f + sweep).toDouble())
        val r = outerSize.width / 2f
        val cx = size.width / 2f + (r * cos(tipAngle)).toFloat()
        val cy = size.height / 2f + (r * sin(tipAngle)).toFloat()
        drawCircle(color = accentColor.copy(alpha = 0.35f), radius = outerStroke * 1.15f, center = Offset(cx, cy))
        drawCircle(color = accentColor, radius = outerStroke * 0.6f, center = Offset(cx, cy))
    }
}

private fun DrawScope.drawPrecisionTachometer(
    fraction: Float,
    hasScore: Boolean,
    strokePx: Float,
    accentColor: Color,
    trackColor: Color,
    needleHighlight: Color
) {
    val inset = strokePx / 2f + 2f
    val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
    val topLeft = Offset(inset, inset)
    val startAngle = 150f
    val totalSweep = 240f

    drawArc(
        color = trackColor.copy(alpha = 0.65f),
        startAngle = startAngle,
        sweepAngle = totalSweep,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx * 0.78f, cap = StrokeCap.Butt)
    )

    if (hasScore && fraction > 0f) {
        drawArc(
            brush = Brush.sweepGradient(
                listOf(accentColor.copy(alpha = 0.55f), accentColor, accentColor)
            ),
            startAngle = startAngle,
            sweepAngle = fraction * totalSweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx * 0.85f, cap = StrokeCap.Round)
        )
    }

    val center = Offset(size.width / 2f, size.height / 2f)
    val radius = arcSize.minDimension / 2f
    for (step in 0..10) {
        val deg = startAngle + (step / 10f) * totalSweep
        val rad = Math.toRadians(deg.toDouble())
        val tickInner = radius - strokePx * 1.15f
        val tickOuter = radius - strokePx * 0.55f
        drawLine(
            color = if (hasScore && step / 10f <= fraction) accentColor else trackColor,
            start = Offset(center.x + (tickInner * cos(rad)).toFloat(), center.y + (tickInner * sin(rad)).toFloat()),
            end = Offset(center.x + (tickOuter * cos(rad)).toFloat(), center.y + (tickOuter * sin(rad)).toFloat()),
            strokeWidth = if (step % 2 == 0) 2.6f else 1.5f,
            cap = StrokeCap.Round
        )
    }

    if (hasScore) {
        val needleAngle = Math.toRadians((startAngle + fraction * totalSweep).toDouble())
        val needleOuter = radius - strokePx * 0.2f
        val needleInner = radius * 0.52f
        drawLine(
            color = needleHighlight.copy(alpha = 0.9f),
            start = Offset(
                center.x + (needleInner * cos(needleAngle)).toFloat(),
                center.y + (needleInner * sin(needleAngle)).toFloat()
            ),
            end = Offset(
                center.x + (needleOuter * cos(needleAngle)).toFloat(),
                center.y + (needleOuter * sin(needleAngle)).toFloat()
            ),
            strokeWidth = (strokePx * 0.32f).coerceAtLeast(2.8f),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawBikeSpeedometer(
    fraction: Float,
    hasScore: Boolean,
    strokePx: Float,
    accentColor: Color,
    redlineColor: Color,
    shiftTealColor: Color,
    shiftAmberColor: Color,
    trackColor: Color,
    needleHighlight: Color
) {
    val startAngle = 135f
    val totalSweep = 270f
    val bezelRadius = (size.minDimension / 2f) - 2f
    val center = Offset(size.width / 2f, size.height / 2f)

    // Outer metallic moto bezel ring
    drawCircle(
        color = trackColor.copy(alpha = 0.55f),
        radius = bezelRadius,
        center = center,
        style = Stroke(width = 2.2f)
    )
    drawCircle(
        color = accentColor.copy(alpha = if (hasScore) 0.24f else 0.1f),
        radius = (bezelRadius - 3.5f).coerceAtLeast(8f),
        center = center,
        style = Stroke(width = 1.2f)
    )

    val arcStroke = (strokePx * 0.92f).coerceIn(5f, 18f)
    val arcInset = (arcStroke / 2f) + 6f
    val arcSize = Size(
        width = (size.width - arcInset * 2f).coerceAtLeast(16f),
        height = (size.height - arcInset * 2f).coerceAtLeast(16f)
    )
    val arcTopLeft = Offset(arcInset, arcInset)
    val trackRadius = arcSize.minDimension / 2f

    // Base speedometer track (0..78% normal, 78..100% redline background)
    drawArc(
        color = trackColor.copy(alpha = 0.65f),
        startAngle = startAngle,
        sweepAngle = totalSweep * 0.78f,
        useCenter = false,
        topLeft = arcTopLeft,
        size = arcSize,
        style = Stroke(width = arcStroke, cap = StrokeCap.Butt)
    )
    drawArc(
        color = redlineColor.copy(alpha = 0.32f),
        startAngle = startAngle + totalSweep * 0.78f,
        sweepAngle = totalSweep * 0.22f,
        useCenter = false,
        topLeft = arcTopLeft,
        size = arcSize,
        style = Stroke(width = arcStroke, cap = StrokeCap.Butt)
    )

    // Active illuminated moto RPM / Speed sweep
    if (hasScore && fraction > 0f) {
        val activeSweep = fraction.coerceIn(0f, 1f) * totalSweep
        val mainSweep = activeSweep.coerceAtMost(totalSweep * 0.78f)
        if (mainSweep > 0f) {
            rotate(degrees = startAngle, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colorStops = arrayOf(
                            0.0f to shiftTealColor,
                            0.55f to accentColor,
                            1.0f to accentColor
                        ),
                        center = center
                    ),
                    startAngle = 0f,
                    sweepAngle = mainSweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = arcStroke, cap = StrokeCap.Round)
                )
            }
        }
        if (activeSweep > totalSweep * 0.78f) {
            val redSweep = activeSweep - (totalSweep * 0.78f)
            val redStartAngle = startAngle + totalSweep * 0.78f
            rotate(degrees = redStartAngle, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colorStops = arrayOf(
                            0.0f to shiftAmberColor,
                            0.22f to redlineColor,
                            1.0f to redlineColor
                        ),
                        center = center
                    ),
                    startAngle = 0f,
                    sweepAngle = redSweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = arcStroke, cap = StrokeCap.Round)
                )
            }
        }
    }

    // 20 moto dial ticks (major every 2 steps, minor between)
    val totalTicks = 20
    for (step in 0..totalTicks) {
        val stepFraction = step.toFloat() / totalTicks.toFloat()
        val deg = startAngle + stepFraction * totalSweep
        val rad = Math.toRadians(deg.toDouble())
        val isMajor = step % 2 == 0
        val tickOuter = trackRadius - arcStroke * 0.56f
        val tickInner = tickOuter - if (isMajor) (arcStroke * 0.75f).coerceAtLeast(6f) else (arcStroke * 0.42f).coerceAtLeast(3.5f)
        val isLit = hasScore && stepFraction <= fraction + 0.005f
        val tickColor = when {
            !isLit -> trackColor.copy(alpha = if (isMajor) 0.85f else 0.5f)
            stepFraction >= 0.78f -> redlineColor
            else -> accentColor
        }
        drawLine(
            color = tickColor,
            start = Offset(
                center.x + (tickInner * cos(rad)).toFloat(),
                center.y + (tickInner * sin(rad)).toFloat()
            ),
            end = Offset(
                center.x + (tickOuter * cos(rad)).toFloat(),
                center.y + (tickOuter * sin(rad)).toFloat()
            ),
            strokeWidth = if (isMajor) 2.5f else 1.4f,
            cap = StrokeCap.Round
        )
    }

    // Tapered sportbike pointer needle riding cleanly along the gauge track
    if (hasScore) {
        val clampedFrac = fraction.coerceIn(0f, 1f)
        val needleDeg = startAngle + clampedFrac * totalSweep
        val needleRad = Math.toRadians(needleDeg.toDouble())
        val perpRad = needleRad + (PI / 2.0)
        val tipRadius = trackRadius + arcStroke * 0.16f
        val baseRadius = (trackRadius - arcStroke * 1.45f).coerceAtLeast(trackRadius * 0.52f)
        val halfBaseWidth = (arcStroke * 0.34f).coerceIn(2.6f, 5.2f)

        val tip = Offset(
            center.x + (tipRadius * cos(needleRad)).toFloat(),
            center.y + (tipRadius * sin(needleRad)).toFloat()
        )
        val baseCenter = Offset(
            center.x + (baseRadius * cos(needleRad)).toFloat(),
            center.y + (baseRadius * sin(needleRad)).toFloat()
        )
        val baseLeft = Offset(
            baseCenter.x + (halfBaseWidth * cos(perpRad)).toFloat(),
            baseCenter.y + (halfBaseWidth * sin(perpRad)).toFloat()
        )
        val baseRight = Offset(
            baseCenter.x - (halfBaseWidth * cos(perpRad)).toFloat(),
            baseCenter.y - (halfBaseWidth * sin(perpRad)).toFloat()
        )
        val needleColor = if (clampedFrac >= 0.78f) redlineColor else needleHighlight
        val needlePath = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(baseLeft.x, baseLeft.y)
            lineTo(baseRight.x, baseRight.y)
            close()
        }
        drawPath(
            path = needlePath,
            color = redlineColor.copy(alpha = 0.28f),
            style = Stroke(width = 3f, join = StrokeJoin.Round)
        )
        drawPath(path = needlePath, color = needleColor)
        drawCircle(
            color = if (clampedFrac >= 0.78f) redlineColor else accentColor,
            radius = (halfBaseWidth * 0.7f).coerceAtLeast(2.4f),
            center = tip
        )
    }

    // 5 bottom cockpit shift-light LEDs in the 45°..135° gap
    val ledAngles = listOf(114f, 102f, 90f, 78f, 66f)
    val ledRadius = trackRadius - arcStroke * 0.1f
    val pipSize = (arcStroke * 0.34f).coerceIn(2.2f, 4.2f)
    ledAngles.forEachIndexed { idx, deg ->
        val rad = Math.toRadians(deg.toDouble())
        val ledPos = Offset(
            center.x + (ledRadius * cos(rad)).toFloat(),
            center.y + (ledRadius * sin(rad)).toFloat()
        )
        val threshold = (idx + 1) * 0.18f
        val ledActive = hasScore && fraction >= threshold
        val activeLedColor = when (idx) {
            0, 1 -> shiftTealColor
            2 -> accentColor
            3 -> shiftAmberColor
            else -> redlineColor
        }
        drawCircle(
            color = if (ledActive) activeLedColor else trackColor.copy(alpha = 0.45f),
            radius = pipSize,
            center = ledPos
        )
    }
}

private fun DrawScope.drawLiquidAquaOrb(
    fraction: Float,
    hasScore: Boolean,
    phase: Float,
    strokePx: Float,
    accentColor: Color,
    trackColor: Color,
    cardColor: Color
) {
    val radius = (size.minDimension - strokePx) / 2f
    val center = Offset(size.width / 2f, size.height / 2f)
    drawCircle(
        color = trackColor.copy(alpha = 0.55f),
        radius = radius,
        center = center,
        style = Stroke(width = (strokePx * 0.55f).coerceAtLeast(3f))
    )

    val innerRadius = (radius - strokePx * 0.5f).coerceAtLeast(8f)
    val orbClip = Path().apply {
        addOval(
            Rect(
                center.x - innerRadius,
                center.y - innerRadius,
                center.x + innerRadius,
                center.y + innerRadius
            )
        )
    }

    clipPath(orbClip) {
        drawCircle(color = cardColor.copy(alpha = 0.9f), radius = innerRadius, center = center)
        if (hasScore && fraction > 0f) {
            val fillTop = center.y + innerRadius - (fraction.coerceIn(0.05f, 1f) * innerRadius * 2f)
            val amplitude = (innerRadius * 0.11f).coerceIn(3f, 9f)
            val wavePath = Path().apply {
                val left = center.x - innerRadius
                val right = center.x + innerRadius
                val step = (innerRadius / 8f).coerceAtLeast(4f)
                moveTo(left, center.y + innerRadius + 4f)
                lineTo(left, fillTop)
                var x = left
                while (x <= right + step) {
                    val normX = (x - left) / (innerRadius * 2f)
                    val y = fillTop + sin(normX * 2f * PI + phase).toFloat() * amplitude
                    lineTo(x, y)
                    x += step
                }
                lineTo(right, center.y + innerRadius + 4f)
                close()
            }
            drawPath(
                path = wavePath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.42f),
                        accentColor.copy(alpha = 0.22f)
                    ),
                    startY = fillTop,
                    endY = center.y + innerRadius
                )
            )

            val crestPath = Path().apply {
                val left = center.x - innerRadius
                val right = center.x + innerRadius
                val step = (innerRadius / 8f).coerceAtLeast(4f)
                var x = left
                var started = false
                while (x <= right + step) {
                    val normX = (x - left) / (innerRadius * 2f)
                    val y = fillTop + sin(normX * 2f * PI + phase).toFloat() * amplitude
                    if (!started) {
                        moveTo(x, y)
                        started = true
                    } else {
                        lineTo(x, y)
                    }
                    x += step
                }
            }
            drawPath(
                path = crestPath,
                color = accentColor.copy(alpha = 0.85f),
                style = Stroke(width = 2.6f, cap = StrokeCap.Round)
            )
        }
    }

    if (hasScore && fraction > 0f) {
        drawArc(
            color = accentColor,
            startAngle = -90f,
            sweepAngle = fraction * 360f,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(width = (strokePx * 0.55f).coerceAtLeast(3f), cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawAuroraPillBar(
    fraction: Float,
    hasScore: Boolean,
    accentColor: Color,
    trackColor: Color,
    highlightColor: Color
) {
    val h = size.height
    val radius = h / 2f
    drawRoundRect(
        color = trackColor.copy(alpha = 0.65f),
        topLeft = Offset.Zero,
        size = size,
        cornerRadius = CornerRadius(radius, radius)
    )
    if (hasScore && fraction > 0f) {
        val fillW = (size.width * fraction).coerceAtLeast(h)
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.65f),
                    accentColor,
                    highlightColor.copy(alpha = 0.85f)
                ),
                startX = 0f,
                endX = fillW
            ),
            topLeft = Offset.Zero,
            size = Size(fillW, h),
            cornerRadius = CornerRadius(radius, radius)
        )
        drawCircle(
            color = highlightColor,
            radius = h * 0.24f,
            center = Offset((fillW - h * 0.45f).coerceAtLeast(radius), h / 2f)
        )
    }
}

private fun DrawScope.drawEqualizerBlocksBar(
    fraction: Float,
    hasScore: Boolean,
    accentColor: Color,
    trackColor: Color
) {
    val blocks = 10
    val gap = 5f
    val totalGaps = gap * (blocks - 1)
    val blockW = ((size.width - totalGaps) / blocks).coerceAtLeast(4f)
    val litBlocks = if (hasScore) (fraction * blocks).roundToInt().coerceIn(0, blocks) else 0
    for (i in 0 until blocks) {
        val left = i * (blockW + gap)
        val isLit = i < litBlocks
        val alpha = 0.55f + (i.toFloat() / blocks) * 0.45f
        drawRoundRect(
            color = if (isLit) accentColor.copy(alpha = alpha) else trackColor.copy(alpha = 0.55f),
            topLeft = Offset(left, 0f),
            size = Size(blockW, size.height),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }
}

private fun DrawScope.drawHexagonPulseFrame(
    fraction: Float,
    hasScore: Boolean,
    strokePx: Float,
    accentColor: Color,
    trackColor: Color
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val radius = (size.minDimension - strokePx) / 2f
    val vertices = List(6) { idx ->
        val angle = Math.toRadians(-90.0 + idx * 60.0)
        Offset(
            center.x + (radius * cos(angle)).toFloat(),
            center.y + (radius * sin(angle)).toFloat()
        )
    }
    val trackPath = Path().apply {
        moveTo(vertices[0].x, vertices[0].y)
        for (i in 1 until vertices.size) {
            lineTo(vertices[i].x, vertices[i].y)
        }
        close()
    }
    drawPath(
        path = trackPath,
        color = trackColor.copy(alpha = 0.65f),
        style = Stroke(width = (strokePx * 0.72f).coerceAtLeast(3.5f), join = StrokeJoin.Round, cap = StrokeCap.Round)
    )

    if (hasScore && fraction > 0f) {
        val totalEdges = 6f
        val progressEdges = fraction * totalEdges
        val activePath = Path().apply {
            moveTo(vertices[0].x, vertices[0].y)
            var remaining = progressEdges
            var idx = 0
            while (remaining > 0f && idx < 6) {
                val p1 = vertices[idx]
                val p2 = vertices[(idx + 1) % 6]
                val seg = remaining.coerceAtMost(1f)
                val endX = p1.x + (p2.x - p1.x) * seg
                val endY = p1.y + (p2.y - p1.y) * seg
                lineTo(endX, endY)
                remaining -= 1f
                idx++
            }
        }
        drawPath(
            path = activePath,
            color = accentColor,
            style = Stroke(width = (strokePx * 0.85f).coerceAtLeast(4f), join = StrokeJoin.Round, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawSolarEclipseCorona(
    fraction: Float,
    hasScore: Boolean,
    phase: Float,
    strokePx: Float,
    accentColor: Color,
    trackColor: Color
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val outerRadius = (size.minDimension - strokePx * 0.4f) / 2f
    val ringRadius = outerRadius * 0.80f
    val rays = 32
    val activeRays = if (hasScore) (fraction * rays).roundToInt().coerceIn(0, rays) else 0
    for (i in 0 until rays) {
        val deg = -90.0 + (i.toDouble() / rays) * 360.0
        val rad = Math.toRadians(deg)
        val isLit = i < activeRays
        val pulse = if (isLit) (1f + 0.14f * sin(phase + i * 0.5f)) else 1f
        val rStart = ringRadius + strokePx * 0.18f
        val rEnd = ringRadius + (outerRadius - ringRadius) * (if (i % 4 == 0) 0.98f else 0.64f) * pulse
        drawLine(
            color = if (isLit) accentColor.copy(alpha = 0.85f) else trackColor.copy(alpha = 0.45f),
            start = Offset(center.x + (rStart * cos(rad)).toFloat(), center.y + (rStart * sin(rad)).toFloat()),
            end = Offset(center.x + (rEnd * cos(rad)).toFloat(), center.y + (rEnd * sin(rad)).toFloat()),
            strokeWidth = (strokePx * 0.24f).coerceAtLeast(2f),
            cap = StrokeCap.Round
        )
    }

    drawCircle(
        color = trackColor.copy(alpha = 0.45f),
        radius = ringRadius,
        center = center,
        style = Stroke(width = (strokePx * 0.45f).coerceAtLeast(2.5f))
    )
    if (hasScore && fraction > 0f) {
        drawArc(
            color = accentColor,
            startAngle = -90f,
            sweepAngle = fraction * 360f,
            useCenter = false,
            topLeft = Offset(center.x - ringRadius, center.y - ringRadius),
            size = Size(ringRadius * 2f, ringRadius * 2f),
            style = Stroke(width = (strokePx * 0.55f).coerceAtLeast(3f), cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawCompassDiamondGauge(
    fraction: Float,
    hasScore: Boolean,
    strokePx: Float,
    accentColor: Color,
    trackColor: Color
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val radius = (size.minDimension - strokePx) / 2f
    val diamondVerts = listOf(
        Offset(center.x, center.y - radius),
        Offset(center.x + radius, center.y),
        Offset(center.x, center.y + radius),
        Offset(center.x - radius, center.y)
    )
    val trackPath = Path().apply {
        moveTo(diamondVerts[0].x, diamondVerts[0].y)
        for (i in 1 until diamondVerts.size) lineTo(diamondVerts[i].x, diamondVerts[i].y)
        close()
    }
    drawPath(
        path = trackPath,
        color = trackColor.copy(alpha = 0.65f),
        style = Stroke(width = (strokePx * 0.7f).coerceAtLeast(3.5f), join = StrokeJoin.Round)
    )

    if (hasScore && fraction > 0f) {
        val activePath = Path().apply {
            moveTo(diamondVerts[0].x, diamondVerts[0].y)
            var remaining = fraction * 4f
            var idx = 0
            while (remaining > 0f && idx < 4) {
                val p1 = diamondVerts[idx]
                val p2 = diamondVerts[(idx + 1) % 4]
                val seg = remaining.coerceAtMost(1f)
                lineTo(p1.x + (p2.x - p1.x) * seg, p1.y + (p2.y - p1.y) * seg)
                remaining -= 1f
                idx++
            }
        }
        drawPath(
            path = activePath,
            color = accentColor,
            style = Stroke(width = (strokePx * 0.85f).coerceAtLeast(4f), join = StrokeJoin.Round, cap = StrokeCap.Round)
        )
    }

    diamondVerts.forEachIndexed { idx, pt ->
        val threshold = idx * 0.25f
        drawCircle(
            color = if (hasScore && fraction >= threshold) accentColor else trackColor,
            radius = (strokePx * 0.42f).coerceAtLeast(3.5f),
            center = pt
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScoreBarStylePickerDialog(
    selectedConfig: ScoreBarConfig,
    previewSleepScore: Long?,
    previewRecoveryScore: Long?,
    onUpdateConfig: (ScoreBarConfig) -> Unit,
    onResetDefault: () -> Unit = { onUpdateConfig(ScoreBarConfig()) },
    onDismiss: () -> Unit
) {
    var previewSliderScore by remember(previewSleepScore) {
        mutableFloatStateOf((previewSleepScore ?: 92L).coerceIn(25L, 100L).toFloat())
    }
    val sampleSleep = previewSliderScore.roundToInt().toLong()
    val sampleRecovery = ((sampleSleep - 2L).coerceIn(20L, 100L))
    val selectedModel = selectedConfig.model

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 580.dp)
                .heightIn(max = 720.dp)
                .testTag("score_bar_picker_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = SomnaElevatedCard,
            border = BorderStroke(1.dp, SomnaBorder)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Pinned top header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 10.dp, top = 14.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = SomnaPrimaryPurple.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.35f)),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = SomnaPrimaryPurple,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Customize Score Bar",
                                style = MaterialTheme.typography.titleLarge,
                                color = SomnaTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${selectedModel.displayName} • ${selectedConfig.sizeScale.label} • ${selectedConfig.thickness.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SomnaTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("score_bar_picker_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close score bar customizer",
                            tint = SomnaTextSecondary
                        )
                    }
                }

                HorizontalDivider(color = SomnaBorder)

                // Scrollable middle body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Live dual preview card
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SomnaCard,
                        border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Live Preview • ${selectedModel.displayName}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SomnaPrimaryPurple,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                Text(
                                    text = "$sampleSleep / 100",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SomnaRecoveryTeal,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 104.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CustomizableScoreBar(
                                        score = sampleSleep,
                                        label = "Sleep Score",
                                        accentColor = SomnaPrimaryPurple,
                                        model = selectedModel,
                                        size = 92.dp,
                                        strokeWidth = 8.dp,
                                        config = selectedConfig,
                                        applySizeScale = true
                                    )
                                }
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CustomizableScoreBar(
                                        score = previewRecoveryScore?.takeIf { sampleSleep == previewSleepScore } ?: sampleRecovery,
                                        label = "Recovery",
                                        accentColor = SomnaRecoveryTeal,
                                        model = selectedModel,
                                        size = 92.dp,
                                        strokeWidth = 8.dp,
                                        config = selectedConfig,
                                        applySizeScale = true
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Preview Score (drag to test animation & dynamic colors)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SomnaTextSecondary
                                )
                                Slider(
                                    value = previewSliderScore,
                                    onValueChange = { previewSliderScore = it },
                                    valueRange = 20f..100f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = SomnaPrimaryPurple,
                                        activeTrackColor = SomnaPrimaryPurple,
                                        inactiveTrackColor = SomnaBorder
                                    ),
                                    modifier = Modifier.testTag("score_bar_preview_slider")
                                )
                            }
                        }
                    }

                    // Bar Customization Studio (Size, Thickness, Color Palette, Visual Toggles)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SomnaCard,
                        border = BorderStroke(1.dp, SomnaBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = SomnaRecoveryTeal,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Bar Customization",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SomnaTextPrimary
                                )
                            }

                            // 1. Bar Size selector
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Bar Size",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SomnaTextSecondary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ScoreBarSizeScale.entries.forEach { sizeOption ->
                                        val active = selectedConfig.sizeScale == sizeOption
                                        Surface(
                                            onClick = {
                                                onUpdateConfig(selectedConfig.copy(sizeScale = sizeOption))
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (active) SomnaPrimaryPurple.copy(alpha = 0.18f) else SomnaElevatedCard,
                                            border = BorderStroke(
                                                width = if (active) 1.5.dp else 1.dp,
                                                color = if (active) SomnaPrimaryPurple else SomnaBorder
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("score_bar_size_${sizeOption.name.lowercase()}")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                            ) {
                                                Text(
                                                    text = sizeOption.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (active) SomnaPrimaryPurple else SomnaTextPrimary,
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 2. Bar Thickness selector
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Bar Thickness",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SomnaTextSecondary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ScoreBarThickness.entries.forEach { thicknessOption ->
                                        val active = selectedConfig.thickness == thicknessOption
                                        Surface(
                                            onClick = {
                                                onUpdateConfig(selectedConfig.copy(thickness = thicknessOption))
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (active) SomnaRecoveryTeal.copy(alpha = 0.18f) else SomnaElevatedCard,
                                            border = BorderStroke(
                                                width = if (active) 1.5.dp else 1.dp,
                                                color = if (active) SomnaRecoveryTeal else SomnaBorder
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("score_bar_thickness_${thicknessOption.name.lowercase()}")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                            ) {
                                                Text(
                                                    text = thicknessOption.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (active) SomnaRecoveryTeal else SomnaTextPrimary,
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 3. Color Style selector
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Palette,
                                        contentDescription = null,
                                        tint = SomnaPrimaryPurple,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Color Palette (${selectedConfig.colorStyle.description})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SomnaTextSecondary
                                    )
                                }
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ScoreBarColorStyle.entries.forEach { colorOption ->
                                        val active = selectedConfig.colorStyle == colorOption
                                        val swatchColor = when (colorOption) {
                                            ScoreBarColorStyle.THEME_DEFAULT -> SomnaPrimaryPurple
                                            ScoreBarColorStyle.SCORE_DYNAMIC -> SomnaDeepSleepBlue
                                            ScoreBarColorStyle.AURORA_GOLD -> SomnaAwakeAmber
                                            ScoreBarColorStyle.OCEAN_CYAN -> SomnaLightSleepCyan
                                            ScoreBarColorStyle.CRIMSON_GLOW -> SomnaRemViolet
                                        }
                                        Surface(
                                            onClick = {
                                                onUpdateConfig(selectedConfig.copy(colorStyle = colorOption))
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (active) swatchColor.copy(alpha = 0.18f) else SomnaElevatedCard,
                                            border = BorderStroke(
                                                width = if (active) 1.5.dp else 1.dp,
                                                color = if (active) swatchColor else SomnaBorder
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("score_bar_color_${colorOption.name.lowercase()}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = swatchColor,
                                                    modifier = Modifier.size(12.dp)
                                                ) {}
                                                Text(
                                                    text = colorOption.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (active) swatchColor else SomnaTextPrimary,
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 4. Glow Aura, % Unit & Live Motion toggles
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Effects & Readout",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SomnaTextSecondary
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = selectedConfig.showGlow,
                                        onClick = {
                                            onUpdateConfig(selectedConfig.copy(showGlow = !selectedConfig.showGlow))
                                        },
                                        label = { Text("Glow Aura") },
                                        leadingIcon = if (selectedConfig.showGlow) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = SomnaPrimaryPurple.copy(alpha = 0.2f),
                                            selectedLabelColor = SomnaPrimaryPurple,
                                            selectedLeadingIconColor = SomnaPrimaryPurple
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("score_bar_toggle_glow")
                                    )
                                    FilterChip(
                                        selected = selectedConfig.showPercentUnit,
                                        onClick = {
                                            onUpdateConfig(selectedConfig.copy(showPercentUnit = !selectedConfig.showPercentUnit))
                                        },
                                        label = { Text("Show % Sign") },
                                        leadingIcon = if (selectedConfig.showPercentUnit) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = SomnaRecoveryTeal.copy(alpha = 0.2f),
                                            selectedLabelColor = SomnaRecoveryTeal,
                                            selectedLeadingIconColor = SomnaRecoveryTeal
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("score_bar_toggle_percent")
                                    )
                                    FilterChip(
                                        selected = selectedConfig.animateMotion,
                                        onClick = {
                                            onUpdateConfig(selectedConfig.copy(animateMotion = !selectedConfig.animateMotion))
                                        },
                                        label = { Text("Live Motion") },
                                        leadingIcon = if (selectedConfig.animateMotion) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = SomnaPrimaryPurple.copy(alpha = 0.2f),
                                            selectedLabelColor = SomnaPrimaryPurple,
                                            selectedLeadingIconColor = SomnaPrimaryPurple
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("score_bar_toggle_motion")
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "${ScoreBarModel.entries.size} Visual Score Bar Models",
                        style = MaterialTheme.typography.titleSmall,
                        color = SomnaTextPrimary
                    )

                    // Uniform-height 2-column grid of all 10 models
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val columns = if (maxWidth >= 320.dp) 2 else 1
                        val rows = ScoreBarModel.entries.chunked(columns)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            rows.forEach { rowModels ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowModels.forEach { model ->
                                        val isSelected = model == selectedModel
                                        Surface(
                                            onClick = {
                                                onUpdateConfig(selectedConfig.copy(model = model))
                                            },
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (isSelected) SomnaPrimaryPurple.copy(alpha = 0.16f) else SomnaCard,
                                            border = BorderStroke(
                                                width = if (isSelected) 1.6.dp else 1.dp,
                                                color = if (isSelected) SomnaPrimaryPurple else SomnaBorder
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .heightIn(min = 156.dp)
                                                .testTag("score_bar_model_${model.id}")
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "#${model.ordinal + 1}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isSelected) SomnaPrimaryPurple else SomnaTextSecondary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    if (isSelected) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.CheckCircle,
                                                            contentDescription = "${model.displayName} active",
                                                            tint = SomnaPrimaryPurple,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(82.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    CustomizableScoreBar(
                                                        score = sampleSleep,
                                                        label = "Score",
                                                        accentColor = if (model.ordinal % 2 == 0) SomnaPrimaryPurple else SomnaRecoveryTeal,
                                                        model = model,
                                                        size = 74.dp,
                                                        strokeWidth = 6.dp,
                                                        config = selectedConfig.copy(model = model),
                                                        applySizeScale = false,
                                                        animateFromZeroOnAppear = false
                                                    )
                                                }
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = model.displayName,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = if (isSelected) SomnaPrimaryPurple else SomnaTextPrimary,
                                                        fontWeight = FontWeight.SemiBold,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = model.tagline,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = SomnaTextSecondary,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (rowModels.size < columns) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = SomnaBorder)

                // Pinned footer bar with Reset on the left and properly aligned Done button on the right
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onResetDefault,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("score_bar_picker_reset_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SomnaBorder),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            tint = SomnaTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Reset",
                            style = MaterialTheme.typography.labelLarge,
                            color = SomnaTextPrimary
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .widthIn(min = 124.dp)
                            .testTag("score_bar_picker_done_button"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SomnaPrimaryPurple,
                            contentColor = SomnaOnAccent
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Done", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
