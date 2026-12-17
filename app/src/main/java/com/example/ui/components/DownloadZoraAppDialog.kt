package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AppApkDistributor
import com.example.ui.theme.SomnaBackground
import com.example.ui.theme.SomnaBorder
import com.example.ui.theme.SomnaElevatedCard
import com.example.ui.theme.SomnaOnAccent
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaRecoveryTeal
import com.example.ui.theme.SomnaSoftRose
import com.example.ui.theme.SomnaTextPrimary
import com.example.ui.theme.SomnaTextSecondary
import com.example.ui.theme.SomnaWarningAmber
import kotlinx.coroutines.launch

@Composable
fun DownloadZoraAppDialog(
    savedGithubUrl: String,
    onSaveGithubUrl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val apkSizeBytes = remember(context) { AppApkDistributor.getInstalledApkSizeBytes(context) }
    val apkSizeLabel = remember(apkSizeBytes) { AppApkDistributor.formatApkSizeLabel(apkSizeBytes) }
    val isSplitInstall = remember(context) { AppApkDistributor.isSplitApkInstall(context) }
    val canExportBaseApk = remember(context) {
        AppApkDistributor.resolveBaseApkFile(context) != null && !isSplitInstall
    }

    var isWorking by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isErrorStatus by remember { mutableStateOf(false) }
    var draftGithubUrl by remember(savedGithubUrl) { mutableStateOf(savedGithubUrl) }

    val normalizedDraft = remember(draftGithubUrl) {
        AppApkDistributor.normalizeGithubReleaseUrl(draftGithubUrl)
    }
    val hasDraftError = draftGithubUrl.isNotBlank() && normalizedDraft == null

    val saveApkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(AppApkDistributor.APK_MIME_TYPE)
    ) { targetUri ->
        if (targetUri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isWorking = true
            isErrorStatus = false
            AppApkDistributor.copyInstalledApkToUri(context, targetUri)
                .onSuccess { writtenBytes ->
                    val writtenLabel = AppApkDistributor.formatApkSizeLabel(writtenBytes)
                    statusMessage = "Saved ${AppApkDistributor.DEFAULT_APK_FILENAME} ($writtenLabel). Tap it in your Files app to install."
                    isErrorStatus = false
                }
                .onFailure { err ->
                    statusMessage = err.message ?: "Could not save the ZORA APK file."
                    isErrorStatus = true
                }
            isWorking = false
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isWorking) onDismiss() },
        containerColor = SomnaElevatedCard,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Android,
                    contentDescription = null,
                    tint = SomnaRecoveryTeal
                )
                Column {
                    Text(
                        text = "Get ZORA App (.apk)",
                        style = MaterialTheme.typography.titleLarge,
                        color = SomnaTextPrimary
                    )
                    Text(
                        text = "Mobile app installer • $apkSizeLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextSecondary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SomnaBackground,
                    border = BorderStroke(1.dp, SomnaBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Direct Phone APK Export & Share",
                            style = MaterialTheme.typography.titleSmall,
                            color = SomnaTextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isSplitInstall) {
                                "This device uses split App Bundles. Use the GitHub Releases download below so mobile users get a single ready-to-install .apk file."
                            } else {
                                "Save a ready-to-install ZORA.apk file to your Downloads folder or send it directly via WhatsApp, Telegram, or Quick Share."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SomnaTextSecondary
                        )
                    }
                }

                Button(
                    onClick = {
                        saveApkLauncher.launch(AppApkDistributor.DEFAULT_APK_FILENAME)
                    },
                    enabled = !isWorking && canExportBaseApk,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("save_apk_to_phone_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SomnaPrimaryPurple,
                        contentColor = SomnaOnAccent
                    )
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save ZORA.apk to Phone", maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            isWorking = true
                            isErrorStatus = false
                            AppApkDistributor.prepareShareableApkUri(context)
                                .onSuccess { apkUri ->
                                    val chooser = AppApkDistributor.buildShareApkIntent(context, apkUri)
                                    val launched = runCatching { context.startActivity(chooser) }.isSuccess
                                    if (launched) {
                                        statusMessage = "Share sheet opened with ${AppApkDistributor.DEFAULT_APK_FILENAME}."
                                        isErrorStatus = false
                                    } else {
                                        statusMessage = "No sharing app found on this device."
                                        isErrorStatus = true
                                    }
                                }
                                .onFailure { err ->
                                    statusMessage = err.message ?: "Could not prepare ZORA APK for sharing."
                                    isErrorStatus = true
                                }
                            isWorking = false
                        }
                    },
                    enabled = !isWorking && canExportBaseApk,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("share_apk_file_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SomnaRecoveryTeal.copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = SomnaRecoveryTeal, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Share ZORA App (.apk)", color = SomnaRecoveryTeal, maxLines = 1)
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
                            text = "Preparing ZORA-v1.0.apk...",
                            style = MaterialTheme.typography.bodySmall,
                            color = SomnaPrimaryPurple
                        )
                    }
                }

                if (!statusMessage.isNullOrBlank()) {
                    Text(
                        text = statusMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isErrorStatus) SomnaSoftRose else SomnaRecoveryTeal
                    )
                }

                HorizontalDivider(color = SomnaBorder)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Link, contentDescription = null, tint = SomnaPrimaryPurple, modifier = Modifier.size(18.dp))
                    Text(
                        text = "GitHub Mobile APK Download",
                        style = MaterialTheme.typography.titleSmall,
                        color = SomnaTextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = "Downloading a GitHub ZIP gives code files only. Push this repo to GitHub and its built-in workflow creates ZORA-Android-v1.0.apk automatically under Releases. Paste your repo link below:",
                    style = MaterialTheme.typography.bodySmall,
                    color = SomnaTextSecondary
                )

                OutlinedTextField(
                    value = draftGithubUrl,
                    onValueChange = { draftGithubUrl = it },
                    singleLine = true,
                    label = { Text("GitHub Repo or Releases URL") },
                    placeholder = { Text("https://github.com/username/zora") },
                    isError = hasDraftError,
                    supportingText = {
                        when {
                            hasDraftError -> Text(
                                text = "Use an HTTPS GitHub URL like https://github.com/username/repo",
                                color = SomnaSoftRose
                            )
                            normalizedDraft != null -> Text(
                                text = "Mobile APK page: $normalizedDraft",
                                color = SomnaRecoveryTeal
                            )
                            else -> Text(
                                text = "Automatically links to /releases/latest for mobile download",
                                color = SomnaTextSecondary
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SomnaTextPrimary,
                        unfocusedTextColor = SomnaTextPrimary,
                        focusedBorderColor = SomnaPrimaryPurple,
                        unfocusedBorderColor = SomnaBorder,
                        focusedLabelColor = SomnaPrimaryPurple,
                        unfocusedLabelColor = SomnaTextSecondary,
                        cursorColor = SomnaPrimaryPurple
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("github_download_url_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (draftGithubUrl.isBlank()) {
                                onSaveGithubUrl("")
                                statusMessage = "GitHub APK link cleared."
                                isErrorStatus = false
                            } else if (normalizedDraft != null) {
                                onSaveGithubUrl(normalizedDraft)
                                draftGithubUrl = normalizedDraft
                                statusMessage = "Saved GitHub APK Releases link."
                                isErrorStatus = false
                            }
                        },
                        enabled = !isWorking && (draftGithubUrl.isBlank() || normalizedDraft != null),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("save_github_url_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.55f))
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SomnaPrimaryPurple, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (draftGithubUrl.isBlank() && savedGithubUrl.isNotBlank()) "Clear Link" else "Save Link",
                            color = SomnaPrimaryPurple,
                            maxLines = 1
                        )
                    }

                    val activeGithubUrl = normalizedDraft ?: savedGithubUrl.takeIf { it.isNotBlank() }
                    OutlinedButton(
                        onClick = {
                            val target = activeGithubUrl ?: return@OutlinedButton
                            if (normalizedDraft != null && normalizedDraft != savedGithubUrl) {
                                onSaveGithubUrl(normalizedDraft)
                            }
                            val intent = AppApkDistributor.buildOpenGithubIntent(target)
                            val opened = intent != null && runCatching { context.startActivity(intent) }.isSuccess
                            if (!opened) {
                                statusMessage = "Could not open browser for GitHub Releases."
                                isErrorStatus = true
                            }
                        },
                        enabled = !isWorking && activeGithubUrl != null,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("open_github_releases_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (activeGithubUrl != null) SomnaRecoveryTeal.copy(alpha = 0.6f) else SomnaBorder
                        )
                    ) {
                        Icon(
                            Icons.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = if (activeGithubUrl != null) SomnaRecoveryTeal else SomnaWarningAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Open Releases",
                            color = if (activeGithubUrl != null) SomnaRecoveryTeal else SomnaTextSecondary,
                            maxLines = 1
                        )
                    }
                }

                val shareTargetUrl = normalizedDraft ?: savedGithubUrl.takeIf { it.isNotBlank() }
                if (shareTargetUrl != null) {
                    OutlinedButton(
                        onClick = {
                            val intent = AppApkDistributor.buildShareGithubLinkIntent(context, shareTargetUrl)
                            val launched = intent != null && runCatching { context.startActivity(intent) }.isSuccess
                            if (!launched) {
                                statusMessage = "No sharing app found for GitHub download link."
                                isErrorStatus = true
                            }
                        },
                        enabled = !isWorking,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("share_github_link_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SomnaBorder)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = SomnaTextPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Share GitHub APK Download Link", color = SomnaTextPrimary, maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isWorking,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Done", color = SomnaPrimaryPurple)
            }
        }
    )
}
