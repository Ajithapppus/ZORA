package com.example.domain

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.R
import java.io.File
import java.io.IOException
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Handles exporting and sharing the installed ZORA Android APK cleanly without broad storage
 * permissions, and validates/normalizes GitHub Releases download links for mobile users.
 */
object AppApkDistributor {
    const val DEFAULT_APK_FILENAME = "ZORA-v1.0.apk"
    const val APK_MIME_TYPE = "application/vnd.android.package-archive"
    private const val SHARE_APK_SUBDIR = "apks"
    private const val MAX_GITHUB_URL_LENGTH = 500
    private val VALID_GITHUB_SEGMENT_REGEX = Regex("^[A-Za-z0-9._-]+$")

    fun resolveBaseApkFile(context: Context): File? {
        val info = context.applicationInfo ?: return null
        val path = info.publicSourceDir?.takeIf { it.isNotBlank() }
            ?: info.sourceDir?.takeIf { it.isNotBlank() }
            ?: return null
        val file = File(path)
        return file.takeIf { it.exists() && it.isFile && it.canRead() && it.length() > 0L }
    }

    fun isSplitApkInstall(context: Context): Boolean {
        val splits = context.applicationInfo?.splitPublicSourceDirs
        return splits != null && splits.isNotEmpty()
    }

    fun getInstalledApkSizeBytes(context: Context): Long? {
        return resolveBaseApkFile(context)?.length()?.takeIf { it > 0L }
    }

    fun formatApkSizeLabel(bytes: Long?): String {
        if (bytes == null || bytes <= 0L) return "Ready to export"
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) {
            String.format(Locale.US, "%.1f MB", mb)
        } else {
            val kb = (bytes / 1024L).coerceAtLeast(1L)
            "$kb KB"
        }
    }

    suspend fun copyInstalledApkToUri(
        context: Context,
        targetUri: Uri
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val sourceApk = resolveBaseApkFile(context)
                ?: throw IOException("Installed ZORA APK package is not readable on this device.")
            val bytesCopied = context.contentResolver.openOutputStream(targetUri)?.use { output ->
                sourceApk.inputStream().use { input ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            } ?: throw IOException("Could not open the selected destination file.")
            if (bytesCopied <= 0L) {
                throw IOException("Saved APK file was empty.")
            }
            bytesCopied
        }
    }

    suspend fun prepareShareableApkUri(context: Context): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val sourceApk = resolveBaseApkFile(context)
                ?: throw IOException("Installed ZORA APK package is not readable on this device.")
            val apkDir = File(context.cacheDir, SHARE_APK_SUBDIR).apply {
                if (!exists()) mkdirs()
            }
            val destApk = File(apkDir, DEFAULT_APK_FILENAME)
            sourceApk.inputStream().use { input ->
                destApk.outputStream().use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            }
            if (!destApk.exists() || destApk.length() <= 0L) {
                throw IOException("Failed to prepare shareable APK file.")
            }
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                destApk
            )
        }
    }

    fun buildShareApkIntent(context: Context, apkUri: Uri): Intent {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = APK_MIME_TYPE
            putExtra(Intent.EXTRA_STREAM, apkUri)
            putExtra(Intent.EXTRA_SUBJECT, "ZORA Android App (APK)")
            putExtra(
                Intent.EXTRA_TEXT,
                "Install ZORA on Android using the attached ZORA-v1.0.apk file."
            )
            clipData = ClipData.newRawUri("ZORA Android APK", apkUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(
            sendIntent,
            context.getString(R.string.share_apk_chooser)
        ).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    /**
     * Strictly accepts HTTPS GitHub URLs (or bare `github.com/owner/repo`) and rejects insecure
     * or off-domain links. Repository root URLs automatically resolve to `/releases/latest` so
     * mobile users land directly on the downloadable `.apk` instead of source code files.
     */
    fun normalizeGithubReleaseUrl(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_GITHUB_URL_LENGTH) return null
        if (trimmed.any { it.isWhitespace() || it.code < 0x20 || it in "<>\"'\\" }) return null

        val withoutScheme = when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed.substring(8)
            trimmed.contains("://") -> return null
            trimmed.contains(':') -> return null
            else -> trimmed
        }

        val cleanNoQuery = withoutScheme
            .substringBefore('#')
            .substringBefore('?')
            .trimEnd('/')

        val slashIndex = cleanNoQuery.indexOf('/')
        if (slashIndex <= 0) return null

        val host = cleanNoQuery.substring(0, slashIndex).lowercase(Locale.US)
        if (host != "github.com" && host != "www.github.com") return null

        val rawSegments = cleanNoQuery
            .substring(slashIndex + 1)
            .split('/')
            .filter { it.isNotEmpty() }

        if (rawSegments.size < 2) return null

        val owner = rawSegments[0]
        val repoRaw = rawSegments[1].removeSuffix(".git")
        if (!isValidGithubSegment(owner) || !isValidGithubSegment(repoRaw)) return null

        val extraSegments = rawSegments.drop(2)
        if (extraSegments.any { !isValidGithubSegment(it) }) return null

        val baseRepoUrl = "https://github.com/$owner/$repoRaw"
        return when {
            extraSegments.isEmpty() -> "$baseRepoUrl/releases/latest"
            extraSegments[0].equals("releases", ignoreCase = true) ||
                extraSegments[0].equals("actions", ignoreCase = true) -> {
                "$baseRepoUrl/${extraSegments.joinToString("/")}"
            }
            else -> "$baseRepoUrl/releases/latest"
        }
    }

    private fun isValidGithubSegment(segment: String): Boolean {
        if (segment.isEmpty() || segment == "." || segment == "..") return false
        return VALID_GITHUB_SEGMENT_REGEX.matches(segment)
    }

    fun buildOpenGithubIntent(url: String): Intent? {
        val normalized = normalizeGithubReleaseUrl(url) ?: return null
        return Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
    }

    fun buildShareGithubLinkIntent(context: Context, url: String): Intent? {
        val normalized = normalizeGithubReleaseUrl(url) ?: return null
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Download ZORA Android App (APK)")
            putExtra(
                Intent.EXTRA_TEXT,
                "Download the ZORA Android app (.apk) directly on your phone:\n$normalized"
            )
        }
        return Intent.createChooser(
            sendIntent,
            context.getString(R.string.share_github_link_chooser)
        )
    }
}
