package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.SomnaBorder
import com.example.ui.theme.SomnaElevatedCard
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaSoftRose
import com.example.ui.theme.SomnaTextPrimary
import com.example.ui.theme.SomnaTextSecondary
import com.example.ui.theme.colorToHsv
import com.example.ui.theme.formatColorHex
import com.example.ui.theme.hsvToColor
import com.example.ui.theme.parseColorHex

private val QUICK_COLOR_SAMPLES = listOf(
    0xFFFF6B7AL, // Coral Rose
    0xFFFF3B30L, // Crimson
    0xFFFF8A00L, // Sunset Orange
    0xFFFACC15L, // Solar Gold
    0xFF2EE6A8L, // Aurora Mint
    0xFF00D2FFL, // Electric Cyan
    0xFF3B82F6L, // Cobalt Blue
    0xFF8B7CFFL, // Electric Indigo
    0xFFE879F9L, // Neon Orchid
    0xFFF472B6L  // Blossom Pink
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomColorPickerDialog(
    initialAccentArgb: Long,
    hasActiveCustomColor: Boolean,
    onDismiss: () -> Unit,
    onApplyColor: (Long) -> Unit,
    onResetDefault: () -> Unit
) {
    val initialHsv = remember(initialAccentArgb) {
        colorToHsv(Color(initialAccentArgb.toInt()))
    }
    var hue by remember(initialAccentArgb) { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember(initialAccentArgb) { mutableFloatStateOf(initialHsv[1].coerceAtLeast(0.4f)) }
    var brightness by remember(initialAccentArgb) { mutableFloatStateOf(initialHsv[2].coerceAtLeast(0.65f)) }
    var hexText by remember(initialAccentArgb) {
        mutableStateOf(formatColorHex(initialAccentArgb))
    }
    var hexInvalid by remember { mutableStateOf(false) }

    val selectedColor = remember(hue, saturation, brightness) {
        hsvToColor(hue, saturation, brightness)
    }
    val selectedArgb = remember(selectedColor) {
        0xFF000000L or (selectedColor.toArgb().toLong() and 0xFFFFFFL)
    }
    val previewOnAccent = remember(selectedColor) {
        val luminance = 0.2126f * selectedColor.red + 0.7152f * selectedColor.green + 0.0722f * selectedColor.blue
        if (luminance > 0.42f) Color(0xFF0A0A0D) else Color(0xFFFFFFFF)
    }

    fun syncFromColor(color: Color) {
        val hsv = colorToHsv(color)
        hue = hsv[0]
        saturation = hsv[1]
        brightness = hsv[2]
        val argb = 0xFF000000L or (color.toArgb().toLong() and 0xFFFFFFL)
        hexText = formatColorHex(argb)
        hexInvalid = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SomnaElevatedCard,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ColorLens,
                    contentDescription = null,
                    tint = selectedColor
                )
                Text(
                    text = "Customize Accent Color",
                    style = MaterialTheme.typography.titleLarge,
                    color = SomnaTextPrimary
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
                // Live preview strip
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = selectedColor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Live Accent Preview",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = previewOnAccent
                        )
                        Text(
                            text = formatColorHex(selectedArgb),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = previewOnAccent
                        )
                    }
                }

                // 2D Saturation & Brightness spectrum pad
                val huePureColor = hsvToColor(hue, 1f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, SomnaBorder, RoundedCornerShape(14.dp))
                        .testTag("custom_color_sv_pad")
                        .pointerInput(hue) {
                            detectTapGestures { offset ->
                                val s = (offset.x / size.width.toFloat()).coerceIn(0.05f, 1f)
                                val v = (1f - (offset.y / size.height.toFloat())).coerceIn(0.25f, 1f)
                                saturation = s
                                brightness = v
                                val updated = hsvToColor(hue, s, v)
                                val argb = 0xFF000000L or (updated.toArgb().toLong() and 0xFFFFFFL)
                                hexText = formatColorHex(argb)
                                hexInvalid = false
                            }
                        }
                        .pointerInput(hue) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val s = (change.position.x / size.width.toFloat()).coerceIn(0.05f, 1f)
                                val v = (1f - (change.position.y / size.height.toFloat())).coerceIn(0.25f, 1f)
                                saturation = s
                                brightness = v
                                val updated = hsvToColor(hue, s, v)
                                val argb = 0xFF000000L or (updated.toArgb().toLong() and 0xFFFFFFL)
                                hexText = formatColorHex(argb)
                                hexInvalid = false
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.White, huePureColor)
                            )
                        )
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black)
                            )
                        )
                        val cx = (saturation * size.width).coerceIn(10f, size.width - 10f)
                        val cy = ((1f - brightness) * size.height).coerceIn(10f, size.height - 10f)
                        drawCircle(
                            color = Color.White,
                            radius = 12f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 3.5f)
                        )
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.65f),
                            radius = 15f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.5f)
                        )
                    }
                }

                // 360° Rainbow Hue Spectrum Bar
                Text(
                    text = "Color Spectrum",
                    style = MaterialTheme.typography.labelMedium,
                    color = SomnaTextSecondary
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, SomnaBorder, RoundedCornerShape(16.dp))
                        .testTag("custom_color_hue_slider")
                        .pointerInput(saturation, brightness) {
                            detectTapGestures { offset ->
                                val h = ((offset.x / size.width.toFloat()).coerceIn(0f, 1f)) * 360f
                                hue = h
                                val updated = hsvToColor(h, saturation, brightness)
                                val argb = 0xFF000000L or (updated.toArgb().toLong() and 0xFFFFFFL)
                                hexText = formatColorHex(argb)
                                hexInvalid = false
                            }
                        }
                        .pointerInput(saturation, brightness) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val h = ((change.position.x / size.width.toFloat()).coerceIn(0f, 1f)) * 360f
                                hue = h
                                val updated = hsvToColor(h, saturation, brightness)
                                val argb = 0xFF000000L or (updated.toArgb().toLong() and 0xFFFFFFL)
                                hexText = formatColorHex(argb)
                                hexInvalid = false
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFFFF0000),
                                    Color(0xFFFFFF00),
                                    Color(0xFF00FF00),
                                    Color(0xFF00FFFF),
                                    Color(0xFF0000FF),
                                    Color(0xFFFF00FF),
                                    Color(0xFFFF0000)
                                )
                            )
                        )
                        val knobX = ((hue / 360f) * size.width).coerceIn(12f, size.width - 12f)
                        drawCircle(
                            color = Color.White,
                            radius = 12f,
                            center = Offset(knobX, size.height / 2f),
                            style = Stroke(width = 4f)
                        )
                    }
                }

                // Quick Swatches
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QUICK_COLOR_SAMPLES.forEach { argb ->
                        val swatchColor = Color(argb.toInt())
                        val isCurrent = (selectedArgb and 0xFFFFFFL) == (argb and 0xFFFFFFL)
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = if (isCurrent) 2.5.dp else 1.dp,
                                    color = if (isCurrent) SomnaTextPrimary else SomnaBorder,
                                    shape = CircleShape
                                )
                                .clickable { syncFromColor(swatchColor) }
                        )
                    }
                }

                // Hex Color Code Input
                OutlinedTextField(
                    value = hexText,
                    onValueChange = { next ->
                        val filtered = next.take(7)
                        hexText = filtered
                        val parsed = parseColorHex(filtered)
                        if (parsed != null) {
                            syncFromColor(Color(parsed.toInt()))
                        } else {
                            hexInvalid = true
                        }
                    },
                    singleLine = true,
                    label = { Text("Custom Hex Color") },
                    placeholder = { Text("#FF6B7A") },
                    isError = hexInvalid,
                    supportingText = {
                        Text(
                            text = if (hexInvalid) "Enter a 6-digit hex code like #00D2FF" else "Drag spectrum above or type any #RRGGBB code",
                            color = if (hexInvalid) SomnaSoftRose else SomnaTextSecondary
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SomnaTextPrimary,
                        unfocusedTextColor = SomnaTextPrimary,
                        focusedBorderColor = selectedColor,
                        unfocusedBorderColor = SomnaBorder,
                        focusedLabelColor = selectedColor,
                        unfocusedLabelColor = SomnaTextSecondary,
                        cursorColor = selectedColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_color_hex_input")
                )

                if (hasActiveCustomColor) {
                    OutlinedButton(
                        onClick = {
                            onResetDefault()
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("custom_color_reset_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SomnaBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            tint = SomnaTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Reset to Theme Default", color = SomnaTextSecondary)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApplyColor(selectedArgb) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("custom_color_apply_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = selectedColor,
                    contentColor = previewOnAccent
                )
            ) {
                Text("Apply Color")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel", color = SomnaTextSecondary)
            }
        }
    )
}
