package com.example.ui.components

import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.R
import com.example.data.model.RecoveryRecord
import com.example.data.model.SleepSession
import com.example.domain.SleepCalculator
import com.example.ui.theme.SomnaAwakeAmber
import com.example.ui.theme.SomnaBorder
import com.example.ui.theme.SomnaCard
import com.example.ui.theme.SomnaDeepSleepBlue
import com.example.ui.theme.SomnaElevatedCard
import com.example.ui.theme.SomnaLightSleepCyan
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaRecoveryTeal
import com.example.ui.theme.SomnaRemViolet
import com.example.ui.theme.SomnaSoftRose
import com.example.ui.theme.SomnaTextPrimary
import com.example.ui.theme.SomnaTextSecondary
import com.example.ui.theme.SomnaTheme

@Composable
fun SomnaGlowCard(
    modifier: Modifier = Modifier,
    glowColor: Color = SomnaPrimaryPurple,
    glowAlpha: Float = 0.14f,
    elevated: Boolean = false,
    contentPadding: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val bgColor = if (elevated) SomnaElevatedCard else SomnaCard
    val shape = RoundedCornerShape(22.dp)
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(clickMod),
        shape = shape,
        color = bgColor,
        border = BorderStroke(1.dp, SomnaBorder)
    ) {
        Column(
            modifier = Modifier
                .drawWithCache {
                    val glowCenter = Offset(size.width * 0.85f, size.height * 0.12f)
                    val glowRadius = size.maxDimension * 0.65f
                    val glowBrush = Brush.radialGradient(
                        colors = listOf(
                            glowColor.copy(alpha = glowAlpha),
                            Color.Transparent
                        ),
                        center = glowCenter,
                        radius = glowRadius.coerceAtLeast(1f)
                    )
                    onDrawBehind {
                        drawCircle(
                            brush = glowBrush,
                            center = glowCenter,
                            radius = glowRadius
                        )
                    }
                }
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun SomnaRadialGauge(
    score: Long?,
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 112.dp,
    strokeWidth: Dp = 10.dp,
    scoreBarModel: ScoreBarModel = LocalScoreBarConfig.current.model,
    scoreBarConfig: ScoreBarConfig = LocalScoreBarConfig.current,
    animateFromZeroOnAppear: Boolean = true
) {
    CustomizableScoreBar(
        score = score,
        label = label,
        accentColor = accentColor,
        model = scoreBarModel,
        modifier = modifier,
        size = size,
        strokeWidth = strokeWidth,
        config = scoreBarConfig.copy(model = scoreBarModel),
        animateFromZeroOnAppear = animateFromZeroOnAppear
    )
}

@Composable
fun SomnaStatusBadge(
    text: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SleepStageBreakdownBar(
    deepMinutes: Long,
    remMinutes: Long,
    lightMinutes: Long,
    awakeMinutes: Long,
    modifier: Modifier = Modifier
) {
    val total = (deepMinutes + remMinutes + lightMinutes + awakeMinutes).coerceAtLeast(1L)
    val deepColor = SomnaDeepSleepBlue
    val remColor = SomnaRemViolet
    val lightColor = SomnaLightSleepCyan
    val awakeColor = SomnaAwakeAmber
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(999.dp))
        ) {
            val w = size.width
            val h = size.height
            var cursor = 0f

            fun drawSegment(mins: Long, color: Color) {
                if (mins <= 0L) return
                val segW = (mins.toFloat() / total.toFloat()) * w
                drawRoundRect(
                    color = color,
                    topLeft = Offset(cursor, 0f),
                    size = Size(segW, h),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                cursor += segW
            }

            drawSegment(deepMinutes, deepColor)
            drawSegment(remMinutes, remColor)
            drawSegment(lightMinutes, lightColor)
            drawSegment(awakeMinutes, awakeColor)
        }

        Spacer(modifier = Modifier.height(12.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StageLegendDot("Deep", SleepCalculator.formatDuration(deepMinutes), SomnaDeepSleepBlue)
            StageLegendDot("REM", SleepCalculator.formatDuration(remMinutes), SomnaRemViolet)
            StageLegendDot("Light", SleepCalculator.formatDuration(lightMinutes), SomnaLightSleepCyan)
            StageLegendDot("Awake", SleepCalculator.formatDuration(awakeMinutes), SomnaAwakeAmber)
        }
    }
}

@Composable
private fun StageLegendDot(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.Start) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(color, CircleShape)
            )
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = SomnaTextSecondary)
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = SomnaTextPrimary
        )
    }
}

@Composable
fun SleepDurationBarChart(
    sessions: List<SleepSession>,
    goalMinutes: Long,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 150.dp
) {
    val ordered = sessions.take(14).reversed()
    if (ordered.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(chartHeight),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Not enough sleep sessions to chart yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = SomnaTextSecondary
            )
        }
        return
    }

    val maxMinutes = maxOf(600L, goalMinutes + 60L, ordered.maxOf { it.actualSleepMinutes ?: it.totalRestMinutes })

    val recoveryColor = SomnaRecoveryTeal
    val primaryColor = SomnaPrimaryPurple
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
        ) {
            val w = size.width
            val h = size.height
            val goalY = h - (goalMinutes.toFloat() / maxMinutes.toFloat()) * h

            // Goal dashed-feel line
            drawLine(
                color = recoveryColor.copy(alpha = 0.45f),
                start = Offset(0f, goalY),
                end = Offset(w, goalY),
                strokeWidth = 2f
            )

            val slotWidth = w / ordered.size.coerceAtLeast(1)
            val barWidth = (slotWidth * 0.56f).coerceIn(8f, 36f)

            ordered.forEachIndexed { idx, session ->
                val mins = (session.actualSleepMinutes ?: session.totalRestMinutes).coerceAtLeast(10L)
                val barH = (mins.toFloat() / maxMinutes.toFloat()) * h
                val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                val top = h - barH
                val color = if (mins >= goalMinutes - 30L) primaryColor else primaryColor.copy(alpha = 0.45f)

                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(color, color.copy(alpha = 0.35f)),
                        startY = top,
                        endY = h
                    ),
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(8f, 8f)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = SleepCalculator.formatShortDate(ordered.first().sessionDateKey),
                style = MaterialTheme.typography.labelSmall,
                color = SomnaTextSecondary
            )
            Text(
                text = "Goal ${SleepCalculator.formatDuration(goalMinutes)}",
                style = MaterialTheme.typography.labelSmall,
                color = SomnaRecoveryTeal
            )
            Text(
                text = SleepCalculator.formatShortDate(ordered.last().sessionDateKey),
                style = MaterialTheme.typography.labelSmall,
                color = SomnaTextSecondary
            )
        }
    }
}

@Composable
fun DualTrendLineChart(
    sessions: List<SleepSession>,
    recoveryRecords: List<RecoveryRecord>,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 140.dp
) {
    val orderedSessions = sessions.take(14).reversed()
    val recByDate = recoveryRecords.associateBy { it.measurementDateKey }

    if (orderedSessions.size < 2) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(chartHeight),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Complete at least 2 nights to view sleep & recovery trends.",
                style = MaterialTheme.typography.bodyMedium,
                color = SomnaTextSecondary
            )
        }
        return
    }

    val dualBorderColor = SomnaBorder
    val dualPrimaryColor = SomnaPrimaryPurple
    val dualRecoveryColor = SomnaRecoveryTeal
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
        ) {
            val w = size.width
            val h = size.height
            val stepX = w / (orderedSessions.size - 1).coerceAtLeast(1)

            // Reference 50 and 80 lines
            listOf(0.5f, 0.8f).forEach { frac ->
                val y = h - frac * h
                drawLine(
                    color = dualBorderColor.copy(alpha = 0.6f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.5f
                )
            }

            val sleepPath = Path()
            val recoveryPoints = mutableListOf<Offset>()

            orderedSessions.forEachIndexed { idx, s ->
                val x = idx * stepX
                val ySleep = h - (s.sleepScore.coerceIn(0L, 100L) / 100f) * (h - 16f) - 8f
                if (idx == 0) sleepPath.moveTo(x, ySleep) else sleepPath.lineTo(x, ySleep)

                val recScore = recByDate[s.sessionDateKey]?.recoveryScore
                if (recScore != null) {
                    val yRec = h - (recScore.coerceIn(0L, 100L) / 100f) * (h - 16f) - 8f
                    recoveryPoints.add(Offset(x, yRec))
                }
            }

            drawPath(
                path = sleepPath,
                color = dualPrimaryColor,
                style = Stroke(width = 4.5f, cap = StrokeCap.Round)
            )

            if (recoveryPoints.size >= 2) {
                val recPath = Path()
                recoveryPoints.forEachIndexed { idx, pt ->
                    if (idx == 0) recPath.moveTo(pt.x, pt.y) else recPath.lineTo(pt.x, pt.y)
                }
                drawPath(
                    path = recPath,
                    color = dualRecoveryColor,
                    style = Stroke(width = 4f, cap = StrokeCap.Round)
                )
            }

            orderedSessions.forEachIndexed { idx, s ->
                val x = idx * stepX
                val ySleep = h - (s.sleepScore.coerceIn(0L, 100L) / 100f) * (h - 16f) - 8f
                drawCircle(color = dualPrimaryColor, radius = 6f, center = Offset(x, ySleep))
            }
            recoveryPoints.forEach { pt ->
                drawCircle(color = dualRecoveryColor, radius = 5.5f, center = pt)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).background(SomnaPrimaryPurple, CircleShape))
                Spacer(Modifier.width(6.dp))
                Text("Sleep Score", style = MaterialTheme.typography.labelSmall, color = SomnaTextSecondary)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).background(SomnaRecoveryTeal, CircleShape))
                Spacer(Modifier.width(6.dp))
                Text("Recovery Score", style = MaterialTheme.typography.labelSmall, color = SomnaTextSecondary)
            }
        }
    }
}

enum class WeeklySleepChartMode(val label: String) {
    COMPOSED("Composed"),
    BARS("Daily Bars"),
    TREND("Trend Line")
}

/**
 * Interactive 7-day daily sleep score visualization built in Jetpack Compose Canvas
 * with Recharts-inspired CartesianGrid, YAxis/XAxis, 80+ ReferenceLine, Composed daily bars
 * + smooth cubic Bezier trend curve, and tap/drag crosshair selection.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeeklySleepQualityChart(
    points: List<SleepCalculator.WeeklySleepTrendPoint>,
    selectedIndex: Int?,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 168.dp,
    chartMode: WeeklySleepChartMode = WeeklySleepChartMode.COMPOSED
) {
    if (points.isEmpty()) return

    val progress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 480),
        label = "weekly_chart_reveal"
    )
    val hasAnySleepScore = points.any { it.sleepScore != null }
    val showBars = chartMode == WeeklySleepChartMode.COMPOSED || chartMode == WeeklySleepChartMode.BARS
    val showCurve = chartMode == WeeklySleepChartMode.COMPOSED || chartMode == WeeklySleepChartMode.TREND

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Y-axis ticks (100, 80, 50, 0)
            Column(
                modifier = Modifier
                    .height(chartHeight)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                listOf("100", "80", "50", "0").forEach { tick ->
                    Text(
                        text = tick,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (tick == "80") SomnaRecoveryTeal.copy(alpha = 0.9f) else SomnaTextSecondary.copy(alpha = 0.75f)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(chartHeight)
                    .testTag("weekly_sleep_quality_canvas")
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            val count = points.size.coerceAtLeast(1)
                            val idx = if (count == 1) 0 else {
                                ((offset.x / size.width.coerceAtLeast(1)) * (count - 1))
                                    .let { kotlin.math.round(it).toInt() }
                                    .coerceIn(0, count - 1)
                            }
                            onSelectIndex(idx)
                        }
                    }
                    .pointerInput(points) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val count = points.size.coerceAtLeast(1)
                            val idx = if (count == 1) 0 else {
                                ((change.position.x / size.width.coerceAtLeast(1)) * (count - 1))
                                    .let { kotlin.math.round(it).toInt() }
                                    .coerceIn(0, count - 1)
                            }
                            onSelectIndex(idx)
                        }
                    }
            ) {
                val weeklyRecoveryColor = SomnaRecoveryTeal
                val weeklyBorderColor = SomnaBorder
                val weeklyPrimaryColor = SomnaPrimaryPurple
                val weeklyAmberColor = SomnaAwakeAmber
                val weeklyRoseColor = SomnaSoftRose
                val weeklyCardColor = SomnaCard
                Canvas(modifier = Modifier.matchParentSize()) {
                    val padH = 16f
                    val padV = 12f
                    val plotW = (size.width - padH * 2f).coerceAtLeast(1f)
                    val plotH = (size.height - padV * 2f).coerceAtLeast(1f)
                    val stepX = if (points.size > 1) plotW / (points.size - 1) else 0f
                    val baselineY = size.height - padV

                    fun yForScore(score: Long): Float {
                        val clamped = score.coerceIn(0L, 100L) / 100f
                        val animated = clamped * progress
                        return padV + plotH * (1f - animated)
                    }

                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    // CartesianGrid horizontal dashed lines + 80+ target ReferenceLine
                    listOf(100L, 80L, 50L, 0L).forEach { level ->
                        val y = padV + plotH * (1f - level / 100f)
                        drawLine(
                            color = if (level == 80L) weeklyRecoveryColor.copy(alpha = 0.42f) else weeklyBorderColor.copy(alpha = 0.55f),
                            start = Offset(padH, y),
                            end = Offset(size.width - padH, y),
                            strokeWidth = if (level == 80L) 2.2f else 1.5f,
                            pathEffect = dashEffect
                        )
                    }

                    // Active vertical crosshair tooltip line
                    if (selectedIndex != null && selectedIndex in points.indices) {
                        val activeX = padH + selectedIndex * stepX
                        drawLine(
                            color = weeklyPrimaryColor.copy(alpha = 0.55f),
                            start = Offset(activeX, padV),
                            end = Offset(activeX, baselineY),
                            strokeWidth = 2f,
                            pathEffect = dashEffect
                        )
                    }

                    // Daily Sleep Score vertical bars (Recharts Bar layer)
                    if (showBars) {
                        val barWidth = (plotW / points.size.coerceAtLeast(1) * 0.42f).coerceIn(14f, 34f)
                        points.forEachIndexed { idx, pt ->
                            val xCenter = padH + idx * stepX
                            val left = xCenter - barWidth / 2f
                            val isSelected = idx == selectedIndex
                            val score = pt.sleepScore
                            if (score == null) {
                                // Subtle unlogged slot indicator on baseline
                                drawRoundRect(
                                    color = weeklyBorderColor.copy(alpha = if (isSelected) 0.65f else 0.25f),
                                    topLeft = Offset(left, baselineY - 8f),
                                    size = Size(barWidth, 8f),
                                    cornerRadius = CornerRadius(6f, 6f)
                                )
                            } else {
                                val topY = yForScore(score)
                                val barHeight = (baselineY - topY).coerceAtLeast(8f)
                                val barColor = when {
                                    score >= 80L -> weeklyRecoveryColor
                                    score >= 60L -> weeklyPrimaryColor
                                    score >= 45L -> weeklyAmberColor
                                    else -> weeklyRoseColor
                                }
                                val topAlpha = when {
                                    chartMode == WeeklySleepChartMode.BARS && isSelected -> 0.96f
                                    chartMode == WeeklySleepChartMode.BARS -> 0.72f
                                    isSelected -> 0.52f
                                    else -> 0.30f
                                }
                                val bottomAlpha = if (chartMode == WeeklySleepChartMode.BARS) 0.24f else 0.08f
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            barColor.copy(alpha = topAlpha),
                                            barColor.copy(alpha = bottomAlpha)
                                        ),
                                        startY = topY,
                                        endY = baselineY
                                    ),
                                    topLeft = Offset(left, topY),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = CornerRadius(10f, 10f)
                                )
                                if (isSelected) {
                                    drawRoundRect(
                                        color = barColor,
                                        topLeft = Offset(left, topY),
                                        size = Size(barWidth, barHeight),
                                        cornerRadius = CornerRadius(10f, 10f),
                                        style = Stroke(width = 2.5f)
                                    )
                                }
                            }
                        }
                    }

                    // Build smooth Bezier path for contiguous segments of logged sleep scores
                    val sleepNodes = points.mapIndexedNotNull { idx, pt ->
                        pt.sleepScore?.let { score ->
                            idx to Offset(padH + idx * stepX, yForScore(score))
                        }
                    }

                    if (showCurve && sleepNodes.size >= 2) {
                        val linePath = Path()
                        val areaPath = Path()
                        sleepNodes.forEachIndexed { nodeIdx, (_, offset) ->
                            if (nodeIdx == 0) {
                                linePath.moveTo(offset.x, offset.y)
                                areaPath.moveTo(offset.x, baselineY)
                                areaPath.lineTo(offset.x, offset.y)
                            } else {
                                val prev = sleepNodes[nodeIdx - 1].second
                                val midX = (prev.x + offset.x) / 2f
                                linePath.cubicTo(midX, prev.y, midX, offset.y, offset.x, offset.y)
                                areaPath.cubicTo(midX, prev.y, midX, offset.y, offset.x, offset.y)
                            }
                        }
                        areaPath.lineTo(sleepNodes.last().second.x, baselineY)
                        areaPath.close()

                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    weeklyPrimaryColor.copy(alpha = if (showBars) 0.18f else 0.34f),
                                    weeklyPrimaryColor.copy(alpha = 0.02f)
                                ),
                                startY = padV,
                                endY = baselineY
                            )
                        )
                        drawPath(
                            path = linePath,
                            color = weeklyPrimaryColor,
                            style = Stroke(
                                width = 4.5f,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    // Secondary Recovery curve
                    val recoveryNodes = points.mapIndexedNotNull { idx, pt ->
                        pt.recoveryScore?.let { rec ->
                            idx to Offset(padH + idx * stepX, yForScore(rec))
                        }
                    }
                    if (showCurve && recoveryNodes.size >= 2) {
                        val recPath = Path()
                        recoveryNodes.forEachIndexed { nodeIdx, (_, offset) ->
                            if (nodeIdx == 0) {
                                recPath.moveTo(offset.x, offset.y)
                            } else {
                                val prev = recoveryNodes[nodeIdx - 1].second
                                val midX = (prev.x + offset.x) / 2f
                                recPath.cubicTo(midX, prev.y, midX, offset.y, offset.x, offset.y)
                            }
                        }
                        drawPath(
                            path = recPath,
                            color = weeklyRecoveryColor,
                            style = Stroke(
                                width = 3.2f,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    // Recovery dots
                    if (showCurve) {
                        recoveryNodes.forEach { (idx, offset) ->
                            val isSelected = idx == selectedIndex
                            drawCircle(
                                color = weeklyRecoveryColor,
                                radius = if (isSelected) 7f else 5f,
                                center = offset
                            )
                        }
                    }

                    // Sleep dots (hollow center like Recharts activeDot)
                    sleepNodes.forEach { (idx, offset) ->
                        val isSelected = idx == selectedIndex
                        if (isSelected) {
                            drawCircle(
                                color = weeklyPrimaryColor.copy(alpha = 0.25f),
                                radius = 15f,
                                center = offset
                            )
                        }
                        drawCircle(
                            color = weeklyPrimaryColor,
                            radius = if (isSelected) 9f else 6f,
                            center = offset
                        )
                        drawCircle(
                            color = weeklyCardColor,
                            radius = if (isSelected) 4.5f else 2.8f,
                            center = offset
                        )
                    }
                }

                if (!hasAnySleepScore) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SomnaElevatedCard.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, SomnaBorder),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Text(
                            text = "No daily sleep scores logged this week yet",
                            style = MaterialTheme.typography.labelSmall,
                            color = SomnaTextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // XAxis 7-day labels + per-day score badges (tappable for precision selection)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 28.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEachIndexed { idx, pt ->
                val isSelected = idx == selectedIndex
                val hasData = pt.sleepScore != null
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectIndex(idx) }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = pt.dayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = when {
                            isSelected -> SomnaPrimaryPurple
                            hasData -> SomnaTextPrimary
                            else -> SomnaTextSecondary.copy(alpha = 0.6f)
                        },
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = pt.sleepScore?.toString() ?: "--",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                            pt.sleepScore == null -> SomnaTextSecondary.copy(alpha = 0.45f)
                            pt.sleepScore >= 80L -> SomnaRecoveryTeal
                            isSelected -> SomnaPrimaryPurple
                            else -> SomnaTextSecondary
                        },
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Legend row
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).background(SomnaPrimaryPurple, CircleShape))
                Spacer(Modifier.width(6.dp))
                Text("Daily Score", style = MaterialTheme.typography.labelSmall, color = SomnaTextSecondary)
            }
            if (showCurve) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).background(SomnaRecoveryTeal, CircleShape))
                    Spacer(Modifier.width(6.dp))
                    Text("Recovery", style = MaterialTheme.typography.labelSmall, color = SomnaTextSecondary)
                }
            }
            Text(
                text = "• 80+ Optimal Target",
                style = MaterialTheme.typography.labelSmall,
                color = SomnaRecoveryTeal.copy(alpha = 0.9f)
            )
        }
    }
}

@Preview(
    name = "Weekly Daily Sleep Score Visualization",
    showBackground = true,
    backgroundColor = 0xFF0A0810
)
@Composable
private fun WeeklySleepQualityChartPreview() {
    val samplePoints = listOf(
        SleepCalculator.WeeklySleepTrendPoint("2026-11-19", "Thu", "Nov 19", 74L, 71L, 410L, 1),
        SleepCalculator.WeeklySleepTrendPoint("2026-11-20", "Fri", "Nov 20", 81L, 79L, 455L, 1),
        SleepCalculator.WeeklySleepTrendPoint("2026-11-21", "Sat", "Nov 21", 88L, 84L, 495L, 1),
        SleepCalculator.WeeklySleepTrendPoint("2026-11-22", "Sun", "Nov 22", 79L, 76L, 435L, 1),
        SleepCalculator.WeeklySleepTrendPoint("2026-11-23", "Mon", "Nov 23", 85L, 82L, 470L, 1),
        SleepCalculator.WeeklySleepTrendPoint("2026-11-24", "Tue", "Nov 24", 91L, 87L, 505L, 1),
        SleepCalculator.WeeklySleepTrendPoint("2026-11-25", "Wed", "Nov 25", 87L, 85L, 480L, 1)
    )
    SomnaTheme {
        SomnaGlowCard(modifier = Modifier.padding(16.dp)) {
            WeeklySleepQualityChart(
                points = samplePoints,
                selectedIndex = 5,
                onSelectIndex = {},
                chartMode = WeeklySleepChartMode.COMPOSED
            )
        }
    }
}

@Composable
fun CreatedByFooter(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("created_by_ajith_footer"),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 5.dp else 6.dp)
                .clip(CircleShape)
                .background(SomnaPrimaryPurple.copy(alpha = 0.78f))
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.created_by_ajith),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium
            ),
            color = SomnaTextSecondary.copy(alpha = if (compact) 0.85f else 0.92f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ZoraAnimatedLogoMedallion(
    logoSize: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String = "ZORA Logo",
    isAuthenticating: Boolean = false,
    enableFloat: Boolean = true,
    continuousAnimation: Boolean = true
) {
    val entranceScale = remember { Animatable(0.45f) }
    val entranceRotation = remember { Animatable(-12f) }
    val ringSweep = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            entranceScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            entranceRotation.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            ringSweep.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing)
            )
        }
    }

    val shouldAnimateContinuously = continuousAnimation || isAuthenticating
    val infiniteTransition = if (shouldAnimateContinuously) {
        rememberInfiniteTransition(label = "zora_logo_motion")
    } else {
        null
    }
    val pulseState = if (infiniteTransition != null && enableFloat) {
        infiniteTransition.animateFloat(
            initialValue = 0.97f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "zora_logo_pulse"
        )
    } else {
        remember { mutableFloatStateOf(1f) }
    }
    val floatOffsetState = if (infiniteTransition != null && enableFloat) {
        infiniteTransition.animateFloat(
            initialValue = -3f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "zora_logo_float"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }
    val orbitAngleState = if (infiniteTransition != null) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (isAuthenticating) 1100 else 3400,
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "zora_logo_orbit"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }
    val glowAlphaState = if (infiniteTransition != null) {
        infiniteTransition.animateFloat(
            initialValue = 0.22f,
            targetValue = if (isAuthenticating) 0.52f else 0.36f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "zora_logo_glow"
        )
    } else {
        remember { mutableFloatStateOf(0.28f) }
    }

    val ringPrimary = SomnaPrimaryPurple
    val ringTeal = SomnaRecoveryTeal
    val ringBorder = SomnaBorder
    val haloSize = logoSize * 1.24f

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(haloSize)
            .graphicsLayer {
                val combinedScale = entranceScale.value * pulseState.value
                scaleX = combinedScale
                scaleY = combinedScale
                rotationZ = entranceRotation.value
                translationY = floatOffsetState.value.dp.toPx()
            }
            .drawWithCache {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = (size.minDimension / 2f).coerceAtLeast(1f)
                val haloBrush = Brush.radialGradient(
                    colors = listOf(
                        ringPrimary.copy(alpha = 0.9f),
                        ringTeal.copy(alpha = 0.42f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                )
                val outerStroke = (logoSize.toPx() * 0.042f).coerceIn(1.8.dp.toPx(), 3.2.dp.toPx())
                val inset = outerStroke / 2f + 1.dp.toPx()
                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                val sweepBrush = Brush.sweepGradient(
                    colors = listOf(ringPrimary, ringTeal, ringPrimary),
                    center = center
                )
                val baseStroke = Stroke(width = outerStroke)
                val activeStroke = Stroke(width = outerStroke, cap = StrokeCap.Round)

                onDrawBehind {
                    drawCircle(
                        brush = haloBrush,
                        radius = radius,
                        center = center,
                        alpha = glowAlphaState.value
                    )
                    drawArc(
                        color = ringBorder.copy(alpha = 0.42f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = baseStroke
                    )
                    val sweep = 360f * ringSweep.value
                    if (sweep > 0f) {
                        rotate(degrees = orbitAngleState.value, pivot = center) {
                            drawArc(
                                brush = sweepBrush,
                                startAngle = -90f,
                                sweepAngle = if (isAuthenticating) 260f else sweep,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = activeStroke
                            )
                        }
                    }
                }
            }
    ) {

        Surface(
            shape = CircleShape,
            color = Color(0xFFFEFEFE),
            modifier = Modifier.size(logoSize)
        ) {
            Image(
                painter = painterResource(id = R.drawable.zora_brand_logo),
                contentDescription = contentDescription,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        }
    }
}

