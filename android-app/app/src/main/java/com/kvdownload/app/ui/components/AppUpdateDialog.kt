package com.kvdownload.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.kvdownload.app.ui.theme.LocalAstryxPalette
import com.kvdownload.app.ui.theme.tabular
import com.kvdownload.app.update.AppUpdateInfo
import com.kvdownload.app.update.AppUpdateManager
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@Composable
fun AppUpdateDialog(
    updateInfo: AppUpdateInfo,
    updateManager: AppUpdateManager,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalAstryxPalette.current

    var isDownloading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var bytesRead by remember { mutableLongStateOf(0L) }
    var totalBytes by remember { mutableLongStateOf(-1L) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var pendingApkFile by remember { mutableStateOf<File?>(null) }

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val apk = pendingApkFile
        if (apk != null && apk.exists()) {
            if (updateManager.canRequestPackageInstalls()) {
                updateManager.launchInstaller(apk).onSuccess {
                    onDismiss()
                }.onFailure { err ->
                    errorMsg = err.message ?: "Unable to open APK installer"
                }
            } else {
                errorMsg = "Allow \"Install unknown apps\" for KV Download to install updates."
            }
        }
    }

    fun startDownloadAndInstall() {
        if (isDownloading) return
        isDownloading = true
        errorMsg = null
        progress = 0f
        bytesRead = 0L
        totalBytes = -1L

        scope.launch {
            val dlResult = updateManager.downloadApk(updateInfo) { p, read, total ->
                progress = p
                bytesRead = read
                totalBytes = total
            }
            isDownloading = false

            dlResult.onSuccess { apkFile ->
                pendingApkFile = apkFile
                if (updateManager.canRequestPackageInstalls()) {
                    updateManager.launchInstaller(apkFile).onSuccess {
                        onDismiss()
                    }.onFailure { err ->
                        errorMsg = err.message ?: "Failed to launch Android package installer"
                    }
                } else {
                    onShowMessage("Enable \"Install unknown apps\" to continue installation")
                    try {
                        unknownSourcesLauncher.launch(updateManager.buildUnknownSourcesSettingsIntent())
                    } catch (e: Exception) {
                        errorMsg = e.message ?: "Open Settings to enable unknown app installs"
                    }
                }
            }.onFailure { err ->
                errorMsg = err.message ?: "Failed to download APK"
            }
        }
    }

    Dialog(onDismissRequest = { if (!isDownloading) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.elevated,
            border = BorderStroke(0.75.dp, palette.borderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppleSquircleIcon(
                        icon = Icons.Default.SystemUpdateAlt,
                        backgroundColor = palette.accent,
                        size = 38.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (updateInfo.hasUpdate) "Software Update" else "KV Download APK",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "v${updateInfo.currentVersion} → v${updateInfo.latestVersion}",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = palette.accentText
                        )
                    }
                    AstryxStatusBadge(
                        text = if (updateInfo.hasUpdate) "NEW" else "LATEST",
                        tone = if (updateInfo.hasUpdate) AstryxTone.Warning else AstryxTone.Success,
                        showDot = true
                    )
                }

                if (updateInfo.releaseNotes.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.muted.copy(alpha = 0.65f),
                        border = BorderStroke(0.5.dp, palette.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = updateInfo.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp),
                            maxLines = 8
                        )
                    }
                }

                if (isDownloading) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (progress >= 0f) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = palette.accent,
                                trackColor = palette.muted,
                                strokeCap = StrokeCap.Round
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = palette.accent,
                                trackColor = palette.muted,
                                strokeCap = StrokeCap.Round
                            )
                        }
                        Text(
                            text = formatDownloadProgress(bytesRead, totalBytes, progress),
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = palette.textSecondary
                        )
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.error.copy(alpha = 0.12f),
                        border = BorderStroke(0.5.dp, palette.error.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.error,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                ApplePrimaryButton(
                    text = if (isDownloading) "Downloading APK..." else "Download & Install v${updateInfo.latestVersion}",
                    icon = Icons.Default.Download,
                    loading = isDownloading,
                    enabled = !isDownloading,
                    onClick = { startDownloadAndInstall() },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppleTonalButton(
                        text = "Open in Browser",
                        icon = Icons.Default.OpenInBrowser,
                        onClick = {
                            val target = updateInfo.downloadUrl.ifBlank { updateInfo.releasePageUrl }
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
                            } catch (_: Exception) {
                                onShowMessage("No browser available to open $target")
                            }
                        }
                    )

                    TextButton(
                        onClick = onDismiss,
                        enabled = !isDownloading
                    ) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

private fun formatDownloadProgress(bytesRead: Long, totalBytes: Long, progress: Float): String {
    val readMb = String.format(Locale.US, "%.1f MB", bytesRead / (1024f * 1024f))
    return if (totalBytes > 0) {
        val totalMb = String.format(Locale.US, "%.1f MB", totalBytes / (1024f * 1024f))
        val pct = (progress * 100f).toInt().coerceIn(0, 100)
        "Downloading APK: $readMb / $totalMb ($pct%)"
    } else {
        "Downloading APK: $readMb..."
    }
}
