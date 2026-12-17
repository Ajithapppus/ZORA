package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.SleepCalculator
import com.example.domain.SleepCalculator.DailySleepHeartRateSummary
import com.example.domain.SleepCalculator.SleepHeartRatePoint
import com.example.domain.SleepCalculator.SleepHeartRateZone
import com.example.health.HeartRatePoint
import com.example.ui.theme.SomnaAwakeAmber
import com.example.ui.theme.SomnaBorder
import com.example.ui.theme.SomnaCard
import com.example.ui.theme.SomnaElevatedCard
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaRecoveryTeal
import com.example.ui.theme.SomnaSoftRose
import com.example.ui.theme.SomnaTextPrimary
import com.example.ui.theme.SomnaTextSecondary
import com.example.ui.theme.SomnaTheme
import kotlin.math.abs
import kotlin.math.roundToInt

enum class SleepHeartRateChartMode(val label: String) {
    AREA_TREND("Area Trend"),
    ZONE_BARS("Zone Bars")
}

/**
 * Daily sleep summary card pairing overnight cardiac metrics (Min, Avg, Peak, Dip %)
 * with an interactive sleep-window heart rate trend chart.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailySleepHeartRateSummaryCard(
    summary: DailySleepHeartRateSummary,
    metrics: SomnaLayoutMetrics,
    modifier: Modifier = Modifier,
    title: String = "Daily Sleep Heart Rate",
    subtitle: String? = null,
    onOpenVitals: (() -> Unit)? = null,
    onConnectWearable: (() -> Unit)? = null
) {
    var chartMode by remember { mutableStateOf(SleepHeartRateChartMode.AREA_TREND) }
    val defaultIndex = remember(summary.points) {
        if (summary.points.isEmpty()) -1 else summary.points.lastIndex
    }
    var selectedIndex by remember(summary.points) {
        mutableIntStateOf(defaultIndex)
    }
    val activePoint = summary.points.getOrNull(selectedIndex)
    val windowLabel = subtitle ?: "${SleepCalculator.formatTimeOfDay(summary.windowStartMs)} – ${SleepCalculator.formatTimeOfDay(summary.windowEndMs)}"

    SomnaGlowCard(
        modifier = modifier.testTag("daily_sleep_hr_summary_card"),
        glowColor = SomnaSoftRose,
        glowAlpha = 0.16f,
        contentPadding = metrics.cardPadding
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SomnaSoftRose.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, SomnaSoftRose.copy(alpha = 0.35f)),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.MonitorHeart,
                            contentDescription = "Sleep heart rate trend",
                            tint = SomnaSoftRose,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = SomnaTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = windowLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = SomnaTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (onOpenVitals != null) {
                TextButton(
                    onClick = onOpenVitals,
                    modifier = Modifier.testTag("daily_sleep_hr_open_vitals_button"),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Vitals",
                        style = MaterialTheme.typography.labelMedium,
                        color = SomnaSoftRose
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        AdaptiveMetricRow {
            HrSummaryStat(
                label = "Min / Rest",
                value = summary.minBpm?.let { "$it bpm" } ?: "--",
                tint = SomnaRecoveryTeal
            )
            HrSummaryStat(
                label = "Sleep Avg",
                value = summary.avgBpm?.let { "$it bpm" } ?: "--",
                tint = SomnaSoftRose
            )
            HrSummaryStat(
                label = "Peak",
                value = summary.maxBpm?.let { "$it bpm" } ?: "--",
                tint = SomnaAwakeAmber
            )
            HrSummaryStat(
                label = "Night Dip",
                value = summary.overnightDipPercent?.let { "-$it%" }
                    ?: summary.restingBpm?.let { "${it} base" }
                    ?: "--",
                tint = SomnaPrimaryPurple
            )
        }

        if (summary.points.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SleepHeartRateChartMode.entries.forEach { mode ->
                    val isSelected = chartMode == mode
                    Surface(
                        onClick = { chartMode = mode },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) SomnaSoftRose.copy(alpha = 0.2f) else SomnaElevatedCard,
                        border = BorderStroke(1.dp, if (isSelected) SomnaSoftRose else SomnaBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sleep_hr_mode_${mode.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) SomnaSoftRose else SomnaTextSecondary,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            if (activePoint != null) {
                Spacer(modifier = Modifier.height(10.dp))
                val deltaFromResting = summary.restingBpm?.let { base -> activePoint.beatsPerMinute - base }
                val deltaText = deltaFromResting?.let { diff ->
                    when {
                        diff > 0L -> " (+$diff vs resting)"
                        diff < 0L -> " ($diff vs resting)"
                        else -> " (at resting)"
                    }
                } ?: ""
                val zoneColor = when (activePoint.zone) {
                    SleepHeartRateZone.DEEP_REST -> SomnaRecoveryTeal
                    SleepHeartRateZone.RESTFUL -> SomnaSoftRose
                    SleepHeartRateZone.ELEVATED -> SomnaAwakeAmber
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SomnaElevatedCard,
                    border = BorderStroke(1.dp, SomnaBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${activePoint.timeLabel} • ${activePoint.zone.label}",
                            style = MaterialTheme.typography.labelLarge,
                            color = SomnaTextPrimary
                        )
                        Text(
                            text = "${activePoint.beatsPerMinute} BPM$deltaText",
                            style = MaterialTheme.typography.labelMedium,
                            color = zoneColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        DailySleepHeartRateChart(
            summary = summary,
            selectedIndex = selectedIndex.takeIf { it in summary.points.indices },
            onSelectIndex = { selectedIndex = it },
            chartMode = chartMode,
            chartHeight = metrics.chartHeight.coerceAtMost(168.dp)
        )

        if (summary.points.isEmpty() && onConnectWearable != null) {
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onConnectWearable,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sleep_hr_connect_watch_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SomnaSoftRose.copy(alpha = 0.55f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Watch,
                    contentDescription = null,
                    tint = SomnaSoftRose,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Connect Watch / Health Connect for HR",
                    color = SomnaTextPrimary,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun HrSummaryStat(
    label: String,
    value: String,
    tint: Color
) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SomnaTextSecondary,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = tint,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

/**
 * Interactive sleep-window heart rate chart built in Jetpack Compose Canvas featuring
 * dashed CartesianGrid, YAxis BPM scale, Resting BPM ReferenceLine, smooth cubic Bezier
 * Area/Line or Zone Bars, XAxis timestamps, and tap/drag crosshair selection.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailySleepHeartRateChart(
    summary: DailySleepHeartRateSummary,
    selectedIndex: Int?,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
    chartMode: SleepHeartRateChartMode = SleepHeartRateChartMode.AREA_TREND,
    chartHeight: Dp = 160.dp
) {
    val points = summary.points
    val progress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 460),
        label = "sleep_hr_chart_reveal"
    )

    val rawMin = summary.minBpm ?: 48L
    val rawMax = summary.maxBpm ?: 92L
    val minAxis = (minOf(rawMin, summary.restingBpm ?: rawMin) - 6L).coerceAtLeast(35L)
    val maxAxis = (maxOf(rawMax, (summary.restingBpm ?: rawMax) + 8L) + 6L).coerceAtLeast(minAxis + 16L)
    val midAxis = ((minAxis + maxAxis) / 2L)
    val axisSpan = (maxAxis - minAxis).toFloat().coerceAtLeast(1f)

    val roseColor = SomnaSoftRose
    val tealColor = SomnaRecoveryTeal
    val amberColor = SomnaAwakeAmber
    val borderColor = SomnaBorder
    val cardColor = SomnaCard

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .height(chartHeight)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                listOf(maxAxis, midAxis, minAxis).forEach { tick ->
                    Text(
                        text = tick.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = SomnaTextSecondary.copy(alpha = 0.8f)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(chartHeight)
                    .testTag("daily_sleep_hr_canvas")
                    .pointerInput(points, summary.windowStartMs, summary.windowEndMs) {
                        if (points.isEmpty()) return@pointerInput
                        detectTapGestures { offset ->
                            val targetFrac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val nearestIdx = findNearestHeartRateIndex(points, targetFrac)
                            if (nearestIdx >= 0) onSelectIndex(nearestIdx)
                        }
                    }
                    .pointerInput(points, summary.windowStartMs, summary.windowEndMs) {
                        if (points.isEmpty()) return@pointerInput
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val targetFrac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val nearestIdx = findNearestHeartRateIndex(points, targetFrac)
                            if (nearestIdx >= 0) onSelectIndex(nearestIdx)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val padH = 12f
                    val padV = 12f
                    val plotW = (size.width - padH * 2f).coerceAtLeast(1f)
                    val plotH = (size.height - padV * 2f).coerceAtLeast(1f)
                    val baselineY = size.height - padV

                    fun yForBpm(bpm: Long): Float {
                        val norm = ((bpm - minAxis).toFloat() / axisSpan).coerceIn(0f, 1f)
                        return padV + plotH * (1f - norm * progress)
                    }

                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    listOf(0f, 0.5f, 1f).forEach { frac ->
                        val y = padV + plotH * frac
                        drawLine(
                            color = borderColor.copy(alpha = 0.55f),
                            start = Offset(padH, y),
                            end = Offset(size.width - padH, y),
                            strokeWidth = 1.4f,
                            pathEffect = dashEffect
                        )
                    }

                    // Resting BPM ReferenceLine
                    summary.restingBpm?.let { rest ->
                        if (rest in minAxis..maxAxis) {
                            val restY = yForBpm(rest)
                            drawLine(
                                color = tealColor.copy(alpha = 0.55f),
                                start = Offset(padH, restY),
                                end = Offset(size.width - padH, restY),
                                strokeWidth = 2.2f,
                                pathEffect = dashEffect
                            )
                        }
                    }

                    if (points.isEmpty()) {
                        return@Canvas
                    }

                    val offsets = points.mapIndexed { idx, pt ->
                        val frac = if (points.size == 1) 0.5f else pt.offsetFraction.coerceIn(0f, 1f)
                        val x = padH + frac * plotW
                        val y = yForBpm(pt.beatsPerMinute)
                        idx to Offset(x, y)
                    }

                    // Selected point vertical crosshair
                    if (selectedIndex != null && selectedIndex in offsets.indices) {
                        val activeOffset = offsets[selectedIndex].second
                        drawLine(
                            color = roseColor.copy(alpha = 0.55f),
                            start = Offset(activeOffset.x, padV),
                            end = Offset(activeOffset.x, baselineY),
                            strokeWidth = 2f,
                            pathEffect = dashEffect
                        )
                    }

                    if (chartMode == SleepHeartRateChartMode.ZONE_BARS) {
                        val barWidth = (plotW / points.size.coerceAtLeast(6) * 0.62f).coerceIn(5f, 20f)
                        points.forEachIndexed { idx, pt ->
                            val offset = offsets[idx].second
                            val left = (offset.x - barWidth / 2f).coerceIn(padH, size.width - padH - barWidth)
                            val barHeight = (baselineY - offset.y).coerceAtLeast(6f)
                            val isSelected = idx == selectedIndex
                            val barColor = when (pt.zone) {
                                SleepHeartRateZone.DEEP_REST -> tealColor
                                SleepHeartRateZone.RESTFUL -> roseColor
                                SleepHeartRateZone.ELEVATED -> amberColor
                            }
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        barColor.copy(alpha = if (isSelected) 0.96f else 0.72f),
                                        barColor.copy(alpha = 0.16f)
                                    ),
                                    startY = offset.y,
                                    endY = baselineY
                                ),
                                topLeft = Offset(left, offset.y),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(6f, 6f)
                            )
                            if (isSelected) {
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(left, offset.y),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = CornerRadius(6f, 6f),
                                    style = Stroke(width = 2.2f)
                                )
                            }
                        }
                    } else if (offsets.size >= 2) {
                        val linePath = Path()
                        val areaPath = Path()
                        offsets.forEachIndexed { idx, (_, offset) ->
                            if (idx == 0) {
                                linePath.moveTo(offset.x, offset.y)
                                areaPath.moveTo(offset.x, baselineY)
                                areaPath.lineTo(offset.x, offset.y)
                            } else {
                                val prev = offsets[idx - 1].second
                                val midX = (prev.x + offset.x) / 2f
                                linePath.cubicTo(midX, prev.y, midX, offset.y, offset.x, offset.y)
                                areaPath.cubicTo(midX, prev.y, midX, offset.y, offset.x, offset.y)
                            }
                        }
                        areaPath.lineTo(offsets.last().second.x, baselineY)
                        areaPath.close()

                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    roseColor.copy(alpha = 0.34f),
                                    tealColor.copy(alpha = 0.04f)
                                ),
                                startY = padV,
                                endY = baselineY
                            )
                        )
                        drawPath(
                            path = linePath,
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    roseColor.copy(alpha = 0.85f),
                                    tealColor.copy(alpha = 0.9f),
                                    roseColor
                                )
                            ),
                            style = Stroke(
                                width = 4.2f,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    // Active & sparse node markers
                    offsets.forEachIndexed { idx, (_, offset) ->
                        val isSelected = idx == selectedIndex
                        val showDot = isSelected || offsets.size <= 18
                        if (showDot) {
                            val ptColor = when (points[idx].zone) {
                                SleepHeartRateZone.DEEP_REST -> tealColor
                                SleepHeartRateZone.RESTFUL -> roseColor
                                SleepHeartRateZone.ELEVATED -> amberColor
                            }
                            if (isSelected) {
                                drawCircle(
                                    color = ptColor.copy(alpha = 0.25f),
                                    radius = 14f,
                                    center = offset
                                )
                            }
                            drawCircle(
                                color = ptColor,
                                radius = if (isSelected) 8.5f else 4.5f,
                                center = offset
                            )
                            if (isSelected) {
                                drawCircle(
                                    color = cardColor,
                                    radius = 4f,
                                    center = offset
                                )
                            }
                        }
                    }
                }

                if (points.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SomnaElevatedCard.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, SomnaBorder),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Text(
                            text = "No heart rate samples recorded inside this sleep window yet",
                            style = MaterialTheme.typography.labelSmall,
                            color = SomnaTextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        val midEpoch = summary.windowStartMs + (summary.windowEndMs - summary.windowStartMs) / 2L
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 28.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = SleepCalculator.formatTimeOfDay(summary.windowStartMs),
                style = MaterialTheme.typography.labelSmall,
                color = SomnaTextSecondary
            )
            Text(
                text = SleepCalculator.formatTimeOfDay(midEpoch),
                style = MaterialTheme.typography.labelSmall,
                color = SomnaTextSecondary.copy(alpha = 0.75f)
            )
            Text(
                text = SleepCalculator.formatTimeOfDay(summary.windowEndMs),
                style = MaterialTheme.typography.labelSmall,
                color = SomnaTextSecondary
            )
        }

        if (points.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            val deepCount = points.count { it.zone == SleepHeartRateZone.DEEP_REST }
            val restCount = points.count { it.zone == SleepHeartRateZone.RESTFUL }
            val elevatedCount = points.count { it.zone == SleepHeartRateZone.ELEVATED }
            val total = points.size.coerceAtLeast(1)

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ZoneLegendChip(
                    label = "Deep Rest ${(deepCount * 100f / total).roundToInt()}%",
                    color = SomnaRecoveryTeal
                )
                ZoneLegendChip(
                    label = "Restful ${(restCount * 100f / total).roundToInt()}%",
                    color = SomnaSoftRose
                )
                ZoneLegendChip(
                    label = "Elevated ${(elevatedCount * 100f / total).roundToInt()}%",
                    color = SomnaAwakeAmber
                )
                summary.restingBpm?.let { rest ->
                    Text(
                        text = "• Resting Ref $rest bpm",
                        style = MaterialTheme.typography.labelSmall,
                        color = SomnaRecoveryTeal.copy(alpha = 0.9f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ZoneLegendChip(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SomnaTextSecondary
        )
    }
}

private fun findNearestHeartRateIndex(
    points: List<SleepHeartRatePoint>,
    targetFraction: Float
): Int {
    if (points.isEmpty()) return -1
    var bestIndex = 0
    var bestDist = Float.MAX_VALUE
    points.forEachIndexed { idx, pt ->
        val dist = abs(pt.offsetFraction - targetFraction)
        if (dist < bestDist) {
            bestDist = dist
            bestIndex = idx
        }
    }
    return bestIndex
}

@Preview(
    name = "Daily Sleep Window Heart Rate Trend",
    showBackground = true,
    backgroundColor = 0xFF0A0810
)
@Composable
private fun DailySleepHeartRateSummaryPreview() {
    val startMs = 1_795_400_000_000L
    val hourMs = 3600_000L
    val sampleBpms = listOf(72L, 68L, 63L, 58L, 56L, 59L, 62L, 57L, 55L, 61L, 65L, 69L)
    val points = sampleBpms.mapIndexed { idx, bpm ->
        HeartRatePoint(startMs + idx * (hourMs * 8L / 11L), bpm)
    }
    val summary = SleepCalculator.buildSleepWindowHeartRateSummary(
        samples = points,
        windowStartMs = startMs,
        windowEndMs = startMs + 8L * hourMs,
        restingHeartRateBpm = 58.0
    )
    SomnaTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            DailySleepHeartRateSummaryCard(
                summary = summary,
                metrics = SomnaLayoutMetrics(
                    availableWidth = 390.dp,
                    availableHeight = 844.dp,
                    widthClass = SomnaWidthClass.COMPACT,
                    isNarrow = false,
                    isUltraNarrow = false,
                    isShortHeight = false,
                    isWideAspect = false,
                    useTwoPane = false,
                    horizontalPadding = 16.dp,
                    verticalPadding = 16.dp,
                    sectionSpacing = 14.dp,
                    cardPadding = 16.dp,
                    maxContentWidth = 600.dp,
                    compactGaugeSize = 96.dp,
                    heroGaugeSize = 140.dp,
                    chartHeight = 150.dp,
                    heroBannerHeight = 140.dp
                )
            )
        }
    }
}
