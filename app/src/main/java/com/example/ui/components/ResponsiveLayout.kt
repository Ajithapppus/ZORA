package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class SomnaWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED
}

@Immutable
data class SomnaLayoutMetrics(
    val availableWidth: Dp,
    val availableHeight: Dp,
    val widthClass: SomnaWidthClass,
    val isNarrow: Boolean,
    val isUltraNarrow: Boolean,
    val isShortHeight: Boolean,
    val isWideAspect: Boolean,
    val useTwoPane: Boolean,
    val horizontalPadding: Dp,
    val verticalPadding: Dp,
    val sectionSpacing: Dp,
    val cardPadding: Dp,
    val maxContentWidth: Dp,
    val compactGaugeSize: Dp,
    val heroGaugeSize: Dp,
    val chartHeight: Dp,
    val heroBannerHeight: Dp
)

@Composable
fun SomnaResponsiveContainer(
    modifier: Modifier = Modifier,
    content: @Composable (SomnaLayoutMetrics) -> Unit
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = modifier) {
        val w = maxWidth
        val h = maxHeight
        val metrics = remember(w, h, fontScale) {
            val aspect = if (h.value > 0f) w.value / h.value else 0.5f

            val widthClass = when {
                w >= 840.dp -> SomnaWidthClass.EXPANDED
                w >= 600.dp -> SomnaWidthClass.MEDIUM
                else -> SomnaWidthClass.COMPACT
            }
            val isNarrow = w < 360.dp || fontScale >= 1.25f
            val isUltraNarrow = w < 320.dp
            val isShortHeight = h < 520.dp
            val isWideAspect = aspect >= 1.15f && w >= 560.dp
            val useTwoPane = w >= 640.dp || (isWideAspect && w >= 600.dp)

            val horizontalPadding = when {
                w < 340.dp -> 12.dp
                isNarrow -> 16.dp
                widthClass == SomnaWidthClass.EXPANDED -> 28.dp
                widthClass == SomnaWidthClass.MEDIUM -> 24.dp
                else -> 20.dp
            }
            val verticalPadding = when {
                isShortHeight -> 12.dp
                widthClass == SomnaWidthClass.COMPACT -> 16.dp
                else -> 20.dp
            }
            val sectionSpacing = when {
                isShortHeight || isNarrow -> 12.dp
                widthClass == SomnaWidthClass.EXPANDED -> 20.dp
                else -> 16.dp
            }
            val cardPadding = when {
                w < 340.dp -> 14.dp
                isNarrow -> 16.dp
                else -> 18.dp
            }
            val maxContentWidth = if (useTwoPane) 1140.dp else 640.dp
            val compactGaugeSize = when {
                w < 340.dp -> 86.dp
                isNarrow -> 96.dp
                widthClass == SomnaWidthClass.COMPACT -> 108.dp
                else -> 120.dp
            }
            val heroGaugeSize = when {
                isShortHeight || isNarrow -> 132.dp
                widthClass == SomnaWidthClass.COMPACT -> 152.dp
                else -> 168.dp
            }
            val chartHeight = when {
                isShortHeight -> 120.dp
                widthClass == SomnaWidthClass.COMPACT -> 150.dp
                else -> 178.dp
            }
            val heroBannerHeight = (h.value * 0.24f).dp.coerceIn(112.dp, 220.dp)

            SomnaLayoutMetrics(
                availableWidth = w,
                availableHeight = h,
                widthClass = widthClass,
                isNarrow = isNarrow,
                isUltraNarrow = isUltraNarrow,
                isShortHeight = isShortHeight,
                isWideAspect = isWideAspect,
                useTwoPane = useTwoPane,
                horizontalPadding = horizontalPadding,
                verticalPadding = verticalPadding,
                sectionSpacing = sectionSpacing,
                cardPadding = cardPadding,
                maxContentWidth = maxContentWidth,
                compactGaugeSize = compactGaugeSize,
                heroGaugeSize = heroGaugeSize,
                chartHeight = chartHeight,
                heroBannerHeight = heroBannerHeight
            )
        }
        content(metrics)
    }
}

@Composable
fun AdaptivePair(
    stackVertically: Boolean,
    spacing: Dp = 12.dp,
    modifier: Modifier = Modifier,
    firstWeight: Float = 1f,
    secondWeight: Float = 1f,
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit
) {
    if (stackVertically) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing)
        ) {
            first(Modifier.fillMaxWidth())
            second(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalAlignment = Alignment.Top
        ) {
            first(Modifier.weight(firstWeight))
            second(Modifier.weight(secondWeight))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdaptiveMetricRow(
    modifier: Modifier = Modifier,
    horizontalGap: Dp = 16.dp,
    verticalGap: Dp = 10.dp,
    content: @Composable () -> Unit
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(verticalGap),
        maxItemsInEachRow = 3
    ) {
        content()
    }
}
