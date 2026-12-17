package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.OrviReportExporter
import com.example.ui.theme.SomnaBackground
import com.example.ui.theme.SomnaBorder
import com.example.ui.theme.SomnaElevatedCard
import com.example.ui.theme.SomnaOnAccent
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaRecoveryTeal
import com.example.ui.theme.SomnaSoftRose
import com.example.ui.theme.SomnaTextPrimary
import com.example.ui.theme.SomnaTextSecondary
import com.example.ui.viewmodel.SomnaDashboardBundle
import com.example.ui.viewmodel.VitalsSnapshot
import kotlinx.coroutines.launch

@Composable
fun ExportReportDialog(
    bundle: SomnaDashboardBundle,
    vitals: VitalsSnapshot?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val readablePreview = remember(bundle, vitals) {
        OrviReportExporter.buildReadableReportText(bundle, vitals)
    }

    var isWorking by remember { mutableStateOf(false) }
    var statusNote by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isWorking) onDismiss() },
        containerColor = SomnaElevatedCard,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Export Sleep & Recovery Report",
                    style = MaterialTheme.typography.titleLarge,
                    color = SomnaTextPrimary
                )
                Text(
                    text = "Clean readable details only — no code. Export as PDF or share on WhatsApp.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SomnaTextSecondary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SomnaBackground,
                    border = BorderStroke(1.dp, SomnaBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 210.dp)
                ) {
                    Text(
                        text = readablePreview,
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextSecondary,
                        modifier = Modifier
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState())
                    )
                }

                if (isWorking) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = SomnaPrimaryPurple,
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "Preparing your PDF report...",
                            style = MaterialTheme.typography.bodySmall,
                            color = SomnaPrimaryPurple
                        )
                    }
                }

                if (!statusNote.isNullOrBlank()) {
                    Text(
                        text = statusNote.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaRecoveryTeal
                    )
                }

                // 1. Primary: Share PDF on WhatsApp
                Button(
                    onClick = {
                        scope.launch {
                            isWorking = true
                            val res = OrviReportExporter.exportAndSharePdf(
                                context = context,
                                bundle = bundle,
                                vitals = vitals,
                                preferWhatsApp = true
                            )
                            statusNote = res.message
                            isWorking = false
                        }
                    },
                    enabled = !isWorking,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("share_pdf_whatsapp_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SomnaPrimaryPurple,
                        contentColor = SomnaOnAccent
                    )
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Share PDF on WhatsApp", maxLines = 1)
                }

                // 2. Save / Share PDF (System chooser)
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            isWorking = true
                            val res = OrviReportExporter.exportAndSharePdf(
                                context = context,
                                bundle = bundle,
                                vitals = vitals,
                                preferWhatsApp = false
                            )
                            statusNote = res.message
                            isWorking = false
                        }
                    },
                    enabled = !isWorking,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("export_pdf_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.55f))
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = SomnaPrimaryPurple, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Export / Share PDF", color = SomnaPrimaryPurple, maxLines = 1)
                }

                // 3. Open / Preview PDF directly
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            isWorking = true
                            val res = OrviReportExporter.exportAndOpenPdf(
                                context = context,
                                bundle = bundle,
                                vitals = vitals
                            )
                            statusNote = res.message
                            isWorking = false
                        }
                    },
                    enabled = !isWorking,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_pdf_preview_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SomnaBorder)
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = SomnaTextPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("View PDF Report", color = SomnaTextPrimary, maxLines = 1)
                }

                // 4. Share Plain Details on WhatsApp (Text)
                OutlinedButton(
                    onClick = {
                        val res = OrviReportExporter.shareTextReport(
                            context = context,
                            bundle = bundle,
                            vitals = vitals,
                            preferWhatsApp = true
                        )
                        statusNote = res.message
                    },
                    enabled = !isWorking,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("share_text_whatsapp_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SomnaRecoveryTeal.copy(alpha = 0.55f))
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = SomnaRecoveryTeal, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Send Details on WhatsApp", color = SomnaRecoveryTeal, maxLines = 1)
                }

                // 5. Share Plain Details via Other Apps
                OutlinedButton(
                    onClick = {
                        val res = OrviReportExporter.shareTextReport(
                            context = context,
                            bundle = bundle,
                            vitals = vitals,
                            preferWhatsApp = false
                        )
                        statusNote = res.message
                    },
                    enabled = !isWorking,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("share_text_other_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SomnaBorder)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = SomnaTextPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Share Plain Report Text", color = SomnaTextPrimary, maxLines = 1)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isWorking
            ) {
                Text("Close", color = SomnaSoftRose)
            }
        }
    )
}
