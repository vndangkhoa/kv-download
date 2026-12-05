package com.kvdownload.app.ui.screens

import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kvdownload.app.api.RetrofitClient
import com.kvdownload.app.api.StorageUpdateRequest
import com.kvdownload.app.storage.PhoneDownloadManager
import com.kvdownload.app.ui.adaptive.LocalBottomChromePadding
import com.kvdownload.app.ui.adaptive.LocalWindowState
import com.kvdownload.app.ui.components.AppleGroupedSection
import com.kvdownload.app.ui.components.ApplePrimaryButton
import com.kvdownload.app.ui.components.AppleRowDivider
import com.kvdownload.app.ui.components.AppleScreenHeader
import com.kvdownload.app.ui.components.AppleSegmentedControl
import com.kvdownload.app.ui.components.AppleSettingRow
import com.kvdownload.app.ui.components.AppleSquircleIcon
import com.kvdownload.app.ui.components.AppleTonalButton
import com.kvdownload.app.ui.components.AstryxStatusBadge
import com.kvdownload.app.ui.components.AstryxTone
import com.kvdownload.app.ui.theme.LocalAstryxPalette
import com.kvdownload.app.update.AppUpdateInfo
import com.kvdownload.app.update.AppUpdateManager
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    serverUrl: String,
    onServerUrlChanged: (String) -> Unit,
    themeMode: String,
    onThemeModeChanged: (String) -> Unit,
    phoneDownloadManager: PhoneDownloadManager,
    appUpdateManager: AppUpdateManager,
    availableUpdate: AppUpdateInfo?,
    onUpdateChecked: (AppUpdateInfo) -> Unit,
    onOpenUpdateDialog: (AppUpdateInfo) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val windowState = LocalWindowState.current
    val bottomChromePadding = LocalBottomChromePadding.current
    val palette = LocalAstryxPalette.current
    val hPad = windowState.contentHorizontalPaddingDp.dp

    val autoSave by phoneDownloadManager.autoSaveEnabled.collectAsState()
    val organizeByChannel by phoneDownloadManager.organizeByChannel.collectAsState()
    val organizeByType by phoneDownloadManager.organizeByMediaType.collectAsState()
    val savedFiles by phoneDownloadManager.savedFiles.collectAsState()

    val (installedVersion, installedCode) = remember { appUpdateManager.getInstalledVersion() }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateStatusText by remember(availableUpdate) {
        mutableStateOf(
            when {
                availableUpdate == null -> "Check GitHub & syno.vndns.net for updates"
                availableUpdate.hasUpdate -> "Update ready: v${availableUpdate.latestVersion}"
                else -> "Up to date (v${availableUpdate.latestVersion})"
            }
        )
    }

    var serverUrlInput by remember(serverUrl) { mutableStateOf(serverUrl) }
    var connectionStatus by remember { mutableStateOf("Ready") }

    var serverDownloadPath by remember { mutableStateOf("") }
    var serverOrganizeMode by remember { mutableStateOf("category_channel") }
    var ytdlpVersion by remember { mutableStateOf("...") }
    var ytdlpChannel by remember { mutableStateOf("stable") }
    var workerCount by remember { mutableStateOf(3) }

    LaunchedEffect(serverUrl) {
        try {
            val st = RetrofitClient.getApi().getStorageSettings()
            serverDownloadPath = st.effectivePath()
            if (!st.organizeMode.isNullOrBlank()) serverOrganizeMode = st.organizeMode
        } catch (_: Exception) {}

        try {
            val ver = RetrofitClient.getApi().getYtDlpVersion()
            ytdlpVersion = ver.version
            if (!ver.channel.isNullOrBlank()) ytdlpChannel = ver.channel
        } catch (_: Exception) {}

        try {
            workerCount = RetrofitClient.getApi().getWorkers().maxWorkers
        } catch (_: Exception) {}
    }

    @Composable
    fun AppearanceSection() {
        val modes = listOf("system", "light", "dark")
        val labels = listOf("System", "Light", "Dark")
        AppleGroupedSection(header = "Appearance") {
            AppleSettingRow(
                icon = Icons.Default.Palette,
                iconBackground = palette.accent,
                title = "Theme",
                subtitle = "Matches system dark or light preference"
            )
            AppleRowDivider()
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                AppleSegmentedControl(
                    items = labels,
                    selectedIndex = modes.indexOf(themeMode).coerceAtLeast(0),
                    onSelect = { idx -> onThemeModeChanged(modes[idx]) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    @Composable
    fun ServerSection() {
        AppleGroupedSection(
            header = "NAS Server Connection",
            footer = "Status: $connectionStatus"
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppleSquircleIcon(
                        icon = Icons.Default.Cloud,
                        backgroundColor = Color(0xFF007AFF),
                        size = 32.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Server Endpoint", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text("LAN IP or public HTTPS domain", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                }

                OutlinedTextField(
                    value = serverUrlInput,
                    onValueChange = { serverUrlInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.muted.copy(alpha = 0.45f),
                        unfocusedContainerColor = palette.muted.copy(alpha = 0.45f),
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.borderSubtle
                    ),
                    placeholder = { Text(RetrofitClient.DEFAULT_SERVER_URL) }
                )

                ApplePrimaryButton(
                    text = "Save & Test Connection",
                    onClick = {
                        onServerUrlChanged(serverUrlInput)
                        connectionStatus = "Testing..."
                        scope.launch {
                            try {
                                val resp = RetrofitClient.getApi().health()
                                connectionStatus = if (resp.isSuccessful) {
                                    "Connected (${RetrofitClient.getBaseUrl()})"
                                } else {
                                    "HTTP ${resp.code()}"
                                }
                            } catch (e: Exception) {
                                connectionStatus = "Error: ${e.message}"
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    @Composable
    fun PhoneVaultSection() {
        val ctx = LocalContext.current
        val pm = remember { ctx.getSystemService(Context.POWER_SERVICE) as? PowerManager }
        val isUnrestricted = remember(pm) {
            pm?.isIgnoringBatteryOptimizations(ctx.packageName) == true
        }

        AppleGroupedSection(
            header = "Private Phone Vault",
            footer = "6 parallel Range connections & 12-worker HLS engine. Files remain hidden from other apps."
        ) {
            AppleSettingRow(
                icon = Icons.Default.Lock,
                iconBackground = palette.success,
                title = "Vault Storage",
                subtitle = phoneDownloadManager.vaultLocationHint(),
                valueText = "${savedFiles.size} files"
            )
            AppleRowDivider()
            AppleSettingRow(
                title = "Auto-Save Completed",
                subtitle = "Automatically cache finished server tasks in Vault",
                trailing = {
                    Switch(
                        checked = autoSave,
                        onCheckedChange = { phoneDownloadManager.setAutoSaveEnabled(it) }
                    )
                }
            )
            AppleRowDivider()
            AppleSettingRow(
                title = "Group by Channel / Album",
                subtitle = "Organize Vault subfolders by creator",
                trailing = {
                    Switch(
                        checked = organizeByChannel,
                        onCheckedChange = { phoneDownloadManager.setOrganizeByChannel(it) }
                    )
                }
            )
            AppleRowDivider()
            AppleSettingRow(
                title = "Separate by Media Type",
                subtitle = "Split Video, Audio, Photos & Archives",
                trailing = {
                    Switch(
                        checked = organizeByType,
                        onCheckedChange = { phoneDownloadManager.setOrganizeByMediaType(it) }
                    )
                }
            )
            AppleRowDivider()
            AppleSettingRow(
                icon = Icons.Default.BatteryChargingFull,
                iconBackground = if (isUnrestricted) palette.success else palette.warning,
                title = "Background Battery Access",
                subtitle = if (isUnrestricted) "Unrestricted background downloads enabled" else "Tap to exempt from battery optimization",
                valueText = if (isUnrestricted) "Active" else null,
                showChevron = !isUnrestricted,
                onClick = if (!isUnrestricted) {
                    {
                        runCatching {
                            ctx.startActivity(
                                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }
                    }
                } else null
            )
        }
    }

    @Composable
    fun ServerOrgSection() {
        val modes = listOf(
            "category_channel" to "Cat / Ch",
            "channel_category" to "Ch / Cat",
            "platform_channel" to "Site / Ch",
            "flat_category" to "Flat"
        )
        AppleGroupedSection(header = "Server Folder Organization") {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppleSquircleIcon(
                        icon = Icons.Default.Folder,
                        backgroundColor = Color(0xFFFF9500),
                        size = 32.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Download Directory", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text("Server storage path & auto-sort layout", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                }

                OutlinedTextField(
                    value = serverDownloadPath,
                    onValueChange = { serverDownloadPath = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.muted.copy(alpha = 0.45f),
                        unfocusedContainerColor = palette.muted.copy(alpha = 0.45f),
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.borderSubtle
                    ),
                    placeholder = { Text("/volume1/...") }
                )

                AppleSegmentedControl(
                    items = modes.map { it.second },
                    selectedIndex = modes.indexOfFirst { it.first == serverOrganizeMode }.coerceAtLeast(0),
                    onSelect = { idx -> serverOrganizeMode = modes[idx].first },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppleTonalButton(
                        text = "Re-Organize",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            scope.launch {
                                try {
                                    RetrofitClient.getApi().updateStorageSettings(
                                        StorageUpdateRequest(
                                            downloadDir = serverDownloadPath.trim(),
                                            path = serverDownloadPath.trim(),
                                            organizeMode = serverOrganizeMode
                                        )
                                    )
                                    val res = RetrofitClient.getApi().organizeLibrary()
                                    onShowMessage("Organized server library (${res.movedFiles} moved)")
                                } catch (e: Exception) {
                                    onShowMessage(e.message ?: "Organize failed")
                                }
                            }
                        }
                    )
                    ApplePrimaryButton(
                        text = "Save Path",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            scope.launch {
                                try {
                                    RetrofitClient.getApi().updateStorageSettings(
                                        StorageUpdateRequest(
                                            downloadDir = serverDownloadPath.trim(),
                                            path = serverDownloadPath.trim(),
                                            organizeMode = serverOrganizeMode
                                        )
                                    )
                                    onShowMessage("Saved server organization settings")
                                } catch (e: Exception) {
                                    onShowMessage(e.message ?: "Save failed")
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    @Composable
    fun EngineSection() {
        val channels = listOf("stable", "nightly", "master")
        val workerChoices = listOf(1, 2, 3, 4, 6, 8)
        AppleGroupedSection(header = "Extraction & Queue Engine") {
            AppleSettingRow(
                icon = Icons.Default.Build,
                iconBackground = Color(0xFF0EA5E9),
                title = "yt-dlp Engine",
                subtitle = "Current server extractor release",
                valueText = ytdlpVersion
            )
            AppleRowDivider()
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppleSegmentedControl(
                    items = channels.map { it.replaceFirstChar { c -> c.uppercase() } },
                    selectedIndex = channels.indexOf(ytdlpChannel).coerceAtLeast(0),
                    onSelect = { idx -> ytdlpChannel = channels[idx] },
                    modifier = Modifier.fillMaxWidth()
                )

                AppleTonalButton(
                    text = "Update yt-dlp ($ytdlpChannel)",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        scope.launch {
                            try {
                                val res = RetrofitClient.getApi().updateYtDlpChannel(ytdlpChannel)
                                val ver = RetrofitClient.getApi().getYtDlpVersion()
                                ytdlpVersion = ver.version
                                onShowMessage(res.message)
                            } catch (e: Exception) {
                                onShowMessage(e.message ?: "Update failed")
                            }
                        }
                    }
                )
            }
            AppleRowDivider()
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Concurrent Server Workers: $workerCount",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    workerChoices.forEach { count ->
                        AppleTonalButton(
                            text = "$count",
                            accentTinted = workerCount == count,
                            onClick = {
                                workerCount = count
                                scope.launch {
                                    try {
                                        RetrofitClient.getApi().setWorkers(count)
                                        onShowMessage("Workers set to $count")
                                    } catch (_: Exception) {}
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun AppUpdateSection() {
        AppleGroupedSection(header = "App Version & Updates") {
            AppleSettingRow(
                icon = Icons.Default.SystemUpdateAlt,
                iconBackground = if (availableUpdate?.hasUpdate == true) palette.warning else Color(0xFF6366F1),
                title = "KV Download v$installedVersion",
                subtitle = updateStatusText,
                trailing = {
                    AstryxStatusBadge(
                        text = if (availableUpdate?.hasUpdate == true) {
                            "v${availableUpdate.latestVersion}"
                        } else {
                            "LATEST"
                        },
                        tone = if (availableUpdate?.hasUpdate == true) AstryxTone.Warning else AstryxTone.Success,
                        showDot = true
                    )
                }
            )

            if (availableUpdate?.hasUpdate == true && availableUpdate.releaseNotes.isNotBlank()) {
                AppleRowDivider()
                Text(
                    text = availableUpdate.releaseNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }

            AppleRowDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ApplePrimaryButton(
                    text = if (isCheckingUpdate) "Checking..." else "Check Updates",
                    icon = Icons.Default.SystemUpdateAlt,
                    loading = isCheckingUpdate,
                    enabled = !isCheckingUpdate,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        isCheckingUpdate = true
                        updateStatusText = "Checking server & GitHub releases..."
                        scope.launch {
                            val result = appUpdateManager.checkForUpdate()
                            isCheckingUpdate = false
                            result.onSuccess { info ->
                                onUpdateChecked(info)
                                if (info.hasUpdate) {
                                    updateStatusText = "Update available: v${info.latestVersion}"
                                    onOpenUpdateDialog(info)
                                } else {
                                    updateStatusText = "Up to date (v${info.currentVersion})"
                                    onShowMessage("You're on the latest version (v${info.currentVersion})")
                                }
                            }.onFailure { err ->
                                val msg = err.message ?: "Unable to check updates"
                                updateStatusText = "Check failed: $msg"
                                onShowMessage("Update check failed: $msg")
                            }
                        }
                    }
                )

                AppleTonalButton(
                    text = "Install APK",
                    icon = Icons.Default.Download,
                    enabled = !isCheckingUpdate,
                    onClick = {
                        val existing = availableUpdate
                        if (existing != null) {
                            onOpenUpdateDialog(existing)
                        } else {
                            scope.launch {
                                isCheckingUpdate = true
                                val result = appUpdateManager.checkForUpdate()
                                isCheckingUpdate = false
                                result.onSuccess { info ->
                                    onOpenUpdateDialog(info)
                                }.onFailure {
                                    onOpenUpdateDialog(
                                        AppUpdateInfo(
                                            currentVersion = installedVersion,
                                            currentVersionCode = installedCode,
                                            latestVersion = installedVersion,
                                            downloadUrl = AppUpdateManager.DEFAULT_SYNO_LATEST_APK,
                                            fallbackUrls = emptyList(),
                                            releaseNotes = "Direct download from syno.vndns.net",
                                            releasePageUrl = AppUpdateManager.DEFAULT_SYNO_RELEASE_PAGE,
                                            hasUpdate = false
                                        )
                                    )
                                }
                            }
                        }
                    }
                )
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 1040.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = hPad,
                end = hPad,
                top = 8.dp,
                bottom = bottomChromePadding
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                AppleScreenHeader(
                    title = "Settings",
                    subtitle = "Server endpoint, private vault & extraction engine"
                )
            }

            if (windowState.isTwoPane) {
                item {
                    val leftWeight = if (windowState.isBook) windowState.bookLeadingPaneWeight else 0.5f
                    val rightWeight = (1f - leftWeight).coerceAtLeast(0.42f)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(leftWeight),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            AppearanceSection()
                            ServerSection()
                            PhoneVaultSection()
                        }

                        Spacer(Modifier.width(if (windowState.isBook) windowState.hingeGapDp.dp else 18.dp))

                        Column(
                            modifier = Modifier.weight(rightWeight),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            AppUpdateSection()
                            ServerOrgSection()
                            EngineSection()
                        }
                    }
                }
            } else {
                item { AppearanceSection() }
                item { ServerSection() }
                item { AppUpdateSection() }
                item { PhoneVaultSection() }
                item { ServerOrgSection() }
                item { EngineSection() }
            }
        }
    }
}
